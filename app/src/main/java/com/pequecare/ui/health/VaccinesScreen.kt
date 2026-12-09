package com.pequecare.ui.health

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.ui.components.PequeDatePickerField
import com.pequecare.ui.theme.AmberAccent
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.ArgentinaVaccineCalendar
import com.pequecare.util.OfficialVaccineDose
import com.pequecare.util.VaccineDueStatus
import com.pequecare.util.WhoGrowthStandards
import java.time.LocalDate

private enum class VaccineFilter(val label: String) {
    ALL("Todas"),
    DUE("Pendientes"),
    APPLIED("Aplicadas"),
    EXTRA("Adicionales")
}

private data class OfficialVaccineItemUi(
    val dose: OfficialVaccineDose,
    val savedRecord: VaccineRecordEntity?,
    val dueStatus: VaccineDueStatus
)

@Composable
fun VaccinesScreen(
    profile: ChildProfileEntity?,
    vaccineRecords: List<VaccineRecordEntity>,
    onSaveOfficialDose: (
        dose: OfficialVaccineDose,
        status: String,
        appliedDate: String?,
        lotNumber: String,
        healthCenter: String,
        notes: String?
    ) -> Unit,
    onSaveCustomVaccine: (
        existing: VaccineRecordEntity?,
        name: String,
        doseLabel: String,
        appliedDate: String?,
        status: String,
        lotNumber: String,
        healthCenter: String,
        protectsAgainst: String,
        notes: String?
    ) -> Unit,
    onDeleteVaccineRecord: (VaccineRecordEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(VaccineFilter.ALL) }
    var editingOfficialItem by remember { mutableStateOf<OfficialVaccineItemUi?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var editingCustomRecord by remember { mutableStateOf<VaccineRecordEntity?>(null) }

    val childAgeMonths = remember(profile?.birthDate) {
        val bd = profile?.birthDate
        if (bd.isNullOrBlank()) 0
        else WhoGrowthStandards.calculateAgeMonths(bd, LocalDate.now().toString())
    }

    val officialSchedule = remember(profile?.birthDate) {
        ArgentinaVaccineCalendar.getScheduleForBirthDate(profile?.birthDate)
    }

    val savedByCatalogKey = remember(vaccineRecords) {
        vaccineRecords.filter { !it.catalogKey.isNullOrBlank() }.associateBy { it.catalogKey!! }
    }

    val customRecords = remember(vaccineRecords) {
        vaccineRecords.filter { it.catalogKey.isNullOrBlank() }
    }

    val officialItems = remember(officialSchedule, savedByCatalogKey, childAgeMonths) {
        officialSchedule.map { dose ->
            val saved = savedByCatalogKey[dose.catalogKey]
            val isApplied = saved?.status == "aplicada"
            val dueStatus = ArgentinaVaccineCalendar.evaluateDueStatus(
                recommendedAgeMonths = dose.recommendedAgeMonths,
                childAgeMonths = childAgeMonths,
                isApplied = isApplied,
                isOptionalRegional = dose.isOptionalRegional
            )
            OfficialVaccineItemUi(dose = dose, savedRecord = saved, dueStatus = dueStatus)
        }
    }

    val mandatoryItems = remember(officialItems) { officialItems.filter { !it.dose.isOptionalRegional } }
    val appliedMandatoryCount = remember(mandatoryItems) { mandatoryItems.count { it.dueStatus == VaccineDueStatus.APPLIED } }
    val dueNowCount = remember(mandatoryItems) { mandatoryItems.count { it.dueStatus == VaccineDueStatus.DUE_NOW } }
    val progressFraction = if (mandatoryItems.isNotEmpty()) {
        appliedMandatoryCount.toFloat() / mandatoryItems.size.toFloat()
    } else 0f

    val filteredOfficialByStage = remember(officialItems, selectedFilter) {
        val list = when (selectedFilter) {
            VaccineFilter.ALL -> officialItems
            VaccineFilter.DUE -> officialItems.filter {
                it.dueStatus == VaccineDueStatus.DUE_NOW || it.dueStatus == VaccineDueStatus.UPCOMING || it.dueStatus == VaccineDueStatus.SCHEDULED
            }
            VaccineFilter.APPLIED -> officialItems.filter { it.dueStatus == VaccineDueStatus.APPLIED }
            VaccineFilter.EXTRA -> officialItems.filter { it.dose.isOptionalRegional }
        }
        list.groupBy { it.dose.stageLabel }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabecera Carnet Nacional de Vacunación Argentina
        item(key = "vaccine_header") {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Vaccines,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Carnet de Vacunación",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Calendario Nacional de Argentina (MinSal)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Barra de progreso de dosis obligatorias
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$appliedMandatoryCount de ${mandatoryItems.size} dosis obligatorias aplicadas",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${(progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldSuccess
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = EmeraldSuccess,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    // Aviso de vacunas correspondientes a la edad actual
                    if (dueNowCount > 0 && profile != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = AmberAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$dueNowCount ${if (dueNowCount == 1) "dosis corresponde" else "dosis corresponden"} a la edad actual (${childAgeMonths}m). Toca cualquier vacuna para registrarla.",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Acciones rápidas: Añadir vacuna extra y enlace oficial
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                editingCustomRecord = null
                                showCustomDialog = true
                            },
                            enabled = profile != null,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Vacuna adicional", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(ArgentinaVaccineCalendar.OFFICIAL_SOURCE_URL))
                                    context.startActivity(intent)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("MinSal", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Fuente oficial", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // Chips de filtro
        item(key = "vaccine_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(VaccineFilter.entries) { filter ->
                    val count = when (filter) {
                        VaccineFilter.ALL -> officialItems.size + customRecords.size
                        VaccineFilter.DUE -> officialItems.count { it.dueStatus != VaccineDueStatus.APPLIED && !it.dose.isOptionalRegional }
                        VaccineFilter.APPLIED -> officialItems.count { it.dueStatus == VaccineDueStatus.APPLIED } + customRecords.count { it.status == "aplicada" }
                        VaccineFilter.EXTRA -> customRecords.size + officialItems.count { it.dose.isOptionalRegional }
                    }
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = "${filter.label} ($count)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }

        // Vacunas adicionales / personalizadas registradas por los padres
        val showCustomSection = customRecords.isNotEmpty() &&
            (selectedFilter == VaccineFilter.ALL || selectedFilter == VaccineFilter.EXTRA || selectedFilter == VaccineFilter.APPLIED)

        if (showCustomSection) {
            val filteredCustom = if (selectedFilter == VaccineFilter.APPLIED) {
                customRecords.filter { it.status == "aplicada" }
            } else customRecords

            if (filteredCustom.isNotEmpty()) {
                item(key = "custom_header") {
                    StageHeaderRow(
                        stageTitle = "Vacunas adicionales / fuera de calendario",
                        appliedCount = filteredCustom.count { it.status == "aplicada" },
                        totalCount = filteredCustom.size
                    )
                }
                items(filteredCustom, key = { "custom_${it.id}" }) { record ->
                    CustomVaccineCard(
                        record = record,
                        onEdit = {
                            editingCustomRecord = record
                            showCustomDialog = true
                        },
                        onDelete = { onDeleteVaccineRecord(record) }
                    )
                }
            }
        }

        // Etapas del Calendario Nacional Argentino
        filteredOfficialByStage.forEach { (stageTitle, stageItems) ->
            item(key = "stage_$stageTitle") {
                StageHeaderRow(
                    stageTitle = stageTitle,
                    appliedCount = stageItems.count { it.dueStatus == VaccineDueStatus.APPLIED },
                    totalCount = stageItems.size
                )
            }
            items(stageItems, key = { "official_${it.dose.catalogKey}" }) { itemUi ->
                OfficialVaccineCard(
                    item = itemUi,
                    onClick = {
                        if (profile != null) {
                            editingOfficialItem = itemUi
                        }
                    }
                )
            }
        }

        // Nota oficial al pie
        item(key = "vaccine_footer_note") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Referencia: Calendario Nacional de Vacunación de la República Argentina (argentina.gob.ar/salud/vacunas). Las vacunas del calendario son gratuitas y obligatorias en hospitales públicos y vacunatorios. Consulta siempre con tu pediatra.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        item(key = "vaccine_bottom_spacer") {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    // Diálogo para registrar / editar una dosis oficial del calendario
    editingOfficialItem?.let { itemUi ->
        OfficialVaccineDoseDialog(
            item = itemUi,
            onDismissRequest = { editingOfficialItem = null },
            onSave = { status, appliedDate, lot, center, notes ->
                onSaveOfficialDose(itemUi.dose, status, appliedDate, lot, center, notes)
                editingOfficialItem = null
            }
        )
    }

    // Diálogo para añadir / editar vacuna adicional
    if (showCustomDialog) {
        CustomVaccineDialog(
            initialRecord = editingCustomRecord,
            onDismissRequest = {
                showCustomDialog = false
                editingCustomRecord = null
            },
            onSave = { name, doseLabel, appliedDate, status, lot, center, protectsAgainst, notes ->
                onSaveCustomVaccine(
                    editingCustomRecord,
                    name,
                    doseLabel,
                    appliedDate,
                    status,
                    lot,
                    center,
                    protectsAgainst,
                    notes
                )
                showCustomDialog = false
                editingCustomRecord = null
            }
        )
    }
}

@Composable
private fun StageHeaderRow(
    stageTitle: String,
    appliedCount: Int,
    totalCount: Int
) {
    val allApplied = totalCount > 0 && appliedCount == totalCount
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = (if (allApplied) EmeraldSuccess else MaterialTheme.colorScheme.primary).copy(alpha = 0.14f),
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (allApplied) Icons.Rounded.Shield else Icons.AutoMirrored.Rounded.EventNote,
                        contentDescription = null,
                        tint = if (allApplied) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = stageTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = (if (allApplied) EmeraldSuccess else MaterialTheme.colorScheme.primary).copy(alpha = 0.13f)
        ) {
            Text(
                text = "$appliedCount/$totalCount",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (allApplied) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun OfficialVaccineCard(
    item: OfficialVaccineItemUi,
    onClick: () -> Unit
) {
    val (statusColor, statusLabel, statusIcon) = when (item.dueStatus) {
        VaccineDueStatus.APPLIED -> Triple(EmeraldSuccess, "Aplicada", Icons.Rounded.CheckCircle)
        VaccineDueStatus.DUE_NOW -> Triple(RosePrimary, "Corresponde", Icons.Rounded.NotificationsActive)
        VaccineDueStatus.UPCOMING -> Triple(AmberAccent, "Próxima", Icons.Rounded.Schedule)
        VaccineDueStatus.OPTIONAL -> Triple(IndigoPrimary, "Zona de riesgo", Icons.Rounded.Info)
        VaccineDueStatus.SCHEDULED -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, "Programada", Icons.Rounded.RadioButtonUnchecked)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.dueStatus == VaccineDueStatus.APPLIED || item.dueStatus == VaccineDueStatus.DUE_NOW) 1.2.dp else 1.dp,
            color = when (item.dueStatus) {
                VaccineDueStatus.APPLIED -> EmeraldSuccess.copy(alpha = 0.35f)
                VaccineDueStatus.DUE_NOW -> RosePrimary.copy(alpha = 0.35f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = statusLabel,
                    tint = statusColor,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.dose.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.dose.doseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (item.dose.protectsAgainst.isNotBlank()) {
                Text(
                    text = "Protege contra: ${item.dose.protectsAgainst}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.dose.clinicalNote.isNotBlank()) {
                Text(
                    text = item.dose.clinicalNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = IndigoPrimary,
                    lineHeight = 14.sp
                )
            }

            val saved = item.savedRecord
            if (saved != null && saved.status == "aplicada") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.6.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append("Fecha: ${saved.appliedDate ?: "Registrada"}")
                            if (saved.lotNumber.isNotBlank()) append("  •  Lote: ${saved.lotNumber}")
                            if (saved.healthCenter.isNotBlank()) append("  •  ${saved.healthCenter}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldSuccess,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!saved.notes.isNullOrBlank()) {
                    Text(
                        text = "Obs.: ${saved.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomVaccineCard(
    record: VaccineRecordEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isApplied = record.status == "aplicada"
    val tint = if (isApplied) EmeraldSuccess else AmberAccent
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isApplied) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = record.doseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = IndigoPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Eliminar",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (record.protectsAgainst.isNotBlank()) {
                Text(
                    text = "Protege contra: ${record.protectsAgainst}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isApplied) {
                Text(
                    text = buildString {
                        append("Aplicada: ${record.appliedDate ?: "Sí"}")
                        if (record.lotNumber.isNotBlank()) append("  •  Lote: ${record.lotNumber}")
                        if (record.healthCenter.isNotBlank()) append("  •  ${record.healthCenter}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldSuccess
                )
            }
            if (!record.notes.isNullOrBlank()) {
                Text(
                    text = "Obs.: ${record.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OfficialVaccineDoseDialog(
    item: OfficialVaccineItemUi,
    onDismissRequest: () -> Unit,
    onSave: (status: String, appliedDate: String?, lotNumber: String, healthCenter: String, notes: String?) -> Unit
) {
    val existing = item.savedRecord
    var isApplied by remember(item) { mutableStateOf(existing?.status == "aplicada" || existing == null) }
    var appliedDate by remember(item) { mutableStateOf(existing?.appliedDate ?: LocalDate.now().toString()) }
    var lotNumber by remember(item) { mutableStateOf(existing?.lotNumber ?: "") }
    var healthCenter by remember(item) { mutableStateOf(existing?.healthCenter ?: "") }
    var notes by remember(item) { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Vaccines,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column {
                Text(
                    text = item.dose.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${item.dose.doseLabel} • ${item.dose.stageLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Protege contra: ${item.dose.protectsAgainst}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (item.dose.clinicalNote.isNotBlank()) {
                            Text(
                                text = item.dose.clinicalNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dosis aplicada",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isApplied) "Registrada en el carnet" else "Pendiente de aplicación",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isApplied,
                        onCheckedChange = { isApplied = it }
                    )
                }

                if (isApplied) {
                    PequeDatePickerField(
                        label = "Fecha de aplicación",
                        selectedDate = appliedDate,
                        onDateSelected = { appliedDate = it }
                    )
                    OutlinedTextField(
                        value = lotNumber,
                        onValueChange = { lotNumber = it },
                        label = { Text("Número de lote (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = healthCenter,
                        onValueChange = { healthCenter = it },
                        label = { Text("Vacunatorio / Centro de salud") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Observaciones / Reacciones (ej. fiebre leve)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        if (isApplied) "aplicada" else "pendiente",
                        if (isApplied) appliedDate else null,
                        lotNumber,
                        healthCenter,
                        notes.takeIf { it.isNotBlank() }
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isApplied) EmeraldSuccess else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isApplied) "Guardar Aplicada" else "Marcar Pendiente")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomVaccineDialog(
    initialRecord: VaccineRecordEntity?,
    onDismissRequest: () -> Unit,
    onSave: (
        name: String,
        doseLabel: String,
        appliedDate: String?,
        status: String,
        lotNumber: String,
        healthCenter: String,
        protectsAgainst: String,
        notes: String?
    ) -> Unit
) {
    var name by remember(initialRecord) { mutableStateOf(initialRecord?.name ?: "") }
    var doseLabel by remember(initialRecord) { mutableStateOf(initialRecord?.doseLabel ?: "1.ª dosis") }
    var isApplied by remember(initialRecord) { mutableStateOf(initialRecord?.status != "pendiente") }
    var appliedDate by remember(initialRecord) { mutableStateOf(initialRecord?.appliedDate ?: LocalDate.now().toString()) }
    var lotNumber by remember(initialRecord) { mutableStateOf(initialRecord?.lotNumber ?: "") }
    var healthCenter by remember(initialRecord) { mutableStateOf(initialRecord?.healthCenter ?: "") }
    var protectsAgainst by remember(initialRecord) { mutableStateOf(initialRecord?.protectsAgainst ?: "") }
    var notes by remember(initialRecord) { mutableStateOf(initialRecord?.notes ?: "") }

    val presets = listOf(
        "Antigripal anual" to "Gripe (Influenza)",
        "Meningococo B (Bexsero)" to "Meningitis meningocócica serogrupo B",
        "Dengue (Qdenga)" to "Virus del dengue",
        "COVID-19 pediátrica" to "SARS-CoV-2"
    )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = if (initialRecord != null) "Editar Vacuna Adicional" else "Registrar Vacuna Adicional",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialRecord == null) {
                    Text(
                        text = "Sugerencias frecuentes:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { (presetName, presetProtection) ->
                            FilterChip(
                                selected = name == presetName,
                                onClick = {
                                    name = presetName
                                    protectsAgainst = presetProtection
                                },
                                label = { Text(presetName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre de la vacuna *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doseLabel,
                    onValueChange = { doseLabel = it },
                    label = { Text("Dosis (ej. 1.ª dosis, Refuerzo 2026)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = protectsAgainst,
                    onValueChange = { protectsAgainst = it },
                    label = { Text("Protege contra (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ya fue aplicada", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Switch(checked = isApplied, onCheckedChange = { isApplied = it })
                }

                if (isApplied) {
                    PequeDatePickerField(
                        label = "Fecha de aplicación",
                        selectedDate = appliedDate,
                        onDateSelected = { appliedDate = it }
                    )
                }

                OutlinedTextField(
                    value = lotNumber,
                    onValueChange = { lotNumber = it },
                    label = { Text("Número de lote") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = healthCenter,
                    onValueChange = { healthCenter = it },
                    label = { Text("Vacunatorio / Hospital") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones / Reacciones") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name,
                        doseLabel,
                        if (isApplied) appliedDate else null,
                        if (isApplied) "aplicada" else "pendiente",
                        lotNumber,
                        healthCenter,
                        protectsAgainst,
                        notes.takeIf { it.isNotBlank() }
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancelar")
            }
        }
    )
}
