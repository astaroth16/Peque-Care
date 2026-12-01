package com.pequecare.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pequecare.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class AppReleaseInfo(
    val versionName: String,
    val versionCode: Int? = null,
    val releaseName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val fallbackDownloadUrl: String? = null,
    val apkSizeBytes: Long = 0L,
    val htmlUrl: String = "",
    val publishedAt: String? = null
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class UpdateAvailable(val release: AppReleaseInfo) : AppUpdateState
    data class Downloading(
        val release: AppReleaseInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : AppUpdateState
    data class ReadyToInstall(
        val release: AppReleaseInfo,
        val apkFile: File
    ) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

/**
 * Gestor de actualizaciones OTA desde GitHub Releases (con fallback a releases/version.json).
 *
 * Convención de versionado de PequeCare:
 * - Actualización menor: incrementa el decimal (ej: 2.0 -> 2.1 -> 2.2)
 * - Actualización mayor: incrementa el número principal (ej: 2.x -> 3.0)
 */
object AppUpdateManager {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_REDIRECTS = 6
    private const val UPDATES_SUBDIR = "updates"

    private val repoSlug: String
        get() = BuildConfig.GITHUB_REPO

    private val latestReleaseApiUrl: String
        get() = "https://api.github.com/repos/$repoSlug/releases/latest"

    private val versionManifestRawUrl: String
        get() = "https://raw.githubusercontent.com/$repoSlug/main/releases/version.json"

    private val userAgent: String
        get() = "PequeCare-Android/${BuildConfig.VERSION_NAME}"

    /**
     * Normaliza un tag o versión ("v2.1" -> "2.1", "V3.0-beta" -> "3.0").
     */
    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .substringBefore("+")
            .trim()
    }

    /**
     * Compara dos versiones numéricas separadas por punto (ej: "2.10" > "2.9", "2.0" > "1.4.0").
     * Retorna > 0 si [remote] es mayor que [local], 0 si son iguales, < 0 si es menor.
     */
    fun compareVersions(remote: String, local: String): Int {
        val rParts = normalizeVersion(remote).split(".").map { it.toIntOrNull() ?: 0 }
        val lParts = normalizeVersion(local).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    fun isUpdateAvailable(
        remoteVersion: String,
        remoteVersionCode: Int? = null,
        currentVersion: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): Boolean {
        val cmp = compareVersions(remoteVersion, currentVersion)
        if (cmp > 0) return true
        if (cmp < 0) return false
        return remoteVersionCode != null && remoteVersionCode > currentVersionCode
    }

    /**
     * Consulta la última versión disponible en GitHub Releases y, si falla o no hay release,
     * intenta leer el manifiesto `releases/version.json` en la rama `main`.
     */
    suspend fun checkLatestRelease(): Result<AppReleaseInfo?> = withContext(Dispatchers.IO) {
        val githubResult = runCatching { fetchFromGitHubReleasesApi() }
        val releaseFromApi = githubResult.getOrNull()
        if (releaseFromApi != null) {
            return@withContext Result.success(releaseFromApi)
        }

        val manifestResult = runCatching { fetchFromVersionManifest() }
        val releaseFromManifest = manifestResult.getOrNull()
        if (releaseFromManifest != null) {
            return@withContext Result.success(releaseFromManifest)
        }

        val error = githubResult.exceptionOrNull() ?: manifestResult.exceptionOrNull()
        Result.failure(error ?: IllegalStateException("No se pudo verificar actualizaciones en GitHub."))
    }

    private fun fetchFromGitHubReleasesApi(): AppReleaseInfo? {
        val connection = openConnection(latestReleaseApiUrl, acceptHeader = "application/vnd.github+json")
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API respondió HTTP $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name").trim()
            if (tagName.isBlank()) return null

            val cleanVersion = normalizeVersion(tagName)
            val releaseName = json.optString("name").ifBlank { "PequeCare v$cleanVersion" }
            val releaseNotes = json.optString("body").trim()
            val htmlUrl = json.optString("html_url").ifBlank {
                "https://github.com/$repoSlug/releases/latest"
            }
            val publishedAt = json.optString("published_at").ifBlank { null }

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val assetName = asset.optString("name", "")
                    if (assetName.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "")
                        apkSize = asset.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) return null

            return AppReleaseInfo(
                versionName = cleanVersion,
                versionCode = null,
                releaseName = releaseName,
                releaseNotes = releaseNotes,
                downloadUrl = apkUrl,
                fallbackDownloadUrl = null,
                apkSizeBytes = apkSize,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun fetchFromVersionManifest(): AppReleaseInfo? {
        val connection = openConnection(versionManifestRawUrl, acceptHeader = "application/json")
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Manifiesto de versión respondió HTTP $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val version = normalizeVersion(json.optString("versionName", ""))
            if (version.isBlank()) return null

            val apkUrl = json.optString("apkUrl", "").trim()
            val fallbackUrl = json.optString("fallbackApkUrl", "").ifBlank { null }
            val finalUrl = apkUrl.ifBlank { fallbackUrl ?: "" }
            if (finalUrl.isBlank()) return null

            val versionCode = if (json.has("versionCode")) json.optInt("versionCode") else null
            return AppReleaseInfo(
                versionName = version,
                versionCode = versionCode,
                releaseName = json.optString("releaseName").ifBlank { "PequeCare v$version" },
                releaseNotes = json.optString("releaseNotes", "").trim(),
                downloadUrl = finalUrl,
                fallbackDownloadUrl = fallbackUrl,
                apkSizeBytes = json.optLong("apkSizeBytes", 0L),
                htmlUrl = json.optString("htmlUrl").ifBlank {
                    "https://github.com/$repoSlug/releases"
                },
                publishedAt = json.optString("publishedAt").ifBlank { null }
            )
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Descarga el APK de la nueva versión en `cacheDir/updates`, validando cabecera APK/ZIP.
     */
    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val primary = runCatching {
            downloadFromUrl(context, release.downloadUrl, release.versionName, release.apkSizeBytes, onProgress)
        }
        if (primary.isSuccess) return@withContext primary

        val fallbackUrl = release.fallbackDownloadUrl
        if (!fallbackUrl.isNullOrBlank() && fallbackUrl != release.downloadUrl) {
            return@withContext runCatching {
                downloadFromUrl(context, fallbackUrl, release.versionName, release.apkSizeBytes, onProgress)
            }
        }
        primary
    }

    private suspend fun downloadFromUrl(
        context: Context,
        urlString: String,
        versionName: String,
        expectedSizeBytes: Long,
        onProgress: (Float, Long, Long) -> Unit
    ): File {
        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        // Limpia descargas antiguas para no ocupar almacenamiento innecesario
        updatesDir.listFiles()?.forEach { file ->
            runCatching { file.delete() }
        }

        val safeVersion = normalizeVersion(versionName).replace(Regex("[^0-9A-Za-z._-]"), "_")
        val tempFile = File(updatesDir, "PequeCare-v$safeVersion.apk.tmp")
        val finalFile = File(updatesDir, "PequeCare-v$safeVersion.apk")

        val connection = openConnectionWithRedirects(urlString)
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Error al descargar APK (HTTP $code)")
            }

            val contentLength = connection.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
            val buffer = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastEmitted = 0L
            val magicHeader = ByteArray(4)
            var magicBytesRead = 0

            connection.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break

                        if (magicBytesRead < 4) {
                            val toCopy = minOf(4 - magicBytesRead, read)
                            System.arraycopy(buffer, 0, magicHeader, magicBytesRead, toCopy)
                            magicBytesRead += toCopy
                        }

                        output.write(buffer, 0, read)
                        downloaded += read

                        if (downloaded - lastEmitted >= 64 * 1024 || downloaded == contentLength) {
                            lastEmitted = downloaded
                            val progress = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else {
                                -1f
                            }
                            onProgress(progress, downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }

            // Validar que el archivo sea un APK/ZIP válido (magic bytes PK\x03\x04)
            val isZipMagic = magicBytesRead == 4 &&
                magicHeader[0] == 0x50.toByte() &&
                magicHeader[1] == 0x4B.toByte() &&
                magicHeader[2] == 0x03.toByte() &&
                magicHeader[3] == 0x04.toByte()

            if (!isZipMagic || downloaded < 100_000L) {
                tempFile.delete()
                throw IllegalStateException("El archivo descargado no es un APK válido.")
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            onProgress(1f, downloaded, if (contentLength > 0L) contentLength else downloaded)
            return finalFile
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(urlString: String, acceptHeader: String? = null): HttpURLConnection {
        val url = URL(urlString)
        return (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            if (acceptHeader != null) {
                setRequestProperty("Accept", acceptHeader)
            }
        }
    }

    private fun openConnectionWithRedirects(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/octet-stream, */*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("Redirección sin destino al descargar el APK.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else {
                return conn
            }
        }
        throw IllegalStateException("Demasiadas redirecciones al descargar el APK.")
    }

    fun canInstallPackages(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return try {
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }
}
