package com.pequecare.ui.report

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.ui.dashboard.formatChildAge
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.RosePrimary
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportExportComponent(
    profile: ChildProfileEntity?,
    allGrowthRecords: List<GrowthRecordEntity>,
    allAppointments: List<MedicalAppointmentEntity>,
    allTemperatures: List<TemperatureRecordEntity>,
    allTreatments: List<MedicationTreatmentEntity>,
    allVaccines: List<VaccineRecordEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dateRangePickerState = rememberDateRangePickerState()
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    var selectedPreset by remember { mutableStateOf("30dias") }
    var showCalendarPicker by remember { mutableStateOf(false) }
    var showRawPreview by remember { mutableStateOf(false) }

    val today = remember { LocalDate.now() }
    var manualStartDate by remember { mutableStateOf(today.minusMonths(1).toString()) }
    var manualEndDate by remember { mutableStateOf(today.toString()) }

    val startDateStr by remember {
        derivedStateOf {
            if (showCalendarPicker && dateRangePickerState.selectedStartDateMillis != null) {
                dateFormat.format(Date(dateRangePickerState.selectedStartDateMillis!!))
            } else {
                manualStartDate
            }
        }
    }

    val endDateStr by remember {
        derivedStateOf {
            if (showCalendarPicker && dateRangePickerState.selectedEndDateMillis != null) {
                dateFormat.format(Date(dateRangePickerState.selectedEndDateMillis!!))
            } else {
                manualEndDate
            }
        }
    }

    val filteredGrowth = remember(startDateStr, endDateStr, allGrowthRecords) {
        allGrowthRecords.filter { it.date >= startDateStr && it.date <= endDateStr }
    }
    val filteredAppointments = remember(startDateStr, endDateStr, allAppointments) {
        allAppointments.filter { it.date >= startDateStr && it.date <= endDateStr }
    }
    val filteredTemperatures = remember(startDateStr, endDateStr, allTemperatures) {
        allTemperatures.filter { it.date >= startDateStr && it.date <= endDateStr }
    }

    val reportContent by remember(
        profile, startDateStr, endDateStr,
        filteredGrowth, filteredAppointments,
        filteredTemperatures, allTreatments, allVaccines
    ) {
        derivedStateOf {
            ReportExporter.buildReportText(
                profile = profile,
                startDate = startDateStr,
                endDate = endDateStr,
                growthRecords = filteredGrowth,
                appointments = filteredAppointments,
                temperatures = filteredTemperatures,
                treatments = allTreatments,
                vaccines = allVaccines
            )
        }
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera Pediátrica
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Assessment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Informe Clínico Pediátrico",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Crecimiento, tratamientos, fiebre y consultas para tu pediatra",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Selector de Período y Calendario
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Período: $startDateStr al $endDateStr",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        Triple("7dias", "7 Días", today.minusDays(7)),
                        Triple("30dias", "1 Mes", today.minusMonths(1)),
                        Triple("3meses", "3 Meses", today.minusMonths(3)),
                        Triple("todo", "Todo", LocalDate.of(2020, 1, 1))
                    ).forEach { (key, label, start) ->
                        FilterChip(
                            selected = selectedPreset == key && !showCalendarPicker,
                            onClick = {
                                selectedPreset = key
                                showCalendarPicker = false
                                manualStartDate = start.toString()
                                manualEndDate = today.toString()
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showCalendarPicker = !showCalendarPicker },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (showCalendarPicker) "Ocultar Calendario" else "Elegir Fechas en Calendario",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (showCalendarPicker) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    ) {
                        DateRangePicker(
                            state = dateRangePickerState,
                            modifier = Modifier.fillMaxSize(),
                            headline = null,
                            title = null
                        )
                    }
                }
            }
        }

        // Vista Previa Visual del Contenido Clínico Incluido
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Contenido del Informe",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Formato Clínico A4",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Mini ficha del paciente
                if (profile != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${profile.name} ${profile.lastName}".trim(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = buildString {
                                    append("Edad: ${formatChildAge(profile.birthDate)}")
                                    if (profile.bloodType.isNotBlank()) append("  •  Grupo ${profile.bloodType}")
                                    if (profile.allergies.isNotBlank()) append("  •  Alergias: ${profile.allergies}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Cuadrícula de 4 módulos clínicos incluidos
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClinicalSectionSummaryTile(
                        icon = Icons.Rounded.Straighten,
                        label = "Crecimiento",
                        count = "${filteredGrowth.size}",
                        tint = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    ClinicalSectionSummaryTile(
                        icon = Icons.Rounded.Medication,
                        label = "Tratamientos",
                        count = "${allTreatments.size}",
                        tint = IndigoPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val feverCount = filteredTemperatures.count { it.celsius >= 37.5 }
                    ClinicalSectionSummaryTile(
                        icon = Icons.Rounded.Thermostat,
                        label = if (feverCount > 0) "Fiebre ($feverCount↑)" else "Temperatura",
                        count = "${filteredTemperatures.size}",
                        tint = RosePrimary,
                        modifier = Modifier.weight(1f)
                    )
                    ClinicalSectionSummaryTile(
                        icon = Icons.Rounded.EventAvailable,
                        label = "Consultas",
                        count = "${filteredAppointments.size}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                val appliedVaccinesCount = allVaccines.count { it.status == "aplicada" }
                ClinicalSectionSummaryTile(
                    icon = Icons.Rounded.Vaccines,
                    label = "Vacunas aplicadas (Carnet AR)",
                    count = "$appliedVaccinesCount",
                    tint = EmeraldSuccess,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                TextButton(
                    onClick = { showRawPreview = !showRawPreview },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showRawPreview) "Ocultar vista previa de texto" else "Ver vista previa del texto para WhatsApp",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (showRawPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showRawPreview) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = reportContent,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }

        // Opciones de Exportar y Compartir
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Exportar y Entregar al Pediatra",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                val generateCustomPdf = {
                    ReportExporter.generateStyledPdf(
                        context = context,
                        profile = profile,
                        startDate = startDateStr,
                        endDate = endDateStr,
                        growthRecords = filteredGrowth,
                        appointments = filteredAppointments,
                        temperatures = filteredTemperatures,
                        treatments = allTreatments,
                        vaccines = allVaccines
                    )
                }

                Button(
                    onClick = {
                        val pdfUri = generateCustomPdf()
                        ReportExporter.sharePdfViaWhatsApp(context, pdfUri)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Enviar Informe PDF por WhatsApp", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        ReportExporter.shareViaWhatsApp(context, reportContent)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Enviar Resumen Texto por WhatsApp", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val pdfUri = generateCustomPdf()
                        ReportExporter.shareViaEmail(
                            context = context,
                            subject = "Informe Pediátrico - ${profile?.name ?: "PequeCare"}",
                            reportText = reportContent,
                            attachmentUri = pdfUri
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Enviar por Correo Electrónico (PDF)", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        val pdfUri = generateCustomPdf()
                        ReportExporter.shareGeneralFile(context, pdfUri, "application/pdf", "Compartir Informe Pediátrico PDF")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Compartir o Guardar PDF...", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun ClinicalSectionSummaryTile(
    icon: ImageVector,
    label: String,
    count: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
