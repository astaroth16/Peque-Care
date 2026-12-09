package com.pequecare.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pequecare.data.local.dao.ActivityDao
import com.pequecare.data.local.dao.BabyFeedingDao
import com.pequecare.data.local.dao.ChildProfileDao
import com.pequecare.data.local.dao.DiaperCareDao
import com.pequecare.data.local.dao.DoseLogDao
import com.pequecare.data.local.dao.GrowthRecordDao
import com.pequecare.data.local.dao.MealDao
import com.pequecare.data.local.dao.MedicalAppointmentDao
import com.pequecare.data.local.dao.MedicationTreatmentDao
import com.pequecare.data.local.dao.MilkExtractionDao
import com.pequecare.data.local.dao.SleepDao
import com.pequecare.data.local.dao.TemperatureRecordDao
import com.pequecare.data.local.dao.VaccineRecordDao
import com.pequecare.data.local.entity.ActivityEntity
import com.pequecare.data.local.entity.BabyFeedingEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DiaperCareEntity
import com.pequecare.data.local.entity.DoseLogEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MealEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.MilkExtractionEntity
import com.pequecare.data.local.entity.SleepEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity
import com.pequecare.data.local.entity.VaccineRecordEntity

@Database(
    entities = [
        ChildProfileEntity::class,
        GrowthRecordEntity::class,
        MedicationTreatmentEntity::class,
        DoseLogEntity::class,
        TemperatureRecordEntity::class,
        MedicalAppointmentEntity::class,
        SleepEntity::class,
        MealEntity::class,
        ActivityEntity::class,
        VaccineRecordEntity::class,
        BabyFeedingEntity::class,
        MilkExtractionEntity::class,
        DiaperCareEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PequeCareDatabase : RoomDatabase() {
    abstract fun childProfileDao(): ChildProfileDao
    abstract fun growthRecordDao(): GrowthRecordDao
    abstract fun medicationTreatmentDao(): MedicationTreatmentDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun temperatureRecordDao(): TemperatureRecordDao
    abstract fun medicalAppointmentDao(): MedicalAppointmentDao
    abstract fun sleepDao(): SleepDao
    abstract fun mealDao(): MealDao
    abstract fun activityDao(): ActivityDao
    abstract fun vaccineRecordDao(): VaccineRecordDao
    abstract fun babyFeedingDao(): BabyFeedingDao
    abstract fun milkExtractionDao(): MilkExtractionDao
    abstract fun diaperCareDao(): DiaperCareDao

    companion object {
        @Volatile
        private var INSTANCE: PequeCareDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medication_treatments ADD COLUMN frequencyMinutes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE medication_treatments ADD COLUMN startTime TEXT NOT NULL DEFAULT '08:00'")
            }
        }

        /**
         * Migración 2 -> 3: Índices compuestos para eliminar ordenamientos temporales en SQLite
         * y acelerar drásticamente las consultas ordenadas por niño y fecha.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_growth_records_childId_date` ON `growth_records` (`childId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medication_treatments_childId_isActive_startDate` ON `medication_treatments` (`childId`, `isActive`, `startDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sleep_records_childId_date_startTime` ON `sleep_records` (`childId`, `date`, `startTime`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_records_childId_date_time` ON `meal_records` (`childId`, `date`, `time`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_activity_records_childId_date_time` ON `activity_records` (`childId`, `date`, `time`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_medical_appointments_childId_date_time` ON `medical_appointments` (`childId`, `date`, `time`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_temperature_records_childId_date_time` ON `temperature_records` (`childId`, `date`, `time`)")
            }
        }

        /**
         * Migración 3 -> 4: Carnet de Vacunación Nacional (Argentina) y módulo opcional
         * de seguimiento de recién nacidos / bebés (0-2 años): lactancia, fórmula,
         * extracción de leche materna, pañales y cuidados.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Oculto por defecto (0) para perfiles existentes
                db.execSQL("ALTER TABLE `child_profiles` ADD COLUMN `isBabyTrackingEnabled` INTEGER NOT NULL DEFAULT 0")

                // Tabla de Vacunas (Calendario Nacional Argentina + vacunas adicionales)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `vaccine_records` (
                        `id` TEXT NOT NULL,
                        `childId` TEXT NOT NULL,
                        `catalogKey` TEXT,
                        `name` TEXT NOT NULL,
                        `doseLabel` TEXT NOT NULL,
                        `recommendedAgeMonths` INTEGER NOT NULL,
                        `stageLabel` TEXT NOT NULL,
                        `protectsAgainst` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `appliedDate` TEXT,
                        `lotNumber` TEXT NOT NULL,
                        `healthCenter` TEXT NOT NULL,
                        `isOptional` INTEGER NOT NULL,
                        `notes` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`childId`) REFERENCES `child_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vaccine_records_childId` ON `vaccine_records` (`childId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vaccine_records_childId_catalogKey` ON `vaccine_records` (`childId`, `catalogKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_vaccine_records_childId_recommendedAgeMonths` ON `vaccine_records` (`childId`, `recommendedAgeMonths`)")

                // Tabla de Alimentación del Bebé (Lactancia materna, Fórmula, Leche extraída)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `baby_feedings` (
                        `id` TEXT NOT NULL,
                        `childId` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `feedingType` TEXT NOT NULL,
                        `breastSide` TEXT,
                        `leftDurationMinutes` INTEGER NOT NULL,
                        `rightDurationMinutes` INTEGER NOT NULL,
                        `totalDurationMinutes` INTEGER NOT NULL,
                        `amountMl` INTEGER,
                        `formulaBrand` TEXT NOT NULL,
                        `notes` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`childId`) REFERENCES `child_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_baby_feedings_childId` ON `baby_feedings` (`childId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_baby_feedings_date` ON `baby_feedings` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_baby_feedings_childId_date_time` ON `baby_feedings` (`childId`, `date`, `time`)")

                // Tabla de Extracción y Banco de Leche Materna
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `milk_extractions` (
                        `id` TEXT NOT NULL,
                        `childId` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `side` TEXT NOT NULL,
                        `leftAmountMl` INTEGER NOT NULL,
                        `rightAmountMl` INTEGER NOT NULL,
                        `totalAmountMl` INTEGER NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `storageLocation` TEXT NOT NULL,
                        `expirationDate` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `notes` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`childId`) REFERENCES `child_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milk_extractions_childId` ON `milk_extractions` (`childId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milk_extractions_date` ON `milk_extractions` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_milk_extractions_childId_date_time` ON `milk_extractions` (`childId`, `date`, `time`)")

                // Tabla de Pañales y Cuidados del Recién Nacido (0-2 años)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `diaper_care_records` (
                        `id` TEXT NOT NULL,
                        `childId` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `recordCategory` TEXT NOT NULL,
                        `diaperType` TEXT NOT NULL,
                        `stoolColor` TEXT NOT NULL,
                        `stoolConsistency` TEXT NOT NULL,
                        `rashPresent` INTEGER NOT NULL,
                        `careSubtype` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `notes` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`childId`) REFERENCES `child_profiles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_diaper_care_records_childId` ON `diaper_care_records` (`childId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_diaper_care_records_date` ON `diaper_care_records` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_diaper_care_records_childId_date_time` ON `diaper_care_records` (`childId`, `date`, `time`)")
            }
        }

        private val optimizationCallback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                db.execSQL("PRAGMA foreign_keys = ON;")
                db.execSQL("PRAGMA temp_store = MEMORY;")
            }
        }

        fun getDatabase(context: Context): PequeCareDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PequeCareDatabase::class.java,
                    "pequecare_database"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(optimizationCallback)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        fun closeDatabase() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
