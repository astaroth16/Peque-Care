package com.pequecare.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pequecare.data.local.dao.ActivityDao
import com.pequecare.data.local.dao.ChildProfileDao
import com.pequecare.data.local.dao.DoseLogDao
import com.pequecare.data.local.dao.GrowthRecordDao
import com.pequecare.data.local.dao.MealDao
import com.pequecare.data.local.dao.MedicalAppointmentDao
import com.pequecare.data.local.dao.MedicationTreatmentDao
import com.pequecare.data.local.dao.SleepDao
import com.pequecare.data.local.dao.TemperatureRecordDao
import com.pequecare.data.local.entity.ActivityEntity
import com.pequecare.data.local.entity.ChildProfileEntity
import com.pequecare.data.local.entity.DoseLogEntity
import com.pequecare.data.local.entity.GrowthRecordEntity
import com.pequecare.data.local.entity.MealEntity
import com.pequecare.data.local.entity.MedicalAppointmentEntity
import com.pequecare.data.local.entity.MedicationTreatmentEntity
import com.pequecare.data.local.entity.SleepEntity
import com.pequecare.data.local.entity.TemperatureRecordEntity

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
        ActivityEntity::class
    ],
    version = 3,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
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
