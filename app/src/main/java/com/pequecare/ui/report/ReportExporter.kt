package com.pequecare.ui.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import com.pequecare.data.local.entity.VaccineRecordEntity
import com.pequecare.ui.dashboard.formatChildAge
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale

object ReportExporter {

    // Paleta clínica pediátrica sincronizada con el tema de la app
    private val COLOR_TEAL_PRIMARY = Color.rgb(31, 122, 112)      // #1F7A70
    private val COLOR_TEAL_DARK = Color.rgb(20, 88, 81)           // #145851
    private val COLOR_TEAL_SOFT = Color.rgb(227, 244, 241)        // #E3F4F1
    private val COLOR_ROSE_ALERT = Color.rgb(212, 101, 114)       // #D46572
    private val COLOR_ROSE_SOFT = Color.rgb(253, 232, 235)        // #FDE8EB
    private val COLOR_EMERALD = Color.rgb(43, 142, 99)            // #2B8E63
    private val COLOR_EMERALD_SOFT = Color.rgb(226, 245, 236)     // #E2F5EC
    private val COLOR_AMBER = Color.rgb(212, 132, 62)             // #D4843E
    private val COLOR_AMBER_SOFT = Color.rgb(255, 241, 227)       // #FFF1E3
    private val COLOR_INDIGO = Color.rgb(71, 118, 180)            // #4776B4
    private val COLOR_INDIGO_SOFT = Color.rgb(230, 240, 252)      // #E6F0FC
    private val COLOR_SLATE_DARK = Color.rgb(24, 36, 34)          // #182422
    private val COLOR_SLATE_MEDIUM = Color.rgb(86, 104, 101)      // #566865
    private val COLOR_SLATE_MUTED = Color.rgb(122, 140, 137)
    private val COLOR_SURFACE_TINT = Color.rgb(246, 250, 249)     // #F6FAF9
    private val COLOR_HAIRLINE = Color.rgb(223, 233, 230)         // #DFE9E6

