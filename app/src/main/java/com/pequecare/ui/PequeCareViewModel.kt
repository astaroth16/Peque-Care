package com.pequecare.ui

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.pequecare.BuildConfig
import com.pequecare.data.local.db.PequeCareDatabase
import com.pequecare.data.local.entity.ActivityEntity
import com.pequecare.data.local.entity.BabyFeedingEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DiaperCareEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MealEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.data.local.entity.SleepEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.data.remote.google.BackupCryptoManager
import com.pequecare.data.remote.google.DriveBackupItem
import com.pequecare.data.remote.google.GoogleDriveBackupRepository
import com.pequecare.util.AppReleaseInfo
import com.pequecare.util.AppUpdateManager
import com.pequecare.util.AppUpdateState
import com.pequecare.util.BabyCareGuidelines
import com.pequecare.util.BackupWorker
import com.pequecare.util.NotificationHelper
import com.pequecare.util.OfficialVaccineDose
import com.pequecare.util.WhoGrowthStandards
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class PequeCareViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        private const val KEY_AR_STANDARDS_MIGRATED = "ar_standards_v1_applied"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_github_update_check_ms"
        private const val SILENT_UPDATE_CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L
    }

    private val db = PequeCareDatabase.getDatabase(application)
    private val childProfileDao = db.childProfileDao()
    private val growthRecordDao = db.growthRecordDao()
    private val medicationDao = db.medicationTreatmentDao()
    private val doseLogDao = db.doseLogDao()
    private val tempDao = db.temperatureRecordDao()
    private val appointmentDao = db.medicalAppointmentDao()
    private val sleepDao = db.sleepDao()
    private val mealDao = db.mealDao()
    private val activityDao = db.activityDao()
    private val vaccineDao = db.vaccineRecordDao()
    private val babyFeedingDao = db.babyFeedingDao()
    private val milkExtractionDao = db.milkExtractionDao()
    private val diaperCareDao = db.diaperCareDao()

    private val driveBackupRepository = GoogleDriveBackupRepository(application)
    private val cryptoManager = BackupCryptoManager(application)

    private val prefs = application.getSharedPreferences("pequecare_prefs", Context.MODE_PRIVATE)

    val allProfiles: StateFlow<List<ChildProfileEntity>> = childProfileDao.getAllChildProfiles()
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedChildId = MutableStateFlow(prefs.getString("selected_child_id", null))
    val selectedChildId: StateFlow<String?> = _selectedChildId

    val childProfile: StateFlow<ChildProfileEntity?> = combine(allProfiles, _selectedChildId) { profiles, selId ->
        if (profiles.isEmpty()) null
        else profiles.find { it.id == selId } ?: profiles.first()
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val growthRecords: StateFlow<List<GrowthRecordEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) growthRecordDao.getAllGrowthRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestGrowth: StateFlow<GrowthRecordEntity?> = childProfile.flatMapLatest { profile ->
        if (profile != null) growthRecordDao.getLatestGrowthRecord(profile.id).distinctUntilChanged()
        else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeMedications: StateFlow<List<MedicationTreatmentEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) medicationDao.getActiveMedications(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appointments: StateFlow<List<MedicalAppointmentEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) appointmentDao.getAppointments(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val temperatures: StateFlow<List<TemperatureRecordEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) tempDao.getTemperatureRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sleepRecords: StateFlow<List<SleepEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) sleepDao.getSleepRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mealRecords: StateFlow<List<MealEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) mealDao.getMealRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityRecords: StateFlow<List<ActivityEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) activityDao.getActivityRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaccineRecords: StateFlow<List<VaccineRecordEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) vaccineDao.getVaccineRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val babyFeedings: StateFlow<List<BabyFeedingEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) babyFeedingDao.getFeedings(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milkExtractions: StateFlow<List<MilkExtractionEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) milkExtractionDao.getExtractions(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diaperCareRecords: StateFlow<List<DiaperCareEntity>> = childProfile.flatMapLatest { profile ->
        if (profile != null) diaperCareDao.getDiaperCareRecords(profile.id).distinctUntilChanged()
        else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isDarkTheme = MutableStateFlow(prefs.getBoolean("is_dark_theme", false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme

    private val _authMode = MutableStateFlow(prefs.getString("auth_mode", "UNSET") ?: "UNSET")
    val authMode: StateFlow<String> = _authMode

    private val _googleUserEmail = MutableStateFlow(prefs.getString("google_user_email", null))
    val googleUserEmail: StateFlow<String?> = _googleUserEmail

    private val _googleUserName = MutableStateFlow(prefs.getString("google_user_name", null))
    val googleUserName: StateFlow<String?> = _googleUserName

    private val _backupFrequency = MutableStateFlow(prefs.getString("backup_frequency", "daily") ?: "daily")
    val backupFrequency: StateFlow<String> = _backupFrequency

    private val _lastBackupDate = MutableStateFlow(prefs.getString("last_drive_backup_date", null))
    val lastBackupDate: StateFlow<String?> = _lastBackupDate

    private val _backupStateMessage = MutableStateFlow<String?>(null)
    val backupStateMessage: StateFlow<String?> = _backupStateMessage

    private val _isBackupLoading = MutableStateFlow(false)
    val isBackupLoading: StateFlow<Boolean> = _isBackupLoading

    private val _hasCustomBackupPassphrase = MutableStateFlow(cryptoManager.hasCustomPassphrase())
    val hasCustomBackupPassphrase: StateFlow<Boolean> = _hasCustomBackupPassphrase

    // --- ACTUALIZACIONES DESDE GITHUB ---
    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val updateState: StateFlow<AppUpdateState> = _updateState

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog

    private val _updateToastMessage = MutableStateFlow<String?>(null)
    val updateToastMessage: StateFlow<String?> = _updateToastMessage

    private var updateDownloadJob: Job? = null

    init {
        recalculateGrowthRecordsWithArgentinaStandards()
        checkForAppUpdates(silent = true)
    }

    fun checkForAppUpdates(silent: Boolean = false) {
        val current = _updateState.value
        if (current is AppUpdateState.Checking || current is AppUpdateState.Downloading) return

        if (silent) {
            val lastCheck = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)
            if (System.currentTimeMillis() - lastCheck < SILENT_UPDATE_CHECK_INTERVAL_MS) {
                return
            }
        }

        viewModelScope.launch {
            if (!silent) {
                _updateState.value = AppUpdateState.Checking
            }
            val result = AppUpdateManager.checkLatestRelease()
            prefs.edit { putLong(KEY_LAST_UPDATE_CHECK_MS, System.currentTimeMillis()) }

            result.onSuccess { release ->
                if (release != null && AppUpdateManager.isUpdateAvailable(
                        remoteVersion = release.versionName,
                        remoteVersionCode = release.versionCode
                    )
                ) {
                    _updateState.value = AppUpdateState.UpdateAvailable(release)
                    _showUpdateDialog.value = true
                } else {
                    _updateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    if (!silent) {
                        _updateToastMessage.value = "PequeCare está actualizada (v${BuildConfig.VERSION_NAME})"
                    }
                }
            }.onFailure { err ->
                if (!silent) {
                    _updateState.value = AppUpdateState.Error(
                        err.localizedMessage ?: "No se pudo conectar con GitHub para verificar actualizaciones."
                    )
                    _showUpdateDialog.value = true
                }
            }
        }
    }

    fun startAppUpdateDownload(release: AppReleaseInfo) {
        updateDownloadJob?.cancel()
        _showUpdateDialog.value = true
        updateDownloadJob = viewModelScope.launch {
            _updateState.value = AppUpdateState.Downloading(
                release = release,
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = release.apkSizeBytes
            )
            val result = AppUpdateManager.downloadApk(
                context = getApplication(),
                release = release
            ) { progress, downloaded, total ->
                _updateState.value = AppUpdateState.Downloading(
                    release = release,
                    progress = progress,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { apkFile ->
                _updateState.value = AppUpdateState.ReadyToInstall(release, apkFile)
                val appContext = getApplication<Application>()
                if (AppUpdateManager.canInstallPackages(appContext)) {
                    AppUpdateManager.launchApkInstaller(appContext, apkFile)
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
                _updateState.value = AppUpdateState.Error(
                    err.localizedMessage ?: "No se pudo descargar la actualización."
                )
            }
        }
    }

    fun cancelAppUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val current = _updateState.value
        _updateState.value = if (current is AppUpdateState.Downloading) {
            AppUpdateState.UpdateAvailable(current.release)
        } else {
            AppUpdateState.Idle
        }
        _showUpdateDialog.value = false
    }

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun clearUpdateToastMessage() {
        _updateToastMessage.value = null
    }

    fun saveCustomBackupPassphrase(passphrase: String): Boolean {
        val saved = cryptoManager.saveCustomPassphrase(passphrase)
        _hasCustomBackupPassphrase.value = cryptoManager.hasCustomPassphrase()
        if (saved) {
            _backupStateMessage.value = "Clave Maestra E2EE guardada de forma segura"
        }
        return saved
    }

    fun clearCustomBackupPassphrase() {
        cryptoManager.clearCustomPassphrase()
        _hasCustomBackupPassphrase.value = false
        _backupStateMessage.value = "Clave Maestra desactivada (se usará cifrado automático por cuenta)"
    }

    fun setAuthModeGuest() {
        _authMode.value = "GUEST"
        prefs.edit { putString("auth_mode", "GUEST") }
    }

    fun setAuthModeGoogle(
        account: GoogleSignInAccount,
        onBackupsFoundOnEmptyDevice: (List<DriveBackupItem>) -> Unit = {}
    ) {
        _authMode.value = "GOOGLE"
        _googleUserEmail.value = account.email
        _googleUserName.value = account.displayName
        prefs.edit {
            putString("auth_mode", "GOOGLE")
            putString("google_user_email", account.email)
            putString("google_user_name", account.displayName)
        }
        // Programar respaldo periódico con retraso inicial (nunca se ejecuta de inmediato al iniciar sesión)
        BackupWorker.schedulePeriodicBackup(getApplication(), _backupFrequency.value, replaceExisting = false)

        // Si es un dispositivo nuevo (base local vacía), buscar automáticamente copias existentes en Drive
        viewModelScope.launch {
            val localProfiles = kotlinx.coroutines.withContext(Dispatchers.IO) {
                childProfileDao.getAllChildProfilesOnce()
            }
            if (localProfiles.isEmpty()) {
                val res = driveBackupRepository.listAvailableBackups(account)
                val validItems = res.getOrDefault(emptyList()).filter { (it.profileCount ?: 1) > 0 }
                if (validItems.isNotEmpty()) {
                    onBackupsFoundOnEmptyDevice(validItems)
                }
            }
        }
    }

    fun logoutGoogle() {
        _authMode.value = "GUEST"
        _googleUserEmail.value = null
        _googleUserName.value = null
        prefs.edit {
            putString("auth_mode", "GUEST")
            remove("google_user_email")
            remove("google_user_name")
        }
        BackupWorker.cancelPeriodicBackup(getApplication())
    }

    fun updateBackupFrequency(newFreq: String) {
        _backupFrequency.value = newFreq
        prefs.edit { putString("backup_frequency", newFreq) }
        if (_authMode.value == "GOOGLE") {
            BackupWorker.schedulePeriodicBackup(getApplication(), newFreq, replaceExisting = true)
        }
    }

    fun backupNowToGoogleDrive(account: GoogleSignInAccount) {
        viewModelScope.launch {
            _isBackupLoading.value = true
            _backupStateMessage.value = "Cifrando (AES-256) y subiendo copia a Google Drive..."
            val res = driveBackupRepository.uploadDatabaseBackup(account, db)
            _isBackupLoading.value = false
            if (res.isSuccess) {
                val summary = res.getOrNull()
                val nowStr = LocalDateTime.now().format(DATE_TIME_FORMATTER)
                _lastBackupDate.value = nowStr
                prefs.edit { putString("last_drive_backup_date", nowStr) }
                _backupStateMessage.value = if (summary != null) {
                    val pLabel = if (summary.profileCount == 1) "perfil" else "perfiles"
                    "Copia familiar cifrada guardada (${summary.profileCount} $pLabel, ${summary.totalRecords} reg.)"
                } else {
                    "Copia familiar cifrada guardada con éxito"
                }
            } else {
                _backupStateMessage.value = "Error al subir respaldo: ${res.exceptionOrNull()?.localizedMessage ?: "Desconocido"}"
            }
        }
    }

    fun backupChildToGoogleDrive(
        account: GoogleSignInAccount,
        child: ChildProfileEntity
    ) {
        viewModelScope.launch {
            _isBackupLoading.value = true
            _backupStateMessage.value = "Cifrando y respaldando ficha de ${child.name}..."
            val res = driveBackupRepository.uploadChildBackup(account, db, child)
            _isBackupLoading.value = false
            if (res.isSuccess) {
                val summary = res.getOrNull()
                val nowStr = LocalDateTime.now().format(DATE_TIME_FORMATTER)
                _lastBackupDate.value = nowStr
                prefs.edit { putString("last_drive_backup_date", nowStr) }
                _backupStateMessage.value = if (summary != null) {
                    "Ficha cifrada de ${child.name} respaldada (${summary.totalRecords} registros)"
                } else {
                    "Ficha cifrada de ${child.name} respaldada con éxito"
                }
            } else {
                _backupStateMessage.value = "Error al subir ficha: ${res.exceptionOrNull()?.localizedMessage ?: "Desconocido"}"
            }
        }
    }

    fun listDriveBackups(
        account: GoogleSignInAccount,
        onResult: (List<DriveBackupItem>) -> Unit
    ) {
        viewModelScope.launch {
            _isBackupLoading.value = true
            val res = driveBackupRepository.listAvailableBackups(account)
            _isBackupLoading.value = false
            if (res.isSuccess) {
                onResult(res.getOrDefault(emptyList()))
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "Error al conectar con Drive"
                _backupStateMessage.value = err
                onResult(emptyList())
            }
        }
    }

    fun restoreDriveBackupItem(
        account: GoogleSignInAccount,
        item: DriveBackupItem,
        customPassphrase: String? = null,
        onPassphraseRequired: () -> Unit = {},
        onCompleted: (Boolean, String, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isBackupLoading.value = true

            if (item.isFullBackup) {
                _backupStateMessage.value = "Descargando y descifrando base familiar..."
                val res = driveBackupRepository.downloadDatabaseBackup(account, db, item.fileId, customPassphrase)
                _isBackupLoading.value = false
                if (res.isSuccess) {
                    val restoredProfiles = res.getOrDefault(emptyList())
                    if (restoredProfiles.isNotEmpty()) {
                        selectChild(restoredProfiles.first().id)
                    }
                    val count = restoredProfiles.size
                    val msg = "Base familiar restaurada ($count ${if (count == 1) "perfil" else "perfiles"})"
                    _backupStateMessage.value = msg
                    onCompleted(true, msg, true)
                } else {
                    val exception = res.exceptionOrNull()
                    if (exception is BackupCryptoManager.BackupPassphraseRequiredException) {
                        onPassphraseRequired()
                        return@launch
                    }
                    val err = exception?.localizedMessage ?: "Error al restaurar"
                    _backupStateMessage.value = err
                    onCompleted(false, err, true)
                }
            } else {
                _backupStateMessage.value = "Descargando y descifrando ficha de ${item.childName ?: "perfil"}..."
                val res = driveBackupRepository.downloadChildBackup(account, item.fileId, db, customPassphrase)
                _isBackupLoading.value = false
                if (res.isSuccess) {
                    val restoredChild = res.getOrNull()
                    if (restoredChild != null) {
                        selectChild(restoredChild.id)
                    }
                    val msg = "Ficha de ${restoredChild?.name ?: "niño"} restaurada con éxito"
                    _backupStateMessage.value = msg
                    onCompleted(true, msg, false)
                } else {
                    val exception = res.exceptionOrNull()
                    if (exception is BackupCryptoManager.BackupPassphraseRequiredException) {
                        onPassphraseRequired()
                        return@launch
                    }
                    val err = exception?.localizedMessage ?: "Error al restaurar ficha"
                    _backupStateMessage.value = err
                    onCompleted(false, err, false)
                }
            }
        }
    }

    fun restoreFromGoogleDrive(account: GoogleSignInAccount, onCompleted: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            _isBackupLoading.value = true
            _backupStateMessage.value = "Descargando respaldo cifrado desde Google Drive..."
            val res = driveBackupRepository.downloadDatabaseBackup(account, db)
            _isBackupLoading.value = false
            if (res.isSuccess) {
                val restoredProfiles = res.getOrDefault(emptyList())
                if (restoredProfiles.isNotEmpty()) {
                    selectChild(restoredProfiles.first().id)
                }
                _backupStateMessage.value = "Restauración completada con éxito"
                onCompleted(true, "Datos familiares restaurados con éxito")
            } else {
                val err = res.exceptionOrNull()?.localizedMessage ?: "No se encontró respaldo"
                _backupStateMessage.value = "Error en restauración: $err"
                onCompleted(false, err)
            }
        }
    }

    fun clearBackupMessage() {
        _backupStateMessage.value = null
    }

    fun toggleDarkTheme() {
        val newTheme = !_isDarkTheme.value
        _isDarkTheme.value = newTheme
        prefs.edit { putBoolean("is_dark_theme", newTheme) }
    }

    fun selectChild(childId: String) {
        _selectedChildId.value = childId
        prefs.edit { putString("selected_child_id", childId) }
    }

    fun cloneChildProfile(source: ChildProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val newId = UUID.randomUUID().toString()
            val cloned = source.copy(
                id = newId,
                name = "${source.name} (Gemelo/a)",
                notes = "Perfil clonado de ${source.name}"
            )
            childProfileDao.insertOrUpdate(cloned)
            selectChild(newId)
        }
    }

    fun deleteChildProfile(profile: ChildProfileEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            // Cancelar alarmas programadas antes de borrar registros
            runCatching {
                medicationDao.getAllMedicationsOnce(profile.id).forEach { med ->
                    NotificationHelper.cancelReminder(getApplication(), med.id)
                }
                appointmentDao.getAppointmentsOnce(profile.id).forEach { appt ->
                    NotificationHelper.cancelReminder(getApplication(), appt.id)
                }
            }

            // Eliminación atómica en transacción (ForeignKey.CASCADE garantiza limpieza consistente)
            val remaining = db.withTransaction {
                val meds = medicationDao.getAllMedicationsOnce(profile.id)
                if (meds.isNotEmpty()) {
                    doseLogDao.deleteByTreatmentIds(meds.map { it.id })
                }
                growthRecordDao.deleteByChildId(profile.id)
                medicationDao.deleteByChildId(profile.id)
                appointmentDao.deleteByChildId(profile.id)
                tempDao.deleteByChildId(profile.id)
                sleepDao.deleteByChildId(profile.id)
                mealDao.deleteByChildId(profile.id)
                activityDao.deleteByChildId(profile.id)
                vaccineDao.deleteByChildId(profile.id)
                babyFeedingDao.deleteByChildId(profile.id)
                milkExtractionDao.deleteByChildId(profile.id)
                diaperCareDao.deleteByChildId(profile.id)
                childProfileDao.delete(profile)
                childProfileDao.getAllChildProfilesOnce().filter { it.id != profile.id }
            }

            val nextId = remaining.firstOrNull()?.id
            _selectedChildId.value = nextId
            if (nextId != null) {
                prefs.edit { putString("selected_child_id", nextId) }
            } else {
                prefs.edit { remove("selected_child_id") }
                db.clearAllTables()
            }
        }
    }

    fun saveChildProfile(
        childId: String? = null,
        name: String,
        lastName: String,
        birthDate: String,
        gender: String,
        bloodType: String = "",
        allergies: String = "",
        pediatricianName: String = "",
        pediatricianPhone: String = "",
        clinicName: String = "",
        notes: String? = null,
        isBabyTrackingEnabled: Boolean? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = if (childId != null) childProfileDao.getChildProfileByIdOnce(childId) else null
            val id = childId ?: UUID.randomUUID().toString()
            val resolvedBabyTracking = when {
                isBabyTrackingEnabled != null -> isBabyTrackingEnabled
                existing != null -> existing.isBabyTrackingEnabled
                else -> BabyCareGuidelines.isEligibleForAutoBabyTracking(birthDate.trim())
            }
            val profile = ChildProfileEntity(
                id = id,
                name = name.trim(),
                lastName = lastName.trim(),
                birthDate = birthDate.trim(),
                gender = gender.trim(),
                bloodType = bloodType.trim(),
                allergies = allergies.trim(),
                pediatricianName = pediatricianName.trim(),
                pediatricianPhone = pediatricianPhone.trim(),
                clinicName = clinicName.trim(),
                insuranceNumber = existing?.insuranceNumber ?: "",
                notes = notes?.trim() ?: existing?.notes,
                avatarUrl = existing?.avatarUrl,
                isBabyTrackingEnabled = resolvedBabyTracking
            )
            childProfileDao.insertOrUpdate(profile)
            selectChild(id)
        }
    }

    fun setBabyTrackingForActiveChild(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = childProfile.value ?: return@launch
            childProfileDao.insertOrUpdate(current.copy(isBabyTrackingEnabled = enabled))
        }
    }

    fun addGrowthRecord(
        weightKg: Double,
        heightCm: Double,
        headCircumferenceCm: Double? = null,
        date: String = LocalDate.now().toString(),
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(profile.birthDate, date)
            val eval = WhoGrowthStandards.evaluate(
                gender = profile.gender,
                ageMonths = ageMonths,
                weightKg = weightKg,
                heightCm = heightCm,
                headCircumferenceCm = headCircumferenceCm
            )

            val record = GrowthRecordEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = date,
                ageMonths = ageMonths,
                weightKg = weightKg,
                heightCm = heightCm,
                headCircumferenceCm = headCircumferenceCm,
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
                notes = notes
            )
            growthRecordDao.insert(record)
        }
    }

    fun updateGrowthRecord(
        record: GrowthRecordEntity,
        weightKg: Double,
        heightCm: Double,
        date: String,
        notes: String?,
        headCircumferenceCm: Double? = record.headCircumferenceCm
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(profile.birthDate, date)
            val eval = WhoGrowthStandards.evaluate(
                gender = profile.gender,
                ageMonths = ageMonths,
                weightKg = weightKg,
                heightCm = heightCm,
                headCircumferenceCm = headCircumferenceCm
            )

            val updated = record.copy(
                date = date,
                ageMonths = ageMonths,
                weightKg = weightKg,
                heightCm = heightCm,
                headCircumferenceCm = headCircumferenceCm,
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
                notes = notes
            )
            growthRecordDao.update(updated)
        }
    }

    fun duplicateGrowthRecord(record: GrowthRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val today = LocalDate.now().toString()
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(profile.birthDate, today)
            val eval = WhoGrowthStandards.evaluate(
                gender = profile.gender,
                ageMonths = ageMonths,
                weightKg = record.weightKg,
                heightCm = record.heightCm,
                headCircumferenceCm = record.headCircumferenceCm
            )

            val duplicated = GrowthRecordEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = today,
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
                notes = record.notes?.let { "Copia: $it" } ?: "Registro duplicado"
            )
            growthRecordDao.insert(duplicated)
        }
    }

    fun deleteGrowthRecord(record: GrowthRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            growthRecordDao.delete(record)
        }
    }

    private fun recalculateGrowthRecordsWithArgentinaStandards(force: Boolean = false) {
        if (!force && prefs.getBoolean(KEY_AR_STANDARDS_MIGRATED, false)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val profiles = childProfileDao.getAllChildProfilesOnce().associateBy { it.id }
                val allGrowth = growthRecordDao.getAllRecordsOnce()
                val toUpdate = mutableListOf<GrowthRecordEntity>()
                val toDelete = mutableListOf<GrowthRecordEntity>()

                for (record in allGrowth) {
                    val profile = profiles[record.childId]
                    if (profile == null || record.weightKg <= 0.0 || record.heightCm <= 0.0) {
                        toDelete.add(record)
                        continue
                    }

                    val ageMonths = WhoGrowthStandards.calculateAgeMonths(profile.birthDate, record.date)
                    val eval = WhoGrowthStandards.evaluate(
                        gender = profile.gender,
                        ageMonths = ageMonths,
                        weightKg = record.weightKg,
                        heightCm = record.heightCm,
                        headCircumferenceCm = record.headCircumferenceCm
                    )

                    if (record.weightStatus != eval.weightStatus ||
                        record.heightStatus != eval.heightStatus ||
                        record.bmiStatus != eval.bmiStatus ||
                        record.weightPercentile != eval.weightPercentile ||
                        record.heightPercentile != eval.heightPercentile ||
                        record.bmiPercentile != eval.bmiPercentile ||
                        record.bmi != eval.bmi ||
                        record.ageMonths != ageMonths
                    ) {
                        toUpdate.add(
                            record.copy(
                                ageMonths = ageMonths,
                                bmi = eval.bmi,
                                weightPercentile = eval.weightPercentile,
                                heightPercentile = eval.heightPercentile,
                                bmiPercentile = eval.bmiPercentile,
                                weightZScore = eval.weightZScore,
                                heightZScore = eval.heightZScore,
                                bmiZScore = eval.bmiZScore,
                                weightStatus = eval.weightStatus,
                                heightStatus = eval.heightStatus,
                                bmiStatus = eval.bmiStatus
                            )
                        )
                    }
                }

                if (toUpdate.isNotEmpty() || toDelete.isNotEmpty()) {
                    db.withTransaction {
                        toDelete.forEach { growthRecordDao.delete(it) }
                        if (toUpdate.isNotEmpty()) growthRecordDao.insertAll(toUpdate)
                    }
                }
                prefs.edit { putBoolean(KEY_AR_STANDARDS_MIGRATED, true) }
            } catch (e: Exception) {
                android.util.Log.e("PequeCare", "Error recalculando registros de crecimiento", e)
            }
        }
    }

    // --- MEDICAMENTOS / TRATAMIENTOS ---
    fun addMedication(
        name: String,
        formula: String,
        dosage: String,
        startDate: String = LocalDate.now().toString(),
        startTime: String = "08:00",
        frequencyHours: Int = 8,
        frequencyMinutes: Int = 0,
        durationDays: Int = 7,
        status: String = "ACTIVO",
        notes: String? = null
    ): String {
        val newId = UUID.randomUUID().toString()
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val start = try { LocalDate.parse(startDate) } catch (_: Exception) { LocalDate.now() }
            val end = start.plusDays(durationDays.toLong())

            val med = MedicationTreatmentEntity(
                id = newId,
                childId = profile.id,
                name = name.trim(),
                formula = formula.trim(),
                concentration = "",
                dosage = dosage.trim(),
                unit = "ml",
                purpose = "Tratamiento pediátrico",
                frequencyHours = frequencyHours,
                frequencyMinutes = frequencyMinutes,
                startDate = start.toString(),
                startTime = startTime.trim(),
                endDate = end.toString(),
                durationDays = durationDays,
                status = status.trim(),
                isActive = (status.trim().uppercase() == "ACTIVO"),
                notes = notes?.trim()
            )
            medicationDao.insert(med)
        }
        return newId
    }

    fun updateMedication(
        med: MedicationTreatmentEntity,
        name: String,
        formula: String,
        dosage: String,
        startDate: String = med.startDate,
        startTime: String = med.startTime,
        frequencyHours: Int = med.frequencyHours,
        frequencyMinutes: Int = med.frequencyMinutes,
        durationDays: Int = med.durationDays,
        status: String = med.status,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val start = try { LocalDate.parse(startDate) } catch (_: Exception) { LocalDate.now() }
            val end = start.plusDays(durationDays.toLong())
            val updated = med.copy(
                name = name.trim(),
                formula = formula.trim(),
                dosage = dosage.trim(),
                startDate = start.toString(),
                startTime = startTime.trim(),
                endDate = end.toString(),
                frequencyHours = frequencyHours,
                frequencyMinutes = frequencyMinutes,
                durationDays = durationDays,
                status = status.trim(),
                isActive = (status.trim().uppercase() == "ACTIVO"),
                notes = notes?.trim()
            )
            medicationDao.update(updated)
        }
    }

    fun duplicateMedication(med: MedicationTreatmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val start = LocalDate.now()
            val end = start.plusDays(med.durationDays.toLong())
            val duplicated = med.copy(
                id = UUID.randomUUID().toString(),
                startDate = start.toString(),
                endDate = end.toString(),
                notes = med.notes?.let { "Copia: $it" } ?: "Tratamiento duplicado"
            )
            medicationDao.insert(duplicated)
        }
    }

    fun deleteMedication(med: MedicationTreatmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            medicationDao.delete(med)
            NotificationHelper.cancelReminder(getApplication(), med.id)
        }
    }

    // --- TEMPERATURA / FIEBRE ---
    fun addTemperature(
        celsius: Double,
        symptoms: String,
        medicationGiven: String? = null,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val temp = TemperatureRecordEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = LocalDate.now().toString(),
                time = nowTime,
                celsius = celsius,
                symptoms = symptoms.trim(),
                medicationGiven = medicationGiven?.trim(),
                notes = notes?.trim()
            )
            tempDao.insert(temp)
        }
    }

    fun updateTemperature(
        record: TemperatureRecordEntity,
        celsius: Double,
        symptoms: String,
        medicationGiven: String? = null,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = record.copy(
                celsius = celsius,
                symptoms = symptoms.trim(),
                medicationGiven = medicationGiven?.trim(),
                notes = notes?.trim()
            )
            tempDao.update(updated)
        }
    }

    fun duplicateTemperature(record: TemperatureRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val duplicated = record.copy(
                id = UUID.randomUUID().toString(),
                date = LocalDate.now().toString(),
                time = nowTime,
                notes = record.notes?.let { "Copia: $it" } ?: "Registro duplicado"
            )
            tempDao.insert(duplicated)
        }
    }

    fun deleteTemperature(record: TemperatureRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            tempDao.delete(record)
        }
    }

    // --- TURNOS Y CONSULTAS MÉDICAS ---
    fun addAppointment(
        doctorName: String,
        specialty: String,
        clinic: String,
        reason: String,
        date: String,
        time: String,
        status: String = "pendiente",
        notes: String? = null
    ): String {
        val newId = UUID.randomUUID().toString()
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val appt = MedicalAppointmentEntity(
                id = newId,
                childId = profile.id,
                date = date.trim(),
                time = time.trim(),
                doctorName = doctorName.trim(),
                specialty = specialty.trim(),
                clinic = clinic.trim(),
                reason = reason.trim(),
                status = status.trim(),
                notes = notes?.trim()
            )
            appointmentDao.insert(appt)
        }
        return newId
    }

    fun updateAppointment(
        appointment: MedicalAppointmentEntity,
        doctorName: String,
        specialty: String,
        clinic: String,
        reason: String,
        date: String,
        time: String,
        status: String = appointment.status,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = appointment.copy(
                doctorName = doctorName.trim(),
                specialty = specialty.trim(),
                clinic = clinic.trim(),
                reason = reason.trim(),
                date = date.trim(),
                time = time.trim(),
                status = status.trim(),
                notes = notes?.trim()
            )
            appointmentDao.update(updated)
        }
    }

    fun duplicateAppointment(appointment: MedicalAppointmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val duplicated = appointment.copy(
                id = UUID.randomUUID().toString(),
                date = LocalDate.now().toString(),
                notes = appointment.notes?.let { "Copia: $it" } ?: "Turno duplicado"
            )
            appointmentDao.insert(duplicated)
        }
    }

    fun deleteAppointment(appointment: MedicalAppointmentEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            appointmentDao.delete(appointment)
            NotificationHelper.cancelReminder(getApplication(), appointment.id)
        }
    }

    // --- SUEÑO Y SIESTAS ---
    fun addSleep(
        startTime: String,
        endTime: String,
        type: String,
        quality: String,
        date: String = LocalDate.now().toString(),
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val durationMinutes = calculateDuration(startTime, endTime)
            val sleep = SleepEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = date.trim(),
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                durationMinutes = durationMinutes,
                type = type.trim(),
                quality = quality.trim(),
                notes = notes?.trim()
            )
            sleepDao.insert(sleep)
        }
    }

    fun updateSleep(
        record: SleepEntity,
        startTime: String,
        endTime: String,
        type: String,
        quality: String,
        date: String = record.date,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val durationMinutes = calculateDuration(startTime, endTime)
            val updated = record.copy(
                date = date.trim(),
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                durationMinutes = durationMinutes,
                type = type.trim(),
                quality = quality.trim(),
                notes = notes?.trim()
            )
            sleepDao.update(updated)
        }
    }

    fun duplicateSleep(record: SleepEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val duplicated = record.copy(
                id = UUID.randomUUID().toString(),
                date = LocalDate.now().toString(),
                notes = record.notes?.let { "Copia: $it" } ?: "Registro duplicado"
            )
            sleepDao.insert(duplicated)
        }
    }

    fun deleteSleep(record: SleepEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            sleepDao.delete(record)
        }
    }

    // --- ALIMENTACIÓN / COMIDAS ---
    fun addMeal(
        mealType: String,
        foods: String,
        appetite: String,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val meal = MealEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = LocalDate.now().toString(),
                time = nowTime,
                mealType = mealType,
                foods = foods.trim(),
                waterGlasses = 0,
                appetite = appetite,
                notes = notes
            )
            mealDao.insert(meal)
        }
    }

    fun updateMeal(
        record: MealEntity,
        mealType: String,
        foods: String,
        appetite: String,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = record.copy(
                mealType = mealType,
                foods = foods.trim(),
                appetite = appetite,
                notes = notes
            )
            mealDao.update(updated)
        }
    }

    fun duplicateMeal(record: MealEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val duplicated = record.copy(
                id = UUID.randomUUID().toString(),
                date = LocalDate.now().toString(),
                time = nowTime,
                notes = record.notes?.let { "Copia: $it" } ?: "Registro duplicado"
            )
            mealDao.insert(duplicated)
        }
    }

    fun deleteMeal(record: MealEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            mealDao.delete(record)
        }
    }

    // --- ACTIVIDADES Y DESARROLLO ---
    fun addActivity(
        title: String,
        category: String,
        durationMinutes: Int,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val act = ActivityEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = LocalDate.now().toString(),
                time = nowTime,
                title = title.trim(),
                category = category,
                durationMinutes = durationMinutes,
                notes = notes
            )
            activityDao.insert(act)
        }
    }

    fun updateActivity(
        record: ActivityEntity,
        title: String,
        category: String,
        durationMinutes: Int,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = record.copy(
                title = title.trim(),
                category = category,
                durationMinutes = durationMinutes,
                notes = notes
            )
            activityDao.update(updated)
        }
    }

    fun duplicateActivity(record: ActivityEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val nowTime = LocalTime.now().format(TIME_FORMATTER)
            val duplicated = record.copy(
                id = UUID.randomUUID().toString(),
                date = LocalDate.now().toString(),
                time = nowTime,
                notes = record.notes?.let { "Copia: $it" } ?: "Registro duplicado"
            )
            activityDao.insert(duplicated)
        }
    }

    fun deleteActivity(record: ActivityEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            activityDao.delete(record)
        }
    }

    // --- VACUNAS (CALENDARIO NACIONAL ARGENTINA + ADICIONALES) ---
    fun saveOfficialVaccineDose(
        dose: OfficialVaccineDose,
        status: String,
        appliedDate: String?,
        lotNumber: String,
        healthCenter: String,
        notes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val existing = vaccineDao.getByCatalogKey(profile.id, dose.catalogKey)
            val record = VaccineRecordEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                childId = profile.id,
                catalogKey = dose.catalogKey,
                name = dose.name,
                doseLabel = dose.doseLabel,
                recommendedAgeMonths = dose.recommendedAgeMonths,
                stageLabel = dose.stageLabel,
                protectsAgainst = dose.protectsAgainst,
                status = status,
                appliedDate = if (status == "aplicada") appliedDate?.ifBlank { LocalDate.now().toString() } else null,
                lotNumber = lotNumber.trim(),
                healthCenter = healthCenter.trim(),
                isOptional = dose.isOptionalRegional,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            vaccineDao.upsert(record)
        }
    }

    fun saveCustomVaccine(
        existingRecord: VaccineRecordEntity? = null,
        name: String,
        doseLabel: String,
        appliedDate: String?,
        status: String,
        lotNumber: String,
        healthCenter: String,
        protectsAgainst: String,
        notes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(
                profile.birthDate,
                appliedDate?.ifBlank { LocalDate.now().toString() } ?: LocalDate.now().toString()
            )
            val record = VaccineRecordEntity(
                id = existingRecord?.id ?: UUID.randomUUID().toString(),
                childId = profile.id,
                catalogKey = existingRecord?.catalogKey,
                name = name.trim(),
                doseLabel = doseLabel.trim().ifBlank { "Dosis única" },
                recommendedAgeMonths = existingRecord?.recommendedAgeMonths ?: ageMonths,
                stageLabel = existingRecord?.stageLabel?.ifBlank { "Adicional / Extra" } ?: "Adicional / Extra",
                protectsAgainst = protectsAgainst.trim(),
                status = status,
                appliedDate = if (status == "aplicada") appliedDate?.ifBlank { LocalDate.now().toString() } else null,
                lotNumber = lotNumber.trim(),
                healthCenter = healthCenter.trim(),
                isOptional = existingRecord?.isOptional ?: true,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            vaccineDao.upsert(record)
        }
    }

    fun deleteVaccineRecord(record: VaccineRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            vaccineDao.delete(record)
        }
    }

    // --- SEGUIMIENTO DE BEBÉ (0-2 AÑOS): LACTANCIA, FÓRMULA Y LECHES ---
    fun addBabyFeeding(
        feedingType: String,
        date: String = LocalDate.now().toString(),
        time: String = LocalTime.now().format(TIME_FORMATTER),
        breastSide: String? = null,
        leftDurationMinutes: Int = 0,
        rightDurationMinutes: Int = 0,
        totalDurationMinutes: Int = 0,
        amountMl: Int? = null,
        formulaBrand: String = "",
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val computedTotal = if (totalDurationMinutes > 0) totalDurationMinutes else (leftDurationMinutes + rightDurationMinutes)
            val record = BabyFeedingEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = date,
                time = time,
                feedingType = feedingType,
                breastSide = breastSide,
                leftDurationMinutes = leftDurationMinutes,
                rightDurationMinutes = rightDurationMinutes,
                totalDurationMinutes = computedTotal,
                amountMl = amountMl,
                formulaBrand = formulaBrand.trim(),
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            babyFeedingDao.insert(record)
        }
    }

    fun updateBabyFeeding(
        record: BabyFeedingEntity,
        feedingType: String,
        date: String,
        time: String,
        breastSide: String?,
        leftDurationMinutes: Int,
        rightDurationMinutes: Int,
        totalDurationMinutes: Int,
        amountMl: Int?,
        formulaBrand: String,
        notes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val computedTotal = if (totalDurationMinutes > 0) totalDurationMinutes else (leftDurationMinutes + rightDurationMinutes)
            val updated = record.copy(
                date = date,
                time = time,
                feedingType = feedingType,
                breastSide = breastSide,
                leftDurationMinutes = leftDurationMinutes,
                rightDurationMinutes = rightDurationMinutes,
                totalDurationMinutes = computedTotal,
                amountMl = amountMl,
                formulaBrand = formulaBrand.trim(),
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            babyFeedingDao.update(updated)
        }
    }

    fun deleteBabyFeeding(record: BabyFeedingEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            babyFeedingDao.delete(record)
        }
    }

    // --- EXTRACCIÓN Y BANCO DE LECHE MATERNA ---
    fun addMilkExtraction(
        date: String = LocalDate.now().toString(),
        time: String = LocalTime.now().format(TIME_FORMATTER),
        side: String,
        leftAmountMl: Int,
        rightAmountMl: Int,
        durationMinutes: Int,
        storageLocation: String,
        status: String = if (storageLocation == "consumida") "consumida" else "almacenada",
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val totalMl = leftAmountMl + rightAmountMl
            val expiration = BabyCareGuidelines.calculateMilkExpiration(date, time, storageLocation)
            val record = MilkExtractionEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = date,
                time = time,
                side = side,
                leftAmountMl = leftAmountMl,
                rightAmountMl = rightAmountMl,
                totalAmountMl = totalMl,
                durationMinutes = durationMinutes,
                storageLocation = storageLocation,
                expirationDate = expiration,
                status = status,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            milkExtractionDao.insert(record)
        }
    }

    fun updateMilkExtraction(
        record: MilkExtractionEntity,
        date: String,
        time: String,
        side: String,
        leftAmountMl: Int,
        rightAmountMl: Int,
        durationMinutes: Int,
        storageLocation: String,
        status: String,
        notes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val totalMl = leftAmountMl + rightAmountMl
            val expiration = BabyCareGuidelines.calculateMilkExpiration(date, time, storageLocation)
            val updated = record.copy(
                date = date,
                time = time,
                side = side,
                leftAmountMl = leftAmountMl,
                rightAmountMl = rightAmountMl,
                totalAmountMl = totalMl,
                durationMinutes = durationMinutes,
                storageLocation = storageLocation,
                expirationDate = expiration,
                status = status,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            milkExtractionDao.update(updated)
        }
    }

    fun markMilkExtractionStatus(record: MilkExtractionEntity, newStatus: String) {
        viewModelScope.launch(Dispatchers.IO) {
            milkExtractionDao.update(record.copy(status = newStatus))
        }
    }

    fun deleteMilkExtraction(record: MilkExtractionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            milkExtractionDao.delete(record)
        }
    }

    // --- PAÑALES Y CUIDADOS DEL RECIÉN NACIDO / BEBÉ ---
    fun addDiaperCare(
        recordCategory: String,
        date: String = LocalDate.now().toString(),
        time: String = LocalTime.now().format(TIME_FORMATTER),
        diaperType: String = "",
        stoolColor: String = "",
        stoolConsistency: String = "",
        rashPresent: Boolean = false,
        careSubtype: String = "",
        durationMinutes: Int = 0,
        notes: String? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = childProfile.value ?: return@launch
            val record = DiaperCareEntity(
                id = UUID.randomUUID().toString(),
                childId = profile.id,
                date = date,
                time = time,
                recordCategory = recordCategory,
                diaperType = diaperType,
                stoolColor = stoolColor,
                stoolConsistency = stoolConsistency,
                rashPresent = rashPresent,
                careSubtype = careSubtype,
                durationMinutes = durationMinutes,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            diaperCareDao.insert(record)
        }
    }

    fun updateDiaperCare(
        record: DiaperCareEntity,
        recordCategory: String,
        date: String,
        time: String,
        diaperType: String,
        stoolColor: String,
        stoolConsistency: String,
        rashPresent: Boolean,
        careSubtype: String,
        durationMinutes: Int,
        notes: String?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = record.copy(
                date = date,
                time = time,
                recordCategory = recordCategory,
                diaperType = diaperType,
                stoolColor = stoolColor,
                stoolConsistency = stoolConsistency,
                rashPresent = rashPresent,
                careSubtype = careSubtype,
                durationMinutes = durationMinutes,
                notes = notes?.trim()?.takeIf { it.isNotBlank() }
            )
            diaperCareDao.update(updated)
        }
    }

    fun deleteDiaperCare(record: DiaperCareEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            diaperCareDao.delete(record)
        }
    }

    private fun calculateDuration(start: String, end: String): Int {
        return try {
            val t1 = LocalTime.parse(start)
            val t2 = LocalTime.parse(end)
            var min = Duration.between(t1, t2).toMinutes().toInt()
            if (min < 0) min += 24 * 60
            min
        } catch (_: Exception) {
            60
        }
    }
}
