package com.pequecare.ui.baby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.ui.dashboard.formatChildAge
import com.pequecare.ui.theme.AmberAccent
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.PastelLavender
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.BabyCareGuidelines
import java.time.LocalDate

private enum class BabySectionFilter(val label: String) {
    ALL("Todo"),
    FEEDING("Lactancia / Fórmula"),
    EXTRACTION("Banco de Leche"),
    DIAPERS("Pañales y Cuidados")
}

@Composable
fun BabyCareScreen(
    profile: ChildProfileEntity?,
    feedings: List<BabyFeedingEntity>,
    extractions: List<MilkExtractionEntity>,
    diaperCareRecords: List<DiaperCareEntity>,
    onAddFeedingClick: (defaultType: String) -> Unit,
    onEditFeedingClick: (BabyFeedingEntity) -> Unit,
    onDeleteFeedingClick: (BabyFeedingEntity) -> Unit,
    onAddExtractionClick: () -> Unit,
    onEditExtractionClick: (MilkExtractionEntity) -> Unit,
    onMarkExtractionConsumed: (MilkExtractionEntity) -> Unit,
    onDeleteExtractionClick: (MilkExtractionEntity) -> Unit,
    onAddDiaperCareClick: (defaultCategory: String) -> Unit,
    onEditDiaperCareClick: (DiaperCareEntity) -> Unit,
    onDeleteDiaperCareClick: (DiaperCareEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now().toString() }
    var selectedFilter by remember { mutableStateOf(BabySectionFilter.ALL) }
    var showConservationGuide by remember { mutableStateOf(false) }

    val todayFeedings = remember(feedings, today) { feedings.filter { it.date == today } }
    val todayBreastCount = remember(todayFeedings) { todayFeedings.count { it.feedingType == "lactancia" } }
    val todayBottleMl = remember(todayFeedings) { todayFeedings.mapNotNull { it.amountMl }.sum() }

    val lastBreastfeeding = remember(feedings) { feedings.firstOrNull { it.feedingType == "lactancia" } }
    val suggestedNextSide = remember(lastBreastfeeding) {
        when (lastBreastfeeding?.breastSide) {
            "izquierdo" -> "Pecho Derecho"
            "derecho" -> "Pecho Izquierdo"
            else -> null
        }
    }

    val storedMilkMl = remember(extractions) {
        extractions
            .filter { it.status == "almacenada" && !BabyCareGuidelines.isMilkBatchExpired(it.expirationDate, it.status) }
            .sumOf { it.totalAmountMl }
    }
    val todayExtractedMl = remember(extractions, today) {
        extractions.filter { it.date == today }.sumOf { it.totalAmountMl }
    }

    val todayDiapers = remember(diaperCareRecords, today) {
        diaperCareRecords.filter { it.date == today && it.recordCategory == "panal" }
    }
    val todayWetCount = remember(todayDiapers) {
        todayDiapers.count { it.diaperType == "mojado" || it.diaperType == "mixto" }
    }
    val todayDirtyCount = remember(todayDiapers) {
        todayDiapers.count { it.diaperType == "sucio" || it.diaperType == "mixto" }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Cabecera y Resumen Diario del Bebé (0-2 años)
        item(key = "baby_header") {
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
                            color = RosePrimary.copy(alpha = 0.14f),
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChildCare,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Seguimiento del Bebé",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = profile?.let {
                                    "${it.name} (${formatChildAge(it.birthDate)}) • Lactancia, fórmula, banco y pañales"
                                } ?: "Etapa 0 a 2 años (Guías SAP / MinSal)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Cuadrícula de KPIs del día
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BabyStatBox(
                            label = "Tomas hoy",
                            value = "${todayFeedings.size}",
                            subtext = if (todayBreastCount > 0) "$todayBreastCount pecho" else "Sin pecho hoy",
                            tint = RosePrimary,
                            modifier = Modifier.weight(1f)
                        )
                        BabyStatBox(
                            label = "Mamadera hoy",
                            value = "$todayBottleMl ml",
                            subtext = "Fórmula / leche",
                            tint = IndigoPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BabyStatBox(
                            label = "Banco de leche",
                            value = "$storedMilkMl ml",
                            subtext = if (todayExtractedMl > 0) "+$todayExtractedMl ml hoy" else "Disponible",
                            tint = EmeraldSuccess,
                            modifier = Modifier.weight(1f)
                        )
                        BabyStatBox(
                            label = "Pañales hoy",
                            value = "$todayWetCount pis • $todayDirtyCount caca",
                            subtext = if (todayWetCount >= BabyCareGuidelines.NEWBORN_DAILY_WET_DIAPER_TARGET) {
                                "Hidratación óptima (≥6)"
                            } else {
                                "Meta RN: ≥6 mojados"
                            },
                            tint = AmberAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (suggestedNextSide != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RosePrimary.copy(alpha = 0.11f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ChildFriendly, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Última lactancia: ${lastBreastfeeding?.time ?: ""} hs (${BabyCareGuidelines.breastSideLabel(lastBreastfeeding?.breastSide)}) • Siguiente sugerido: $suggestedNextSide",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 4 botones de registro rápido
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BabyQuickTile(
                            icon = Icons.Rounded.ChildFriendly,
                            label = "Lactancia",
                            tint = RosePrimary,
                            onClick = { onAddFeedingClick("lactancia") },
                            modifier = Modifier.weight(1f)
                        )
                        BabyQuickTile(
                            icon = Icons.Rounded.LocalDrink,
                            label = "Fórmula",
                            tint = IndigoPrimary,
                            onClick = { onAddFeedingClick("formula") },
                            modifier = Modifier.weight(1f)
                        )
                        BabyQuickTile(
                            icon = Icons.Rounded.Science,
                            label = "Extracción",
                            tint = EmeraldSuccess,
                            onClick = onAddExtractionClick,
                            modifier = Modifier.weight(1f)
                        )
                        BabyQuickTile(
                            icon = Icons.Rounded.BabyChangingStation,
                            label = "Pañal",
                            tint = AmberAccent,
                            onClick = { onAddDiaperCareClick("panal") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Filtros de sección
        item(key = "baby_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(BabySectionFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selectedFilter == filter) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
        }

        // 3. Guía clínica de conservación de leche (SAP / MinSal)
        if (selectedFilter == BabySectionFilter.ALL || selectedFilter == BabySectionFilter.EXTRACTION) {
            item(key = "conservation_guide") {
                Card(
                    onClick = { showConservationGuide = !showConservationGuide },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.AcUnit, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Guía de conservación de leche (SAP / MinSal)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (showConservationGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        AnimatedVisibility(visible = showConservationGuide) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text("• Temp. ambiente (16–29 °C): hasta 4 horas.", style = MaterialTheme.typography.bodySmall)
                                Text("• Heladera (0–4 °C, al fondo — nunca en la puerta): 3 a 4 días.", style = MaterialTheme.typography.bodySmall)
                                Text("• Congelador común (-15 °C): hasta 2 semanas.", style = MaterialTheme.typography.bodySmall)
                                Text("• Freezer independiente (-18 °C o menos): hasta 6 meses.", style = MaterialTheme.typography.bodySmall)
                                Text("• Descongelar en heladera (dura 24h) y entibiar a baño María fuera del fuego. Nunca hervir ni usar microondas.", style = MaterialTheme.typography.labelSmall, color = IndigoPrimary)
                                Text("• Línea gratuita Lactancia MinSal Argentina: 0800-222-1002 (opción 7).", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // 4. SECCIÓN: LACTANCIA Y FÓRMULA / LECHES
        if (selectedFilter == BabySectionFilter.ALL || selectedFilter == BabySectionFilter.FEEDING) {
            item(key = "sec_feedings") {
                BabySectionHeader(
                    icon = Icons.Rounded.ChildFriendly,
                    tint = RosePrimary,
                    title = "Lactancia, Fórmula y Leches (${feedings.size})",
                    onAddClick = { onAddFeedingClick("lactancia") }
                )
            }
            if (feedings.isEmpty()) {
                item(key = "empty_feedings") {
                    BabyEmptyCard(
                        title = "Sin tomas registradas",
                        subtitle = "Registra tomas al pecho con cronómetro por lado, fórmula infantil o leche extraída en ml."
                    )
                }
            } else {
                items(feedings, key = { "feed_${it.id}" }) { feeding ->
                    BabyFeedingCard(
                        feeding = feeding,
                        onEdit = { onEditFeedingClick(feeding) },
                        onDelete = { onDeleteFeedingClick(feeding) }
                    )
                }
            }
        }

        // 5. SECCIÓN: EXTRACCIÓN Y BANCO DE LECHE MATERNA
        if (selectedFilter == BabySectionFilter.ALL || selectedFilter == BabySectionFilter.EXTRACTION) {
            item(key = "sec_extractions") {
                Spacer(modifier = Modifier.height(2.dp))
                BabySectionHeader(
                    icon = Icons.Rounded.Science,
                    tint = EmeraldSuccess,
                    title = "Extracción y Banco de Leche (${extractions.size})",
                    onAddClick = onAddExtractionClick
                )
            }
            if (extractions.isEmpty()) {
                item(key = "empty_extractions") {
                    BabyEmptyCard(
                        title = "Sin extracciones registradas",
                        subtitle = "Anota los ml extraídos por pecho, ubicación (heladera/freezer) y vencimiento automático."
                    )
                }
            } else {
                items(extractions, key = { "ext_${it.id}" }) { ext ->
                    MilkExtractionCard(
                        extraction = ext,
                        onMarkConsumed = { onMarkExtractionConsumed(ext) },
                        onEdit = { onEditExtractionClick(ext) },
                        onDelete = { onDeleteExtractionClick(ext) }
                    )
                }
            }
        }

        // 6. SECCIÓN: PAÑALES Y CUIDADOS DEL RECIÉN NACIDO
        if (selectedFilter == BabySectionFilter.ALL || selectedFilter == BabySectionFilter.DIAPERS) {
            item(key = "sec_diapers") {
                Spacer(modifier = Modifier.height(2.dp))
                BabySectionHeader(
                    icon = Icons.Rounded.BabyChangingStation,
                    tint = AmberAccent,
                    title = "Pañales y Cuidados (${diaperCareRecords.size})",
                    onAddClick = { onAddDiaperCareClick("panal") }
                )
            }
            if (diaperCareRecords.isEmpty()) {
                item(key = "empty_diapers") {
                    BabyEmptyCard(
                        title = "Sin pañales ni cuidados registrados",
                        subtitle = "Lleva control de pañales mojados/sucios, Vitamina D, baño, cordón umbilical, boca abajo y hitos."
                    )
                }
            } else {
                items(diaperCareRecords, key = { "diaper_${it.id}" }) { item ->
                    DiaperCareCard(
                        record = item,
                        onEdit = { onEditDiaperCareClick(item) },
                        onDelete = { onDeleteDiaperCareClick(item) }
                    )
                }
            }
        }

        item(key = "baby_bottom_spacer") {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun BabyStatBox(
    label: String,
    value: String,
    subtext: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BabyQuickTile(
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
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BabySectionHeader(
    icon: ImageVector,
    tint: Color,
    title: String,
    onAddClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            onClick = onAddClick,
            shape = CircleShape,
            color = tint.copy(alpha = 0.15f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, contentDescription = "Añadir", tint = tint, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun BabyEmptyCard(title: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BabyFeedingCard(
    feeding: BabyFeedingEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isBreast = feeding.feedingType == "lactancia"
    val tint = if (isBreast) RosePrimary else IndigoPrimary
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBreast) Icons.Rounded.ChildFriendly else Icons.Rounded.LocalDrink,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = BabyCareGuidelines.feedingTypeLabel(feeding.feedingType),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val detail = if (isBreast) {
                    val sideTxt = BabyCareGuidelines.breastSideLabel(feeding.breastSide)
                    val breakdown = if (feeding.leftDurationMinutes > 0 && feeding.rightDurationMinutes > 0) {
                        " (Izq ${feeding.leftDurationMinutes}m + Der ${feeding.rightDurationMinutes}m)"
                    } else ""
                    "${feeding.totalDurationMinutes} min • $sideTxt$breakdown"
                } else {
                    val brand = feeding.formulaBrand.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                    "${feeding.amountMl ?: 0} ml$brand"
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = tint
                )
                Text(
                    text = "${feeding.date} • ${feeding.time} hs" + (feeding.notes?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun MilkExtractionCard(
    extraction: MilkExtractionEntity,
    onMarkConsumed: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpired = BabyCareGuidelines.isMilkBatchExpired(extraction.expirationDate, extraction.status)
    val isStored = extraction.status == "almacenada"
    val statusColor = when {
        isExpired -> MaterialTheme.colorScheme.error
        isStored -> EmeraldSuccess
        extraction.status == "consumida" -> IndigoPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, if (isExpired) MaterialTheme.colorScheme.error.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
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
                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpired) Icons.Rounded.WarningAmber else Icons.Rounded.Science,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${extraction.totalAmountMl} ml",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = statusColor
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = statusColor.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = when {
                                    isExpired -> "VENCIDA"
                                    isStored -> BabyCareGuidelines.shortStorageLabel(extraction.storageLocation)
                                    extraction.status == "consumida" -> "Consumida"
                                    else -> "Descartada"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("${extraction.date} ${extraction.time} hs")
                            if (extraction.leftAmountMl > 0 || extraction.rightAmountMl > 0) {
                                append(" • Izq ${extraction.leftAmountMl}ml / Der ${extraction.rightAmountMl}ml")
                            }
                            if (extraction.durationMinutes > 0) append(" • ${extraction.durationMinutes} min")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
                }
            }

            if (extraction.expirationDate.isNotBlank() && isStored) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isExpired) "Venció: ${extraction.expirationDate}" else "Vence: ${extraction.expirationDate}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isExpired) MaterialTheme.colorScheme.error else IndigoPrimary
                    )
                    Surface(
                        onClick = onMarkConsumed,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Marcar usada",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (!extraction.notes.isNullOrBlank()) {
                Text(
                    text = "Nota: ${extraction.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DiaperCareCard(
    record: DiaperCareEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDiaper = record.recordCategory == "panal"
    val tint = if (isDiaper) AmberAccent else PastelLavender
    val title = if (isDiaper) {
        BabyCareGuidelines.diaperTypeLabel(record.diaperType)
    } else {
        BabyCareGuidelines.careSubtypeLabel(record.careSubtype)
    }

    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isDiaper) Icons.Rounded.BabyChangingStation else Icons.Rounded.Spa,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val details = buildString {
                    append("${record.date} • ${record.time} hs")
                    if (isDiaper && record.stoolColor.isNotBlank()) {
                        append(" • ${BabyCareGuidelines.stoolColorLabel(record.stoolColor)}")
                    }
                    if (isDiaper && record.stoolConsistency.isNotBlank()) {
                        append(" (${record.stoolConsistency})")
                    }
                    if (!isDiaper && record.durationMinutes > 0) {
                        append(" • ${record.durationMinutes} min")
                    }
                }
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.rashPresent) {
                    Text(
                        text = "Con paspadura / dermatitis del pañal",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RosePrimary
                    )
                }
                if (!record.notes.isNullOrBlank()) {
                    Text(
                        text = record.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Edit, contentDescription = "Editar", modifier = Modifier.size(17.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(17.dp))
            }
        }
    }
}
