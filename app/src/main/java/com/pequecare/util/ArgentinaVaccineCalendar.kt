package com.pequecare.util

import java.time.LocalDate

/**
 * Definición de una dosis oficial del Calendario Nacional de Vacunación de Argentina
 * Fuente: Ministerio de Salud de la Nación (https://www.argentina.gob.ar/salud/vacunas)
 * Incluye actualización vigente 2026 (adelanto de 2.ª dosis de Triple Viral a los 15-18 meses
 * para nacidos desde el 1.º de julio de 2024).
 */
data class OfficialVaccineDose(
    val catalogKey: String,
    val name: String,
    val doseLabel: String,
    val recommendedAgeMonths: Int,
    val stageLabel: String,
    val protectsAgainst: String,
    val clinicalNote: String = "",
    val isOptionalRegional: Boolean = false
)

enum class VaccineDueStatus {
    APPLIED,
    DUE_NOW,      // Ya corresponde aplicar según la edad actual
    UPCOMING,     // Próxima dentro de los próximos 2 meses
    SCHEDULED,    // Programada para una etapa futura
    OPTIONAL      // Regional (zonas de riesgo) o adicional
}

object ArgentinaVaccineCalendar {

    const val OFFICIAL_SOURCE_URL = "https://www.argentina.gob.ar/salud/vacunas"

    // Corte oficial del Ministerio de Salud de la Nación para adelanto de 2.ª dosis Triple Viral (vigente desde 01/01/2026)
    private val TRIPLE_VIRAL_NEW_COHORT_START: LocalDate = LocalDate.of(2024, 7, 1)

