package com.chicoestudioso.listapp.repos

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class RepoNewsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext
        if (ReposRepository.loadRepos(app).isEmpty()) return Result.success()
        try {
            RepoNewsService.refreshAll(app, notify = true)
        } catch (_: Exception) {
            // El error queda reflejado en lastError de cada repo; devolvemos success
            // para que el trabajo periódico siga programado.
        }
        return Result.success()
    }
}