    /**
     * Construye un resumen clínico pediátrico estructurado y limpio para compartir
     * por WhatsApp o Correo Electrónico (sin rutinas diarias).
     */
    fun buildReportText(
        profile: ChildProfileEntity?,
        startDate: String,
        endDate: String,
        growthRecords: List<GrowthRecordEntity>,
        appointments: List<MedicalAppointmentEntity>,
        temperatures: List<TemperatureRecordEntity>,
        treatments: List<MedicationTreatmentEntity>,
        vaccines: List<VaccineRecordEntity> = emptyList()
    ): String {
        val sb = StringBuilder()
        val fullName = "${profile?.name ?: "Sin nombre"} ${profile?.lastName ?: ""}".trim()
        val ageText = profile?.birthDate?.takeIf { it.isNotBlank() }?.let { formatChildAge(it) } ?: "N/D"
        val genderText = when (profile?.gender?.lowercase()) {
            "male", "niño", "m" -> "Masculino"
            "female", "niña", "f" -> "Femenino"
            else -> "N/D"
        }

        sb.appendLine("*INFORME CLÍNICO PEDIÁTRICO — PEQUECARE*")
        sb.appendLine("Período evaluado: $startDate al $endDate")
        sb.appendLine("——————————————————————")
        sb.appendLine("*Paciente:* $fullName ($ageText)")
        sb.appendLine("*Nacimiento:* ${profile?.birthDate ?: "N/D"}  |  *Sexo:* $genderText")
        sb.appendLine("*Grupo sanguíneo:* ${profile?.bloodType?.ifBlank { "N/D" } ?: "N/D"}")
        sb.appendLine("*Alergias:* ${profile?.allergies?.ifBlank { "Ninguna declarada" } ?: "Ninguna declarada"}")
        if (!profile?.pediatricianName.isNullOrBlank()) {
            val clinicPart = profile.clinicName.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
            sb.appendLine("*Pediatra de cabecera:* ${profile.pediatricianName}$clinicPart")
        }
        sb.appendLine()

        // 1. ANTROPOMETRÍA Y CRECIMIENTO
        sb.appendLine("*1. CRECIMIENTO Y PERCENTILES (SAP / OMS)*")
        if (growthRecords.isEmpty()) {
            sb.appendLine("Sin controles antropométricos registrados en el período.")
        } else {
            growthRecords.forEach { g ->
                val weightStr = String.format(Locale.US, "%.3f", g.weightKg).trimEnd('0').trimEnd('.')
                sb.appendLine("• ${g.date} (${g.ageMonths}m): Peso $weightStr kg (P${g.weightPercentile}) | Talla ${g.heightCm} cm (P${g.heightPercentile}) | IMC ${g.bmi} (P${g.bmiPercentile}, ${g.bmiStatus})")
                if (!g.notes.isNullOrBlank()) sb.appendLine("  Obs.: ${g.notes}")
            }
        }
        sb.appendLine()

        // 2. TRATAMIENTOS FARMACOLÓGICOS
        sb.appendLine("*2. TRATAMIENTOS FARMACOLÓGICOS*")
        if (treatments.isEmpty()) {
            sb.appendLine("Sin medicación ni tratamientos registrados.")
        } else {
            treatments.forEach { t ->
                val formulaPart = if (t.formula.isNotBlank()) " (${t.formula})" else ""
                val freqPart = if (t.frequencyMinutes > 0) "c/${t.frequencyHours}h ${t.frequencyMinutes}m" else "c/${t.frequencyHours}h"
                sb.appendLine("• ${t.name}$formulaPart — ${t.dosage} $freqPart por ${t.durationDays} días [${t.status}]")
                if (!t.notes.isNullOrBlank()) sb.appendLine("  Indicaciones: ${t.notes}")
            }
        }
        sb.appendLine()

        // 3. CONTROL TÉRMICO / FIEBRE
        sb.appendLine("*3. CONTROL DE TEMPERATURA Y FIEBRE*")
        if (temperatures.isEmpty()) {
            sb.appendLine("Sin episodios térmicos registrados en el período.")
        } else {
            temperatures.forEach { temp ->
                val tag = when {
                    temp.celsius >= 38.0 -> "FIEBRE"
                    temp.celsius >= 37.5 -> "FEBRÍCULA"
                    else -> "NORMAL"
                }
                val symptoms = temp.symptoms.ifBlank { "Sin síntomas reportados" }
                val med = temp.medicationGiven?.takeIf { it.isNotBlank() }?.let { " | Antitérmico: $it" } ?: ""
                sb.appendLine("• ${temp.date} ${temp.time} hs — ${temp.celsius} °C [$tag] | Síntomas: $symptoms$med")
                if (!temp.notes.isNullOrBlank()) sb.appendLine("  Nota: ${temp.notes}")
            }
        }
        sb.appendLine()

        // 4. CONSULTAS Y TURNOS MÉDICOS
        sb.appendLine("*4. CONSULTAS MÉDICAS*")
        if (appointments.isEmpty()) {
            sb.appendLine("Sin consultas agendadas o realizadas en el período.")
        } else {
            appointments.forEach { appt ->
                val clinic = appt.clinic.ifBlank { "Consultorio" }
                val reason = appt.reason.ifBlank { "Control pediátrico" }
                sb.appendLine("• ${appt.date} ${appt.time} hs — ${appt.doctorName} (${appt.specialty}) en $clinic | Motivo: $reason [${appt.status}]")
                if (!appt.notes.isNullOrBlank()) sb.appendLine("  Nota: ${appt.notes}")
            }
        }
        sb.appendLine()

        // 5. CARNET DE VACUNACIÓN (CALENDARIO NACIONAL ARGENTINA)
        val appliedVaccines = vaccines.filter { it.status == "aplicada" }
        sb.appendLine("*5. CARNET DE VACUNACIÓN (CALENDARIO NACIONAL AR)*")
        if (appliedVaccines.isEmpty()) {
            sb.appendLine("Sin dosis de vacunas registradas como aplicadas.")
        } else {
            appliedVaccines.forEach { v ->
                val datePart = v.appliedDate?.takeIf { it.isNotBlank() } ?: "Fecha N/D"
                val lotPart = v.lotNumber.takeIf { it.isNotBlank() }?.let { " | Lote: $it" } ?: ""
                val centerPart = v.healthCenter.takeIf { it.isNotBlank() }?.let { " | $it" } ?: ""
                sb.appendLine("• ${v.name} (${v.doseLabel}) — Aplicada: $datePart$lotPart$centerPart")
                if (!v.notes.isNullOrBlank()) sb.appendLine("  Obs.: ${v.notes}")
            }
        }
        sb.appendLine()
        sb.appendLine("——————————————————————")
        sb.appendLine("Generado con PequeCare • ${LocalDate.now()}")

        return sb.toString()
    }

