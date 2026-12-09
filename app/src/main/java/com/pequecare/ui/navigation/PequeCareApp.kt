package com.pequecare.ui.navigation

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.pequecare.MainActivity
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
import com.pequecare.data.remote.google.DriveBackupItem
import com.pequecare.service.SleepTrackerService
import com.pequecare.ui.PequeCareViewModel
import com.pequecare.ui.auth.WelcomeAuthScreen
import com.pequecare.ui.baby.AddBabyFeedingDialog
import com.pequecare.ui.baby.AddDiaperCareDialog
import com.pequecare.ui.baby.AddMilkExtractionDialog
import com.pequecare.ui.baby.BabyCareScreen
import com.pequecare.ui.dashboard.DashboardScreen
import com.pequecare.ui.dialogs.AddActivityDialog
import com.pequecare.ui.dialogs.AddAppointmentDialog
import com.pequecare.ui.dialogs.AddGrowthDialog
import com.pequecare.ui.dialogs.AddMealDialog
import com.pequecare.ui.dialogs.AddMedicationDialog
import com.pequecare.ui.dialogs.AddSleepDialog
import com.pequecare.ui.dialogs.AddTemperatureDialog
import com.pequecare.ui.dialogs.RegisterChildDialog
import com.pequecare.ui.growth.GrowthScreen
import com.pequecare.ui.health.HealthScreen
import com.pequecare.ui.health.VaccinesScreen
import com.pequecare.ui.report.ReportExportComponent
import com.pequecare.ui.routine.RoutineScreen
import com.pequecare.ui.settings.SettingsScreen
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.PastelLavender
import com.pequecare.ui.theme.PequeCareTheme
import com.pequecare.ui.update.AppUpdateDialog
import com.pequecare.util.AppUpdateState
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.CalendarHelper
import com.pequecare.util.NotificationHelper
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class NavigationTab(val title: String, val icon: ImageVector) {
    RESUMEN("Resumen", Icons.Rounded.Home),
    CRECIMIENTO("Desarrollo", Icons.Rounded.Straighten),
    SALUD("Salud", Icons.Rounded.MedicalServices),
    RUTINA("Rutina", Icons.Rounded.Schedule),
    INFORMES("Informes", Icons.Rounded.Assessment)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PequeCareApp(
    viewModel: PequeCareViewModel
) {
    val context = LocalContext.current
    val profile by viewModel.childProfile.collectAsState()
    val allProfiles by viewModel.allProfiles.collectAsState()
    val growthRecords by viewModel.growthRecords.collectAsState()
    val latestGrowth by viewModel.latestGrowth.collectAsState()
    val activeMedications by viewModel.activeMedications.collectAsState()
    val appointments by viewModel.appointments.collectAsState()
    val temperatures by viewModel.temperatures.collectAsState()
    val sleepRecords by viewModel.sleepRecords.collectAsState()
    val mealRecords by viewModel.mealRecords.collectAsState()
    val activityRecords by viewModel.activityRecords.collectAsState()
    val vaccineRecords by viewModel.vaccineRecords.collectAsState()
    val babyFeedings by viewModel.babyFeedings.collectAsState()
    val milkExtractions by viewModel.milkExtractions.collectAsState()
    val diaperCareRecords by viewModel.diaperCareRecords.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()
    val activeSleepState by SleepTrackerService.sleepState.collectAsState()
    val isBabyModeActive = profile?.isBabyTrackingEnabled == true

    val authMode by viewModel.authMode.collectAsState()
    val googleUserEmail by viewModel.googleUserEmail.collectAsState()
    val googleUserName by viewModel.googleUserName.collectAsState()
    val backupFrequency by viewModel.backupFrequency.collectAsState()
    val lastBackupDate by viewModel.lastBackupDate.collectAsState()
    val isBackupLoading by viewModel.isBackupLoading.collectAsState()
    val backupMessage by viewModel.backupStateMessage.collectAsState()
    val hasCustomBackupPassphrase by viewModel.hasCustomBackupPassphrase.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()
    val updateToastMessage by viewModel.updateToastMessage.collectAsState()

    var driveBackupItems by remember { mutableStateOf<List<DriveBackupItem>?>(null) }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            if (account != null) {
                viewModel.setAuthModeGoogle(
                    account = account,
                    onBackupsFoundOnEmptyDevice = { items ->
                        driveBackupItems = items
                    }
                )
                Toast.makeText(context, "Sesión iniciada: ${account.email}", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo iniciar sesión con Google: ${e.localizedMessage ?: "Cancelado"}", Toast.LENGTH_LONG).show()
        }
    }

    fun launchGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(DriveScopes.DRIVE_APPDATA))
            .build()
        val client = GoogleSignIn.getClient(context, gso)
        googleSignInLauncher.launch(client.signInIntent)
    }

    LaunchedEffect(backupMessage) {
        if (!backupMessage.isNullOrBlank()) {
            Toast.makeText(context, backupMessage, Toast.LENGTH_LONG).show()
            viewModel.clearBackupMessage()
        }
    }

    LaunchedEffect(updateToastMessage) {
        if (!updateToastMessage.isNullOrBlank()) {
            Toast.makeText(context, updateToastMessage, Toast.LENGTH_LONG).show()
            viewModel.clearUpdateToastMessage()
        }
    }

    var selectedTab by remember { mutableStateOf(NavigationTab.RESUMEN) }
    var healthSubTab by remember { mutableIntStateOf(0) } // 0 = Clínico, 1 = Vacunas (AR)
    var routineSubTab by remember(profile?.id, isBabyModeActive) {
        mutableIntStateOf(if (isBabyModeActive) 0 else 1) // 0 = Bebé (0-2a), 1 = Rutina
    }
    var activeDialog by remember { mutableStateOf<String?>(null) }
    var editingChildProfile by remember { mutableStateOf<ChildProfileEntity?>(null) }
    var showBackupSelectionDialog by remember { mutableStateOf(false) }
    var pendingPassphraseRestoreItem by remember { mutableStateOf<DriveBackupItem?>(null) }
    var editingGrowthRecord by remember { mutableStateOf<GrowthRecordEntity?>(null) }
    var editingMedication by remember { mutableStateOf<MedicationTreatmentEntity?>(null) }
    var editingAppointment by remember { mutableStateOf<MedicalAppointmentEntity?>(null) }
    var editingTemperature by remember { mutableStateOf<TemperatureRecordEntity?>(null) }
    var editingSleep by remember { mutableStateOf<SleepEntity?>(null) }
    var editingMeal by remember { mutableStateOf<MealEntity?>(null) }
    var editingActivity by remember { mutableStateOf<ActivityEntity?>(null) }
    var editingBabyFeeding by remember { mutableStateOf<BabyFeedingEntity?>(null) }
    var defaultBabyFeedingType by remember { mutableStateOf("lactancia") }
    var editingMilkExtraction by remember { mutableStateOf<MilkExtractionEntity?>(null) }
    var editingDiaperCare by remember { mutableStateOf<DiaperCareEntity?>(null) }
    var defaultDiaperCategory by remember { mutableStateOf("panal") }
    var showSettingsSheet by remember { mutableStateOf(false) }

    fun checkProfileAndOpen(dialogType: String) {
        if (profile == null) {
            Toast.makeText(context, "Primero debes registrar al niño/a", Toast.LENGTH_SHORT).show()
            editingChildProfile = null
            activeDialog = "child_profile"
        } else {
            activeDialog = dialogType
        }
    }

    fun triggerDriveRestore(item: DriveBackupItem, passphrase: String? = null) {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return
        viewModel.restoreDriveBackupItem(
            account = account,
            item = item,
            customPassphrase = passphrase,
            onPassphraseRequired = {
                pendingPassphraseRestoreItem = item
            },
            onCompleted = { success, msg, _ ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                if (success) {
                    showSettingsSheet = false
                }
            }
        )
    }

    PequeCareTheme(darkTheme = isDarkTheme) {
        if (authMode == "UNSET") {
            WelcomeAuthScreen(
                onSignInWithGoogle = { launchGoogleSignIn() },
                onContinueAsGuest = {
                    viewModel.setAuthModeGuest()
                    if (profile == null) {
                        activeDialog = "child_profile"
                    }
                }
            )
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChildCare,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "PequeCare",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (profile != null) {
                                        val pillTint = if (profile?.gender == "male") IndigoPrimary else RosePrimary
                                        Surface(
                                            color = pillTint.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, pillTint.copy(alpha = 0.25f))
                                        ) {
                                            Text(
                                                text = profile?.name ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = pillTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                IconButton(onClick = { showSettingsSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Ajustes",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
                    }
                },
                bottomBar = {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.8.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            NavigationTab.entries.forEach { tab ->
                                val isSelected = selectedTab == tab
                                val displayTitle = if (tab == NavigationTab.RUTINA && isBabyModeActive) "Bebé" else tab.title
                                val displayIcon = if (tab == NavigationTab.RUTINA && isBabyModeActive) Icons.Rounded.ChildFriendly else tab.icon
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = tab },
                                    icon = { Icon(imageVector = displayIcon, contentDescription = displayTitle) },
                                    label = {
                                        Text(
                                            text = displayTitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Banner persistente del cronómetro de sueño activo
                    if (activeSleepState.isRunning) {
                        var bannerElapsedSec by remember {
                            mutableLongStateOf(activeSleepState.currentElapsedSeconds())
                        }
                        LaunchedEffect(
                            activeSleepState.isRunning,
                            activeSleepState.isPaused,
                            activeSleepState.startEpochMs,
                            activeSleepState.accumulatedSeconds
                        ) {
                            bannerElapsedSec = activeSleepState.currentElapsedSeconds()
                            if (activeSleepState.isRunning && !activeSleepState.isPaused) {
                                while (true) {
                                    bannerElapsedSec = activeSleepState.currentElapsedSeconds()
                                    delay(1000L)
                                }
                            }
                        }
                        val bh = bannerElapsedSec / 3600
                        val bm = (bannerElapsedSec % 3600) / 60
                        val bs = bannerElapsedSec % 60
                        val bannerTimerText = String.format(Locale.US, "%02d:%02d:%02d", bh, bm, bs)

                        Surface(
                            onClick = {
                                editingSleep = null
                                activeDialog = "sleep"
                            },
                            color = PastelLavender.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PastelLavender.copy(alpha = 0.28f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PastelLavender.copy(alpha = 0.2f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bedtime,
                                            contentDescription = null,
                                            tint = PastelLavender,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (activeSleepState.isPaused) {
                                            "En pausa • $bannerTimerText"
                                        } else {
                                            "Durmiendo • $bannerTimerText"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Inicio ${activeSleepState.startTimeStr} hs • Toca para ver",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (activeSleepState.isPaused) {
                                            SleepTrackerService.resumeTracking(context)
                                        } else {
                                            SleepTrackerService.pauseTracking(context)
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeSleepState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (activeSleepState.isPaused) "Reanudar" else "Pausar",
                                        tint = PastelLavender
                                    )
                                }

                                Surface(
                                    onClick = {
                                        val stopped = SleepTrackerService.stopAndClearTracking(context)
                                        val nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
                                        viewModel.addSleep(
                                            startTime = stopped.startTimeStr.ifBlank { nowTime },
                                            endTime = nowTime,
                                            type = stopped.type.ifBlank { "siesta" },
                                            quality = stopped.quality.ifBlank { "tranquilo" },
                                            date = stopped.startDate.ifBlank { LocalDate.now().toString() },
                                            notes = stopped.notes.ifBlank { null }
                                        )
                                        Toast.makeText(context, "Sueño guardado", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = RosePrimary.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = "Guardar sueño",
                                            tint = RosePrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Guardar",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RosePrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content"
                        ) { currentTab ->
                            when (currentTab) {
                                NavigationTab.RESUMEN -> DashboardScreen(
                                    profile = profile,
                                    allProfiles = allProfiles,
                                    latestGrowth = latestGrowth,
                                    activeMedications = activeMedications,
                                    vaccineRecords = vaccineRecords,
                                    babyFeedings = babyFeedings,
                                    milkExtractions = milkExtractions,
                                    diaperCareRecords = diaperCareRecords,
                                    onAddRecordClick = { type -> checkProfileAndOpen(type) },
                                    onOpenVaccinesClick = {
                                        healthSubTab = 1
                                        selectedTab = NavigationTab.SALUD
                                    },
                                    onOpenBabyCareClick = {
                                        routineSubTab = 0
                                        selectedTab = NavigationTab.RUTINA
                                    },
                                    onQuickBabyAction = { action ->
                                        when (action) {
                                            "lactancia", "formula" -> {
                                                editingBabyFeeding = null
                                                defaultBabyFeedingType = action
                                                checkProfileAndOpen("baby_feeding")
                                            }
                                            "extraction" -> {
                                                editingMilkExtraction = null
                                                checkProfileAndOpen("milk_extraction")
                                            }
                                            "diaper" -> {
                                                editingDiaperCare = null
                                                defaultDiaperCategory = "panal"
                                                checkProfileAndOpen("diaper_care")
                                            }
                                        }
                                    },
                                    onSelectChild = { childId -> viewModel.selectChild(childId) },
                                    onAddChildClick = {
                                        editingChildProfile = null
                                        activeDialog = "child_profile"
                                    },
                                    onEditChildClick = { child ->
                                        editingChildProfile = child
                                        activeDialog = "child_profile"
                                    },
                                    onCloneChildClick = { child ->
                                        viewModel.cloneChildProfile(child)
                                        Toast.makeText(context, "Perfil de ${child.name} clonado para gemelo/a", Toast.LENGTH_SHORT).show()
                                    },
                                    onDeleteChildClick = { child ->
                                        viewModel.deleteChildProfile(child)
                                        Toast.makeText(context, "Perfil de ${child.name} eliminado", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                NavigationTab.CRECIMIENTO -> GrowthScreen(
                                    growthRecords = growthRecords,
                                    childGender = profile?.gender ?: "female",
                                    onAddRecordClick = {
                                        editingGrowthRecord = null
                                        checkProfileAndOpen("growth")
                                    },
                                    onEditRecordClick = { record ->
                                        editingGrowthRecord = record
                                        activeDialog = "growth"
                                    },
                                    onDuplicateRecordClick = { record ->
                                        viewModel.duplicateGrowthRecord(record)
                                        Toast.makeText(context, "Control duplicado para hoy", Toast.LENGTH_SHORT).show()
                                    },
                                    onDeleteRecordClick = { record ->
                                        viewModel.deleteGrowthRecord(record)
                                        Toast.makeText(context, "Control eliminado", Toast.LENGTH_SHORT).show()
                                    }
                                )
                                NavigationTab.SALUD -> Column(modifier = Modifier.fillMaxSize()) {
                                    PequeSubTabSwitcher(
                                        selectedIndex = healthSubTab,
                                        firstLabel = "Clínico",
                                        firstIcon = Icons.Rounded.MedicalServices,
                                        secondLabel = "Vacunas (AR)",
                                        secondIcon = Icons.Rounded.Vaccines,
                                        onSelect = { healthSubTab = it }
                                    )
                                    if (healthSubTab == 0) {
                                        HealthScreen(
                                            treatments = activeMedications,
                                            appointments = appointments,
                                            temperatures = temperatures,
                                            onAddMedicationClick = {
                                                editingMedication = null
                                                checkProfileAndOpen("medication")
                                            },
                                            onEditMedicationClick = { med ->
                                                editingMedication = med
                                                activeDialog = "medication"
                                            },
                                            onDuplicateMedicationClick = { med ->
                                                viewModel.duplicateMedication(med)
                                                Toast.makeText(context, "Tratamiento duplicado", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteMedicationClick = { med ->
                                                NotificationHelper.cancelReminder(context, med.id)
                                                viewModel.deleteMedication(med)
                                                Toast.makeText(context, "Tratamiento eliminado y recordatorios cancelados", Toast.LENGTH_SHORT).show()
                                            },
                                            onAddAppointmentClick = {
                                                editingAppointment = null
                                                checkProfileAndOpen("appointment")
                                            },
                                            onEditAppointmentClick = { appt ->
                                                editingAppointment = appt
                                                activeDialog = "appointment"
                                            },
                                            onDuplicateAppointmentClick = { appt ->
                                                viewModel.duplicateAppointment(appt)
                                                Toast.makeText(context, "Turno duplicado", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteAppointmentClick = { appt ->
                                                NotificationHelper.cancelReminder(context, appt.id)
                                                viewModel.deleteAppointment(appt)
                                                Toast.makeText(context, "Turno eliminado y alertas canceladas", Toast.LENGTH_SHORT).show()
                                            },
                                            onAddTemperatureClick = {
                                                editingTemperature = null
                                                checkProfileAndOpen("temperature")
                                            },
                                            onEditTemperatureClick = { temp ->
                                                editingTemperature = temp
                                                activeDialog = "temperature"
                                            },
                                            onDuplicateTemperatureClick = { temp ->
                                                viewModel.duplicateTemperature(temp)
                                                Toast.makeText(context, "Temperatura duplicada", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteTemperatureClick = { temp ->
                                                viewModel.deleteTemperature(temp)
                                                Toast.makeText(context, "Temperatura eliminada", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        VaccinesScreen(
                                            profile = profile,
                                            vaccineRecords = vaccineRecords,
                                            onSaveOfficialDose = { dose, status, appliedDate, lotNumber, healthCenter, notes ->
                                                viewModel.saveOfficialVaccineDose(
                                                    dose = dose,
                                                    status = status,
                                                    appliedDate = appliedDate,
                                                    lotNumber = lotNumber,
                                                    healthCenter = healthCenter,
                                                    notes = notes
                                                )
                                                Toast.makeText(context, "Vacuna ${dose.name} actualizada", Toast.LENGTH_SHORT).show()
                                            },
                                            onSaveCustomVaccine = { existing, name, doseLabel, appliedDate, status, lotNumber, healthCenter, protectsAgainst, notes ->
                                                viewModel.saveCustomVaccine(
                                                    existingRecord = existing,
                                                    name = name,
                                                    doseLabel = doseLabel,
                                                    appliedDate = appliedDate,
                                                    status = status,
                                                    lotNumber = lotNumber,
                                                    healthCenter = healthCenter,
                                                    protectsAgainst = protectsAgainst,
                                                    notes = notes
                                                )
                                                Toast.makeText(context, "Vacuna $name guardada", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteVaccineRecord = { rec ->
                                                viewModel.deleteVaccineRecord(rec)
                                                Toast.makeText(context, "Registro de vacuna eliminado", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                NavigationTab.RUTINA -> {
                                    if (isBabyModeActive) {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            PequeSubTabSwitcher(
                                                selectedIndex = routineSubTab,
                                                firstLabel = "Bebé (0–2a)",
                                                firstIcon = Icons.Rounded.ChildFriendly,
                                                secondLabel = "Rutina",
                                                secondIcon = Icons.Rounded.Schedule,
                                                onSelect = { routineSubTab = it }
                                            )
                                            if (routineSubTab == 0) {
                                                BabyCareScreen(
                                                    profile = profile,
                                                    feedings = babyFeedings,
                                                    extractions = milkExtractions,
                                                    diaperCareRecords = diaperCareRecords,
                                                    onAddFeedingClick = { defaultType ->
                                                        editingBabyFeeding = null
                                                        defaultBabyFeedingType = defaultType
                                                        checkProfileAndOpen("baby_feeding")
                                                    },
                                                    onEditFeedingClick = { feeding ->
                                                        editingBabyFeeding = feeding
                                                        defaultBabyFeedingType = feeding.feedingType
                                                        activeDialog = "baby_feeding"
                                                    },
                                                    onDeleteFeedingClick = { feeding ->
                                                        viewModel.deleteBabyFeeding(feeding)
                                                        Toast.makeText(context, "Toma eliminada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onAddExtractionClick = {
                                                        editingMilkExtraction = null
                                                        checkProfileAndOpen("milk_extraction")
                                                    },
                                                    onEditExtractionClick = { ext ->
                                                        editingMilkExtraction = ext
                                                        activeDialog = "milk_extraction"
                                                    },
                                                    onMarkExtractionConsumed = { ext ->
                                                        viewModel.markMilkExtractionStatus(ext, "consumida")
                                                        Toast.makeText(context, "Lote marcado como consumido", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onDeleteExtractionClick = { ext ->
                                                        viewModel.deleteMilkExtraction(ext)
                                                        Toast.makeText(context, "Extracción eliminada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onAddDiaperCareClick = { category ->
                                                        editingDiaperCare = null
                                                        defaultDiaperCategory = category
                                                        checkProfileAndOpen("diaper_care")
                                                    },
                                                    onEditDiaperCareClick = { rec ->
                                                        editingDiaperCare = rec
                                                        defaultDiaperCategory = rec.recordCategory
                                                        activeDialog = "diaper_care"
                                                    },
                                                    onDeleteDiaperCareClick = { rec ->
                                                        viewModel.deleteDiaperCare(rec)
                                                        Toast.makeText(context, "Registro eliminado", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            } else {
                                                RoutineScreen(
                                                    sleepRecords = sleepRecords,
                                                    mealRecords = mealRecords,
                                                    activityRecords = activityRecords,
                                                    onAddSleepClick = {
                                                        editingSleep = null
                                                        checkProfileAndOpen("sleep")
                                                    },
                                                    onEditSleepClick = { sleep ->
                                                        editingSleep = sleep
                                                        activeDialog = "sleep"
                                                    },
                                                    onDuplicateSleepClick = { sleep ->
                                                        viewModel.duplicateSleep(sleep)
                                                        Toast.makeText(context, "Registro de sueño duplicado", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onDeleteSleepClick = { sleep ->
                                                        viewModel.deleteSleep(sleep)
                                                        Toast.makeText(context, "Registro de sueño eliminado", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onAddMealClick = {
                                                        editingMeal = null
                                                        checkProfileAndOpen("meal")
                                                    },
                                                    onEditMealClick = { meal ->
                                                        editingMeal = meal
                                                        activeDialog = "meal"
                                                    },
                                                    onDuplicateMealClick = { meal ->
                                                        viewModel.duplicateMeal(meal)
                                                        Toast.makeText(context, "Comida duplicada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onDeleteMealClick = { meal ->
                                                        viewModel.deleteMeal(meal)
                                                        Toast.makeText(context, "Comida eliminada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onAddActivityClick = {
                                                        editingActivity = null
                                                        checkProfileAndOpen("activity")
                                                    },
                                                    onEditActivityClick = { act ->
                                                        editingActivity = act
                                                        activeDialog = "activity"
                                                    },
                                                    onDuplicateActivityClick = { act ->
                                                        viewModel.duplicateActivity(act)
                                                        Toast.makeText(context, "Actividad duplicada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onDeleteActivityClick = { act ->
                                                        viewModel.deleteActivity(act)
                                                        Toast.makeText(context, "Actividad eliminada", Toast.LENGTH_SHORT).show()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    } else {
                                        // Para niños mayores (o cuando el modo bebé está desactivado), cero opciones de bebé
                                        RoutineScreen(
                                            sleepRecords = sleepRecords,
                                            mealRecords = mealRecords,
                                            activityRecords = activityRecords,
                                            onAddSleepClick = {
                                                editingSleep = null
                                                checkProfileAndOpen("sleep")
                                            },
                                            onEditSleepClick = { sleep ->
                                                editingSleep = sleep
                                                activeDialog = "sleep"
                                            },
                                            onDuplicateSleepClick = { sleep ->
                                                viewModel.duplicateSleep(sleep)
                                                Toast.makeText(context, "Registro de sueño duplicado", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteSleepClick = { sleep ->
                                                viewModel.deleteSleep(sleep)
                                                Toast.makeText(context, "Registro de sueño eliminado", Toast.LENGTH_SHORT).show()
                                            },
                                            onAddMealClick = {
                                                editingMeal = null
                                                checkProfileAndOpen("meal")
                                            },
                                            onEditMealClick = { meal ->
                                                editingMeal = meal
                                                activeDialog = "meal"
                                            },
                                            onDuplicateMealClick = { meal ->
                                                viewModel.duplicateMeal(meal)
                                                Toast.makeText(context, "Comida duplicada", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteMealClick = { meal ->
                                                viewModel.deleteMeal(meal)
                                                Toast.makeText(context, "Comida eliminada", Toast.LENGTH_SHORT).show()
                                            },
                                            onAddActivityClick = {
                                                editingActivity = null
                                                checkProfileAndOpen("activity")
                                            },
                                            onEditActivityClick = { act ->
                                                editingActivity = act
                                                activeDialog = "activity"
                                            },
                                            onDuplicateActivityClick = { act ->
                                                viewModel.duplicateActivity(act)
                                                Toast.makeText(context, "Actividad duplicada", Toast.LENGTH_SHORT).show()
                                            },
                                            onDeleteActivityClick = { act ->
                                                viewModel.deleteActivity(act)
                                                Toast.makeText(context, "Actividad eliminada", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                                NavigationTab.INFORMES -> ReportExportComponent(
                                    profile = profile,
                                    allGrowthRecords = growthRecords,
                                    allAppointments = appointments,
                                    allTemperatures = temperatures,
                                    allTreatments = activeMedications,
                                    allVaccines = vaccineRecords
                                )
                            }
                        }
                    }
                }
            }

            // BottomSheet Modal de Ajustes
            if (showSettingsSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showSettingsSheet = false },
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    SettingsScreen(
                        profile = profile,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = { viewModel.toggleDarkTheme() },
                        onEditProfileClick = {
                            showSettingsSheet = false
                            editingChildProfile = profile
                            activeDialog = "child_profile"
                        },
                        onToggleBabyTracking = { enabled ->
                            viewModel.setBabyTrackingForActiveChild(enabled)
                            Toast.makeText(
                                context,
                                if (enabled) "Seguimiento de Bebé (0–2 años) activado"
                                else "Seguimiento de Bebé ocultado",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onOpenReportsClick = {
                            showSettingsSheet = false
                            selectedTab = NavigationTab.INFORMES
                        },
                        googleUserEmail = googleUserEmail,
                        googleUserName = googleUserName,
                        backupFrequency = backupFrequency,
                        lastBackupDate = lastBackupDate,
                        isBackupLoading = isBackupLoading,
                        hasCustomBackupPassphrase = hasCustomBackupPassphrase,
                        onSaveCustomPassphrase = { pass -> viewModel.saveCustomBackupPassphrase(pass) },
                        onClearCustomPassphrase = { viewModel.clearCustomBackupPassphrase() },
                        onSignInGoogleClick = { launchGoogleSignIn() },
                        onSignOutGoogleClick = {
                            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).build()
                            val client = GoogleSignIn.getClient(context, gso)
                            client.signOut().addOnCompleteListener {
                                viewModel.logoutGoogle()
                                Toast.makeText(context, "Sesión de Google cerrada", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onBackupNowClick = {
                            val account = GoogleSignIn.getLastSignedInAccount(context)
                            if (account != null) {
                                if (allProfiles.isEmpty()) {
                                    Toast.makeText(context, "No hay ningún peque registrado para respaldar", Toast.LENGTH_SHORT).show()
                                } else {
                                    showBackupSelectionDialog = true
                                }
                            } else {
                                launchGoogleSignIn()
                            }
                        },
                        onRestoreBackupClick = {
                            val account = GoogleSignIn.getLastSignedInAccount(context)
                            if (account != null) {
                                viewModel.listDriveBackups(account) { items ->
                                    if (items.isEmpty()) {
                                        Toast.makeText(context, "No se encontraron copias de seguridad en Google Drive", Toast.LENGTH_LONG).show()
                                    } else {
                                        driveBackupItems = items
                                    }
                                }
                            } else {
                                launchGoogleSignIn()
                            }
                        },
                        onUpdateBackupFrequency = { freq ->
                            viewModel.updateBackupFrequency(freq)
                        },
                        updateState = updateState,
                        onCheckUpdatesClick = {
                            when (updateState) {
                                is AppUpdateState.UpdateAvailable,
                                is AppUpdateState.ReadyToInstall,
                                is AppUpdateState.Downloading -> {
                                    showSettingsSheet = false
                                    viewModel.openUpdateDialog()
                                }
                                else -> viewModel.checkForAppUpdates(silent = false)
                            }
                        }
                    )
                }
            }

            // Diálogos modales interactivos
            when (activeDialog) {
                "child_profile" -> {
                    RegisterChildDialog(
                        initialProfile = editingChildProfile,
                        onDismissRequest = {
                            activeDialog = null
                            editingChildProfile = null
                        },
                        onConfirm = { name, lastName, birthDate, gender, bloodType, allergies, pediatrician, phone, clinic, isBabyTrackingEnabled ->
                            val isNew = editingChildProfile == null
                            viewModel.saveChildProfile(
                                childId = editingChildProfile?.id,
                                name = name,
                                lastName = lastName,
                                birthDate = birthDate,
                                gender = gender,
                                bloodType = bloodType,
                                allergies = allergies,
                                pediatricianName = pediatrician,
                                pediatricianPhone = phone,
                                clinicName = clinic,
                                isBabyTrackingEnabled = isBabyTrackingEnabled
                            )
                            activeDialog = null
                            editingChildProfile = null
                            val msg = if (isNew && isBabyTrackingEnabled) {
                                "Perfil de $name guardado • Modo Bebé (0–2 años) activado"
                            } else {
                                "Perfil de $name guardado"
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
                "growth" -> {
                    AddGrowthDialog(
                        initialRecord = editingGrowthRecord,
                        onDismissRequest = {
                            editingGrowthRecord = null
                            activeDialog = null
                        },
                        onConfirm = { weightKg, heightCm, date, notes ->
                            if (editingGrowthRecord != null) {
                                viewModel.updateGrowthRecord(
                                    record = editingGrowthRecord!!,
                                    weightKg = weightKg,
                                    heightCm = heightCm,
                                    date = date,
                                    notes = notes
                                )
                                Toast.makeText(context, "Control de crecimiento actualizado", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addGrowthRecord(
                                    weightKg = weightKg,
                                    heightCm = heightCm,
                                    date = date,
                                    notes = notes
                                )
                                Toast.makeText(context, "Control de crecimiento registrado", Toast.LENGTH_SHORT).show()
                            }
                            editingGrowthRecord = null
                            activeDialog = null
                        }
                    )
                }
                "medication" -> {
                    AddMedicationDialog(
                        initialRecord = editingMedication,
                        onDismissRequest = {
                            editingMedication = null
                            activeDialog = null
                        },
                        onConfirm = { name, formula, dosage, startDate, startTime, freqH, freqM, dur, status, notifyMed, notes ->
                            if (editingMedication != null) {
                                viewModel.updateMedication(
                                    med = editingMedication!!,
                                    name = name,
                                    formula = formula,
                                    dosage = dosage,
                                    startDate = startDate,
                                    startTime = startTime,
                                    frequencyHours = freqH,
                                    frequencyMinutes = freqM,
                                    durationDays = dur,
                                    status = status,
                                    notes = notes
                                )
                                if (status == "ACTIVO" && notifyMed) {
                                    val d = try { LocalDate.parse(startDate) } catch (_: Exception) { LocalDate.now() }
                                    val t = try { LocalTime.parse(startTime) } catch (_: Exception) { LocalTime.of(8, 0) }
                                    val startMillis = LocalDateTime.of(d, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    val intervalMillis = ((freqH * 60L) + freqM) * 60L * 1000L
                                    NotificationHelper.scheduleMedicationNotification(
                                        context = context,
                                        medicationId = editingMedication!!.id,
                                        medName = name,
                                        dosage = dosage,
                                        startEpochMillis = startMillis,
                                        intervalMillis = intervalMillis
                                    )
                                } else {
                                    NotificationHelper.cancelReminder(context, editingMedication!!.id)
                                }
                                Toast.makeText(context, "Tratamiento actualizado", Toast.LENGTH_SHORT).show()
                            } else {
                                val newId = viewModel.addMedication(
                                    name = name,
                                    formula = formula,
                                    dosage = dosage,
                                    startDate = startDate,
                                    startTime = startTime,
                                    frequencyHours = freqH,
                                    frequencyMinutes = freqM,
                                    durationDays = dur,
                                    status = status,
                                    notes = notes
                                )
                                if (status == "ACTIVO" && notifyMed) {
                                    val d = try { LocalDate.parse(startDate) } catch (_: Exception) { LocalDate.now() }
                                    val t = try { LocalTime.parse(startTime) } catch (_: Exception) { LocalTime.of(8, 0) }
                                    val startMillis = LocalDateTime.of(d, t).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    val intervalMillis = ((freqH * 60L) + freqM) * 60L * 1000L
                                    NotificationHelper.scheduleMedicationNotification(
                                        context = context,
                                        medicationId = newId,
                                        medName = name,
                                        dosage = dosage,
                                        startEpochMillis = startMillis,
                                        intervalMillis = intervalMillis
                                    )
                                }
                                Toast.makeText(context, "Tratamiento registrado con recordatorio", Toast.LENGTH_SHORT).show()
                            }
                            editingMedication = null
                            activeDialog = null
                        }
                    )
                }
                "temperature" -> {
                    AddTemperatureDialog(
                        initialRecord = editingTemperature,
                        onDismissRequest = {
                            editingTemperature = null
                            activeDialog = null
                        },
                        onConfirm = { celsius, symptoms, med ->
                            if (editingTemperature != null) {
                                viewModel.updateTemperature(
                                    record = editingTemperature!!,
                                    celsius = celsius,
                                    symptoms = symptoms,
                                    medicationGiven = med
                                )
                                Toast.makeText(context, "Temperatura actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addTemperature(celsius, symptoms, med)
                                Toast.makeText(context, "Temperatura registrada", Toast.LENGTH_SHORT).show()
                            }
                            editingTemperature = null
                            activeDialog = null
                        }
                    )
                }
                "appointment" -> {
                    AddAppointmentDialog(
                        initialRecord = editingAppointment,
                        onDismissRequest = {
                            editingAppointment = null
                            activeDialog = null
                        },
                        onConfirm = { doc, spec, clinic, reason, date, time, status, addToCalendar, notify24h ->
                            if (editingAppointment != null) {
                                viewModel.updateAppointment(
                                    appointment = editingAppointment!!,
                                    doctorName = doc,
                                    specialty = spec,
                                    clinic = clinic,
                                    reason = reason,
                                    date = date,
                                    time = time,
                                    status = status
                                )
                                if (status == "pendiente") {
                                    if (addToCalendar) {
                                        CalendarHelper.addEventToCalendar(
                                            context = context,
                                            title = "Turno Médico PequeCare: $doc ($spec)",
                                            description = "Consulta en $clinic. Motivo: $reason",
                                            location = clinic,
                                            dateStr = date,
                                            timeStr = time
                                        )
                                    }
                                    if (notify24h) {
                                        NotificationHelper.scheduleAppointment24hNotification(
                                            context = context,
                                            appointmentId = editingAppointment!!.id,
                                            doctorName = doc,
                                            specialty = spec,
                                            clinic = clinic,
                                            dateStr = date,
                                            timeStr = time
                                        )
                                    } else {
                                        NotificationHelper.cancelReminder(context, editingAppointment!!.id)
                                    }
                                } else {
                                    NotificationHelper.cancelReminder(context, editingAppointment!!.id)
                                }
                                Toast.makeText(context, "Turno médico actualizado", Toast.LENGTH_SHORT).show()
                            } else {
                                val newId = viewModel.addAppointment(
                                    doctorName = doc,
                                    specialty = spec,
                                    clinic = clinic,
                                    reason = reason,
                                    date = date,
                                    time = time,
                                    status = status
                                )
                                if (status == "pendiente") {
                                    if (addToCalendar) {
                                        CalendarHelper.addEventToCalendar(
                                            context = context,
                                            title = "Turno Médico PequeCare: $doc ($spec)",
                                            description = "Consulta en $clinic. Motivo: $reason",
                                            location = clinic,
                                            dateStr = date,
                                            timeStr = time
                                        )
                                    }
                                    if (notify24h) {
                                        NotificationHelper.scheduleAppointment24hNotification(
                                            context = context,
                                            appointmentId = newId,
                                            doctorName = doc,
                                            specialty = spec,
                                            clinic = clinic,
                                            dateStr = date,
                                            timeStr = time
                                        )
                                    }
                                }
                                Toast.makeText(context, "Turno médico agendado", Toast.LENGTH_SHORT).show()
                            }
                            editingAppointment = null
                            activeDialog = null
                        }
                    )
                }
                "sleep" -> {
                    AddSleepDialog(
                        initialRecord = editingSleep,
                        childId = profile?.id ?: "",
                        childName = profile?.name ?: "",
                        onDismissRequest = {
                            editingSleep = null
                            activeDialog = null
                        },
                        onConfirm = { start, end, type, quality, date, notes ->
                            if (editingSleep != null) {
                                viewModel.updateSleep(
                                    record = editingSleep!!,
                                    startTime = start,
                                    endTime = end,
                                    type = type,
                                    quality = quality,
                                    date = date,
                                    notes = notes
                                )
                                Toast.makeText(context, "Registro de sueño actualizado", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addSleep(
                                    startTime = start,
                                    endTime = end,
                                    type = type,
                                    quality = quality,
                                    date = date,
                                    notes = notes
                                )
                                Toast.makeText(context, "Registro de sueño guardado", Toast.LENGTH_SHORT).show()
                            }
                            editingSleep = null
                            activeDialog = null
                        }
                    )
                }
                "meal" -> {
                    AddMealDialog(
                        initialRecord = editingMeal,
                        onDismissRequest = {
                            editingMeal = null
                            activeDialog = null
                        },
                        onConfirm = { mealType, foods, appetite ->
                            if (editingMeal != null) {
                                viewModel.updateMeal(
                                    record = editingMeal!!,
                                    mealType = mealType,
                                    foods = foods,
                                    appetite = appetite
                                )
                                Toast.makeText(context, "Comida actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addMeal(mealType, foods, appetite)
                                Toast.makeText(context, "Comida registrada", Toast.LENGTH_SHORT).show()
                            }
                            editingMeal = null
                            activeDialog = null
                        }
                    )
                }
                "activity" -> {
                    AddActivityDialog(
                        initialRecord = editingActivity,
                        onDismissRequest = {
                            editingActivity = null
                            activeDialog = null
                        },
                        onConfirm = { title, cat, dur ->
                            if (editingActivity != null) {
                                viewModel.updateActivity(
                                    record = editingActivity!!,
                                    title = title,
                                    category = cat,
                                    durationMinutes = dur
                                )
                                Toast.makeText(context, "Actividad actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addActivity(title, cat, dur)
                                Toast.makeText(context, "Actividad registrada", Toast.LENGTH_SHORT).show()
                            }
                            editingActivity = null
                            activeDialog = null
                        }
                    )
                }
                "baby_feeding" -> {
                    val lastSide = babyFeedings.firstOrNull { it.feedingType == "lactancia" }?.breastSide
                    val suggested = when (lastSide) {
                        "izquierdo" -> "Pecho Derecho"
                        "derecho" -> "Pecho Izquierdo"
                        else -> null
                    }
                    AddBabyFeedingDialog(
                        initialRecord = editingBabyFeeding,
                        defaultFeedingType = defaultBabyFeedingType,
                        suggestedNextBreast = suggested,
                        onDismissRequest = {
                            editingBabyFeeding = null
                            activeDialog = null
                        },
                        onConfirm = { feedingType, date, time, breastSide, leftMin, rightMin, totalMin, amountMl, formulaBrand, notes ->
                            if (editingBabyFeeding != null) {
                                viewModel.updateBabyFeeding(
                                    record = editingBabyFeeding!!,
                                    feedingType = feedingType,
                                    date = date,
                                    time = time,
                                    breastSide = breastSide,
                                    leftDurationMinutes = leftMin,
                                    rightDurationMinutes = rightMin,
                                    totalDurationMinutes = totalMin,
                                    amountMl = amountMl,
                                    formulaBrand = formulaBrand,
                                    notes = notes
                                )
                                Toast.makeText(context, "Toma actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addBabyFeeding(
                                    feedingType = feedingType,
                                    date = date,
                                    time = time,
                                    breastSide = breastSide,
                                    leftDurationMinutes = leftMin,
                                    rightDurationMinutes = rightMin,
                                    totalDurationMinutes = totalMin,
                                    amountMl = amountMl,
                                    formulaBrand = formulaBrand,
                                    notes = notes
                                )
                                Toast.makeText(context, "Toma registrada", Toast.LENGTH_SHORT).show()
                            }
                            editingBabyFeeding = null
                            activeDialog = null
                        }
                    )
                }
                "milk_extraction" -> {
                    AddMilkExtractionDialog(
                        initialRecord = editingMilkExtraction,
                        onDismissRequest = {
                            editingMilkExtraction = null
                            activeDialog = null
                        },
                        onConfirm = { date, time, side, leftMl, rightMl, durationMin, storageLocation, status, notes ->
                            if (editingMilkExtraction != null) {
                                viewModel.updateMilkExtraction(
                                    record = editingMilkExtraction!!,
                                    date = date,
                                    time = time,
                                    side = side,
                                    leftAmountMl = leftMl,
                                    rightAmountMl = rightMl,
                                    durationMinutes = durationMin,
                                    storageLocation = storageLocation,
                                    status = status,
                                    notes = notes
                                )
                                Toast.makeText(context, "Extracción actualizada", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addMilkExtraction(
                                    date = date,
                                    time = time,
                                    side = side,
                                    leftAmountMl = leftMl,
                                    rightAmountMl = rightMl,
                                    durationMinutes = durationMin,
                                    storageLocation = storageLocation,
                                    status = status,
                                    notes = notes
                                )
                                Toast.makeText(context, "Extracción guardada en Banco de Leche", Toast.LENGTH_SHORT).show()
                            }
                            editingMilkExtraction = null
                            activeDialog = null
                        }
                    )
                }
                "diaper_care" -> {
                    AddDiaperCareDialog(
                        initialRecord = editingDiaperCare,
                        defaultCategory = defaultDiaperCategory,
                        onDismissRequest = {
                            editingDiaperCare = null
                            activeDialog = null
                        },
                        onConfirm = { recordCategory, date, time, diaperType, stoolColor, stoolConsistency, rashPresent, careSubtype, durationMin, notes ->
                            if (editingDiaperCare != null) {
                                viewModel.updateDiaperCare(
                                    record = editingDiaperCare!!,
                                    recordCategory = recordCategory,
                                    date = date,
                                    time = time,
                                    diaperType = diaperType,
                                    stoolColor = stoolColor,
                                    stoolConsistency = stoolConsistency,
                                    rashPresent = rashPresent,
                                    careSubtype = careSubtype,
                                    durationMinutes = durationMin,
                                    notes = notes
                                )
                                Toast.makeText(context, "Registro actualizado", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.addDiaperCare(
                                    recordCategory = recordCategory,
                                    date = date,
                                    time = time,
                                    diaperType = diaperType,
                                    stoolColor = stoolColor,
                                    stoolConsistency = stoolConsistency,
                                    rashPresent = rashPresent,
                                    careSubtype = careSubtype,
                                    durationMinutes = durationMin,
                                    notes = notes
                                )
                                Toast.makeText(
                                    context,
                                    if (recordCategory == "panal") "Cambio de pañal registrado" else "Cuidado registrado",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            editingDiaperCare = null
                            activeDialog = null
                        }
                    )
                }
            }

            // Diálogo para seleccionar qué respaldar en Google Drive (con sello AES-256)
            if (showBackupSelectionDialog) {
                val account = GoogleSignIn.getLastSignedInAccount(context)
                AlertDialog(
                    onDismissRequest = { showBackupSelectionDialog = false },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    title = {
                        Text("Respaldo Cifrado en Drive", fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldSuccess.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (hasCustomBackupPassphrase)
                                            "Cifrado AES-256-GCM con tu Clave Maestra"
                                        else
                                            "Cifrado automático AES-256-GCM + GZIP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldSuccess
                                    )
                                }
                            }

                            Text(
                                text = "Selecciona qué deseas respaldar en Google Drive:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Surface(
                                onClick = {
                                    showBackupSelectionDialog = false
                                    if (account != null) viewModel.backupNowToGoogleDrive(account)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.FolderZip,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Copia Completa Familiar", fontWeight = FontWeight.Bold)
                                        Text(
                                            "Todos los niños (${allProfiles.size}) y su historial completo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            allProfiles.forEach { child ->
                                val tint = if (child.gender == "male") IndigoPrimary else RosePrimary
                                Surface(
                                    onClick = {
                                        showBackupSelectionDialog = false
                                        if (account != null) viewModel.backupChildToGoogleDrive(account, child)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = tint.copy(alpha = 0.16f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = child.name.firstOrNull()?.uppercase() ?: "P",
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = tint
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Ficha de ${child.name}", fontWeight = FontWeight.Bold)
                                            Text(
                                                "Solo este peque con sus métricas y tratamientos",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showBackupSelectionDialog = false }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            // Diálogo para seleccionar qué copia restaurar desde Google Drive
            if (driveBackupItems != null) {
                AlertDialog(
                    onDismissRequest = { driveBackupItems = null },
                    title = {
                        Text("Restaurar desde Google Drive", fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Selecciona el respaldo que deseas descifrar y restaurar:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            driveBackupItems?.forEach { item ->
                                Surface(
                                    onClick = {
                                        val selectedItem = item
                                        driveBackupItems = null
                                        triggerDriveRestore(selectedItem)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (item.isFullBackup) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = (if (item.isEncrypted) EmeraldSuccess else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = when {
                                                        item.usesCustomPassphrase -> Icons.Rounded.Key
                                                        item.isEncrypted -> Icons.Rounded.Lock
                                                        else -> Icons.Rounded.FolderZip
                                                    },
                                                    contentDescription = null,
                                                    tint = if (item.isEncrypted) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(item.title, fontWeight = FontWeight.Bold)
                                            Text(
                                                item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (item.profileCount == 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer
                                                ) {
                                                    Text(
                                                        text = "0 perfiles • Realiza un nuevo respaldo en el dispositivo original",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            } else if (item.isEncrypted) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = EmeraldSuccess.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = if (item.usesCustomPassphrase) "AES-256 • Clave Maestra" else "Cifrado AES-256",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = EmeraldSuccess,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { driveBackupItems = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            // Diálogo de solicitud de Clave Maestra al restaurar una copia Zero-Knowledge
            if (pendingPassphraseRestoreItem != null) {
                val restoreTarget = pendingPassphraseRestoreItem!!
                var enteredPassphrase by remember { mutableStateOf("") }
                var showPass by remember { mutableStateOf(false) }

                AlertDialog(
                    onDismissRequest = { pendingPassphraseRestoreItem = null },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    title = {
                        Text("Respaldo Protegido con Clave", fontWeight = FontWeight.Bold)
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Ingresa la Clave Maestra con la que cifraste \"${restoreTarget.title}\" para descifrar tus datos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = enteredPassphrase,
                                onValueChange = { enteredPassphrase = it },
                                label = { Text("Clave Maestra") },
                                singleLine = true,
                                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = { showPass = !showPass }) {
                                        Icon(
                                            imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = "Mostrar clave"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            enabled = enteredPassphrase.trim().length >= 6,
                            onClick = {
                                val pass = enteredPassphrase.trim()
                                pendingPassphraseRestoreItem = null
                                triggerDriveRestore(restoreTarget, pass)
                            }
                        ) {
                            Text("Descifrar y Restaurar")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPassphraseRestoreItem = null }) {
                            Text("Cancelar")
                        }
                    }
                )
            }

            if (showUpdateDialog) {
                AppUpdateDialog(
                    updateState = updateState,
                    onStartDownload = { release -> viewModel.startAppUpdateDownload(release) },
                    onCancelDownload = { viewModel.cancelAppUpdateDownload() },
                    onRetryCheck = { viewModel.checkForAppUpdates(silent = false) },
                    onDismiss = { viewModel.dismissUpdateDialog() }
                )
            }
        }
    }
}

@Composable
private fun PequeSubTabSwitcher(
    selectedIndex: Int,
    firstLabel: String,
    firstIcon: ImageVector,
    secondLabel: String,
    secondIcon: ImageVector,
    onSelect: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                Triple(0, firstLabel, firstIcon),
                Triple(1, secondLabel, secondIcon)
            ).forEach { tabItem ->
                val index = tabItem.first
                val label = tabItem.second
                val icon = tabItem.third
                val isSelected = selectedIndex == index
                Surface(
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
