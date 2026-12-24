package com.chicoestudioso.listapp.claude

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import kotlinx.coroutines.runBlocking

class ClaudeUsageWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val app = applicationContext
        if (!ClaudeUsageRepository.isEnabled(app) || !ClaudeUsageRepository.hasCredentials(app)) {
            return Result.success()
        }
        try {
            runBlocking { ClaudeUsageService.refresh(app) }
        } catch (e: Exception) {
            // El error queda guardado en ClaudeUsageRepository para mostrarlo en Ajustes;
            // devolvemos success para que el trabajo periódico siga programado.
        }
        return Result.success()
    }
}