    /**
     * Genera un archivo PDF clínico pediátrico minimalista y moderno en formato A4 (595 x 842 pt),
     * exclusivo para entrega al pediatra (sin rutinas diarias).
     */
    fun generateStyledPdf(
        context: Context,
        profile: ChildProfileEntity?,
        startDate: String,
        endDate: String,
        growthRecords: List<GrowthRecordEntity>,
        appointments: List<MedicalAppointmentEntity>,
        temperatures: List<TemperatureRecordEntity>,
        treatments: List<MedicationTreatmentEntity>,
        vaccines: List<VaccineRecordEntity> = emptyList()
    ): Uri {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 36f
        val contentWidth = pageWidth - (marginX * 2) // 523 pt

        val fontRegular = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val fontBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

        // Paints principales
        val headerBgPaint = Paint().apply { color = COLOR_TEAL_PRIMARY; isAntiAlias = true }
        val headerAccentPaint = Paint().apply { color = COLOR_TEAL_DARK; isAntiAlias = true }
        val whiteFillPaint = Paint().apply { color = Color.WHITE; isAntiAlias = true }
        val softSurfacePaint = Paint().apply { color = COLOR_SURFACE_TINT; isAntiAlias = true }
        val borderPaint = Paint().apply {
            color = COLOR_HAIRLINE
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
            isAntiAlias = true
        }
        val dividerPaint = Paint().apply {
            color = COLOR_HAIRLINE
            strokeWidth = 0.8f
            isAntiAlias = true
        }
        val accentFillPaint = Paint().apply { style = Paint.Style.FILL; isAntiAlias = true }

        val titleWhitePaint = Paint().apply {
            color = Color.WHITE
            textSize = 16.5f
            typeface = fontBold
            isAntiAlias = true
        }
        val subtitleWhitePaint = Paint().apply {
            color = Color.argb(225, 255, 255, 255)
            textSize = 8.8f
            typeface = fontRegular
            isAntiAlias = true
        }
        val badgeWhiteBoldPaint = Paint().apply {
            color = Color.WHITE
            textSize = 8f
            typeface = fontBold
            isAntiAlias = true
        }
        val patientNamePaint = Paint().apply {
            color = COLOR_SLATE_DARK
            textSize = 13.5f
            typeface = fontBold
            isAntiAlias = true
        }
        val labelPaint = Paint().apply {
            color = COLOR_SLATE_MUTED
            textSize = 7.6f
            typeface = fontBold
            isAntiAlias = true
        }
        val valuePaint = Paint().apply {
            color = COLOR_SLATE_DARK
            textSize = 8.8f
            typeface = fontRegular
            isAntiAlias = true
        }
        val valueBoldPaint = Paint().apply {
            color = COLOR_SLATE_DARK
            textSize = 9.2f
            typeface = fontBold
            isAntiAlias = true
        }
        val kpiValuePaint = Paint().apply {
            color = COLOR_SLATE_DARK
            textSize = 12f
            typeface = fontBold
            isAntiAlias = true
        }
        val kpiSubPaint = Paint().apply {
            color = COLOR_TEAL_PRIMARY
            textSize = 7.8f
            typeface = fontBold
            isAntiAlias = true
        }
        val sectionTitlePaint = Paint().apply {
            color = COLOR_TEAL_DARK
            textSize = 10.2f
            typeface = fontBold
            isAntiAlias = true
        }
        val tableHeaderPaint = Paint().apply {
            color = COLOR_TEAL_DARK
            textSize = 8f
            typeface = fontBold
            isAntiAlias = true
        }
        val detailPaint = Paint().apply {
            color = COLOR_SLATE_MEDIUM
            textSize = 8.4f
            typeface = fontRegular
            isAntiAlias = true
        }
        val pillTextPaint = Paint().apply {
            textSize = 7.6f
            typeface = fontBold
            isAntiAlias = true
        }
        val footerPaint = Paint().apply {
            color = COLOR_SLATE_MUTED
            textSize = 7.8f
            typeface = fontRegular
            isAntiAlias = true
        }

        fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            if (text.isBlank()) return emptyList()
            val words = text.trim().split(Regex("\\s+"))
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }

        fun drawMedicalEmblem(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
            accentFillPaint.color = Color.argb(42, 255, 255, 255)
            canvas.drawCircle(cx, cy, radius, accentFillPaint)
            val armLen = radius * 0.52f
            val armThick = radius * 0.22f
            canvas.drawRoundRect(
                RectF(cx - armThick, cy - armLen, cx + armThick, cy + armLen),
                2f, 2f, whiteFillPaint
            )
            canvas.drawRoundRect(
                RectF(cx - armLen, cy - armThick, cx + armLen, cy + armThick),
                2f, 2f, whiteFillPaint
            )
        }

        fun drawPill(canvas: Canvas, x: Float, y: Float, text: String, bgColor: Int, textColor: Int): Float {
            pillTextPaint.color = textColor
            val textW = pillTextPaint.measureText(text)
            val pillW = textW + 12f
            val pillH = 14f
            accentFillPaint.color = bgColor
            canvas.drawRoundRect(RectF(x, y, x + pillW, y + pillH), 4f, 4f, accentFillPaint)
            canvas.drawText(text, x + 6f, y + 10f, pillTextPaint)
            return pillW
        }

        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var currentPage = pdfDocument.startPage(pageInfo)
        var canvas = currentPage.canvas

        val fullName = "${profile?.name ?: "Paciente sin registrar"} ${profile?.lastName ?: ""}".trim()

        fun drawFooter() {
            canvas.drawLine(marginX, pageHeight - 36f, pageWidth - marginX, pageHeight - 36f, dividerPaint)
            canvas.drawText(
                "PequeCare  •  Informe Clínico Pediátrico  •  Uso informativo para consulta médica",
                marginX,
                pageHeight - 22f,
                footerPaint
            )
            val rightLabel = "Emitido: ${LocalDate.now()}  |  Pág. $pageNum"
            val rightW = footerPaint.measureText(rightLabel)
            canvas.drawText(rightLabel, pageWidth - marginX - rightW, pageHeight - 22f, footerPaint)
        }

