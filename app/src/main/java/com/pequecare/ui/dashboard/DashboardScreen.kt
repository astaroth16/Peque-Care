package com.pequecare.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bloodtype
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pequecare.data.local.entity.BabyFeedingEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DiaperCareEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.ui.theme.AmberAccent
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.PastelLavender
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.ArgentinaVaccineCalendar
import com.pequecare.util.BabyCareGuidelines
import com.pequecare.util.VaccineDueStatus
import com.pequecare.util.WhoGrowthStandards
import java.time.LocalDate
import java.time.Period
import java.util.Locale

fun formatChildAge(birthDateStr: String): String {
    return try {
        val birth = LocalDate.parse(birthDateStr)
        val now = LocalDate.now()
        val period = Period.between(birth, now)
        when {
            period.years > 0 -> "${period.years}a ${period.months}m"
            period.months > 0 -> "${period.months} meses"
            else -> "${period.days} días"
        }
    } catch (_: Exception) {
        birthDateStr
    }
}

@Composable
fun DashboardScreen(
    profile: ChildProfileEntity?,
    allProfiles: List<ChildProfileEntity> = emptyList(),
    latestGrowth: GrowthRecordEntity?,
    activeMedications: List<MedicationTreatmentEntity>,
    vaccineRecords: List<VaccineRecordEntity> = emptyList(),
    babyFeedings: List<BabyFeedingEntity> = emptyList(),
    milkExtractions: List<MilkExtractionEntity> = emptyList(),
    diaperCareRecords: List<DiaperCareEntity> = emptyList(),
    onAddRecordClick: (type: String) -> Unit,
    onOpenVaccinesClick: () -> Unit = {},
    onOpenBabyCareClick: () -> Unit = {},
    onQuickBabyAction: (action: String) -> Unit = {},
    onSelectChild: (String) -> Unit = {},
    onAddChildClick: () -> Unit = {},
    onEditChildClick: (ChildProfileEntity) -> Unit = {},
    onCloneChildClick: (ChildProfileEntity) -> Unit = {},
    onDeleteChildClick: (ChildProfileEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Selector de Pacientes Pediátricos / Tarjeta de Bienvenida
        if (allProfiles.isNotEmpty()) {
            ChildrenSelectorSection(
                profiles = allProfiles,
                activeProfileId = profile?.id,
                onSelectChild = onSelectChild,
                onAddChildClick = onAddChildClick,
                onEditChildClick = onEditChildClick,
                onCloneChildClick = onCloneChildClick,
                onDeleteChildClick = onDeleteChildClick
            )

            // Tira Clínica Rápida (Grupo sanguíneo, Alergias, Pediatra)
            if (profile != null) {
                ClinicalQuickStrip(
                    profile = profile,
                    onEditClick = { onEditChildClick(profile) }
                )
            }
        } else {
            WelcomeOnboardingCard(onAddChildClick = onAddChildClick)
        }

        // 1.5 Tarjeta de Seguimiento del Bebé (0–2 años) — SOLO visible cuando está activada para el perfil
        if (profile?.isBabyTrackingEnabled == true) {
            BabyCareDashboardCard(
                feedings = babyFeedings,
                extractions = milkExtractions,
                diaperCareRecords = diaperCareRecords,
                onQuickBabyAction = onQuickBabyAction,
                onOpenBabyCareClick = onOpenBabyCareClick
            )
        }

        // 2. Registro Rápido del Día (Cuadrícula minimalista pediátrica)
        QuickActionsSection(onAddRecordClick = onAddRecordClick)

        // 2.5 Resumen del Carnet de Vacunación (Calendario Nacional Argentina)
        if (profile != null) {
            VaccinesSummaryCard(
                profile = profile,
                vaccineRecords = vaccineRecords,
                onOpenVaccinesClick = onOpenVaccinesClick
            )
        }

        // 3. Resumen de Crecimiento y Percentiles
        GrowthSummaryCard(
            latestGrowth = latestGrowth,
            onAddGrowth = { onAddRecordClick("growth") }
        )

        // 4. Tratamientos Activos
        ActiveMedicationsCard(
            medications = activeMedications,
            onAddMedication = { onAddRecordClick("medication") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun BabyCareDashboardCard(
    feedings: List<BabyFeedingEntity>,
    extractions: List<MilkExtractionEntity>,
    diaperCareRecords: List<DiaperCareEntity>,
    onQuickBabyAction: (String) -> Unit,
    onOpenBabyCareClick: () -> Unit
) {
    val today = remember { LocalDate.now().toString() }
    val todayFeedings = remember(feedings, today) { feedings.filter { it.date == today } }
    val todayBreastCount = remember(todayFeedings) { todayFeedings.count { it.feedingType == "lactancia" } }
    val todayBottleMl = remember(todayFeedings) { todayFeedings.mapNotNull { it.amountMl }.sum() }
    val todayWetDiapers = remember(diaperCareRecords, today) {
        diaperCareRecords.count {
            it.date == today && it.recordCategory == "panal" && (it.diaperType == "pis" || it.diaperType == "ambos")
        }
    }
    val storedMilkMl = remember(extractions) {
        extractions
            .filter { it.status == "almacenada" && !BabyCareGuidelines.isMilkBatchExpired(it.expirationDate, it.status) }
            .sumOf { it.totalAmountMl }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = RosePrimary.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChildFriendly,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Cuidados del Bebé (Hoy)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Pecho: $todayBreastCount • Mamadera: ${todayBottleMl} ml • Pañales: $todayWetDiapers/6 • Banco: ${storedMilkMl} ml",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(onClick = onOpenBabyCareClick) {
                    Text("Abrir", fontWeight = FontWeight.Bold)
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BabyMiniActionChip(
                    icon = Icons.Rounded.ChildFriendly,
                    label = "Pecho",
                    tint = RosePrimary,
                    onClick = { onQuickBabyAction("lactancia") },
                    modifier = Modifier.weight(1f)
                )
                BabyMiniActionChip(
                    icon = Icons.Rounded.LocalDrink,
                    label = "Fórmula",
                    tint = IndigoPrimary,
                    onClick = { onQuickBabyAction("formula") },
                    modifier = Modifier.weight(1f)
                )
                BabyMiniActionChip(
                    icon = Icons.Rounded.Science,
                    label = "Banco",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = { onQuickBabyAction("extraction") },
                    modifier = Modifier.weight(1f)
                )
                BabyMiniActionChip(
                    icon = Icons.Rounded.BabyChangingStation,
                    label = "Pañal",
                    tint = AmberAccent,
                    onClick = { onQuickBabyAction("diaper") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BabyMiniActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VaccinesSummaryCard(
    profile: ChildProfileEntity,
    vaccineRecords: List<VaccineRecordEntity>,
    onOpenVaccinesClick: () -> Unit
) {
    val ageMonths = remember(profile.birthDate) {
        WhoGrowthStandards.calculateAgeMonths(profile.birthDate, LocalDate.now().toString())
    }
    val schedule = remember(profile.birthDate) {
        ArgentinaVaccineCalendar.getScheduleForBirthDate(profile.birthDate)
    }
    val savedByKey = remember(vaccineRecords) {
        vaccineRecords.filter { !it.catalogKey.isNullOrBlank() }.associateBy { it.catalogKey!! }
    }
    val mandatoryDoses = remember(schedule) { schedule.filter { !it.isOptionalRegional } }
    val appliedCount = remember(mandatoryDoses, savedByKey) {
        mandatoryDoses.count { savedByKey[it.catalogKey]?.status == "aplicada" }
    }
    val dueNowCount = remember(mandatoryDoses, savedByKey, ageMonths) {
        mandatoryDoses.count { dose ->
            val st = ArgentinaVaccineCalendar.evaluateDueStatus(
                recommendedAgeMonths = dose.recommendedAgeMonths,
                childAgeMonths = ageMonths,
                isApplied = savedByKey[dose.catalogKey]?.status == "aplicada",
                isOptionalRegional = dose.isOptionalRegional
            )
            st == VaccineDueStatus.DUE_NOW
        }
    }

    Card(
        onClick = onOpenVaccinesClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Vaccines,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Carnet de Vacunación (AR)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$appliedCount de ${mandatoryDoses.size} dosis obligatorias aplicadas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (dueNowCount > 0) AmberAccent.copy(alpha = 0.15f) else EmeraldSuccess.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (dueNowCount > 0) "$dueNowCount pend." else "Al día",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (dueNowCount > 0) AmberAccent else EmeraldSuccess,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Abrir Carnet de Vacunas",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WelcomeOnboardingCard(onAddChildClick: () -> Unit) {
    Card(
        onClick = onAddChildClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ChildCare,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Crea la ficha pediátrica",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Toca aquí para registrar a tu bebé y comenzar el seguimiento de salud, crecimiento y sueño.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ClinicalQuickStrip(
    profile: ChildProfileEntity,
    onEditClick: () -> Unit
) {
    val hasBlood = profile.bloodType.isNotBlank()
    val hasAllergies = profile.allergies.isNotBlank()
    val hasPediatrician = profile.pediatricianName.isNotBlank()

    if (!hasBlood && !hasAllergies && !hasPediatrician) return

    Surface(
        onClick = onEditClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasBlood) {
                ClinicalPill(
                    icon = Icons.Rounded.Bloodtype,
                    text = profile.bloodType,
                    tint = RosePrimary
                )
            }
            if (hasAllergies) {
                ClinicalPill(
                    icon = Icons.Rounded.WarningAmber,
                    text = profile.allergies,
                    tint = AmberAccent,
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else if (hasPediatrician) {
                ClinicalPill(
                    icon = Icons.Rounded.MedicalServices,
                    text = "Dr. ${profile.pediatricianName}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun ClinicalPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.13f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionsSection(
    onAddRecordClick: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Registro rápido",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Registra cuidados diarios y controles clínicos con un toque",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Bedtime,
                    label = "Sueño",
                    subtitle = "Cronómetro",
                    accentColor = PastelLavender,
                    onClick = { onAddRecordClick("sleep") },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Restaurant,
                    label = "Comida",
                    subtitle = "Nutrición",
                    accentColor = AmberAccent,
                    onClick = { onAddRecordClick("meal") },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Straighten,
                    label = "Crecimiento",
                    subtitle = "Peso / Talla",
                    accentColor = EmeraldSuccess,
                    onClick = { onAddRecordClick("growth") },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.Thermostat,
                    label = "Fiebre",
                    subtitle = "Temperatura",
                    accentColor = RosePrimary,
                    onClick = { onAddRecordClick("temperature") },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Medication,
                    label = "Remedio",
                    subtitle = "Dosis / Alarma",
                    accentColor = IndigoPrimary,
                    onClick = { onAddRecordClick("medication") },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.EventAvailable,
                    label = "Pediatra",
                    subtitle = "Turnos",
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onAddRecordClick("appointment") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = accentColor.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ChildrenSelectorSection(
    profiles: List<ChildProfileEntity>,
    activeProfileId: String?,
    onSelectChild: (String) -> Unit,
    onAddChildClick: () -> Unit,
    onEditChildClick: (ChildProfileEntity) -> Unit,
    onCloneChildClick: (ChildProfileEntity) -> Unit,
    onDeleteChildClick: (ChildProfileEntity) -> Unit
) {
    var childToDelete by remember { mutableStateOf<ChildProfileEntity?>(null) }

    if (childToDelete != null) {
        val child = childToDelete!!
        val isOnlyOne = profiles.size <= 1
        AlertDialog(
            onDismissRequest = { childToDelete = null },
            title = {
                Text(
                    text = if (isOnlyOne) "¿Eliminar único perfil?" else "¿Eliminar a ${child.name}?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isOnlyOne)
                        "Estás a punto de eliminar a ${child.name}. Al ser el único perfil registrado, se vaciará la base de datos local para no dejar registros residuales."
                    else
                        "Se eliminará el perfil de ${child.name} y todos sus controles de crecimiento, tratamientos, turnos y rutinas."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = child
                        childToDelete = null
                        onDeleteChildClick(toDel)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isOnlyOne) "Eliminar y vaciar" else "Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { childToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChildCare,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Mis Peques (${profiles.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            TextButton(onClick = onAddChildClick) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nuevo", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(
                items = profiles,
                key = { it.id },
                contentType = { "child_profile_card" }
            ) { child ->
                val isSelected = child.id == activeProfileId
                var menuExpanded by remember { mutableStateOf(false) }
                val avatarAccent = if (child.gender == "male") IndigoPrimary else RosePrimary
                val initial = child.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"

                Card(
                    onClick = {
                        if (isSelected) onEditChildClick(child)
                        else onSelectChild(child.id)
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 1.dp else 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(42.dp),
                            shape = CircleShape,
                            color = avatarAccent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, avatarAccent.copy(alpha = 0.35f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = avatarAccent
                                )
                            }
                        }

                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = child.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "ACTIVO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }

                            Text(
                                text = formatChildAge(child.birthDate),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Opciones de ${child.name}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                                    text = { Text("Editar ficha") },
                                    onClick = {
                                        menuExpanded = false
                                        onEditChildClick(child)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                    text = { Text("Clonar perfil (Gemelos)") },
                                    onClick = {
                                        menuExpanded = false
                                        onCloneChildClick(child)
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = { Text("Eliminar perfil", color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        menuExpanded = false
                                        childToDelete = child
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrowthSummaryCard(
    latestGrowth: GrowthRecordEntity?,
    onAddGrowth: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = EmeraldSuccess.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorHeart,
                                contentDescription = null,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Último Control de Crecimiento",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (latestGrowth != null)
                                "Control del ${latestGrowth.date} • ${latestGrowth.ageMonths} meses"
                            else
                                "Estándares pediátricos SAP / OMS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onAddGrowth,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Añadir Crecimiento"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (latestGrowth != null) {
                val formattedWeight = String.format(Locale.US, "%.3f", latestGrowth.weightKg)
                    .trimEnd('0')
                    .trimEnd('.')
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GrowthMetricColumn(
                        title = "Peso",
                        value = "$formattedWeight kg",
                        percentile = "P${latestGrowth.weightPercentile}",
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    GrowthMetricColumn(
                        title = "Talla",
                        value = "${latestGrowth.heightCm} cm",
                        percentile = "P${latestGrowth.heightPercentile}",
                        accentColor = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    GrowthMetricColumn(
                        title = "IMC",
                        value = "${latestGrowth.bmi}",
                        percentile = "P${latestGrowth.bmiPercentile}",
                        accentColor = IndigoPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aún no hay mediciones cargadas. Toca (+) para registrar peso y talla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowthMetricColumn(
    title: String,
    value: String,
    percentile: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.14f)
            ) {
                Text(
                    text = percentile,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ActiveMedicationsCard(
    medications: List<MedicationTreatmentEntity>,
    onAddMedication: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IndigoPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Medication,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Tratamientos Activos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (medications.isEmpty()) "Sin medicación en curso" else "${medications.size} en seguimiento",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onAddMedication,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Añadir Tratamiento"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (medications.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    medications.forEach { med ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MedicalServices,
                                        contentDescription = null,
                                        tint = IndigoPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Dosis: ${med.dosage} • Cada ${med.frequencyHours}h",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldSuccess.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "Activo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No hay medicamentos o tratamientos activos en este momento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}