    /**
     * Retorna el esquema pediátrico oficial de Argentina adaptado a la fecha de nacimiento del niño/a.
     * Si nació a partir del 01/07/2024, la 2.ª dosis de Triple Viral se programa a los 15-18 meses;
     * para cohortes anteriores (hasta 30/06/2024), se programa a los 5 años.
     */
    fun getScheduleForBirthDate(birthDateStr: String?): List<OfficialVaccineDose> {
        val usesNewTripleViralSchedule = try {
            val birth = LocalDate.parse(birthDateStr ?: "")
            !birth.isBefore(TRIPLE_VIRAL_NEW_COHORT_START)
        } catch (_: Exception) {
            true
        }

        val list = mutableListOf(
            // RECIÉN NACIDO (0 meses)
            OfficialVaccineDose(
                catalogKey = "ar_0m_bcg",
                name = "BCG",
                doseLabel = "Única dosis",
                recommendedAgeMonths = 0,
                stageLabel = "Recién nacido",
                protectsAgainst = "Formas graves de tuberculosis (meningitis tuberculosa)",
                clinicalNote = "Aplicar antes de egresar de la maternidad."
            ),
            OfficialVaccineDose(
                catalogKey = "ar_0m_hepb",
                name = "Hepatitis B",
                doseLabel = "Dosis neonatal",
                recommendedAgeMonths = 0,
                stageLabel = "Recién nacido",
                protectsAgainst = "Virus de la Hepatitis B",
                clinicalNote = "Aplicar dentro de las primeras 12 horas de vida."
            ),

            // 2 MESES
            OfficialVaccineDose(
                catalogKey = "ar_2m_neumococo_1",
                name = "Neumococo conjugada",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 2,
                stageLabel = "2 meses",
                protectsAgainst = "Neumonía, meningitis y sepsis por neumococo"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_2m_quintuple_1",
                name = "Quíntuple (Pentavalente)",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 2,
                stageLabel = "2 meses",
                protectsAgainst = "Difteria, tétanos, tos convulsa, Haemophilus influenzae tipo b y Hepatitis B"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_2m_ipv_1",
                name = "Poliomielitis (IPV / Salk)",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 2,
                stageLabel = "2 meses",
                protectsAgainst = "Poliomielitis"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_2m_rotavirus_1",
                name = "Rotavirus",
                doseLabel = "1.ª dosis (oral)",
                recommendedAgeMonths = 2,
                stageLabel = "2 meses",
                protectsAgainst = "Diarrea grave y deshidratación por rotavirus",
                clinicalNote = "Aplicar antes de las 14 semanas y 6 días de vida."
            ),

            // 3 MESES
            OfficialVaccineDose(
                catalogKey = "ar_3m_meningococo_1",
                name = "Meningococo (ACYW)",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 3,
                stageLabel = "3 meses",
                protectsAgainst = "Meningitis y sepsis meningocócica"
            ),

            // 4 MESES
            OfficialVaccineDose(
                catalogKey = "ar_4m_neumococo_2",
                name = "Neumococo conjugada",
                doseLabel = "2.ª dosis",
                recommendedAgeMonths = 4,
                stageLabel = "4 meses",
                protectsAgainst = "Neumonía, meningitis y sepsis por neumococo"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_4m_quintuple_2",
                name = "Quíntuple (Pentavalente)",
                doseLabel = "2.ª dosis",
                recommendedAgeMonths = 4,
                stageLabel = "4 meses",
                protectsAgainst = "Difteria, tétanos, tos convulsa, Haemophilus influenzae tipo b y Hepatitis B"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_4m_ipv_2",
                name = "Poliomielitis (IPV / Salk)",
                doseLabel = "2.ª dosis",
                recommendedAgeMonths = 4,
                stageLabel = "4 meses",
                protectsAgainst = "Poliomielitis"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_4m_rotavirus_2",
                name = "Rotavirus",
                doseLabel = "2.ª dosis (oral)",
                recommendedAgeMonths = 4,
                stageLabel = "4 meses",
                protectsAgainst = "Diarrea grave y deshidratación por rotavirus",
                clinicalNote = "Aplicar antes de las 24 semanas (6 meses) de vida."
            ),

            // 5 MESES
            OfficialVaccineDose(
                catalogKey = "ar_5m_meningococo_2",
                name = "Meningococo (ACYW)",
                doseLabel = "2.ª dosis",
                recommendedAgeMonths = 5,
                stageLabel = "5 meses",
                protectsAgainst = "Meningitis y sepsis meningocócica"
            ),

            // 6 MESES
            OfficialVaccineDose(
                catalogKey = "ar_6m_quintuple_3",
                name = "Quíntuple (Pentavalente)",
                doseLabel = "3.ª dosis",
                recommendedAgeMonths = 6,
                stageLabel = "6 meses",
                protectsAgainst = "Difteria, tétanos, tos convulsa, Haemophilus influenzae tipo b y Hepatitis B"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_6m_ipv_3",
                name = "Poliomielitis (IPV / Salk)",
                doseLabel = "3.ª dosis",
                recommendedAgeMonths = 6,
                stageLabel = "6 meses",
                protectsAgainst = "Poliomielitis"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_6m_antigripal_1",
                name = "Antigripal",
                doseLabel = "1.ª dosis anual (6 a 24m)",
                recommendedAgeMonths = 6,
                stageLabel = "6 a 24 meses",
                protectsAgainst = "Gripe (Influenza A y B)",
                clinicalNote = "Obligatoria entre 6 y 24 meses. La primera vez son 2 dosis separadas al menos 4 semanas."
            ),
            OfficialVaccineDose(
                catalogKey = "ar_7m_antigripal_2",
                name = "Antigripal",
                doseLabel = "2.ª dosis primovacunación",
                recommendedAgeMonths = 7,
                stageLabel = "6 a 24 meses",
                protectsAgainst = "Gripe (Influenza A y B)",
                clinicalNote = "Aplicar al menos 4 semanas después de la 1.ª dosis (solo el primer año de vacunación)."
            ),

            // 12 MESES (1 AÑO)
            OfficialVaccineDose(
                catalogKey = "ar_12m_neumococo_ref",
                name = "Neumococo conjugada",
                doseLabel = "Refuerzo",
                recommendedAgeMonths = 12,
                stageLabel = "12 meses (1 año)",
                protectsAgainst = "Neumonía, meningitis y sepsis por neumococo"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_12m_hepa",
                name = "Hepatitis A",
                doseLabel = "Única dosis",
                recommendedAgeMonths = 12,
                stageLabel = "12 meses (1 año)",
                protectsAgainst = "Virus de la Hepatitis A"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_12m_triple_viral_1",
                name = "Triple viral (SRP)",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 12,
                stageLabel = "12 meses (1 año)",
                protectsAgainst = "Sarampión, rubéola y paperas (parotiditis)"
            ),

            // 15 MESES
            OfficialVaccineDose(
                catalogKey = "ar_15m_meningococo_ref",
                name = "Meningococo (ACYW)",
                doseLabel = "Refuerzo",
                recommendedAgeMonths = 15,
                stageLabel = "15 meses",
                protectsAgainst = "Meningitis y sepsis meningocócica"
            ),
            OfficialVaccineDose(
                catalogKey = "ar_15m_varicela_1",
                name = "Varicela",
                doseLabel = "1.ª dosis",
                recommendedAgeMonths = 15,
                stageLabel = "15 meses",
                protectsAgainst = "Varicela"
            ),

            // 15 A 18 MESES
            OfficialVaccineDose(
                catalogKey = "ar_15_18m_quintuple_ref",
                name = "Quíntuple (Pentavalente)",
                doseLabel = "Refuerzo",
                recommendedAgeMonths = 15,
                stageLabel = "15 a 18 meses",
                protectsAgainst = "Difteria, tétanos, tos convulsa, Haemophilus influenzae tipo b y Hepatitis B"
            )
        )

        if (usesNewTripleViralSchedule) {
            list.add(
                OfficialVaccineDose(
                    catalogKey = "ar_15_18m_triple_viral_2",
                    name = "Triple viral (SRP)",
                    doseLabel = "2.ª dosis",
                    recommendedAgeMonths = 15,
                    stageLabel = "15 a 18 meses",
                    protectsAgainst = "Sarampión, rubéola y paperas (parotiditis)",
                    clinicalNote = "Esquema oficial 2026 para nacidos a partir del 01/07/2024."
                )
            )
        }

        // 18 MESES (Regional)
        list.add(
            OfficialVaccineDose(
                catalogKey = "ar_18m_fiebre_amarilla_1",
                name = "Fiebre amarilla",
                doseLabel = "1.ª dosis (zonas de riesgo)",
                recommendedAgeMonths = 18,
                stageLabel = "18 meses",
                protectsAgainst = "Fiebre amarilla",
                clinicalNote = "Obligatoria únicamente para residentes en zonas de riesgo.",
                isOptionalRegional = true
            )
        )

        // 5 AÑOS (60 MESES)
        list.addAll(
            listOf(
                OfficialVaccineDose(
                    catalogKey = "ar_5y_ipv_ref",
                    name = "Poliomielitis (IPV / Salk)",
                    doseLabel = "Refuerzo",
                    recommendedAgeMonths = 60,
                    stageLabel = "5 años (Ingreso escolar)",
                    protectsAgainst = "Poliomielitis"
                ),
                OfficialVaccineDose(
                    catalogKey = "ar_5y_triple_bacteriana",
                    name = "Triple bacteriana celular (DTP)",
                    doseLabel = "Refuerzo",
                    recommendedAgeMonths = 60,
                    stageLabel = "5 años (Ingreso escolar)",
                    protectsAgainst = "Difteria, tétanos y tos convulsa"
                ),
                OfficialVaccineDose(
                    catalogKey = "ar_5y_varicela_2",
                    name = "Varicela",
                    doseLabel = "2.ª dosis",
                    recommendedAgeMonths = 60,
                    stageLabel = "5 años (Ingreso escolar)",
                    protectsAgainst = "Varicela"
                )
            )
        )

        if (!usesNewTripleViralSchedule) {
            list.add(
                OfficialVaccineDose(
                    catalogKey = "ar_5y_triple_viral_2",
                    name = "Triple viral (SRP)",
                    doseLabel = "2.ª dosis",
                    recommendedAgeMonths = 60,
                    stageLabel = "5 años (Ingreso escolar)",
                    protectsAgainst = "Sarampión, rubéola y paperas (parotiditis)",
                    clinicalNote = "Esquema para cohortes nacidas hasta el 30/06/2024."
                )
            )
        }

        // 11 AÑOS (132 MESES)
        list.addAll(
            listOf(
                OfficialVaccineDose(
                    catalogKey = "ar_11y_meningococo",
                    name = "Meningococo (ACYW)",
                    doseLabel = "Única dosis",
                    recommendedAgeMonths = 132,
                    stageLabel = "11 años",
                    protectsAgainst = "Meningitis y sepsis meningocócica"
                ),
                OfficialVaccineDose(
                    catalogKey = "ar_11y_dtpa",
                    name = "Triple bacteriana acelular (dTpa)",
                    doseLabel = "Única dosis",
                    recommendedAgeMonths = 132,
                    stageLabel = "11 años",
                    protectsAgainst = "Difteria, tétanos y tos convulsa"
                ),
                OfficialVaccineDose(
                    catalogKey = "ar_11y_vph",
                    name = "VPH (Virus del Papiloma Humano)",
                    doseLabel = "Única dosis",
                    recommendedAgeMonths = 132,
                    stageLabel = "11 años",
                    protectsAgainst = "Infección por VPH y cánceres asociados"
                ),
                OfficialVaccineDose(
                    catalogKey = "ar_11y_fiebre_amarilla_ref",
                    name = "Fiebre amarilla",
                    doseLabel = "Refuerzo (zonas de riesgo)",
                    recommendedAgeMonths = 132,
                    stageLabel = "11 años",
                    protectsAgainst = "Fiebre amarilla",
                    clinicalNote = "Para residentes en zonas de riesgo que recibieron la 1.ª dosis a los 18 meses.",
                    isOptionalRegional = true
                )
            )
        )

        return list
    }

    fun evaluateDueStatus(
        recommendedAgeMonths: Int,
        childAgeMonths: Int,
        isApplied: Boolean,
        isOptionalRegional: Boolean
    ): VaccineDueStatus {
        if (isApplied) return VaccineDueStatus.APPLIED
        if (isOptionalRegional) return VaccineDueStatus.OPTIONAL
        return when {
            childAgeMonths >= recommendedAgeMonths -> VaccineDueStatus.DUE_NOW
            recommendedAgeMonths - childAgeMonths <= 2 -> VaccineDueStatus.UPCOMING
            else -> VaccineDueStatus.SCHEDULED
        }
    }
}