        fun drawFirstPageHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 74f, headerBgPaint)
            canvas.drawRect(0f, 70f, pageWidth.toFloat(), 74f, headerAccentPaint)

            drawMedicalEmblem(canvas, marginX + 16f, 36f, 16f)
            canvas.drawText("INFORME CLÍNICO PEDIÁTRICO", marginX + 42f, 33f, titleWhitePaint)
            canvas.drawText("PequeCare  •  Resumen médico para control pediátrico", marginX + 42f, 49f, subtitleWhitePaint)

            // Píldora del período a la derecha
            val periodLabel = "Período: $startDate a $endDate"
            val pWidth = badgeWhiteBoldPaint.measureText(periodLabel) + 16f
            val pLeft = pageWidth - marginX - pWidth
            accentFillPaint.color = Color.argb(46, 255, 255, 255)
            canvas.drawRoundRect(RectF(pLeft, 24f, pageWidth - marginX, 46f), 11f, 11f, accentFillPaint)
            canvas.drawText(periodLabel, pLeft + 8f, 38f, badgeWhiteBoldPaint)
        }

        fun drawContinuationHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 36f, headerBgPaint)
            canvas.drawText(
                "PequeCare  •  Informe Clínico Pediátrico — $fullName (Continuación)",
                marginX,
                22f,
                Paint(badgeWhiteBoldPaint).apply { textSize = 9.5f }
            )
        }

        drawFirstPageHeader()

        var currentY = 88f

        fun ensureSpace(neededHeight: Float) {
            if (currentY + neededHeight > pageHeight - 48f) {
                drawFooter()
                pdfDocument.finishPage(currentPage)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                currentPage = pdfDocument.startPage(pageInfo)
                canvas = currentPage.canvas
                drawContinuationHeader()
                currentY = 50f
            }
        }

        // ============================================================
        // FICHA CLÍNICA DEL PACIENTE
        // ============================================================
        val hasAllergies = !profile?.allergies.isNullOrBlank()
        val patientCardH = if (hasAllergies) 78f else 64f
        val patientRect = RectF(marginX, currentY, pageWidth - marginX, currentY + patientCardH)
        canvas.drawRoundRect(patientRect, 10f, 10f, softSurfacePaint)
        canvas.drawRoundRect(patientRect, 10f, 10f, borderPaint)

        // Barra vertical de acento clínico a la izquierda
        accentFillPaint.color = COLOR_TEAL_PRIMARY
        canvas.drawRoundRect(RectF(marginX, currentY, marginX + 5f, currentY + patientCardH), 3f, 3f, accentFillPaint)

        val ageStr = profile?.birthDate?.takeIf { it.isNotBlank() }?.let { formatChildAge(it) } ?: "N/D"
        val sexStr = when (profile?.gender?.lowercase()) {
            "male", "niño", "m" -> "Masculino"
            "female", "niña", "f" -> "Femenino"
            else -> "N/D"
        }

        canvas.drawText(fullName, marginX + 16f, currentY + 20f, patientNamePaint)

        // Píldora de edad a la derecha de la ficha
        val agePillW = pillTextPaint.measureText("Edad: $ageStr") + 14f
        drawPill(
            canvas = canvas,
            x = pageWidth - marginX - agePillW - 12f,
            y = currentY + 9f,
            text = "Edad: $ageStr",
            bgColor = COLOR_TEAL_SOFT,
            textColor = COLOR_TEAL_DARK
        )

        // Fila 1 de datos clínicos
        val col1X = marginX + 16f
        val col2X = marginX + 188f
        val col3X = marginX + 356f
        val row1LabelY = currentY + 36f
        val row1ValY = currentY + 48f

        canvas.drawText("FECHA DE NACIMIENTO", col1X, row1LabelY, labelPaint)
        canvas.drawText(profile?.birthDate?.ifBlank { "N/D" } ?: "N/D", col1X, row1ValY, valuePaint)

        canvas.drawText("SEXO  /  GRUPO SANGUÍNEO", col2X, row1LabelY, labelPaint)
        val blood = profile?.bloodType?.ifBlank { "N/D" } ?: "N/D"
        canvas.drawText("$sexStr  •  $blood", col2X, row1ValY, valuePaint)

        canvas.drawText("PEDIATRA / CENTRO", col3X, row1LabelY, labelPaint)
        val pedInfo = buildString {
            append(profile?.pediatricianName?.ifBlank { "No indicado" } ?: "No indicado")
            if (!profile?.clinicName.isNullOrBlank()) {
                append(" (${profile.clinicName})")
            }
        }
        val pedClipped = wrapText(pedInfo, valuePaint, (pageWidth - marginX - 10f) - col3X).firstOrNull() ?: pedInfo
        canvas.drawText(pedClipped, col3X, row1ValY, valuePaint)

        if (hasAllergies) {
            drawPill(
                canvas = canvas,
                x = col1X,
                y = currentY + 56f,
                text = "ALERGIAS: ${profile?.allergies}",
                bgColor = COLOR_ROSE_SOFT,
                textColor = COLOR_ROSE_ALERT
            )
        }

        currentY += patientCardH + 12f

        // ============================================================
        // TIRA DE RESUMEN CLÍNICO (4 KPIs)
        // ============================================================
        val latestGrowth = growthRecords.maxByOrNull { it.date }
        val feverCount = temperatures.count { it.celsius >= 37.5 }
        val activeMedsCount = treatments.count { it.status.equals("ACTIVO", ignoreCase = true) }

        val kpiGap = 8f
        val kpiW = (contentWidth - (kpiGap * 3)) / 4f
        val kpiH = 44f

        val kpiItems = listOf(
            Triple(
                "ÚLTIMO PESO",
                latestGrowth?.let {
                    val w = String.format(Locale.US, "%.3f", it.weightKg).trimEnd('0').trimEnd('.')
                    "$w kg"
                } ?: "—",
                latestGrowth?.let { "Percentil P${it.weightPercentile}" } ?: "Sin registro"
            ),
            Triple(
                "ÚLTIMA TALLA",
                latestGrowth?.let { "${it.heightCm} cm" } ?: "—",
                latestGrowth?.let { "Percentil P${it.heightPercentile}" } ?: "Sin registro"
            ),
            Triple(
                "TRATAMIENTOS",
                "${treatments.size}",
                if (activeMedsCount > 0) "$activeMedsCount activo(s)" else "Sin activos"
            ),
            Triple(
                "CONTROL TÉRMICO",
                "${temperatures.size} reg.",
                if (feverCount > 0) "$feverCount con fiebre/febr." else "Sin fiebre"
            )
        )

        kpiItems.forEachIndexed { index, (kpiTitle, kpiVal, kpiSub) ->
            val left = marginX + index * (kpiW + kpiGap)
            val rect = RectF(left, currentY, left + kpiW, currentY + kpiH)
            canvas.drawRoundRect(rect, 8f, 8f, whiteFillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

            canvas.drawText(kpiTitle, left + 10f, currentY + 13f, labelPaint)
            canvas.drawText(kpiVal, left + 10f, currentY + 28f, kpiValuePaint)
            val subPaint = Paint(kpiSubPaint).apply {
                color = if (index == 3 && feverCount > 0) COLOR_ROSE_ALERT else COLOR_TEAL_PRIMARY
            }
            canvas.drawText(kpiSub, left + 10f, currentY + 39f, subPaint)
        }

        currentY += kpiH + 16f

        fun drawSectionHeader(number: String, title: String, countBadge: String) {
            ensureSpace(34f)
            val barRect = RectF(marginX, currentY, pageWidth - marginX, currentY + 22f)
            accentFillPaint.color = COLOR_TEAL_SOFT
            canvas.drawRoundRect(barRect, 6f, 6f, accentFillPaint)

            // Indicador numérico compacto
            accentFillPaint.color = COLOR_TEAL_PRIMARY
            canvas.drawRoundRect(RectF(marginX, currentY, marginX + 22f, currentY + 22f), 6f, 6f, accentFillPaint)
            val numW = badgeWhiteBoldPaint.measureText(number)
            canvas.drawText(number, marginX + (22f - numW) / 2f, currentY + 14.5f, badgeWhiteBoldPaint)

            canvas.drawText(title, marginX + 30f, currentY + 14.5f, sectionTitlePaint)

            val countW = labelPaint.measureText(countBadge)
            canvas.drawText(countBadge, pageWidth - marginX - countW - 10f, currentY + 14f, labelPaint)

            currentY += 28f
        }

        // ============================================================
        // SECCIÓN 1: ANTROPOMETRÍA Y CRECIMIENTO (TABLA CLÍNICA)
        // ============================================================
        drawSectionHeader("1", "ANTROPOMETRÍA Y CRECIMIENTO (SAP / OMS)", "${growthRecords.size} controles")

        if (growthRecords.isEmpty()) {
            ensureSpace(22f)
            canvas.drawText("No se registraron controles de peso y estatura en el período.", marginX + 8f, currentY + 12f, detailPaint)
            currentY += 22f
        } else {
            // Encabezado de tabla
            ensureSpace(24f)
            val colDateX = marginX + 8f
            val colAgeX = marginX + 84f
            val colWeightX = marginX + 140f
            val colHeightX = marginX + 245f
            val colBmiX = marginX + 350f
            val colStatusX = marginX + 430f

            accentFillPaint.color = COLOR_SURFACE_TINT
            canvas.drawRoundRect(RectF(marginX, currentY, pageWidth - marginX, currentY + 18f), 4f, 4f, accentFillPaint)
            canvas.drawText("FECHA", colDateX, currentY + 12f, tableHeaderPaint)
            canvas.drawText("EDAD", colAgeX, currentY + 12f, tableHeaderPaint)
            canvas.drawText("PESO (PERCENTIL)", colWeightX, currentY + 12f, tableHeaderPaint)
            canvas.drawText("TALLA (PERCENTIL)", colHeightX, currentY + 12f, tableHeaderPaint)
            canvas.drawText("IMC", colBmiX, currentY + 12f, tableHeaderPaint)
            canvas.drawText("ESTADO", colStatusX, currentY + 12f, tableHeaderPaint)
            currentY += 20f

            growthRecords.forEachIndexed { idx, g ->
                val noteLines = if (!g.notes.isNullOrBlank()) wrapText("Obs.: ${g.notes}", detailPaint, contentWidth - 20f) else emptyList()
                val rowH = 21f + (noteLines.size * 11f)
                ensureSpace(rowH + 3f)

                if (idx % 2 == 1) {
                    accentFillPaint.color = COLOR_SURFACE_TINT
                    canvas.drawRect(marginX, currentY, pageWidth - marginX, currentY + rowH, accentFillPaint)
                }

                val weightStr = String.format(Locale.US, "%.3f", g.weightKg).trimEnd('0').trimEnd('.')
                val textY = currentY + 13.5f
                canvas.drawText(g.date, colDateX, textY, valueBoldPaint)
                canvas.drawText("${g.ageMonths} m", colAgeX, textY, valuePaint)
                canvas.drawText("$weightStr kg (P${g.weightPercentile})", colWeightX, textY, valuePaint)
                canvas.drawText("${g.heightCm} cm (P${g.heightPercentile})", colHeightX, textY, valuePaint)
                canvas.drawText("${g.bmi} (P${g.bmiPercentile})", colBmiX, textY, valuePaint)

                drawPill(
                    canvas = canvas,
                    x = colStatusX,
                    y = currentY + 3.5f,
                    text = g.weightStatus.take(14),
                    bgColor = COLOR_EMERALD_SOFT,
                    textColor = COLOR_EMERALD
                )

                var noteY = currentY + 25f
                noteLines.forEach { line ->
                    canvas.drawText(line, colDateX, noteY, detailPaint)
                    noteY += 11f
                }

                canvas.drawLine(marginX, currentY + rowH, pageWidth - marginX, currentY + rowH, dividerPaint)
                currentY += rowH + 1f
            }
        }
        currentY += 12f

        // ============================================================
        // SECCIÓN 2: TRATAMIENTOS FARMACOLÓGICOS
        // ============================================================
        drawSectionHeader("2", "TRATAMIENTOS FARMACOLÓGICOS", "${treatments.size} registros")

        if (treatments.isEmpty()) {
            ensureSpace(22f)
            canvas.drawText("Sin tratamientos farmacológicos registrados.", marginX + 8f, currentY + 12f, detailPaint)
            currentY += 22f
        } else {
            treatments.forEach { t ->
                val freqStr = if (t.frequencyMinutes > 0) "cada ${t.frequencyHours}h ${t.frequencyMinutes}m" else "cada ${t.frequencyHours}h"
                val detailLine = "Dosis: ${t.dosage}  •  Frecuencia: $freqStr  •  Duración: ${t.durationDays} días (${t.startDate} al ${t.endDate})"
                val detailWrapped = wrapText(detailLine, detailPaint, contentWidth - 28f)
                val notesWrapped = if (!t.notes.isNullOrBlank()) wrapText("Indicaciones: ${t.notes}", detailPaint, contentWidth - 28f) else emptyList()
                val cardH = 24f + (detailWrapped.size * 11f) + (notesWrapped.size * 11f) + 6f

                ensureSpace(cardH + 6f)
                val rect = RectF(marginX, currentY, pageWidth - marginX, currentY + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, whiteFillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                accentFillPaint.color = COLOR_INDIGO
                canvas.drawRoundRect(RectF(marginX, currentY, marginX + 4f, currentY + cardH), 2f, 2f, accentFillPaint)

                val titleStr = if (t.formula.isNotBlank()) "${t.name} (${t.formula})" else t.name
                canvas.drawText(titleStr, marginX + 14f, currentY + 15f, valueBoldPaint)

                val isActive = t.status.equals("ACTIVO", ignoreCase = true)
                val statusLabel = if (isActive) "ACTIVO" else "CULMINADO"
                val sW = pillTextPaint.measureText(statusLabel) + 12f
                drawPill(
                    canvas = canvas,
                    x = pageWidth - marginX - sW - 10f,
                    y = currentY + 5f,
                    text = statusLabel,
                    bgColor = if (isActive) COLOR_EMERALD_SOFT else COLOR_SURFACE_TINT,
                    textColor = if (isActive) COLOR_EMERALD else COLOR_SLATE_MEDIUM
                )

                var lineY = currentY + 28f
                detailWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, detailPaint)
                    lineY += 11f
                }
                notesWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, labelPaint)
                    lineY += 11f
                }
                currentY += cardH + 6f
            }
        }
        currentY += 12f

        // ============================================================
        // SECCIÓN 3: CONTROL DE TEMPERATURA Y FIEBRE
        // ============================================================
        drawSectionHeader("3", "CONTROL DE TEMPERATURA Y EPISODIOS DE FIEBRE", "${temperatures.size} registros")

        if (temperatures.isEmpty()) {
            ensureSpace(22f)
            canvas.drawText("Sin episodios de temperatura registrados en el período.", marginX + 8f, currentY + 12f, detailPaint)
            currentY += 22f
        } else {
            temperatures.forEach { temp ->
                val isFever = temp.celsius >= 38.0
                val isMild = temp.celsius >= 37.5 && temp.celsius < 38.0
                val barColor = when {
                    isFever -> COLOR_ROSE_ALERT
                    isMild -> COLOR_AMBER
                    else -> COLOR_EMERALD
                }
                val bgBadge = when {
                    isFever -> COLOR_ROSE_SOFT
                    isMild -> COLOR_AMBER_SOFT
                    else -> COLOR_EMERALD_SOFT
                }
                val statusText = when {
                    isFever -> "FIEBRE"
                    isMild -> "FEBRÍCULA"
                    else -> "NORMAL"
                }

                val medText = temp.medicationGiven?.takeIf { it.isNotBlank() }?.let { "  •  Antitérmico: $it" } ?: ""
                val infoLine = "Síntomas: ${temp.symptoms.ifBlank { "Sin síntomas declarados" }}$medText"
                val infoWrapped = wrapText(infoLine, detailPaint, contentWidth - 28f)
                val notesWrapped = if (!temp.notes.isNullOrBlank()) wrapText("Nota: ${temp.notes}", detailPaint, contentWidth - 28f) else emptyList()
                val cardH = 24f + (infoWrapped.size * 11f) + (notesWrapped.size * 11f) + 6f

                ensureSpace(cardH + 6f)
                val rect = RectF(marginX, currentY, pageWidth - marginX, currentY + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, whiteFillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                accentFillPaint.color = barColor
                canvas.drawRoundRect(RectF(marginX, currentY, marginX + 4f, currentY + cardH), 2f, 2f, accentFillPaint)

                val tempTitlePaint = Paint(valueBoldPaint).apply {
                    color = if (isFever) COLOR_ROSE_ALERT else COLOR_SLATE_DARK
                }
                canvas.drawText("${temp.celsius} °C  —  ${temp.date} (${temp.time} hs)", marginX + 14f, currentY + 15f, tempTitlePaint)

                val sW = pillTextPaint.measureText(statusText) + 12f
                drawPill(
                    canvas = canvas,
                    x = pageWidth - marginX - sW - 10f,
                    y = currentY + 5f,
                    text = statusText,
                    bgColor = bgBadge,
                    textColor = barColor
                )

                var lineY = currentY + 28f
                infoWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, detailPaint)
                    lineY += 11f
                }
                notesWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, labelPaint)
                    lineY += 11f
                }
                currentY += cardH + 6f
            }
        }
        currentY += 12f

        // ============================================================
        // SECCIÓN 4: CONSULTAS Y TURNOS MÉDICOS
        // ============================================================
        drawSectionHeader("4", "CONSULTAS Y TURNOS MÉDICOS", "${appointments.size} registros")

        if (appointments.isEmpty()) {
            ensureSpace(22f)
            canvas.drawText("Sin consultas médicas registradas en el período.", marginX + 8f, currentY + 12f, detailPaint)
            currentY += 22f
        } else {
            appointments.forEach { appt ->
                val isPending = appt.status.equals("pendiente", ignoreCase = true) || appt.status.equals("programada", ignoreCase = true)
                val infoLine = "Centro: ${appt.clinic.ifBlank { "Consultorio" }}  •  Motivo: ${appt.reason.ifBlank { "Control pediátrico" }}"
                val infoWrapped = wrapText(infoLine, detailPaint, contentWidth - 28f)
                val notesWrapped = if (!appt.notes.isNullOrBlank()) wrapText("Nota: ${appt.notes}", detailPaint, contentWidth - 28f) else emptyList()
                val cardH = 24f + (infoWrapped.size * 11f) + (notesWrapped.size * 11f) + 6f

                ensureSpace(cardH + 6f)
                val rect = RectF(marginX, currentY, pageWidth - marginX, currentY + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, whiteFillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                accentFillPaint.color = COLOR_TEAL_PRIMARY
                canvas.drawRoundRect(RectF(marginX, currentY, marginX + 4f, currentY + cardH), 2f, 2f, accentFillPaint)

                val docHeader = "${appt.doctorName.ifBlank { "Especialista" }} (${appt.specialty.ifBlank { "Pediatría" }})  —  ${appt.date} ${appt.time} hs"
                canvas.drawText(docHeader, marginX + 14f, currentY + 15f, valueBoldPaint)

                val statusLabel = if (isPending) "PENDIENTE" else "REALIZADO"
                val sW = pillTextPaint.measureText(statusLabel) + 12f
                drawPill(
                    canvas = canvas,
                    x = pageWidth - marginX - sW - 10f,
                    y = currentY + 5f,
                    text = statusLabel,
                    bgColor = if (isPending) COLOR_INDIGO_SOFT else COLOR_EMERALD_SOFT,
                    textColor = if (isPending) COLOR_INDIGO else COLOR_EMERALD
                )

                var lineY = currentY + 28f
                infoWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, detailPaint)
                    lineY += 11f
                }
                notesWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, labelPaint)
                    lineY += 11f
                }
                currentY += cardH + 6f
            }
        }
        currentY += 12f

        // ============================================================
        // SECCIÓN 5: CARNET DE VACUNACIÓN (CALENDARIO NACIONAL AR)
        // ============================================================
        val appliedVaccinesPdf = vaccines.filter { it.status == "aplicada" }
        drawSectionHeader("5", "CARNET DE VACUNACIÓN (CALENDARIO NACIONAL AR)", "${appliedVaccinesPdf.size} aplicadas")

        if (appliedVaccinesPdf.isEmpty()) {
            ensureSpace(22f)
            canvas.drawText("Sin vacunas registradas como aplicadas.", marginX + 8f, currentY + 12f, detailPaint)
            currentY += 22f
        } else {
            appliedVaccinesPdf.forEach { v ->
                val datePart = v.appliedDate?.takeIf { it.isNotBlank() } ?: "Fecha N/D"
                val lotPart = v.lotNumber.takeIf { it.isNotBlank() }?.let { "  •  Lote: $it" } ?: ""
                val centerPart = v.healthCenter.takeIf { it.isNotBlank() }?.let { "  •  Centro: $it" } ?: ""
                val infoLine = "Etapa: ${v.stageLabel.ifBlank { "Calendario" }}  •  Aplicada: $datePart$lotPart$centerPart"
                val infoWrapped = wrapText(infoLine, detailPaint, contentWidth - 28f)
                val notesWrapped = if (!v.notes.isNullOrBlank()) wrapText("Obs.: ${v.notes}", detailPaint, contentWidth - 28f) else emptyList()
                val cardH = 24f + (infoWrapped.size * 11f) + (notesWrapped.size * 11f) + 6f

                ensureSpace(cardH + 6f)
                val rect = RectF(marginX, currentY, pageWidth - marginX, currentY + cardH)
                canvas.drawRoundRect(rect, 8f, 8f, whiteFillPaint)
                canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

                accentFillPaint.color = COLOR_EMERALD
                canvas.drawRoundRect(RectF(marginX, currentY, marginX + 4f, currentY + cardH), 2f, 2f, accentFillPaint)

                canvas.drawText("${v.name} — ${v.doseLabel}", marginX + 14f, currentY + 15f, valueBoldPaint)

                val statusLabel = "APLICADA"
                val sW = pillTextPaint.measureText(statusLabel) + 12f
                drawPill(
                    canvas = canvas,
                    x = pageWidth - marginX - sW - 10f,
                    y = currentY + 5f,
                    text = statusLabel,
                    bgColor = COLOR_EMERALD_SOFT,
                    textColor = COLOR_EMERALD
                )

                var lineY = currentY + 28f
                infoWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, detailPaint)
                    lineY += 11f
                }
                notesWrapped.forEach { line ->
                    canvas.drawText(line, marginX + 14f, lineY, labelPaint)
                    lineY += 11f
                }
                currentY += cardH + 6f
            }
        }

        // Pie de página en la última hoja
        drawFooter()
        pdfDocument.finishPage(currentPage)

        val safeName = (profile?.name ?: "PequeCare").replace(Regex("[^A-Za-z0-9_-]"), "_")
        val pdfFile = File(context.cacheDir, "Informe_Pediatrico_${safeName}.pdf")
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    }

    /**
     * Lanza un Intent nativo para compartir el reporte de texto en WhatsApp.
     */
    fun shareViaWhatsApp(context: Context, reportText: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, reportText)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareGeneralText(context, reportText)
        }
    }

    /**
     * Lanza un Intent nativo para compartir el PDF directamente por WhatsApp.
     */
    fun sharePdfViaWhatsApp(context: Context, pdfUri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareGeneralFile(context, pdfUri, "application/pdf", "Compartir Informe Pediátrico PDF")
        }
    }

    /**
     * Lanza un Intent nativo para enviar el reporte por Correo Electrónico.
     */
    fun shareViaEmail(context: Context, subject: String, reportText: String, attachmentUri: Uri? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (attachmentUri != null) "application/pdf" else "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, reportText)
            if (attachmentUri != null) {
                putExtra(Intent.EXTRA_STREAM, attachmentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Enviar informe por Email"))
    }

    /**
     * Selector general nativo de Android para compartir texto plano.
     */
    fun shareGeneralText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir Informe"))
    }

    /**
     * Selector general nativo de Android para compartir un archivo (PDF).
     */
    fun shareGeneralFile(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
