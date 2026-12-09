package com.pequecare.ui.baby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BabyChangingStation
import androidx.compose.material.icons.rounded.ChildFriendly
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pequecare.data.local.entity.BabyFeedingEntity
import com.pequecare.data.local.entity.DiaperCareEntity
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.ui.components.PequeDatePickerField
import com.pequecare.ui.components.PequeTimePickerField
import com.pequecare.ui.theme.AmberAccent
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.IndigoPrimary
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.BabyCareGuidelines
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddBabyFeedingDialog(
    initialRecord: BabyFeedingEntity? = null,
    defaultFeedingType: String = "lactancia",
    suggestedNextBreast: String? = null,
    onDismissRequest: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    val today = remember { LocalDate.now().toString() }
    val nowTime = remember { LocalTime.now().format(TIME_FMT) }

    var feedingType by remember(initialRecord, defaultFeedingType) {
        mutableStateOf(initialRecord?.feedingType ?: defaultFeedingType)
    }
    var date by remember(initialRecord) { mutableStateOf(initialRecord?.date ?: today) }
    var time by remember(initialRecord) { mutableStateOf(initialRecord?.time ?: nowTime) }

    // Campos de lactancia materna (con cronómetro integrado izquierdo/derecho)
    var breastSide by remember(initialRecord, suggestedNextBreast) {
        mutableStateOf(initialRecord?.breastSide ?: suggestedNextBreast ?: "izquierdo")
    }
    var leftSeconds by remember(initialRecord) { mutableIntStateOf((initialRecord?.leftDurationMinutes ?: 0) * 60) }
    var rightSeconds by remember(initialRecord) { mutableIntStateOf((initialRecord?.rightDurationMinutes ?: 0) * 60) }
    var activeTimerSide by remember { mutableStateOf<String?>(null) } // "izquierdo" | "derecho" | null
    var manualLeftText by remember(initialRecord) {
        mutableStateOf(initialRecord?.leftDurationMinutes?.takeIf { it > 0 }?.toString() ?: "")
    }
    var manualRightText by remember(initialRecord) {
        mutableStateOf(initialRecord?.rightDurationMinutes?.takeIf { it > 0 }?.toString() ?: "")
    }

    LaunchedEffect(activeTimerSide) {
        while (activeTimerSide != null) {
            delay(1000L)
            if (activeTimerSide == "izquierdo") {
                leftSeconds += 1
                manualLeftText = ((leftSeconds + 59) / 60).toString()
            } else if (activeTimerSide == "derecho") {
                rightSeconds += 1
                manualRightText = ((rightSeconds + 59) / 60).toString()
            }
        }
    }

    // Campos de fórmula / leche
    var amountMlText by remember(initialRecord) { mutableStateOf(initialRecord?.amountMl?.toString() ?: "90") }
    var formulaBrand by remember(initialRecord) { mutableStateOf(initialRecord?.formulaBrand ?: "") }
    var notes by remember(initialRecord) { mutableStateOf(initialRecord?.notes ?: "") }

    val feedingTypes = listOf(
        "lactancia" to "Lactancia",
        "formula" to "Fórmula",
        "leche_extraida" to "Leche extraída",
        "leche_vaca" to "Otra leche"
    )

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                imageVector = if (feedingType == "lactancia") Icons.Rounded.ChildFriendly else Icons.Rounded.LocalDrink,
                contentDescription = null,
                tint = if (feedingType == "lactancia") RosePrimary else IndigoPrimary
            )
        },
        title = {
            Text(
                text = if (initialRecord != null) "Editar Toma del Bebé" else "Registrar Toma del Bebé",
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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    feedingTypes.forEach { (key, label) ->
                        FilterChip(
                            selected = feedingType == key,
                            onClick = {
                                activeTimerSide = null
                                feedingType = key
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PequeDatePickerField(
                        label = "Fecha",
                        selectedDate = date,
                        onDateSelected = { date = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    PequeTimePickerField(
                        label = "Hora",
                        selectedTime = time,
                        onTimeSelected = { time = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (feedingType == "lactancia") {
                    if (!suggestedNextBreast.isNullOrBlank() && initialRecord == null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = RosePrimary.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Sugerencia por alternancia: iniciar con ${BabyCareGuidelines.breastSideLabel(suggestedNextBreast)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RosePrimary
                                )
                            }
                        }
                    }

                    // Cronómetro rápido de pecho Izquierdo / Derecho
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cronómetro de lactancia",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        activeTimerSide = null
                                        leftSeconds = 0
                                        rightSeconds = 0
                                        manualLeftText = ""
                                        manualRightText = ""
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reiniciar", modifier = Modifier.size(18.dp))
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val leftRunning = activeTimerSide == "izquierdo"
                                val rightRunning = activeTimerSide == "derecho"
                                val leftFmt = String.format(Locale.US, "%02d:%02d", leftSeconds / 60, leftSeconds % 60)
                                val rightFmt = String.format(Locale.US, "%02d:%02d", rightSeconds / 60, rightSeconds % 60)

                                Button(
                                    onClick = {
                                        activeTimerSide = if (leftRunning) null else "izquierdo"
                                        breastSide = if (rightSeconds > 0 || (manualRightText.toIntOrNull() ?: 0) > 0) "ambos" else "izquierdo"
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (leftRunning) RosePrimary else MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (leftRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Izq $leftFmt", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        activeTimerSide = if (rightRunning) null else "derecho"
                                        breastSide = if (leftSeconds > 0 || (manualLeftText.toIntOrNull() ?: 0) > 0) "ambos" else "derecho"
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (rightRunning) RosePrimary else IndigoPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (rightRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Der $rightFmt", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text("Lado utilizado:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("izquierdo" to "Izquierdo", "derecho" to "Derecho", "ambos" to "Ambos").forEach { (key, label) ->
                            FilterChip(
                                selected = breastSide == key,
                                onClick = { breastSide = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = manualLeftText,
                            onValueChange = { manualLeftText = it.filter { c -> c.isDigit() } },
                            label = { Text("Min. Izq.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualRightText,
                            onValueChange = { manualRightText = it.filter { c -> c.isDigit() } },
                            label = { Text("Min. Der.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Text("Cantidad rápida (ml):", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(30, 60, 90, 120, 150, 180, 210, 240).forEach { ml ->
                            FilterChip(
                                selected = amountMlText == ml.toString(),
                                onClick = { amountMlText = ml.toString() },
                                label = { Text("$ml ml", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = amountMlText,
                        onValueChange = { amountMlText = it.filter { c -> c.isDigit() } },
                        label = { Text("Cantidad (ml) *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = formulaBrand,
                        onValueChange = { formulaBrand = it },
                        label = {
                            Text(
                                when (feedingType) {
                                    "formula" -> "Marca / Etapa (ej. Fórmula Etapa 1)"
                                    "leche_extraida" -> "Origen (ej. Leche de heladera / descongelada)"
                                    else -> "Tipo de leche (ej. Entera, fortificada)"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones (agarre, reflujo, eructo...)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val isFormulaValid = feedingType == "lactancia" || (amountMlText.toIntOrNull() ?: 0) > 0
            Button(
                enabled = isFormulaValid,
                onClick = {
                    activeTimerSide = null
                    val leftMin = manualLeftText.toIntOrNull() ?: ((leftSeconds + 59) / 60)
                    val rightMin = manualRightText.toIntOrNull() ?: ((rightSeconds + 59) / 60)
                    val finalSide = if (feedingType == "lactancia") {
                        when {
                            leftMin > 0 && rightMin > 0 -> "ambos"
                            leftMin > 0 && breastSide == "derecho" -> "ambos"
                            rightMin > 0 && breastSide == "izquierdo" -> "ambos"
                            else -> breastSide
                        }
                    } else null
                    val totalMin = if (feedingType == "lactancia") (leftMin + rightMin).coerceAtLeast(1) else 0
                    val ml = if (feedingType != "lactancia") amountMlText.toIntOrNull() else null
                    onConfirm(
                        feedingType,
                        date,
                        time,
                        finalSide,
                        if (feedingType == "lactancia") leftMin else 0,
                        if (feedingType == "lactancia") rightMin else 0,
                        totalMin,
                        ml,
                        if (feedingType != "lactancia") formulaBrand else "",
                        notes.takeIf { it.isNotBlank() }
                    )
                }
            ) {
                Text("Guardar Toma")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                activeTimerSide = null
                onDismissRequest()
            }) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMilkExtractionDialog(
    initialRecord: MilkExtractionEntity? = null,
    onDismissRequest: () -> Unit,
    onConfirm: (
        date: String,
        time: String,
        side: String,
        leftAmountMl: Int,
        rightAmountMl: Int,
        durationMinutes: Int,
        storageLocation: String,
        status: String,
        notes: String?
    ) -> Unit
) {
    val today = remember { LocalDate.now().toString() }
    val nowTime = remember { LocalTime.now().format(TIME_FMT) }

    var date by remember(initialRecord) { mutableStateOf(initialRecord?.date ?: today) }
    var time by remember(initialRecord) { mutableStateOf(initialRecord?.time ?: nowTime) }
    var side by remember(initialRecord) { mutableStateOf(initialRecord?.side ?: "ambos") }
    var leftMlText by remember(initialRecord) { mutableStateOf(initialRecord?.leftAmountMl?.toString() ?: "60") }
    var rightMlText by remember(initialRecord) { mutableStateOf(initialRecord?.rightAmountMl?.toString() ?: "60") }
    var durationText by remember(initialRecord) { mutableStateOf(initialRecord?.durationMinutes?.takeIf { it > 0 }?.toString() ?: "15") }
    var storageLocation by remember(initialRecord) { mutableStateOf(initialRecord?.storageLocation ?: "heladera") }
    var status by remember(initialRecord) { mutableStateOf(initialRecord?.status ?: "almacenada") }
    var notes by remember(initialRecord) { mutableStateOf(initialRecord?.notes ?: "") }

    val leftMl = if (side == "derecho") 0 else (leftMlText.toIntOrNull() ?: 0)
    val rightMl = if (side == "izquierdo") 0 else (rightMlText.toIntOrNull() ?: 0)
    val totalMl = leftMl + rightMl
    val computedExpiry = remember(date, time, storageLocation) {
        BabyCareGuidelines.calculateMilkExpiration(date, time, storageLocation)
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (initialRecord != null) "Editar Extracción de Leche" else "Extracción de Leche Materna",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PequeDatePickerField(
                        label = "Fecha",
                        selectedDate = date,
                        onDateSelected = { date = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    PequeTimePickerField(
                        label = "Hora",
                        selectedTime = time,
                        onTimeSelected = { time = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                Text("Pecho extraído:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ambos" to "Ambos", "izquierdo" to "Izquierdo", "derecho" to "Derecho").forEach { (key, label) ->
                        FilterChip(
                            selected = side == key,
                            onClick = { side = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (side != "derecho") {
                        OutlinedTextField(
                            value = leftMlText,
                            onValueChange = { leftMlText = it.filter { c -> c.isDigit() } },
                            label = { Text("Izquierdo (ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (side != "izquierdo") {
                        OutlinedTextField(
                            value = rightMlText,
                            onValueChange = { rightMlText = it.filter { c -> c.isDigit() } },
                            label = { Text("Derecho (ml)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSuccess.copy(alpha = 0.13f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total extraído:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "$totalMl ml",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldSuccess
                        )
                    }
                }

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                    label = { Text("Duración de extracción (minutos)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Conservación (Guía SAP / MinSal):", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "ambiente" to "Ambiente (4h)",
                        "heladera" to "Heladera (3-4d)",
                        "congelador" to "Congelador (14d)",
                        "freezer" to "Freezer (6m)",
                        "consumida" to "Uso inmediato"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = storageLocation == key,
                            onClick = {
                                storageLocation = key
                                status = if (key == "consumida") "consumida" else "almacenada"
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (computedExpiry.isNotBlank() && storageLocation != "consumida") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoPrimary.copy(alpha = 0.11f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Vencimiento estimado: $computedExpiry",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoPrimary
                            )
                        }
                    }
                }

                if (initialRecord != null) {
                    Text("Estado del lote:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("almacenada" to "Almacenada", "consumida" to "Consumida", "descartada" to "Descartada").forEach { (key, label) ->
                            FilterChip(
                                selected = status == key,
                                onClick = { status = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Etiqueta / Notas (bolsa, frasco vidrio, etc.)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = totalMl > 0,
                onClick = {
                    onConfirm(
                        date,
                        time,
                        side,
                        leftMl,
                        rightMl,
                        durationText.toIntOrNull() ?: 0,
                        storageLocation,
                        status,
                        notes.takeIf { it.isNotBlank() }
                    )
                }
            ) {
                Text("Guardar Extracción")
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
fun AddDiaperCareDialog(
    initialRecord: DiaperCareEntity? = null,
    defaultCategory: String = "panal",
    onDismissRequest: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    val today = remember { LocalDate.now().toString() }
    val nowTime = remember { LocalTime.now().format(TIME_FMT) }

    var category by remember(initialRecord, defaultCategory) {
        mutableStateOf(initialRecord?.recordCategory ?: defaultCategory)
    }
    var date by remember(initialRecord) { mutableStateOf(initialRecord?.date ?: today) }
    var time by remember(initialRecord) { mutableStateOf(initialRecord?.time ?: nowTime) }

    var diaperType by remember(initialRecord) { mutableStateOf(initialRecord?.diaperType?.ifBlank { "mojado" } ?: "mojado") }
    var stoolColor by remember(initialRecord) { mutableStateOf(initialRecord?.stoolColor ?: "mostaza") }
    var stoolConsistency by remember(initialRecord) { mutableStateOf(initialRecord?.stoolConsistency ?: "blanda") }
    var rashPresent by remember(initialRecord) { mutableStateOf(initialRecord?.rashPresent ?: false) }

    var careSubtype by remember(initialRecord) { mutableStateOf(initialRecord?.careSubtype?.ifBlank { "vitamina_d" } ?: "vitamina_d") }
    var durationText by remember(initialRecord) { mutableStateOf(initialRecord?.durationMinutes?.takeIf { it > 0 }?.toString() ?: "") }
    var notes by remember(initialRecord) { mutableStateOf(initialRecord?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                imageVector = Icons.Rounded.BabyChangingStation,
                contentDescription = null,
                tint = AmberAccent
            )
        },
        title = {
            Text(
                text = if (initialRecord != null) "Editar Pañal / Cuidado" else "Pañales y Cuidados (0-2 años)",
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = category == "panal",
                        onClick = { category = "panal" },
                        label = { Text("Cambio de Pañal") }
                    )
                    FilterChip(
                        selected = category == "cuidado",
                        onClick = { category = "cuidado" },
                        label = { Text("Cuidado / Hito") }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PequeDatePickerField(
                        label = "Fecha",
                        selectedDate = date,
                        onDateSelected = { date = it },
                        modifier = Modifier.weight(1.2f)
                    )
                    PequeTimePickerField(
                        label = "Hora",
                        selectedTime = time,
                        onTimeSelected = { time = it },
                        modifier = Modifier.weight(0.9f)
                    )
                }

                if (category == "panal") {
                    Text("Estado del pañal:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "mojado" to "Mojado (Pis)",
                            "sucio" to "Sucio (Caca)",
                            "mixto" to "Mixto (Ambos)",
                            "seco" to "Seco"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = diaperType == key,
                                onClick = { diaperType = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (diaperType == "sucio" || diaperType == "mixto") {
                        Text("Color de deposición:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "meconio" to "Meconio",
                                "mostaza" to "Mostaza",
                                "verdoso" to "Verdoso",
                                "marron" to "Marrón",
                                "alerta" to "Blanco/Rojo"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = stoolColor == key,
                                    onClick = { stoolColor = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        if (stoolColor == "alerta") {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Deposiciones blanquecinas, negras (luego del meconio) o con sangre requieren consulta pediátrica.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }

                        Text("Consistencia:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                "liquida" to "Líquida",
                                "blanda" to "Blanda",
                                "pastosa" to "Pastosa",
                                "dura" to "Dura"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = stoolConsistency == key,
                                    onClick = { stoolConsistency = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Paspadura / dermatitis del pañal",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Switch(checked = rashPresent, onCheckedChange = { rashPresent = it })
                    }
                } else {
                    Text("Tipo de cuidado:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "vitamina_d" to "Vitamina D / ACD",
                            "bano" to "Baño",
                            "cordon" to "Cordón umbilical",
                            "tummy_time" to "Boca abajo",
                            "colicos" to "Cólicos / Masajes",
                            "hito" to "Hito desarrollo"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = careSubtype == key,
                                onClick = { careSubtype = key },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (careSubtype == "tummy_time" || careSubtype == "bano" || careSubtype == "colicos") {
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                            label = { Text("Duración (minutos)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observaciones (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val isStool = category == "panal" && (diaperType == "sucio" || diaperType == "mixto")
                    onConfirm(
                        category,
                        date,
                        time,
                        if (category == "panal") diaperType else "",
                        if (isStool) stoolColor else "",
                        if (isStool) stoolConsistency else "",
                        if (category == "panal") rashPresent else false,
                        if (category == "cuidado") careSubtype else "",
                        if (category == "cuidado") (durationText.toIntOrNull() ?: 0) else 0,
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
