package com.chicoestudioso.listapp.backup

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.chicoestudioso.listapp.data.AppSettings
import java.util.concurrent.TimeUnit

object BackupScheduler {

    private const val WORK_NAME = "daily_auto_backup"

    fun apply(context: Context) {
        if (AppSettings.isAutoBackupEnabled(context)) {
            val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
