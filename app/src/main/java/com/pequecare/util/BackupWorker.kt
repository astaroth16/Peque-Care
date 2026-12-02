package com.pequecare.util

import android.content.Context
import androidx.core.content.edit
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.Scope
import com.google.api.services.drive.DriveScopes
import com.pequecare.data.local.db.PequeCareDatabase
import com.pequecare.data.remote.google.EmptyDatabaseBackupException
import com.pequecare.data.remote.google.GoogleDriveBackupRepository
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class BackupWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        const val WORK_NAME = "pequecare_auto_backup"
        private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

        fun schedulePeriodicBackup(
            context: Context,
            frequency: String,
            replaceExisting: Boolean = false
        ) {
            val workManager = WorkManager.getInstance(context)

            if (frequency.equals("none", ignoreCase = true) || frequency.isBlank()) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val (repeatInterval, timeUnit) = when (frequency.lowercase()) {
                "daily", "diaria", "diario" -> Pair(1L, TimeUnit.DAYS)
                "weekly", "semanal" -> Pair(7L, TimeUnit.DAYS)
                "monthly", "mensual" -> Pair(30L, TimeUnit.DAYS)
                else -> Pair(1L, TimeUnit.DAYS)
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            // CRÍTICO: Siempre establecer setInitialDelay para que al iniciar sesión en un dispositivo nuevo
            // WorkManager NUNCA ejecute un backup inmediato antes de que el usuario pueda restaurar sus datos.
            val workRequest = PeriodicWorkRequestBuilder<BackupWorker>(repeatInterval, timeUnit)
                .setInitialDelay(repeatInterval, timeUnit)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            val policy = if (replaceExisting) {
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                policy,
                workRequest
            )
        }

        fun cancelPeriodicBackup(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        return try {
            val account = GoogleSignIn.getLastSignedInAccount(context)
                ?: return Result.failure()

            val hasScope = GoogleSignIn.hasPermissions(account, Scope(DriveScopes.DRIVE_APPDATA))
            if (!hasScope) {
                return Result.failure()
            }

            val db = PequeCareDatabase.getDatabase(context)

            // Protección anti-sobrescritura: nunca respaldar automáticamente una base vacía (0 perfiles)
            val profilesCount = db.childProfileDao().getAllChildProfilesOnce().size
            if (profilesCount == 0) {
                android.util.Log.i(
                    "BackupWorker",
                    "Base local vacía (0 perfiles). Se omite el respaldo automático para proteger la copia en Google Drive."
                )
                return Result.success()
            }

            val repo = GoogleDriveBackupRepository(context)
            val result = repo.uploadDatabaseBackup(account, db)

            if (result.isSuccess) {
                val formattedNow = LocalDateTime.now().format(DATE_TIME_FORMATTER)
                val prefs = context.getSharedPreferences("pequecare_prefs", Context.MODE_PRIVATE)
                prefs.edit { putString("last_drive_backup_date", formattedNow) }
                Result.success()
            } else if (result.exceptionOrNull() is EmptyDatabaseBackupException) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            android.util.Log.e("BackupWorker", "Error en respaldo automático cifrado", e)
            Result.retry()
        }
    }
}
