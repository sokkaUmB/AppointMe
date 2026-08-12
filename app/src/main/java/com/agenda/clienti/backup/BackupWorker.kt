package com.agenda.clienti.backup

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.WorkManager
import com.agenda.clienti.backup.BackupManager
import com.agenda.clienti.utils.SettingsPreferences

class BackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val backupManager = BackupManager(applicationContext)
            val result = backupManager.exportData()
            val settings = SettingsPreferences(applicationContext)
            
            if (result.isSuccess) {
                settings.setBackupFailureCount(0)
                Result.success()
            } else {
                val currentCount = settings.getBackupFailureCount()
                val newCount = currentCount + 1
                settings.setBackupFailureCount(newCount)
                
                if (newCount >= 3) {
                    settings.setBackupEnabled(false)
                    WorkManager.getInstance(applicationContext).cancelUniqueWork("daily_backup_work")
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        } catch (e: Exception) {
            val settings = SettingsPreferences(applicationContext)
            val currentCount = settings.getBackupFailureCount()
            settings.setBackupFailureCount(currentCount + 1)
            Result.failure()
        }
    }
}
