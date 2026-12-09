package com.pequecare.data.remote.google

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.annotation.Keep
import androidx.room.withTransaction
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import com.google.api.client.http.ByteArrayContent
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.google.gson.Gson
import com.pequecare.data.local.db.PequeCareDatabase
import com.pequecare.data.local.entity.ActivityEntity
import com.pequecare.data.local.entity.BabyFeedingEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DiaperCareEntity
import com.pequecare.data.local.entity.DoseLogEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MealEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.data.local.entity.SleepEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.util.WhoGrowthStandards
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Collections

/**
 * Excepción lanzada al intentar subir una base de datos vacía (0 perfiles) para proteger
 * las copias existentes en Google Drive contra sobrescrituras accidentales.
 */
class EmptyDatabaseBackupException(message: String) : Exception(message)

/**
 * Resumen verificado de una subida exitosa a Google Drive.
 */
data class BackupUploadResult(
    val fileId: String,
    val profileCount: Int,
    val totalRecords: Int,
    val sizeBytes: Int
)

/**
 * Representa una copia individual completa de la ficha médica de un niño/a.
 */
@Keep
data class ChildBackupPackage(
    val version: Int = 3,
    val backupDate: String? = null,
    val profile: ChildProfileEntity? = null,
    val growthRecords: List<GrowthRecordEntity>? = null,
    val medications: List<MedicationTreatmentEntity>? = null,
    val doseLogs: List<DoseLogEntity>? = null,
    val appointments: List<MedicalAppointmentEntity>? = null,
    val temperatures: List<TemperatureRecordEntity>? = null,
    val sleepRecords: List<SleepEntity>? = null,
    val mealRecords: List<MealEntity>? = null,
    val activityRecords: List<ActivityEntity>? = null,
    val vaccineRecords: List<VaccineRecordEntity>? = null,
    val babyFeedings: List<BabyFeedingEntity>? = null,
    val milkExtractions: List<MilkExtractionEntity>? = null,
    val diaperCareRecords: List<DiaperCareEntity>? = null
)

/**
 * Representa una copia completa de toda la familia y todos los registros médicos.
 */
@Keep
data class FamilyBackupPackage(
    val version: Int = 3,
    val backupDate: String? = null,
    val profiles: List<ChildProfileEntity>? = null,
    val growthRecords: List<GrowthRecordEntity>? = null,
    val medications: List<MedicationTreatmentEntity>? = null,
    val doseLogs: List<DoseLogEntity>? = null,
    val appointments: List<MedicalAppointmentEntity>? = null,
    val temperatures: List<TemperatureRecordEntity>? = null,
    val sleepRecords: List<SleepEntity>? = null,
    val mealRecords: List<MealEntity>? = null,
    val activityRecords: List<ActivityEntity>? = null,
    val vaccineRecords: List<VaccineRecordEntity>? = null,
    val babyFeedings: List<BabyFeedingEntity>? = null,
    val milkExtractions: List<MilkExtractionEntity>? = null,
    val diaperCareRecords: List<DiaperCareEntity>? = null
)

/**
 * Elemento de respaldo detectado en Google Drive.
 */
data class DriveBackupItem(
    val fileId: String,
    val title: String,
    val subtitle: String,
    val date: String,
    val isFullBackup: Boolean,
    val isEncrypted: Boolean = false,
    val usesCustomPassphrase: Boolean = false,
    val profileCount: Int? = null,
    val childId: String? = null,
    val childName: String? = null
)

class GoogleDriveBackupRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cryptoManager = BackupCryptoManager(appContext)

    companion object {
        private const val ENCRYPTED_FAMILY_BACKUP_FILE_NAME = "pequecare_family_backup.enc"
        private const val LEGACY_JSON_FAMILY_BACKUP_FILE_NAME = "pequecare_family_backup.json"
        private const val LEGACY_DB_BACKUP_FILE_NAME = "pequecare_backup.db"

        private const val MIME_TYPE_ENCRYPTED = "application/octet-stream"
        private const val APP_DATA_FOLDER = "appDataFolder"
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_RETRY_ATTEMPTS = 3

        private val SHARED_GSON: Gson = Gson()
        private val BACKUP_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        private val PROFILE_COUNT_REGEX = Regex("\\((\\d+)\\s+perfil(?:es)?\\)")

        internal fun serializeFamilyPackage(pkg: FamilyBackupPackage): String = SHARED_GSON.toJson(pkg)

        internal fun deserializeFamilyPackage(json: String): FamilyBackupPackage? {
            return try {
                SHARED_GSON.fromJson(json, FamilyBackupPackage::class.java)
            } catch (_: Exception) {
                null
            }
        }

        internal fun deserializeChildPackage(json: String): ChildBackupPackage? {
            return try {
                SHARED_GSON.fromJson(json, ChildBackupPackage::class.java)
            } catch (_: Exception) {
                null
            }
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeProfile(raw: ChildProfileEntity): ChildProfileEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeName = (raw.name as String?)?.trim()
            if (safeId.isNullOrBlank() || safeName.isNullOrBlank()) return null
            return ChildProfileEntity(
                id = safeId,
                name = safeName,
                lastName = (raw.lastName as String?) ?: "",
                birthDate = (raw.birthDate as String?) ?: "",
                gender = (raw.gender as String?)?.ifBlank { "female" } ?: "female",
                bloodType = (raw.bloodType as String?) ?: "",
                allergies = (raw.allergies as String?) ?: "",
                pediatricianName = (raw.pediatricianName as String?) ?: "",
                pediatricianPhone = (raw.pediatricianPhone as String?) ?: "",
                clinicName = (raw.clinicName as String?) ?: "",
                insuranceNumber = (raw.insuranceNumber as String?) ?: "",
                notes = raw.notes,
                avatarUrl = raw.avatarUrl,
                isBabyTrackingEnabled = raw.isBabyTrackingEnabled
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeMedication(raw: MedicationTreatmentEntity): MedicationTreatmentEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return MedicationTreatmentEntity(
                id = safeId,
                childId = safeChildId,
                name = (raw.name as String?) ?: "",
                formula = (raw.formula as String?) ?: "",
                concentration = (raw.concentration as String?) ?: "",
                dosage = (raw.dosage as String?) ?: "",
                unit = (raw.unit as String?) ?: "",
                purpose = (raw.purpose as String?) ?: "",
                frequencyHours = raw.frequencyHours,
                frequencyMinutes = raw.frequencyMinutes,
                startDate = (raw.startDate as String?) ?: "",
                startTime = (raw.startTime as String?)?.ifBlank { "08:00" } ?: "08:00",
                endDate = (raw.endDate as String?) ?: "",
                durationDays = raw.durationDays,
                nextDoseTime = raw.nextDoseTime,
                status = (raw.status as String?)?.ifBlank { "ACTIVO" } ?: "ACTIVO",
                isActive = raw.isActive,
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeDoseLog(raw: DoseLogEntity): DoseLogEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeTreatmentId = (raw.treatmentId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeTreatmentId.isNullOrBlank()) return null
            return DoseLogEntity(
                id = safeId,
                treatmentId = safeTreatmentId,
                timestamp = (raw.timestamp as String?) ?: "",
                dosageGiven = (raw.dosageGiven as String?) ?: "",
                status = (raw.status as String?)?.ifBlank { "administrado" } ?: "administrado",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeAppointment(raw: MedicalAppointmentEntity): MedicalAppointmentEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return MedicalAppointmentEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                doctorName = (raw.doctorName as String?) ?: "",
                specialty = (raw.specialty as String?) ?: "",
                clinic = (raw.clinic as String?) ?: "",
                reason = (raw.reason as String?) ?: "",
                diagnosis = (raw.diagnosis as String?) ?: "",
                indications = (raw.indications as String?) ?: "",
                prescriptions = (raw.prescriptions as String?) ?: "",
                studiesRequested = (raw.studiesRequested as String?) ?: "",
                nextFollowUpDate = raw.nextFollowUpDate,
                status = (raw.status as String?)?.ifBlank { "PENDIENTE" } ?: "PENDIENTE",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeTemperature(raw: TemperatureRecordEntity): TemperatureRecordEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return TemperatureRecordEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                celsius = raw.celsius,
                symptoms = (raw.symptoms as String?) ?: "",
                medicationGiven = raw.medicationGiven,
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeSleep(raw: SleepEntity): SleepEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return SleepEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                startTime = (raw.startTime as String?) ?: "",
                endTime = (raw.endTime as String?) ?: "",
                durationMinutes = raw.durationMinutes,
                type = (raw.type as String?)?.ifBlank { "noche" } ?: "noche",
                quality = (raw.quality as String?)?.ifBlank { "tranquilo" } ?: "tranquilo",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeMeal(raw: MealEntity): MealEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return MealEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                mealType = (raw.mealType as String?)?.ifBlank { "almuerzo" } ?: "almuerzo",
                foods = (raw.foods as String?) ?: "",
                waterGlasses = raw.waterGlasses,
                appetite = (raw.appetite as String?)?.ifBlank { "bueno" } ?: "bueno",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeActivity(raw: ActivityEntity): ActivityEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return ActivityEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                title = (raw.title as String?) ?: "",
                category = (raw.category as String?)?.ifBlank { "recreativa" } ?: "recreativa",
                durationMinutes = raw.durationMinutes,
                reminderEnabled = raw.reminderEnabled,
                reminderTime = raw.reminderTime,
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeVaccine(raw: VaccineRecordEntity): VaccineRecordEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return VaccineRecordEntity(
                id = safeId,
                childId = safeChildId,
                catalogKey = raw.catalogKey?.trim()?.takeIf { it.isNotBlank() },
                name = (raw.name as String?) ?: "",
                doseLabel = (raw.doseLabel as String?) ?: "",
                recommendedAgeMonths = raw.recommendedAgeMonths,
                stageLabel = (raw.stageLabel as String?) ?: "",
                protectsAgainst = (raw.protectsAgainst as String?) ?: "",
                status = (raw.status as String?)?.ifBlank { "pendiente" } ?: "pendiente",
                appliedDate = raw.appliedDate?.trim()?.takeIf { it.isNotBlank() },
                lotNumber = (raw.lotNumber as String?) ?: "",
                healthCenter = (raw.healthCenter as String?) ?: "",
                isOptional = raw.isOptional,
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeBabyFeeding(raw: BabyFeedingEntity): BabyFeedingEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return BabyFeedingEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                feedingType = (raw.feedingType as String?)?.ifBlank { "lactancia" } ?: "lactancia",
                breastSide = raw.breastSide,
                leftDurationMinutes = raw.leftDurationMinutes,
                rightDurationMinutes = raw.rightDurationMinutes,
                totalDurationMinutes = raw.totalDurationMinutes,
                amountMl = raw.amountMl,
                formulaBrand = (raw.formulaBrand as String?) ?: "",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeMilkExtraction(raw: MilkExtractionEntity): MilkExtractionEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return MilkExtractionEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                side = (raw.side as String?)?.ifBlank { "ambos" } ?: "ambos",
                leftAmountMl = raw.leftAmountMl,
                rightAmountMl = raw.rightAmountMl,
                totalAmountMl = raw.totalAmountMl,
                durationMinutes = raw.durationMinutes,
                storageLocation = (raw.storageLocation as String?)?.ifBlank { "heladera" } ?: "heladera",
                expirationDate = (raw.expirationDate as String?) ?: "",
                status = (raw.status as String?)?.ifBlank { "almacenada" } ?: "almacenada",
                notes = raw.notes
            )
        }

        @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
        internal fun sanitizeDiaperCare(raw: DiaperCareEntity): DiaperCareEntity? {
            val safeId = (raw.id as String?)?.trim()
            val safeChildId = (raw.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return null
            return DiaperCareEntity(
                id = safeId,
                childId = safeChildId,
                date = (raw.date as String?) ?: "",
                time = (raw.time as String?) ?: "",
                recordCategory = (raw.recordCategory as String?)?.ifBlank { "panal" } ?: "panal",
                diaperType = (raw.diaperType as String?) ?: "",
                stoolColor = (raw.stoolColor as String?) ?: "",
                stoolConsistency = (raw.stoolConsistency as String?) ?: "",
                rashPresent = raw.rashPresent,
                careSubtype = (raw.careSubtype as String?) ?: "",
                durationMinutes = raw.durationMinutes,
                notes = raw.notes
            )
        }
    }

    /**
     * Construye el cliente de Google Drive REST API con TLS estricto (NetHttpTransport),
     * timeouts controlados y compresión en transporte.
     */
    private fun getDriveService(account: GoogleSignInAccount): Drive {
        val credential = GoogleAccountCredential.usingOAuth2(
            appContext,
            Collections.singleton(DriveScopes.DRIVE_APPDATA)
        ).apply {
            selectedAccount = account.account
        }

        val timeoutInitializer = HttpRequestInitializer { request ->
            credential.initialize(request)
            request.connectTimeout = CONNECT_TIMEOUT_MS
            request.readTimeout = READ_TIMEOUT_MS
            request.numberOfRetries = 2
        }

        return Drive.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            timeoutInitializer
        ).setApplicationName("PequeCare-E2EE").build()
    }

    private fun resolveAccountIdentifier(account: GoogleSignInAccount): String {
        return account.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            ?: account.id?.trim()?.takeIf { it.isNotBlank() }
            ?: account.account?.name?.trim()?.lowercase()
            ?: "pequecare-default-account"
    }

    /**
     * Ejecuta operaciones de red con reintentos exponenciales ante fallos transitorios.
     */
    private suspend fun <T> executeWithRetry(block: () -> T): T {
        var lastError: Exception? = null
        for (attempt in 0 until MAX_RETRY_ATTEMPTS) {
            try {
                return block()
            } catch (e: GoogleJsonResponseException) {
                val code = e.statusCode
                if (code in 500..599 || code == 429) {
                    lastError = e
                    delay(600L * (attempt + 1))
                } else {
                    throw e
                }
            } catch (e: IOException) {
                lastError = e
                delay(600L * (attempt + 1))
            }
        }
        throw lastError ?: IOException("No se pudo completar la operación en Google Drive.")
    }

    /**
     * Lista todas las copias de seguridad disponibles en la carpeta privada AppData de Google Drive.
     */
    suspend fun listAvailableBackups(
        account: GoogleSignInAccount
    ): Result<List<DriveBackupItem>> = withContext(Dispatchers.IO) {
        try {
            val driveService = getDriveService(account)
            val result = executeWithRetry {
                driveService.files().list()
                    .setSpaces(APP_DATA_FOLDER)
                    .setQ("'$APP_DATA_FOLDER' in parents and trashed = false")
                    .setFields("files(id, name, description, modifiedTime, size, appProperties)")
                    .setOrderBy("modifiedTime desc")
                    .execute()
            }

            val items = mutableListOf<DriveBackupItem>()
            result.files?.forEach { file ->
                val name = file.name ?: ""
                val modDate = file.modifiedTime?.toStringRfc3339()?.take(10) ?: "Fecha desconocida"
                val props = file.appProperties ?: emptyMap()
                val isEncrypted = name.endsWith(".enc") || props["enc"] == "aes256gcm"
                val usesCustomPass = props["keyMode"] == "custom"
                val parsedProfileCount = props["profileCount"]?.toIntOrNull()
                    ?: file.description?.let { desc ->
                        PROFILE_COUNT_REGEX.find(desc)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    }
                val encBadge = when {
                    usesCustomPass -> "Cifrado AES-256 (Clave Maestra)"
                    isEncrypted -> "Cifrado AES-256"
                    else -> "Formato anterior sin cifrar"
                }

                if (name == ENCRYPTED_FAMILY_BACKUP_FILE_NAME ||
                    name == LEGACY_JSON_FAMILY_BACKUP_FILE_NAME ||
                    name == LEGACY_DB_BACKUP_FILE_NAME ||
                    name.startsWith("pequecare_family") ||
                    name.startsWith("pequecare_backup")
                ) {
                    items.add(
                        DriveBackupItem(
                            fileId = file.id,
                            title = "Copia Completa Familiar",
                            subtitle = "${file.description ?: "Respaldo familiar ($modDate)"} • $encBadge",
                            date = modDate,
                            isFullBackup = true,
                            isEncrypted = isEncrypted,
                            usesCustomPassphrase = usesCustomPass,
                            profileCount = parsedProfileCount
                        )
                    )
                } else if (name.startsWith("pequecare_child_")) {
                    val childLabel = file.description?.substringBefore(" •")?.ifBlank { "Perfil individual" } ?: "Perfil individual"
                    items.add(
                        DriveBackupItem(
                            fileId = file.id,
                            title = "Ficha Individual: $childLabel",
                            subtitle = "${file.description ?: "Ficha médica ($modDate)"} • $encBadge",
                            date = modDate,
                            isFullBackup = false,
                            isEncrypted = isEncrypted,
                            usesCustomPassphrase = usesCustomPass,
                            profileCount = parsedProfileCount ?: 1,
                            childName = childLabel
                        )
                    )
                }
            }
            Result.success(items)
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error listando respaldos en Drive", e)
            Result.failure(e)
        }
    }

    /**
     * Genera un snapshot atómico de Room, valida que existan perfiles, comprime (GZIP) y cifra con
     * AES-256-GCM en memoria (sin dejar datos médicos en claro en disco) antes de subirlo a Google Drive AppData.
     */
    suspend fun uploadDatabaseBackup(
        account: GoogleSignInAccount,
        roomDatabase: PequeCareDatabase,
        customPassphraseOverride: String? = null
    ): Result<BackupUploadResult> = withContext(Dispatchers.IO) {
        try {
            // Lectura atómica secuencial dentro de una única transacción SQLite
            val backupPackage = roomDatabase.withTransaction {
                val profiles = roomDatabase.childProfileDao().getAllChildProfilesOnce()
                if (profiles.isEmpty()) {
                    return@withTransaction null
                }
                val growth = roomDatabase.growthRecordDao().getAllRecordsOnce()
                val meds = roomDatabase.medicationTreatmentDao().getAllRecordsOnce()
                val doseLogs = roomDatabase.doseLogDao().getAllRecordsOnce()
                val appointments = roomDatabase.medicalAppointmentDao().getAllRecordsOnce()
                val temps = roomDatabase.temperatureRecordDao().getAllRecordsOnce()
                val sleeps = roomDatabase.sleepDao().getAllRecordsOnce()
                val meals = roomDatabase.mealDao().getAllRecordsOnce()
                val activities = roomDatabase.activityDao().getAllRecordsOnce()
                val vaccines = roomDatabase.vaccineRecordDao().getAllRecordsOnce()
                val feedings = roomDatabase.babyFeedingDao().getAllRecordsOnce()
                val extractions = roomDatabase.milkExtractionDao().getAllRecordsOnce()
                val diaperCare = roomDatabase.diaperCareDao().getAllRecordsOnce()

                FamilyBackupPackage(
                    version = 3,
                    backupDate = LocalDateTime.now().format(BACKUP_DATE_FORMATTER),
                    profiles = profiles,
                    growthRecords = growth,
                    medications = meds,
                    doseLogs = doseLogs,
                    appointments = appointments,
                    temperatures = temps,
                    sleepRecords = sleeps,
                    mealRecords = meals,
                    activityRecords = activities,
                    vaccineRecords = vaccines,
                    babyFeedings = feedings,
                    milkExtractions = extractions,
                    diaperCareRecords = diaperCare
                )
            }

            // PROTECCIÓN CRÍTICA ANTI-SOBRESCRITURA: Jamás subir una base de datos vacía (0 perfiles)
            if (backupPackage == null || backupPackage.profiles.isNullOrEmpty()) {
                android.util.Log.w(
                    "DriveBackup",
                    "Subida cancelada: la base de datos local tiene 0 perfiles. Se conserva intacta la copia en Google Drive."
                )
                return@withContext Result.failure(
                    EmptyDatabaseBackupException(
                        "No hay ningún perfil de niño registrado en este dispositivo. Se canceló la subida para proteger tus copias en Google Drive."
                    )
                )
            }

            val profileCount = backupPackage.profiles.size
            val totalRecords = (backupPackage.growthRecords?.size ?: 0) +
                (backupPackage.medications?.size ?: 0) +
                (backupPackage.doseLogs?.size ?: 0) +
                (backupPackage.appointments?.size ?: 0) +
                (backupPackage.temperatures?.size ?: 0) +
                (backupPackage.sleepRecords?.size ?: 0) +
                (backupPackage.mealRecords?.size ?: 0) +
                (backupPackage.activityRecords?.size ?: 0) +
                (backupPackage.vaccineRecords?.size ?: 0) +
                (backupPackage.babyFeedings?.size ?: 0) +
                (backupPackage.milkExtractions?.size ?: 0) +
                (backupPackage.diaperCareRecords?.size ?: 0)

            val jsonString = serializeFamilyPackage(backupPackage)

            // Autoverificación antes de cifrar: garantizar que la serialización JSON incluyó los perfiles
            val verifiedPkg = deserializeFamilyPackage(jsonString)
            if (verifiedPkg?.profiles.isNullOrEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("Error interno al serializar los perfiles de la familia. Intenta nuevamente.")
                )
            }

            val effectivePassphrase = customPassphraseOverride ?: cryptoManager.getStoredCustomPassphrase()
            val encryptedBytes = cryptoManager.encryptBackup(
                plainJson = jsonString,
                accountIdentifier = resolveAccountIdentifier(account),
                customPassphrase = effectivePassphrase
            )

            val driveService = getDriveService(account)
            val existingEncryptedIds = findFileIdsByNameOrdered(driveService, ENCRYPTED_FAMILY_BACKUP_FILE_NAME)
            val primaryEncryptedId = existingEncryptedIds.firstOrNull()
            val mediaContent = ByteArrayContent(MIME_TYPE_ENCRYPTED, encryptedBytes)
            val desc = "Respaldo familiar cifrado ($profileCount ${if (profileCount == 1) "perfil" else "perfiles"}, $totalRecords reg.) • ${backupPackage.backupDate}"
            val metadataProps = mapOf(
                "enc" to "aes256gcm",
                "keyMode" to if (!effectivePassphrase.isNullOrBlank()) "custom" else "account",
                "schemaVersion" to "4",
                "profileCount" to profileCount.toString(),
                "recordCount" to totalRecords.toString()
            )

            val resultId = executeWithRetry {
                if (primaryEncryptedId != null) {
                    val fileMetadata = com.google.api.services.drive.model.File().apply {
                        name = ENCRYPTED_FAMILY_BACKUP_FILE_NAME
                        description = desc
                        appProperties = metadataProps
                    }
                    driveService.files().update(primaryEncryptedId, fileMetadata, mediaContent).execute().id
                } else {
                    val fileMetadata = com.google.api.services.drive.model.File().apply {
                        name = ENCRYPTED_FAMILY_BACKUP_FILE_NAME
                        description = desc
                        appProperties = metadataProps
                        parents = Collections.singletonList(APP_DATA_FOLDER)
                    }
                    driveService.files().create(fileMetadata, mediaContent)
                        .setFields("id")
                        .execute().id
                }
            }

            // Limpiar posibles archivos duplicados con el mismo nombre (ej. creados por carreras previas)
            if (existingEncryptedIds.size > 1) {
                existingEncryptedIds.drop(1).forEach { duplicateId ->
                    if (duplicateId != resultId) {
                        runCatching { driveService.files().delete(duplicateId).execute() }
                    }
                }
            }

            // Eliminar copia legacy en texto plano (.json) solo después de confirmar que la copia cifrada con perfiles se subió bien
            runCatching {
                findFileIdsByNameOrdered(driveService, LEGACY_JSON_FAMILY_BACKUP_FILE_NAME).forEach { legacyId ->
                    if (legacyId != resultId) {
                        driveService.files().delete(legacyId).execute()
                    }
                }
            }

            android.util.Log.d(
                "DriveBackup",
                "Respaldo familiar cifrado ($profileCount perfiles, $totalRecords registros, ${encryptedBytes.size} bytes) subido. File ID: $resultId"
            )
            Result.success(
                BackupUploadResult(
                    fileId = resultId,
                    profileCount = profileCount,
                    totalRecords = totalRecords,
                    sizeBytes = encryptedBytes.size
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error al subir respaldo familiar cifrado a Google Drive", e)
            Result.failure(e)
        }
    }

    /**
     * Sube una copia individual cifrada (AES-256-GCM + GZIP) de la ficha de un niño a Google Drive.
     */
    suspend fun uploadChildBackup(
        account: GoogleSignInAccount,
        roomDatabase: PequeCareDatabase,
        child: ChildProfileEntity,
        customPassphraseOverride: String? = null
    ): Result<BackupUploadResult> = withContext(Dispatchers.IO) {
        try {
            val backupPackage = roomDatabase.withTransaction {
                val freshChild = roomDatabase.childProfileDao().getChildProfileByIdOnce(child.id) ?: child
                val meds = roomDatabase.medicationTreatmentDao().getAllMedicationsOnce(freshChild.id)
                val growth = roomDatabase.growthRecordDao().getAllGrowthRecordsOnce(freshChild.id)
                val doseLogs = if (meds.isEmpty()) {
                    emptyList()
                } else {
                    roomDatabase.doseLogDao().getDoseLogsForTreatmentsOnce(meds.map { it.id })
                }
                val appointments = roomDatabase.medicalAppointmentDao().getAppointmentsOnce(freshChild.id)
                val temps = roomDatabase.temperatureRecordDao().getTemperatureRecordsOnce(freshChild.id)
                val sleeps = roomDatabase.sleepDao().getSleepRecordsOnce(freshChild.id)
                val meals = roomDatabase.mealDao().getMealRecordsOnce(freshChild.id)
                val activities = roomDatabase.activityDao().getActivityRecordsOnce(freshChild.id)
                val vaccines = roomDatabase.vaccineRecordDao().getVaccineRecordsOnce(freshChild.id)
                val feedings = roomDatabase.babyFeedingDao().getFeedingsOnce(freshChild.id)
                val extractions = roomDatabase.milkExtractionDao().getExtractionsOnce(freshChild.id)
                val diaperCare = roomDatabase.diaperCareDao().getDiaperCareRecordsOnce(freshChild.id)

                ChildBackupPackage(
                    version = 3,
                    backupDate = LocalDateTime.now().format(BACKUP_DATE_FORMATTER),
                    profile = freshChild,
                    growthRecords = growth,
                    medications = meds,
                    doseLogs = doseLogs,
                    appointments = appointments,
                    temperatures = temps,
                    sleepRecords = sleeps,
                    mealRecords = meals,
                    activityRecords = activities,
                    vaccineRecords = vaccines,
                    babyFeedings = feedings,
                    milkExtractions = extractions,
                    diaperCareRecords = diaperCare
                )
            }

            val totalRecords = (backupPackage.growthRecords?.size ?: 0) +
                (backupPackage.medications?.size ?: 0) +
                (backupPackage.doseLogs?.size ?: 0) +
                (backupPackage.appointments?.size ?: 0) +
                (backupPackage.temperatures?.size ?: 0) +
                (backupPackage.sleepRecords?.size ?: 0) +
                (backupPackage.mealRecords?.size ?: 0) +
                (backupPackage.activityRecords?.size ?: 0) +
                (backupPackage.vaccineRecords?.size ?: 0) +
                (backupPackage.babyFeedings?.size ?: 0) +
                (backupPackage.milkExtractions?.size ?: 0) +
                (backupPackage.diaperCareRecords?.size ?: 0)

            val jsonString = SHARED_GSON.toJson(backupPackage)
            val effectivePassphrase = customPassphraseOverride ?: cryptoManager.getStoredCustomPassphrase()
            val encryptedBytes = cryptoManager.encryptBackup(
                plainJson = jsonString,
                accountIdentifier = resolveAccountIdentifier(account),
                customPassphrase = effectivePassphrase
            )

            val driveService = getDriveService(account)
            val fileName = "pequecare_child_${child.id}.enc"
            val legacyFileName = "pequecare_child_${child.id}.json"
            val existingFileIds = findFileIdsByNameOrdered(driveService, fileName)
            val primaryFileId = existingFileIds.firstOrNull()

            val mediaContent = ByteArrayContent(MIME_TYPE_ENCRYPTED, encryptedBytes)
            // Minimizar PII en metadatos: solo primer nombre y fecha
            val desc = "${child.name.trim()} • ${backupPackage.backupDate}"
            val metadataProps = mapOf(
                "enc" to "aes256gcm",
                "keyMode" to if (!effectivePassphrase.isNullOrBlank()) "custom" else "account",
                "schemaVersion" to "4",
                "profileCount" to "1",
                "recordCount" to totalRecords.toString()
            )

            val resultId = executeWithRetry {
                if (primaryFileId != null) {
                    val fileMetadata = com.google.api.services.drive.model.File().apply {
                        description = desc
                        appProperties = metadataProps
                    }
                    driveService.files().update(primaryFileId, fileMetadata, mediaContent).execute().id
                } else {
                    val fileMetadata = com.google.api.services.drive.model.File().apply {
                        name = fileName
                        description = desc
                        appProperties = metadataProps
                        parents = Collections.singletonList(APP_DATA_FOLDER)
                    }
                    driveService.files().create(fileMetadata, mediaContent)
                        .setFields("id")
                        .execute().id
                }
            }

            if (existingFileIds.size > 1) {
                existingFileIds.drop(1).forEach { duplicateId ->
                    if (duplicateId != resultId) {
                        runCatching { driveService.files().delete(duplicateId).execute() }
                    }
                }
            }

            // Limpiar copia individual sin cifrar legacy si existía
            runCatching {
                findFileIdsByNameOrdered(driveService, legacyFileName).forEach { legacyId ->
                    if (legacyId != resultId) {
                        driveService.files().delete(legacyId).execute()
                    }
                }
            }

            android.util.Log.d(
                "DriveBackup",
                "Ficha individual cifrada ($totalRecords registros, ${encryptedBytes.size} bytes) subida a Drive. File ID: $resultId"
            )
            Result.success(
                BackupUploadResult(
                    fileId = resultId,
                    profileCount = 1,
                    totalRecords = totalRecords,
                    sizeBytes = encryptedBytes.size
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error al respaldar niño individual cifrado", e)
            Result.failure(e)
        }
    }

    /**
     * Descarga en memoria y restaura la copia completa familiar desde Google Drive.
     * Soporta automáticamente:
     * 1) Nuevo formato cifrado AES-256-GCM + GZIP (.enc)
     * 2) Formato JSON plano legacy (.json)
     * 3) Formato binario SQLite legacy (.db)
     */
    suspend fun downloadDatabaseBackup(
        account: GoogleSignInAccount,
        roomDatabase: PequeCareDatabase,
        targetFileId: String? = null,
        customPassphrase: String? = null
    ): Result<List<ChildProfileEntity>> = withContext(Dispatchers.IO) {
        try {
            val driveService = getDriveService(account)

            val fileId = targetFileId
                ?: findFileIdsByNameOrdered(driveService, ENCRYPTED_FAMILY_BACKUP_FILE_NAME).firstOrNull()
                ?: findFileIdsByNameOrdered(driveService, LEGACY_JSON_FAMILY_BACKUP_FILE_NAME).firstOrNull()
                ?: findFileIdsByNameOrdered(driveService, LEGACY_DB_BACKUP_FILE_NAME).firstOrNull()
                ?: return@withContext Result.failure(Exception("No se encontró ningún respaldo en Google Drive."))

            val downloadedBytes = downloadFileBytes(driveService, fileId)
            if (downloadedBytes.isEmpty()) {
                return@withContext Result.failure(Exception("El archivo descargado de Google Drive está vacío o dañado."))
            }

            // 1. Detectar paquete cifrado PQCE (AES-256-GCM + GZIP)
            if (cryptoManager.isEncryptedPayload(downloadedBytes)) {
                val decryptedJson = cryptoManager.decryptBackup(
                    encryptedData = downloadedBytes,
                    accountIdentifier = resolveAccountIdentifier(account),
                    customPassphrase = customPassphrase ?: cryptoManager.getStoredCustomPassphrase()
                )
                return@withContext restoreFromJsonContent(decryptedJson, roomDatabase)
            }

            // 2. Detectar archivo SQLite legacy ("SQLite format 3")
            val isSqlite = downloadedBytes.size >= 16 &&
                String(downloadedBytes, 0, 16, Charsets.US_ASCII).startsWith("SQLite format 3")

            if (isSqlite) {
                val tempDbFile = File.createTempFile("pequecare_legacy_", ".db", appContext.cacheDir)
                return@withContext try {
                    FileOutputStream(tempDbFile).use { it.write(downloadedBytes) }
                    restoreFromSqliteDatabase(tempDbFile, roomDatabase)
                } finally {
                    tempDbFile.delete()
                }
            }

            // 3. Fallback: JSON plano legacy
            val jsonContent = String(downloadedBytes, Charsets.UTF_8)
            restoreFromJsonContent(jsonContent, roomDatabase)
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error al restaurar respaldo de Google Drive", e)
            Result.failure(e)
        }
    }

    /**
     * Descarga e importa una ficha individual de un niño desde Google Drive sin borrar los datos existentes.
     * Soporta tanto fichas cifradas (.enc) como fichas JSON legacy (.json).
     */
    suspend fun downloadChildBackup(
        account: GoogleSignInAccount,
        fileId: String,
        roomDatabase: PequeCareDatabase,
        customPassphrase: String? = null
    ): Result<ChildProfileEntity> = withContext(Dispatchers.IO) {
        try {
            val driveService = getDriveService(account)
            val downloadedBytes = downloadFileBytes(driveService, fileId)
            if (downloadedBytes.isEmpty()) {
                return@withContext Result.failure(Exception("El archivo descargado de Google Drive está vacío."))
            }

            val jsonString = if (cryptoManager.isEncryptedPayload(downloadedBytes)) {
                cryptoManager.decryptBackup(
                    encryptedData = downloadedBytes,
                    accountIdentifier = resolveAccountIdentifier(account),
                    customPassphrase = customPassphrase ?: cryptoManager.getStoredCustomPassphrase()
                )
            } else {
                String(downloadedBytes, Charsets.UTF_8)
            }

            val pkg = deserializeChildPackage(jsonString)
                ?: return@withContext Result.failure(Exception("Archivo de respaldo de niño corrupto o no válido."))

            val rawChild = pkg.profile
                ?: return@withContext Result.failure(Exception("El archivo no contiene un perfil de niño válido."))

            val child = sanitizeProfile(rawChild)
                ?: return@withContext Result.failure(Exception("El perfil de niño en el respaldo está incompleto o dañado."))

            persistRestoredData(
                roomDatabase = roomDatabase,
                profiles = listOf(child),
                growth = pkg.growthRecords ?: emptyList(),
                meds = pkg.medications ?: emptyList(),
                doseLogs = pkg.doseLogs ?: emptyList(),
                appts = pkg.appointments ?: emptyList(),
                temps = pkg.temperatures ?: emptyList(),
                sleeps = pkg.sleepRecords ?: emptyList(),
                meals = pkg.mealRecords ?: emptyList(),
                activities = pkg.activityRecords ?: emptyList(),
                vaccines = pkg.vaccineRecords ?: emptyList(),
                babyFeedings = pkg.babyFeedings ?: emptyList(),
                milkExtractions = pkg.milkExtractions ?: emptyList(),
                diaperCare = pkg.diaperCareRecords ?: emptyList()
            )

            android.util.Log.d("DriveBackup", "Ficha individual restaurada con éxito.")
            Result.success(child)
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error restaurando ficha individual de niño", e)
            Result.failure(e)
        }
    }

    private suspend fun downloadFileBytes(driveService: Drive, fileId: String): ByteArray {
        return executeWithRetry {
            val baos = ByteArrayOutputStream()
            driveService.files().get(fileId).executeMediaAndDownloadTo(baos)
            baos.toByteArray()
        }
    }

    private suspend fun restoreFromJsonContent(
        content: String,
        roomDatabase: PequeCareDatabase
    ): Result<List<ChildProfileEntity>> {
        val trimmed = content.trim()
        if (!trimmed.startsWith("{")) {
            return Result.failure(Exception("El archivo descargado no tiene estructura JSON válida."))
        }

        val familyPkg = deserializeFamilyPackage(trimmed)
        if (familyPkg != null && familyPkg.profiles != null) {
            val sanitizedProfiles = familyPkg.profiles.mapNotNull { sanitizeProfile(it) }
            if (sanitizedProfiles.isEmpty()) {
                return Result.failure(
                    Exception(
                        "Este respaldo de Google Drive no contiene ningún perfil de niño (0 perfiles). Realiza una nueva copia familiar desde el dispositivo original."
                    )
                )
            }

            persistRestoredData(
                roomDatabase = roomDatabase,
                profiles = sanitizedProfiles,
                growth = familyPkg.growthRecords ?: emptyList(),
                meds = familyPkg.medications ?: emptyList(),
                doseLogs = familyPkg.doseLogs ?: emptyList(),
                appts = familyPkg.appointments ?: emptyList(),
                temps = familyPkg.temperatures ?: emptyList(),
                sleeps = familyPkg.sleepRecords ?: emptyList(),
                meals = familyPkg.mealRecords ?: emptyList(),
                activities = familyPkg.activityRecords ?: emptyList(),
                vaccines = familyPkg.vaccineRecords ?: emptyList(),
                babyFeedings = familyPkg.babyFeedings ?: emptyList(),
                milkExtractions = familyPkg.milkExtractions ?: emptyList(),
                diaperCare = familyPkg.diaperCareRecords ?: emptyList()
            )

            android.util.Log.d("DriveBackup", "Base familiar restaurada: ${sanitizedProfiles.size} perfiles")
            return Result.success(sanitizedProfiles)
        }

        val singlePkg = deserializeChildPackage(trimmed)
        val rawSingle = singlePkg?.profile
        if (rawSingle != null) {
            val child = sanitizeProfile(rawSingle)
                ?: return Result.failure(Exception("El perfil contenido en el respaldo está dañado."))

            persistRestoredData(
                roomDatabase = roomDatabase,
                profiles = listOf(child),
                growth = singlePkg.growthRecords ?: emptyList(),
                meds = singlePkg.medications ?: emptyList(),
                doseLogs = singlePkg.doseLogs ?: emptyList(),
                appts = singlePkg.appointments ?: emptyList(),
                temps = singlePkg.temperatures ?: emptyList(),
                sleeps = singlePkg.sleepRecords ?: emptyList(),
                meals = singlePkg.mealRecords ?: emptyList(),
                activities = singlePkg.activityRecords ?: emptyList(),
                vaccines = singlePkg.vaccineRecords ?: emptyList(),
                babyFeedings = singlePkg.babyFeedings ?: emptyList(),
                milkExtractions = singlePkg.milkExtractions ?: emptyList(),
                diaperCare = singlePkg.diaperCareRecords ?: emptyList()
            )
            return Result.success(listOf(child))
        }

        return Result.failure(Exception("El archivo descargado no contiene perfiles válidos de PequeCare."))
    }

    /**
     * Inserta los datos restaurados de forma atómica garantizando integridad referencial
     * (PRAGMA foreign_keys = ON) y saneando cualquier campo nulo dejado por deserialización legacy.
     */
    private suspend fun persistRestoredData(
        roomDatabase: PequeCareDatabase,
        profiles: List<ChildProfileEntity>,
        growth: List<GrowthRecordEntity>,
        meds: List<MedicationTreatmentEntity>,
        doseLogs: List<DoseLogEntity>,
        appts: List<MedicalAppointmentEntity>,
        temps: List<TemperatureRecordEntity>,
        sleeps: List<SleepEntity>,
        meals: List<MealEntity>,
        activities: List<ActivityEntity>,
        vaccines: List<VaccineRecordEntity> = emptyList(),
        babyFeedings: List<BabyFeedingEntity> = emptyList(),
        milkExtractions: List<MilkExtractionEntity> = emptyList(),
        diaperCare: List<DiaperCareEntity> = emptyList()
    ) {
        val profileMap = profiles.associateBy { it.id }
        val validProfileIds = profileMap.keys

        val sanitizedGrowth = sanitizeAndAdaptGrowthRecords(growth, profileMap)
        val validMeds = meds.mapNotNull { sanitizeMedication(it) }.filter { it.childId in validProfileIds }
        val validMedIds = validMeds.map { it.id }.toSet()
        val validDoseLogs = doseLogs.mapNotNull { sanitizeDoseLog(it) }.filter { it.treatmentId in validMedIds }
        val validAppts = appts.mapNotNull { sanitizeAppointment(it) }.filter { it.childId in validProfileIds }
        val validTemps = temps.mapNotNull { sanitizeTemperature(it) }.filter { it.childId in validProfileIds }
        val validSleeps = sleeps.mapNotNull { sanitizeSleep(it) }.filter { it.childId in validProfileIds }
        val validMeals = meals.mapNotNull { sanitizeMeal(it) }.filter { it.childId in validProfileIds }
        val validActivities = activities.mapNotNull { sanitizeActivity(it) }.filter { it.childId in validProfileIds }
        val validVaccines = vaccines.mapNotNull { sanitizeVaccine(it) }.filter { it.childId in validProfileIds }
        val validBabyFeedings = babyFeedings.mapNotNull { sanitizeBabyFeeding(it) }.filter { it.childId in validProfileIds }
        val validMilkExtractions = milkExtractions.mapNotNull { sanitizeMilkExtraction(it) }.filter { it.childId in validProfileIds }
        val validDiaperCare = diaperCare.mapNotNull { sanitizeDiaperCare(it) }.filter { it.childId in validProfileIds }

        roomDatabase.withTransaction {
            roomDatabase.childProfileDao().upsertAll(profiles)
            if (sanitizedGrowth.isNotEmpty()) roomDatabase.growthRecordDao().insertAll(sanitizedGrowth)
            if (validMeds.isNotEmpty()) roomDatabase.medicationTreatmentDao().insertAll(validMeds)
            if (validDoseLogs.isNotEmpty()) roomDatabase.doseLogDao().insertAll(validDoseLogs)
            if (validAppts.isNotEmpty()) roomDatabase.medicalAppointmentDao().insertAll(validAppts)
            if (validTemps.isNotEmpty()) roomDatabase.temperatureRecordDao().insertAll(validTemps)
            if (validSleeps.isNotEmpty()) roomDatabase.sleepDao().insertAll(validSleeps)
            if (validMeals.isNotEmpty()) roomDatabase.mealDao().insertAll(validMeals)
            if (validActivities.isNotEmpty()) roomDatabase.activityDao().insertAll(validActivities)
            if (validVaccines.isNotEmpty()) roomDatabase.vaccineRecordDao().insertAll(validVaccines)
            if (validBabyFeedings.isNotEmpty()) roomDatabase.babyFeedingDao().insertAll(validBabyFeedings)
            if (validMilkExtractions.isNotEmpty()) roomDatabase.milkExtractionDao().insertAll(validMilkExtractions)
            if (validDiaperCare.isNotEmpty()) roomDatabase.diaperCareDao().insertAll(validDiaperCare)
        }
    }

    private suspend fun restoreFromSqliteDatabase(
        dbFile: File,
        roomDatabase: PequeCareDatabase
    ): Result<List<ChildProfileEntity>> {
        var sqliteDb: SQLiteDatabase? = null
        return try {
            sqliteDb = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )

            val profiles = mutableListOf<ChildProfileEntity>()
            val growthList = mutableListOf<GrowthRecordEntity>()
            val medsList = mutableListOf<MedicationTreatmentEntity>()
            val doseLogsList = mutableListOf<DoseLogEntity>()
            val apptsList = mutableListOf<MedicalAppointmentEntity>()
            val tempsList = mutableListOf<TemperatureRecordEntity>()
            val sleepsList = mutableListOf<SleepEntity>()
            val mealsList = mutableListOf<MealEntity>()
            val activitiesList = mutableListOf<ActivityEntity>()

            if (tableExists(sqliteDb, "child_profiles")) {
                sqliteDb.rawQuery("SELECT * FROM child_profiles", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val nameIdx = c.getColumnIndex("name")
                    val lastIdx = c.getColumnIndex("lastName")
                    val birthIdx = c.getColumnIndex("birthDate")
                    val genderIdx = c.getColumnIndex("gender")
                    val bloodIdx = c.getColumnIndex("bloodType")
                    val allergiesIdx = c.getColumnIndex("allergies")
                    val pedIdx = c.getColumnIndex("pediatricianName")
                    val phoneIdx = c.getColumnIndex("pediatricianPhone")
                    val clinicIdx = c.getColumnIndex("clinicName")
                    val insIdx = c.getColumnIndex("insuranceNumber")
                    val notesIdx = c.getColumnIndex("notes")
                    val avatarIdx = c.getColumnIndex("avatarUrl")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && nameIdx != -1) {
                            profiles.add(
                                ChildProfileEntity(
                                    id = c.getString(idIdx),
                                    name = c.getString(nameIdx) ?: "",
                                    lastName = if (lastIdx != -1) c.getString(lastIdx) ?: "" else "",
                                    birthDate = if (birthIdx != -1) c.getString(birthIdx) ?: "" else "",
                                    gender = if (genderIdx != -1) c.getString(genderIdx) ?: "female" else "female",
                                    bloodType = if (bloodIdx != -1) c.getString(bloodIdx) ?: "" else "",
                                    allergies = if (allergiesIdx != -1) c.getString(allergiesIdx) ?: "" else "",
                                    pediatricianName = if (pedIdx != -1) c.getString(pedIdx) ?: "" else "",
                                    pediatricianPhone = if (phoneIdx != -1) c.getString(phoneIdx) ?: "" else "",
                                    clinicName = if (clinicIdx != -1) c.getString(clinicIdx) ?: "" else "",
                                    insuranceNumber = if (insIdx != -1) c.getString(insIdx) ?: "" else "",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null,
                                    avatarUrl = if (avatarIdx != -1) c.getString(avatarIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (profiles.isEmpty()) {
                return Result.failure(
                    Exception("La base de datos SQLite en Google Drive no contiene ningún perfil de niño (0 perfiles).")
                )
            }

            if (tableExists(sqliteDb, "growth_records")) {
                sqliteDb.rawQuery("SELECT * FROM growth_records", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val dateIdx = c.getColumnIndex("date")
                    val ageIdx = c.getColumnIndex("ageMonths")
                    val weightIdx = c.getColumnIndex("weightKg")
                    val heightIdx = c.getColumnIndex("heightCm")
                    val headIdx = c.getColumnIndex("headCircumferenceCm")
                    val bmiIdx = c.getColumnIndex("bmi")
                    val wPctIdx = c.getColumnIndex("weightPercentile")
                    val hPctIdx = c.getColumnIndex("heightPercentile")
                    val bPctIdx = c.getColumnIndex("bmiPercentile")
                    val wZIdx = c.getColumnIndex("weightZScore")
                    val hZIdx = c.getColumnIndex("heightZScore")
                    val bZIdx = c.getColumnIndex("bmiZScore")
                    val wStatIdx = c.getColumnIndex("weightStatus")
                    val hStatIdx = c.getColumnIndex("heightStatus")
                    val bStatIdx = c.getColumnIndex("bmiStatus")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            growthList.add(
                                GrowthRecordEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    ageMonths = if (ageIdx != -1) c.getInt(ageIdx) else 0,
                                    weightKg = if (weightIdx != -1) c.getDouble(weightIdx) else 0.0,
                                    heightCm = if (heightIdx != -1) c.getDouble(heightIdx) else 0.0,
                                    headCircumferenceCm = if (headIdx != -1 && !c.isNull(headIdx)) c.getDouble(headIdx) else null,
                                    bmi = if (bmiIdx != -1) c.getDouble(bmiIdx) else 0.0,
                                    weightPercentile = if (wPctIdx != -1) c.getInt(wPctIdx) else 50,
                                    heightPercentile = if (hPctIdx != -1) c.getInt(hPctIdx) else 50,
                                    bmiPercentile = if (bPctIdx != -1) c.getInt(bPctIdx) else 50,
                                    weightZScore = if (wZIdx != -1) c.getDouble(wZIdx) else 0.0,
                                    heightZScore = if (hZIdx != -1) c.getDouble(hZIdx) else 0.0,
                                    bmiZScore = if (bZIdx != -1) c.getDouble(bZIdx) else 0.0,
                                    weightStatus = if (wStatIdx != -1) c.getString(wStatIdx) ?: "" else "",
                                    heightStatus = if (hStatIdx != -1) c.getString(hStatIdx) ?: "" else "",
                                    bmiStatus = if (bStatIdx != -1) c.getString(bStatIdx) ?: "" else "",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "medication_treatments")) {
                sqliteDb.rawQuery("SELECT * FROM medication_treatments", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val nameIdx = c.getColumnIndex("name")
                    val formulaIdx = c.getColumnIndex("formula")
                    val concIdx = c.getColumnIndex("concentration")
                    val dosIdx = c.getColumnIndex("dosage")
                    val unitIdx = c.getColumnIndex("unit")
                    val purpIdx = c.getColumnIndex("purpose")
                    val fHIdx = c.getColumnIndex("frequencyHours")
                    val fMIdx = c.getColumnIndex("frequencyMinutes")
                    val durIdx = c.getColumnIndex("durationDays")
                    val startIdx = c.getColumnIndex("startDate")
                    val sTimeIdx = c.getColumnIndex("startTime")
                    val endIdx = c.getColumnIndex("endDate")
                    val nextIdx = c.getColumnIndex("nextDoseTime")
                    val statIdx = c.getColumnIndex("status")
                    val actIdx = c.getColumnIndex("isActive")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            medsList.add(
                                MedicationTreatmentEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    name = if (nameIdx != -1) c.getString(nameIdx) ?: "" else "",
                                    formula = if (formulaIdx != -1) c.getString(formulaIdx) ?: "" else "",
                                    concentration = if (concIdx != -1) c.getString(concIdx) ?: "" else "",
                                    dosage = if (dosIdx != -1) c.getString(dosIdx) ?: "" else "",
                                    unit = if (unitIdx != -1) c.getString(unitIdx) ?: "" else "",
                                    purpose = if (purpIdx != -1) c.getString(purpIdx) ?: "" else "",
                                    frequencyHours = if (fHIdx != -1) c.getInt(fHIdx) else 8,
                                    frequencyMinutes = if (fMIdx != -1) c.getInt(fMIdx) else 0,
                                    durationDays = if (durIdx != -1) c.getInt(durIdx) else 1,
                                    startDate = if (startIdx != -1) c.getString(startIdx) ?: "" else "",
                                    startTime = if (sTimeIdx != -1) c.getString(sTimeIdx) ?: "08:00" else "08:00",
                                    endDate = if (endIdx != -1) c.getString(endIdx) ?: "" else "",
                                    nextDoseTime = if (nextIdx != -1) c.getString(nextIdx) else null,
                                    status = if (statIdx != -1) c.getString(statIdx) ?: "ACTIVO" else "ACTIVO",
                                    isActive = if (actIdx != -1) c.getInt(actIdx) == 1 else true,
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "dose_logs")) {
                sqliteDb.rawQuery("SELECT * FROM dose_logs", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val treatIdx = c.getColumnIndex("treatmentId")
                    val timeIdx = c.getColumnIndex("timestamp")
                    val doseIdx = c.getColumnIndex("dosageGiven")
                    val statIdx = c.getColumnIndex("status")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && treatIdx != -1) {
                            doseLogsList.add(
                                DoseLogEntity(
                                    id = c.getString(idIdx),
                                    treatmentId = c.getString(treatIdx),
                                    timestamp = if (timeIdx != -1) c.getString(timeIdx) ?: "" else "",
                                    dosageGiven = if (doseIdx != -1) c.getString(doseIdx) ?: "" else "",
                                    status = if (statIdx != -1) c.getString(statIdx) ?: "administrado" else "administrado",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "medical_appointments")) {
                sqliteDb.rawQuery("SELECT * FROM medical_appointments", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val docIdx = c.getColumnIndex("doctorName")
                    val specIdx = c.getColumnIndex("specialty")
                    val clinIdx = c.getColumnIndex("clinic")
                    val dateIdx = c.getColumnIndex("date")
                    val timeIdx = c.getColumnIndex("time")
                    val reasonIdx = c.getColumnIndex("reason")
                    val diagIdx = c.getColumnIndex("diagnosis")
                    val indIdx = c.getColumnIndex("indications")
                    val prescIdx = c.getColumnIndex("prescriptions")
                    val studIdx = c.getColumnIndex("studiesRequested")
                    val nextFollowIdx = c.getColumnIndex("nextFollowUpDate")
                    val statIdx = c.getColumnIndex("status")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            apptsList.add(
                                MedicalAppointmentEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    doctorName = if (docIdx != -1) c.getString(docIdx) ?: "" else "",
                                    specialty = if (specIdx != -1) c.getString(specIdx) ?: "" else "",
                                    clinic = if (clinIdx != -1) c.getString(clinIdx) ?: "" else "",
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    time = if (timeIdx != -1) c.getString(timeIdx) ?: "" else "",
                                    reason = if (reasonIdx != -1) c.getString(reasonIdx) ?: "" else "",
                                    diagnosis = if (diagIdx != -1) c.getString(diagIdx) ?: "" else "",
                                    indications = if (indIdx != -1) c.getString(indIdx) ?: "" else "",
                                    prescriptions = if (prescIdx != -1) c.getString(prescIdx) ?: "" else "",
                                    studiesRequested = if (studIdx != -1) c.getString(studIdx) ?: "" else "",
                                    nextFollowUpDate = if (nextFollowIdx != -1) c.getString(nextFollowIdx) else null,
                                    status = if (statIdx != -1) c.getString(statIdx) ?: "PENDIENTE" else "PENDIENTE",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "temperature_records")) {
                sqliteDb.rawQuery("SELECT * FROM temperature_records", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val degIdx = c.getColumnIndex("celsius")
                    val dateIdx = c.getColumnIndex("date")
                    val timeIdx = c.getColumnIndex("time")
                    val sympIdx = c.getColumnIndex("symptoms")
                    val medIdx = c.getColumnIndex("medicationGiven")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            tempsList.add(
                                TemperatureRecordEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    celsius = if (degIdx != -1) c.getDouble(degIdx) else 37.0,
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    time = if (timeIdx != -1) c.getString(timeIdx) ?: "" else "",
                                    symptoms = if (sympIdx != -1) c.getString(sympIdx) ?: "" else "",
                                    medicationGiven = if (medIdx != -1) c.getString(medIdx) else null,
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "sleep_records")) {
                sqliteDb.rawQuery("SELECT * FROM sleep_records", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val dateIdx = c.getColumnIndex("date")
                    val sTimeIdx = c.getColumnIndex("startTime")
                    val eTimeIdx = c.getColumnIndex("endTime")
                    val durIdx = c.getColumnIndex("durationMinutes")
                    val typeIdx = c.getColumnIndex("type")
                    val qualIdx = c.getColumnIndex("quality")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            sleepsList.add(
                                SleepEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    startTime = if (sTimeIdx != -1) c.getString(sTimeIdx) ?: "" else "",
                                    endTime = if (eTimeIdx != -1) c.getString(eTimeIdx) ?: "" else "",
                                    durationMinutes = if (durIdx != -1) c.getInt(durIdx) else 0,
                                    type = if (typeIdx != -1) c.getString(typeIdx) ?: "noche" else "noche",
                                    quality = if (qualIdx != -1) c.getString(qualIdx) ?: "tranquilo" else "tranquilo",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "meal_records")) {
                sqliteDb.rawQuery("SELECT * FROM meal_records", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val dateIdx = c.getColumnIndex("date")
                    val timeIdx = c.getColumnIndex("time")
                    val mTypeIdx = c.getColumnIndex("mealType")
                    val foodsIdx = c.getColumnIndex("foods")
                    val waterIdx = c.getColumnIndex("waterGlasses")
                    val appIdx = c.getColumnIndex("appetite")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            mealsList.add(
                                MealEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    time = if (timeIdx != -1) c.getString(timeIdx) ?: "" else "",
                                    mealType = if (mTypeIdx != -1) c.getString(mTypeIdx) ?: "almuerzo" else "almuerzo",
                                    foods = if (foodsIdx != -1) c.getString(foodsIdx) ?: "" else "",
                                    waterGlasses = if (waterIdx != -1) c.getInt(waterIdx) else 0,
                                    appetite = if (appIdx != -1) c.getString(appIdx) ?: "bueno" else "bueno",
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            if (tableExists(sqliteDb, "activity_records")) {
                sqliteDb.rawQuery("SELECT * FROM activity_records", null).use { c ->
                    val idIdx = c.getColumnIndex("id")
                    val childIdx = c.getColumnIndex("childId")
                    val dateIdx = c.getColumnIndex("date")
                    val timeIdx = c.getColumnIndex("time")
                    val titleIdx = c.getColumnIndex("title")
                    val catIdx = c.getColumnIndex("category")
                    val durIdx = c.getColumnIndex("durationMinutes")
                    val remEnIdx = c.getColumnIndex("reminderEnabled")
                    val remTimeIdx = c.getColumnIndex("reminderTime")
                    val notesIdx = c.getColumnIndex("notes")

                    while (c.moveToNext()) {
                        if (idIdx != -1 && childIdx != -1) {
                            activitiesList.add(
                                ActivityEntity(
                                    id = c.getString(idIdx),
                                    childId = c.getString(childIdx),
                                    date = if (dateIdx != -1) c.getString(dateIdx) ?: "" else "",
                                    time = if (timeIdx != -1) c.getString(timeIdx) ?: "" else "",
                                    title = if (titleIdx != -1) c.getString(titleIdx) ?: "" else "",
                                    category = if (catIdx != -1) c.getString(catIdx) ?: "recreativa" else "recreativa",
                                    durationMinutes = if (durIdx != -1) c.getInt(durIdx) else 0,
                                    reminderEnabled = if (remEnIdx != -1) c.getInt(remEnIdx) == 1 else false,
                                    reminderTime = if (remTimeIdx != -1) c.getString(remTimeIdx) else null,
                                    notes = if (notesIdx != -1) c.getString(notesIdx) else null
                                )
                            )
                        }
                    }
                }
            }

            persistRestoredData(
                roomDatabase = roomDatabase,
                profiles = profiles,
                growth = growthList,
                meds = medsList,
                doseLogs = doseLogsList,
                appts = apptsList,
                temps = tempsList,
                sleeps = sleepsList,
                meals = mealsList,
                activities = activitiesList
            )

            android.util.Log.d("DriveBackup", "Base SQLite legacy restaurada con éxito: ${profiles.size} perfiles")
            Result.success(profiles)
        } catch (e: Exception) {
            android.util.Log.e("DriveBackup", "Error extrayendo datos de SQLite legacy", e)
            Result.failure(e)
        } finally {
            sqliteDb?.close()
        }
    }

    @Suppress("USELESS_ELVIS", "UNNECESSARY_SAFE_CALL")
    private fun sanitizeAndAdaptGrowthRecords(
        records: List<GrowthRecordEntity>,
        profiles: Map<String, ChildProfileEntity>
    ): List<GrowthRecordEntity> {
        return records.mapNotNull { record ->
            val safeId = (record.id as String?)?.trim()
            val safeChildId = (record.childId as String?)?.trim()
            if (safeId.isNullOrBlank() || safeChildId.isNullOrBlank()) return@mapNotNull null

            val profile = profiles[safeChildId] ?: return@mapNotNull null
            if (record.weightKg <= 0.0 || record.heightCm <= 0.0) return@mapNotNull null

            val safeDate = (record.date as String?) ?: ""
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(profile.birthDate, safeDate)
            val eval = WhoGrowthStandards.evaluate(
                gender = profile.gender,
                ageMonths = ageMonths,
                weightKg = record.weightKg,
                heightCm = record.heightCm,
                headCircumferenceCm = record.headCircumferenceCm
            )
            GrowthRecordEntity(
                id = safeId,
                childId = safeChildId,
                date = safeDate,
                ageMonths = ageMonths,
                weightKg = record.weightKg,
                heightCm = record.heightCm,
                headCircumferenceCm = record.headCircumferenceCm,
                bmi = eval.bmi,
                weightPercentile = eval.weightPercentile,
                heightPercentile = eval.heightPercentile,
                bmiPercentile = eval.bmiPercentile,
                weightZScore = eval.weightZScore,
                heightZScore = eval.heightZScore,
                bmiZScore = eval.bmiZScore,
                weightStatus = eval.weightStatus,
                heightStatus = eval.heightStatus,
                bmiStatus = eval.bmiStatus,
                notes = record.notes
            )
        }
    }

    private fun tableExists(db: SQLiteDatabase, tableName: String): Boolean {
        return try {
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(tableName)).use {
                it.count > 0
            }
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun findFileIdsByNameOrdered(driveService: Drive, fileName: String): List<String> {
        val escapedName = fileName.replace("\\", "\\\\").replace("'", "\\'")
        val query = "name = '$escapedName' and '$APP_DATA_FOLDER' in parents and trashed = false"
        val result = executeWithRetry {
            driveService.files().list()
                .setSpaces(APP_DATA_FOLDER)
                .setQ(query)
                .setOrderBy("modifiedTime desc")
                .setFields("files(id, name, modifiedTime)")
                .execute()
        }

        return result.files?.mapNotNull { it.id } ?: emptyList()
    }
}
