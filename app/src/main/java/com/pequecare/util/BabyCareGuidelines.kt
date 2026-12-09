package com.pequecare.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Guías y utilidades clínicas para seguimiento de bebés (0 a 24 meses) basadas en la
 * Sociedad Argentina de Pediatría (SAP) y el Ministerio de Salud de la Nación.
 */
object BabyCareGuidelines {

    const val BABY_TRACKING_MAX_AGE_MONTHS = 24
    const val NEWBORN_DAILY_WET_DIAPER_TARGET = 6

    private val DATE_TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

    /**
     * Determina si un niño/a según su fecha de nacimiento se encuentra en la etapa de
     * recién nacido / lactante (0 a 24 meses inclusive).
     */
    fun isEligibleForAutoBabyTracking(birthDateStr: String, referenceDate: LocalDate = LocalDate.now()): Boolean {
        return try {
            val birth = LocalDate.parse(birthDateStr.trim())
            if (birth.isAfter(referenceDate)) return false
            val ageMonths = WhoGrowthStandards.calculateAgeMonths(birthDateStr, referenceDate.toString())
            ageMonths in 0..BABY_TRACKING_MAX_AGE_MONTHS
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Calcula la fecha/hora límite recomendada de conservación de leche materna extraída
     * para bebé sano nacido a término (SAP / Ministerio de Salud de la Nación):
     * - Ambiente (16–29 °C): hasta 4 horas
     * - Heladera (0–4 °C, al fondo): hasta 4 días (SAP: 3 días / MinSal: 4 días -> usamos 3 días conservador)
     * - Congelador común (-15 °C): hasta 14 días (2 semanas)
     * - Freezer independiente (-18 °C o menos): hasta 6 meses
     */
    fun calculateMilkExpiration(
        extractionDateStr: String,
        extractionTimeStr: String,
        storageLocation: String
    ): String {
        val date = try { LocalDate.parse(extractionDateStr) } catch (_: Exception) { LocalDate.now() }
        val time = try { LocalTime.parse(extractionTimeStr) } catch (_: Exception) { LocalTime.now() }
        val dt = LocalDateTime.of(date, time)

        return when (storageLocation) {
            "ambiente" -> dt.plusHours(4).format(DATE_TIME_FMT)
            "heladera" -> date.plusDays(3).toString()
            "congelador" -> date.plusDays(14).toString()
            "freezer" -> date.plusMonths(6).toString()
            else -> ""
        }
    }

    fun storageLabel(storageLocation: String): String = when (storageLocation) {
        "ambiente" -> "Temp. ambiente (máx. 4 h)"
        "heladera" -> "Heladera al fondo (3-4 días)"
        "congelador" -> "Congelador común (14 días)"
        "freezer" -> "Freezer -18°C (6 meses)"
        "consumida" -> "Consumida al momento"
        else -> storageLocation
    }

    fun shortStorageLabel(storageLocation: String): String = when (storageLocation) {
        "ambiente" -> "Ambiente"
        "heladera" -> "Heladera"
        "congelador" -> "Congelador"
        "freezer" -> "Freezer"
        "consumida" -> "Consumida"
        else -> storageLocation
    }

    fun feedingTypeLabel(feedingType: String): String = when (feedingType) {
        "lactancia" -> "Lactancia materna"
        "formula" -> "Fórmula infantil"
        "leche_extraida" -> "Leche materna extraída"
        "leche_vaca" -> "Leche / Mamadera"
        else -> feedingType
    }

    fun breastSideLabel(side: String?): String = when (side) {
        "izquierdo" -> "Pecho Izquierdo"
        "derecho" -> "Pecho Derecho"
        "ambos" -> "Ambos pechos"
        else -> ""
    }

    fun diaperTypeLabel(diaperType: String): String = when (diaperType) {
        "mojado" -> "Mojado (Pis)"
        "sucio" -> "Sucio (Caca)"
        "mixto" -> "Mixto (Pis + Caca)"
        "seco" -> "Seco"
        else -> diaperType
    }

    fun careSubtypeLabel(subtype: String): String = when (subtype) {
        "vitamina_d" -> "Vitamina D / Suplemento"
        "bano" -> "Baño del bebé"
        "cordon" -> "Cuidado cordón umbilical"
        "tummy_time" -> "Tiempo boca abajo"
        "colicos" -> "Cólicos / Masajes"
        "hito" -> "Hito del desarrollo"
        else -> "Cuidado del bebé"
    }

    fun stoolColorLabel(color: String): String = when (color) {
        "meconio" -> "Meconio (negro/oscuro)"
        "mostaza" -> "Amarillo mostaza"
        "verdoso" -> "Verdoso"
        "marron" -> "Marrón"
        "alerta" -> "Blanco / Rojo (consultar pediatra)"
        else -> ""
    }

    /**
     * Comprueba si un lote de leche extraída almacenada está vencido respecto a hoy.
     */
    fun isMilkBatchExpired(expirationDateStr: String, status: String): Boolean {
        if (status != "almacenada" || expirationDateStr.isBlank()) return false
        return try {
            if (expirationDateStr.contains(" ")) {
                val exp = LocalDateTime.parse(expirationDateStr, DATE_TIME_FMT)
                LocalDateTime.now().isAfter(exp)
            } else {
                val exp = LocalDate.parse(expirationDateStr)
                LocalDate.now().isAfter(exp)
            }
        } catch (_: Exception) {
            false
        }
    }
}
