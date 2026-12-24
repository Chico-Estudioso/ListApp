package com.chicoestudioso.listapp.repos

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Programa la consulta periódica de novedades de los repositorios vigilados. */
object ReposScheduler {

    const val WORK_NAME = "repo_news_poll"
    const val IMMEDIATE_WORK_NAME = "repo_news_refresh_now"
    private const val POLL_INTERVAL_HOURS = 3L

    fun apply(context: Context) {
        val app = context.applicationContext
        if (ReposRepository.loadRepos(app).isNotEmpty()) {
            val request = PeriodicWorkRequestBuilder<RepoNewsWorker>(
                POLL_INTERVAL_HOURS,
                TimeUnit.HOURS
            )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(app).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME)
            WorkManager.getInstance(app).cancelUniqueWork(IMMEDIATE_WORK_NAME)
            ReposNotifier.cancelNews(app)
        }
    }

    fun scheduleImmediateRefresh(context: Context) {
        val app = context.applicationContext
        if (ReposRepository.loadRepos(app).isEmpty()) return
        val request = OneTimeWorkRequestBuilder<RepoNewsWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(app).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
