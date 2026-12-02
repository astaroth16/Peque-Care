package com.pequecare.data.remote.google

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Gestor criptográfico End-to-End (E2EE) para los respaldos de PequeCare en Google Drive.
 *
 * Arquitectura de seguridad:
 * - Compresión previa con GZIP (reduce el tamaño en ~75-85% y elimina redundancias).
 * - Cifrado autenticado AES-256-GCM (confidencialidad + integridad contra alteraciones).
 * - Derivación de clave mediante PBKDF2WithHmacSHA256 (120,000 iteraciones) con salt aleatorio de 16 bytes
 *   y IV/nonce aleatorio de 12 bytes por cada copia de seguridad.
 * - Soporta dos modos:
 *   1) KEY_MODE_ACCOUNT (0x01): Cifrado automático transparente vinculado a la cuenta de Google del usuario
 *      (permite restaurar en otro teléfono sin fricción).
 *   2) KEY_MODE_CUSTOM_PASSPHRASE (0x02): Cifrado Zero-Knowledge con Clave Maestra Personal del usuario
 *      (ni siquiera el proveedor en la nube ni la app sin la clave pueden leer el contenido).
 * - Si el usuario guarda su clave maestra en el dispositivo para backups automáticos, ésta se almacena
 *   cifrada mediante Android Keystore (Hardware-backed AES-256-GCM).
 */
class BackupCryptoManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private val MAGIC_HEADER = byteArrayOf('P'.code.toByte(), 'Q'.code.toByte(), 'C'.code.toByte(), 'E'.code.toByte())
        private const val FORMAT_VERSION: Byte = 1

        const val KEY_MODE_ACCOUNT: Byte = 1
        const val KEY_MODE_CUSTOM_PASSPHRASE: Byte = 2

        private const val SALT_BYTES = 16
        private const val IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val KEY_LENGTH_BITS = 256
        private const val PBKDF2_ITERATIONS = 120_000

        private const val AAD_CONTEXT = "PequeCare-DriveBackup-AES256GCM-v1"
        private const val APP_PEPPER = "PqC#2026!PediatricHealthE2EE@v1"

        private const val PREFS_NAME = "pequecare_crypto_prefs"
        private const val KEY_ENC_PASSPHRASE = "enc_custom_passphrase"
        private const val KEY_ENC_PASSPHRASE_IV = "enc_custom_passphrase_iv"
        private const val KEYSTORE_ALIAS = "pequecare_backup_passphrase_key_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }

    class BackupPassphraseRequiredException : Exception(
        "Este respaldo está protegido con tu Clave Maestra Personal. Ingrésala para descifrarlo."
    )

    class BackupDecryptionFailedException(message: String, cause: Throwable? = null) : Exception(message, cause)

    /**
     * Indica si el arreglo de bytes corresponde a un paquete cifrado por PequeCare (header PQCE).
     */
    fun isEncryptedPayload(data: ByteArray): Boolean {
        if (data.size < MAGIC_HEADER.size + 2 + SALT_BYTES + IV_BYTES + 16) return false
        for (i in MAGIC_HEADER.indices) {
            if (data[i] != MAGIC_HEADER[i]) return false
        }
        return true
    }

    /**
     * Retorna el modo de clave utilizado en un paquete cifrado (`KEY_MODE_ACCOUNT` o `KEY_MODE_CUSTOM_PASSPHRASE`).
     */
    fun getKeyMode(data: ByteArray): Byte? {
        if (!isEncryptedPayload(data)) return null
        return data[5]
    }

    /**
     * Comprime con GZIP y cifra el JSON en claro usando AES-256-GCM.
     */
    fun encryptBackup(
        plainJson: String,
        accountIdentifier: String,
        customPassphrase: String? = getStoredCustomPassphrase()
    ): ByteArray {
        val compressedBytes = gzipCompress(plainJson.toByteArray(Charsets.UTF_8))

        val secureRandom = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }

        val useCustom = !customPassphrase.isNullOrBlank()
        val keyMode = if (useCustom) KEY_MODE_CUSTOM_PASSPHRASE else KEY_MODE_ACCOUNT
        val secretMaterial = buildSecretMaterial(accountIdentifier, customPassphrase)

        val secretKey = deriveAesKey(secretMaterial, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))

        val aad = buildAad(FORMAT_VERSION, keyMode)
        cipher.updateAAD(aad)
        val cipherText = cipher.doFinal(compressedBytes)

        val buffer = ByteBuffer.allocate(MAGIC_HEADER.size + 1 + 1 + SALT_BYTES + IV_BYTES + cipherText.size)
        buffer.put(MAGIC_HEADER)
        buffer.put(FORMAT_VERSION)
        buffer.put(keyMode)
        buffer.put(salt)
        buffer.put(iv)
        buffer.put(cipherText)
        return buffer.array()
    }

    /**
     * Descifra y descomprime un paquete `PQCE` verificando la autenticidad GCM.
     */
    fun decryptBackup(
        encryptedData: ByteArray,
        accountIdentifier: String,
        customPassphrase: String? = getStoredCustomPassphrase()
    ): String {
        if (!isEncryptedPayload(encryptedData)) {
            throw BackupDecryptionFailedException("El archivo no tiene el formato cifrado válido de PequeCare.")
        }

        val buffer = ByteBuffer.wrap(encryptedData)
        val header = ByteArray(MAGIC_HEADER.size)
        buffer.get(header)

        val version = buffer.get()
        if (version != FORMAT_VERSION) {
            throw BackupDecryptionFailedException("Versión de cifrado no soportada (v$version). Actualiza PequeCare.")
        }

        val keyMode = buffer.get()
        if (keyMode == KEY_MODE_CUSTOM_PASSPHRASE && customPassphrase.isNullOrBlank()) {
            throw BackupPassphraseRequiredException()
        }

        val salt = ByteArray(SALT_BYTES)
        buffer.get(salt)

        val iv = ByteArray(IV_BYTES)
        buffer.get(iv)

        val cipherText = ByteArray(buffer.remaining())
        buffer.get(cipherText)

        val effectivePassphrase = if (keyMode == KEY_MODE_CUSTOM_PASSPHRASE) customPassphrase else null
        val secretMaterial = buildSecretMaterial(accountIdentifier, effectivePassphrase)
        val secretKey = deriveAesKey(secretMaterial, salt)

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildAad(version, keyMode))
            val decompressedBytes = gzipDecompress(cipher.doFinal(cipherText))
            String(decompressedBytes, Charsets.UTF_8)
        } catch (e: AEADBadTagException) {
            if (keyMode == KEY_MODE_CUSTOM_PASSPHRASE) {
                throw BackupDecryptionFailedException(
                    "Clave Maestra incorrecta o archivo de respaldo alterado.",
                    e
                )
            } else {
                throw BackupDecryptionFailedException(
                    "No se pudo verificar la integridad del respaldo cifrado (cuenta distinta o archivo dañado).",
                    e
                )
            }
        } catch (e: Exception) {
            throw BackupDecryptionFailedException("Error al descifrar la copia de seguridad: ${e.localizedMessage}", e)
        }
    }

    /**
     * Guarda una Clave Maestra Personal en el dispositivo cifrándola con Android Keystore.
     */
    fun saveCustomPassphrase(passphrase: String): Boolean {
        val trimmed = passphrase.trim()
        if (trimmed.length < 4) return false
        return try {
            val ksKey = getOrCreateKeystoreKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, ksKey)
            val encrypted = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
            val iv = cipher.iv
            prefs.edit()
                .putString(KEY_ENC_PASSPHRASE, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_ENC_PASSPHRASE_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .apply()
            true
        } catch (e: Exception) {
            android.util.Log.e("BackupCrypto", "Error guardando clave maestra en Keystore", e)
            false
        }
    }

    /**
     * Recupera la Clave Maestra Personal descifrándola desde Android Keystore.
     */
    fun getStoredCustomPassphrase(): String? {
        val encB64 = prefs.getString(KEY_ENC_PASSPHRASE, null) ?: return null
        val ivB64 = prefs.getString(KEY_ENC_PASSPHRASE_IV, null) ?: return null
        return try {
            val ksKey = getOrCreateKeystoreKey()
            val encrypted = Base64.decode(encB64, Base64.NO_WRAP)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, ksKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            android.util.Log.e("BackupCrypto", "Error leyendo clave maestra de Keystore", e)
            null
        }
    }

    fun hasCustomPassphrase(): Boolean {
        return prefs.contains(KEY_ENC_PASSPHRASE) && prefs.contains(KEY_ENC_PASSPHRASE_IV)
    }

    fun clearCustomPassphrase() {
        prefs.edit()
            .remove(KEY_ENC_PASSPHRASE)
            .remove(KEY_ENC_PASSPHRASE_IV)
            .apply()
    }

    private fun buildSecretMaterial(accountIdentifier: String, customPassphrase: String?): CharArray {
        val normalizedAccount = accountIdentifier.trim().lowercase()
        val combined = if (!customPassphrase.isNullOrBlank()) {
            "CUSTOM|${customPassphrase.trim()}|$APP_PEPPER"
        } else {
            "ACCOUNT|$normalizedAccount|$APP_PEPPER"
        }
        return combined.toCharArray()
    }

    private fun deriveAesKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val encoded = factory.generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
            password.fill('\u0000')
        }
    }

    private fun buildAad(version: Byte, keyMode: Byte): ByteArray {
        return "$AAD_CONTEXT|$version|$keyMode".toByteArray(Charsets.UTF_8)
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_LENGTH_BITS)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun gzipCompress(data: ByteArray): ByteArray {
        val baos = ByteArrayOutputStream(data.size / 3 + 64)
        GZIPOutputStream(baos).use { it.write(data) }
        return baos.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray {
        val maxOutputBytes = 50 * 1024 * 1024 // Límite de seguridad 50 MB contra zip-bombs
        val baos = ByteArrayOutputStream((compressed.size * 3).coerceAtLeast(256))
        GZIPInputStream(ByteArrayInputStream(compressed)).use { gis ->
            val buffer = ByteArray(8192)
            var totalRead = 0
            var read: Int
            while (gis.read(buffer).also { read = it } != -1) {
                totalRead += read
                if (totalRead > maxOutputBytes) {
                    throw BackupDecryptionFailedException("El archivo de respaldo excede el tamaño máximo permitido.")
                }
                baos.write(buffer, 0, read)
            }
        }
        return baos.toByteArray()
    }
}
