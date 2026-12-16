package com.chicoestudioso.listapp.backup

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.chicoestudioso.listapp.data.AppSettings

class BackupWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        if (AppSettings.isAutoBackupEnabled(applicationContext)) {
            BackupManager.createBackup(applicationContext)
        }
        return Result.success()
    }
}
