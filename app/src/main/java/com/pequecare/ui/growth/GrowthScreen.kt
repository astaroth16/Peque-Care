package com.pequecare.ui.growth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.ui.theme.AmberAccent
import com.pequecare.ui.theme.EmeraldSuccess
import com.pequecare.ui.theme.RosePrimary
import com.pequecare.util.WhoGrowthStandards
import java.util.Locale
import kotlin.math.max

enum class ChartMetric {
    PESO,
    TALLA
}

@Composable
fun GrowthScreen(
    growthRecords: List<GrowthRecordEntity>,
    childGender: String = "female",
    onAddRecordClick: () -> Unit,
    onEditRecordClick: (GrowthRecordEntity) -> Unit = {},
    onDuplicateRecordClick: (GrowthRecordEntity) -> Unit = {},
    onDeleteRecordClick: (GrowthRecordEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedMetric by remember { mutableStateOf(ChartMetric.PESO) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Cabecera Pediátrica Minimalista
        item(key = "header", contentType = "header") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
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
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Desarrollo y Crecimiento",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Percentiles pediátricos SAP / Ministerio de Salud",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = onAddRecordClick,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Registrar Peso y Estatura",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Gráfica Percentilar
        item(key = "chart", contentType = "chart") {
            GrowthCurveCard(
                records = growthRecords,
                childGender = childGender,
                selectedMetric = selectedMetric,
                onMetricChanged = { selectedMetric = it }
            )
        }

        // Encabezado del Historial
        item(key = "history_title", contentType = "section_title") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historial de Controles (${growthRecords.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Opciones en ⋮",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (growthRecords.isEmpty()) {
            item(key = "empty", contentType = "empty_state") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = "Sin controles registrados",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Añade el primer control de peso y estatura para graficar la curva percentilar de tu bebé.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(
                items = growthRecords,
                key = { it.id },
                contentType = { "growth_record_card" }
            ) { record ->
                GrowthRecordCard(
                    record = record,
                    onEdit = { onEditRecordClick(record) },
                    onDuplicate = { onDuplicateRecordClick(record) },
                    onDelete = { onDeleteRecordClick(record) }
                )
            }
        }

        item(key = "bottom_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun GrowthCurveCard(
    records: List<GrowthRecordEntity>,
    childGender: String,
    selectedMetric: ChartMetric,
    onMetricChanged: (ChartMetric) -> Unit
) {
    val isMale = childGender.lowercase() == "male" || childGender.lowercase() == "niño" || childGender.lowercase() == "m"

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Curva Percentilar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMetric == ChartMetric.PESO,
                    onClick = { onMetricChanged(ChartMetric.PESO) },
                    label = {
                        Text(
                            text = "Peso (kg)",
                            fontWeight = if (selectedMetric == ChartMetric.PESO) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedMetric == ChartMetric.TALLA,
                    onClick = { onMetricChanged(ChartMetric.TALLA) },
                    label = {
                        Text(
                            text = "Estatura (cm)",
                            fontWeight = if (selectedMetric == ChartMetric.TALLA) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            GrowthCanvasChart(
                records = records,
                isMale = isMale,
                metric = selectedMetric,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(color = RosePrimary, text = "Tu peque")
                LegendItem(color = EmeraldSuccess, text = "Mediana (P50)")
                LegendItem(color = AmberAccent, text = "Normal (P3-P97)")
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun GrowthCanvasChart(
    records: List<GrowthRecordEntity>,
    isMale: Boolean,
    metric: ChartMetric,
    modifier: Modifier = Modifier
) {
    val sortedRecords = remember(records) {
        records.sortedBy { it.ageMonths }
    }

    val maxRecordedAge = sortedRecords.maxOfOrNull { it.ageMonths } ?: 12
    val maxAge = max(maxRecordedAge + 3, 24).coerceAtMost(60)
    val minAge = 0

    val (minY, maxY) = when (metric) {
        ChartMetric.PESO -> {
            val maxWeight = sortedRecords.maxOfOrNull { it.weightKg } ?: 12.0
            val upper = max(maxWeight + 3.0, 18.0)
            2.0 to upper
        }
        ChartMetric.TALLA -> {
            val maxHeight = sortedRecords.maxOfOrNull { it.heightCm } ?: 75.0
            val upper = max(maxHeight + 8.0, 95.0)
            45.0 to upper
        }
    }

    val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val axisTextColor = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val pointLabelColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val surfaceBgColor = MaterialTheme.colorScheme.surface

    val axisPaint = remember(axisTextColor) {
        android.graphics.Paint().apply {
            color = axisTextColor
            textSize = 22f
            isAntiAlias = true
        }
    }
    val pointLabelPaint = remember(pointLabelColor) {
        android.graphics.Paint().apply {
            color = pointLabelColor
            textSize = 21f
            isFakeBoldText = true
            isAntiAlias = true
        }
    }
    val dashedGridEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f) }
    val dashedCorridorEffect = remember { PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f) }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val paddingLeft = 68f
        val paddingRight = 32f
        val paddingTop = 28f
        val paddingBottom = 42f

        val graphWidth = width - paddingLeft - paddingRight
        val graphHeight = height - paddingTop - paddingBottom

        fun getX(age: Float): Float {
            val ratio = (age - minAge) / (maxAge - minAge).toFloat()
            return paddingLeft + ratio * graphWidth
        }

        fun getY(value: Float): Float {
            val ratio = (value - minY.toFloat()) / (maxY - minY).toFloat()
            return paddingTop + (1f - ratio) * graphHeight
        }

        val ySteps = 4
        for (i in 0..ySteps) {
            val yVal = minY + (maxY - minY) * (i.toDouble() / ySteps)
            val yPos = getY(yVal.toFloat())
            drawLine(
                color = gridLineColor,
                start = Offset(paddingLeft, yPos),
                end = Offset(width - paddingRight, yPos),
                strokeWidth = 1f,
                pathEffect = dashedGridEffect
            )

            val label = when (metric) {
                ChartMetric.PESO -> String.format(Locale.US, "%.0fkg", yVal)
                ChartMetric.TALLA -> String.format(Locale.US, "%.0fcm", yVal)
            }
            drawContext.canvas.nativeCanvas.drawText(label, 6f, yPos + 7f, axisPaint)
        }

        val ageStep = if (maxAge > 36) 12 else 6
        for (m in minAge..maxAge step ageStep) {
            val xPos = getX(m.toFloat())
            drawLine(
                color = gridLineColor,
                start = Offset(xPos, paddingTop),
                end = Offset(xPos, height - paddingBottom),
                strokeWidth = 1f
            )
            drawContext.canvas.nativeCanvas.drawText("${m}m", xPos - 14f, height - 10f, axisPaint)
        }

        val p3Path = Path()
        val p50Path = Path()
        val p97Path = Path()
        val corridorPath = Path()

        var firstPoint = true

        for (m in minAge..maxAge) {
            val (p3, p50, p97) = when (metric) {
                ChartMetric.PESO -> WhoGrowthStandards.getWeightPercentiles(m, isMale)
                ChartMetric.TALLA -> WhoGrowthStandards.getHeightPercentiles(m, isMale)
            }

            val x = getX(m.toFloat())
            val y3 = getY(p3.toFloat())
            val y50 = getY(p50.toFloat())
            val y97 = getY(p97.toFloat())

            if (firstPoint) {
                p3Path.moveTo(x, y3)
                p50Path.moveTo(x, y50)
                p97Path.moveTo(x, y97)
                corridorPath.moveTo(x, y97)
                firstPoint = false
            } else {
                p3Path.lineTo(x, y3)
                p50Path.lineTo(x, y50)
                p97Path.lineTo(x, y97)
                corridorPath.lineTo(x, y97)
            }
        }

        for (m in maxAge downTo minAge) {
            val (p3, _, _) = when (metric) {
                ChartMetric.PESO -> WhoGrowthStandards.getWeightPercentiles(m, isMale)
                ChartMetric.TALLA -> WhoGrowthStandards.getHeightPercentiles(m, isMale)
            }
            corridorPath.lineTo(getX(m.toFloat()), getY(p3.toFloat()))
        }
        corridorPath.close()

        drawPath(path = corridorPath, color = AmberAccent.copy(alpha = 0.14f))
        drawPath(
            path = p3Path,
            color = AmberAccent.copy(alpha = 0.65f),
            style = Stroke(width = 2f, pathEffect = dashedCorridorEffect)
        )
        drawPath(
            path = p97Path,
            color = AmberAccent.copy(alpha = 0.65f),
            style = Stroke(width = 2f, pathEffect = dashedCorridorEffect)
        )
        drawPath(
            path = p50Path,
            color = EmeraldSuccess,
            style = Stroke(width = 3.2f)
        )

        if (sortedRecords.isNotEmpty()) {
            val childPath = Path()
            val points = ArrayList<Offset>(sortedRecords.size)
            val values = ArrayList<String>(sortedRecords.size)

            sortedRecords.forEachIndexed { idx, record ->
                val valToDraw = when (metric) {
                    ChartMetric.PESO -> record.weightKg.toFloat()
                    ChartMetric.TALLA -> record.heightCm.toFloat()
                }
                val pt = Offset(getX(record.ageMonths.toFloat()), getY(valToDraw))
                points.add(pt)
                values.add(
                    when (metric) {
                        ChartMetric.PESO -> String.format(Locale.US, "%.2f", record.weightKg).trimEnd('0').trimEnd('.')
                        ChartMetric.TALLA -> "${record.heightCm}"
                    }
                )
                if (idx == 0) childPath.moveTo(pt.x, pt.y) else childPath.lineTo(pt.x, pt.y)
            }

            drawPath(path = childPath, color = RosePrimary, style = Stroke(width = 4.5f))

            points.forEachIndexed { i, pt ->
                drawCircle(color = surfaceBgColor, radius = 8.5f, center = pt)
                drawCircle(color = RosePrimary, radius = 6f, center = pt)

                if (i == 0 || i == points.lastIndex || (points[i].x - points[i - 1].x) > 55f) {
                    drawContext.canvas.nativeCanvas.drawText(
                        values[i],
                        pt.x - 16f,
                        pt.y - 14f,
                        pointLabelPaint
                    )
                }
            }
        }
    }
}

@Composable
private fun GrowthRecordCard(
    record: GrowthRecordEntity,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = record.date,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Edad al control: ${record.ageMonths} meses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSuccess.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = record.weightStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Opciones del registro",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(18.dp)) },
                                text = { Text("Editar") },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                text = { Text("Duplicar") },
                                onClick = {
                                    menuExpanded = false
                                    onDuplicate()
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
                                text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val formattedWeight = String.format(Locale.US, "%.3f", record.weightKg).trimEnd('0').trimEnd('.')
                MetricItem(
                    label = "Peso",
                    value = "$formattedWeight kg",
                    percentile = "P${record.weightPercentile}",
                    modifier = Modifier.weight(1f)
                )
                MetricItem(
                    label = "Talla",
                    value = "${record.heightCm} cm",
                    percentile = "P${record.heightPercentile}",
                    modifier = Modifier.weight(1f)
                )
                MetricItem(
                    label = "IMC",
                    value = "${record.bmi}",
                    percentile = "P${record.bmiPercentile} • ${record.bmiStatus}",
                    modifier = Modifier.weight(1.25f)
                )
            }

            if (!record.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = record.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String, percentile: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = percentile,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
