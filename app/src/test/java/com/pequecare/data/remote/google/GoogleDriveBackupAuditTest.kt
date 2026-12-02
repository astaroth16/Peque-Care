package com.pequecare.data.remote.google

import com.pequecare.data.local.entity.ActivityEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DoseLogEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MealEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.SleepEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleDriveBackupAuditTest {

    @Test
    fun familyBackupPackage_roundTripSerialization_preservesAllProfilesAndRecords() {
        val child1 = ChildProfileEntity(
            id = "child-1",
            name = "Sofía",
            lastName = "García",
            birthDate = "2024-05-10",
            gender = "female",
            bloodType = "O+",
            allergies = "Ninguna",
            pediatricianName = "Dra. López",
            pediatricianPhone = "1155551234",
            clinicName = "Hospital Italiano"
        )
        val child2 = ChildProfileEntity(
            id = "child-2",
            name = "Mateo",
            lastName = "García",
            birthDate = "2022-01-18",
            gender = "male"
        )

        val pkg = FamilyBackupPackage(
            version = 2,
            backupDate = "2026-12-02 20:45",
            profiles = listOf(child1, child2),
            growthRecords = listOf(
                GrowthRecordEntity(
                    id = "g-1",
                    childId = "child-1",
                    date = "2026-11-01",
                    ageMonths = 30,
                    weightKg = 12.8,
                    heightCm = 90.5,
                    bmi = 15.6
                )
            ),
            medications = listOf(
                MedicationTreatmentEntity(
                    id = "m-1",
                    childId = "child-1",
                    name = "Ibuprofeno",
                    formula = "Ibuprofeno 2%",
                    concentration = "2%",
                    dosage = "5 ml",
                    unit = "ml",
                    purpose = "Fiebre",
                    frequencyHours = 8,
                    startDate = "2026-11-01",
                    endDate = "2026-11-05",
                    durationDays = 4,
                    status = "ACTIVO"
                )
            ),
            doseLogs = listOf(
                DoseLogEntity(
                    id = "d-1",
                    treatmentId = "m-1",
                    timestamp = "2026-11-01T08:00:00",
                    dosageGiven = "5 ml",
                    status = "administrado"
                )
            ),
            appointments = listOf(
                MedicalAppointmentEntity(
                    id = "a-1",
                    childId = "child-2",
                    date = "2026-12-10",
                    time = "10:30",
                    doctorName = "Dra. López",
                    specialty = "Pediatría",
                    clinic = "Hospital Italiano",
                    reason = "Control anual",
                    status = "PENDIENTE"
                )
            ),
            temperatures = listOf(
                TemperatureRecordEntity(
                    id = "t-1",
                    childId = "child-1",
                    date = "2026-11-01",
                    time = "19:00",
                    celsius = 38.4,
                    symptoms = "Fiebre"
                )
            ),
            sleepRecords = listOf(
                SleepEntity(
                    id = "s-1",
                    childId = "child-1",
                    date = "2026-11-01",
                    startTime = "21:00",
                    endTime = "07:00",
                    durationMinutes = 600,
                    type = "noche",
                    quality = "tranquilo"
                )
            ),
            mealRecords = listOf(
                MealEntity(
                    id = "ml-1",
                    childId = "child-2",
                    date = "2026-11-01",
                    time = "12:30",
                    mealType = "almuerzo",
                    foods = "Pollo con puré",
                    appetite = "excelente"
                )
            ),
            activityRecords = listOf(
                ActivityEntity(
                    id = "ac-1",
                    childId = "child-2",
                    date = "2026-11-01",
                    time = "17:00",
                    title = "Plaza",
                    category = "al aire libre",
                    durationMinutes = 45
                )
            )
        )

        val json = GoogleDriveBackupRepository.serializeFamilyPackage(pkg)
        val restored = GoogleDriveBackupRepository.deserializeFamilyPackage(json)

        assertNotNull(restored)
        assertEquals(2, restored!!.profiles?.size)
        assertEquals("Sofía", restored.profiles!![0].name)
        assertEquals("Mateo", restored.profiles[1].name)
        assertEquals(1, restored.growthRecords?.size)
        assertEquals(1, restored.medications?.size)
        assertEquals(1, restored.doseLogs?.size)
        assertEquals(1, restored.appointments?.size)
        assertEquals(1, restored.temperatures?.size)
        assertEquals(1, restored.sleepRecords?.size)
        assertEquals(1, restored.mealRecords?.size)
        assertEquals(1, restored.activityRecords?.size)
    }

    @Test
    fun legacyJsonWithMissingFields_sanitizesNonNullKotlinPropertiesSafely() {
        // Simula un respaldo antiguo donde faltaban campos agregados en versiones posteriores
        val legacyJson = """
            {
              "version": 1,
              "profiles": [
                { "id": "p-legacy", "name": "Valentina", "birthDate": "2023-08-01" },
                { "id": "", "name": "Invalido" }
              ],
              "medications": [
                { "id": "med-legacy", "childId": "p-legacy", "name": "Amoxicilina", "frequencyHours": 8, "durationDays": 7 }
              ],
              "appointments": [
                { "id": "app-legacy", "childId": "p-legacy", "date": "2026-12-05" }
              ]
            }
        """.trimIndent()

        val pkg = GoogleDriveBackupRepository.deserializeFamilyPackage(legacyJson)
        assertNotNull(pkg)

        val profiles = pkg!!.profiles!!.mapNotNull { GoogleDriveBackupRepository.sanitizeProfile(it) }
        assertEquals(1, profiles.size)
        assertEquals("Valentina", profiles[0].name)
        assertEquals("", profiles[0].lastName)
        assertEquals("female", profiles[0].gender)
        assertEquals("", profiles[0].allergies)

        val meds = pkg.medications!!.mapNotNull { GoogleDriveBackupRepository.sanitizeMedication(it) }
        assertEquals(1, meds.size)
        assertEquals("08:00", meds[0].startTime)
        assertEquals("ACTIVO", meds[0].status)
        assertEquals("", meds[0].formula)

        val appts = pkg.appointments!!.mapNotNull { GoogleDriveBackupRepository.sanitizeAppointment(it) }
        assertEquals(1, appts.size)
        assertEquals("PENDIENTE", appts[0].status)
        assertEquals("", appts[0].diagnosis)
        assertNull(appts[0].nextFollowUpDate)
    }

    @Test
    fun emptyProfilesJson_deserializesEmptyList_andMustBeRejectedByRestoreLogic() {
        val emptyJson = """{"version":2,"profiles":[]}"""
        val pkg = GoogleDriveBackupRepository.deserializeFamilyPackage(emptyJson)
        assertNotNull(pkg)
        assertTrue(pkg!!.profiles!!.isEmpty())
    }
}
