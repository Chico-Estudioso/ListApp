package com.chicoestudioso.listapp.claude

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/** Programa la consulta periódica de uso y las alarmas de reinicio de Claude Code. */
object ClaudeUsageScheduler {

    const val WORK_NAME = "claude_usage_poll"
    const val IMMEDIATE_WORK_NAME = "claude_usage_refresh_now"
    const val ACTION_RESET = "com.chicoestudioso.listapp.claude.action.RESET"
    const val EXTRA_WINDOW = "window"
    const val EXTRA_RESETS_AT = "resets_at"

    private const val POLL_INTERVAL_MINUTES = 30L
    private const val REQUEST_5H = 4101
    private const val REQUEST_WEEKLY = 4102

    fun apply(context: Context) {
        val app = context.applicationContext
        if (ClaudeUsageRepository.isEnabled(app) && ClaudeUsageRepository.hasCredentials(app)) {
            enqueuePeriodic(app)
            rescheduleResetAlarms(app)
        } else {
            WorkManager.getInstance(app).cancelUniqueWork(WORK_NAME)
            WorkManager.getInstance(app).cancelUniqueWork(IMMEDIATE_WORK_NAME)
            cancelResetAlarms(app)
            ClaudeUsageNotifier.cancelAll(app)
        }
    }

    fun rescheduleResetAlarms(context: Context) {
        val app = context.applicationContext
        cancelResetAlarms(app)
        if (!ClaudeUsageRepository.isEnabled(app) || !ClaudeUsageRepository.notifyReset(app)) return
        val snapshot = ClaudeUsageRepository.loadSnapshot(app) ?: return
        val now = System.currentTimeMillis()
        snapshot.fiveHour?.resetsAtMillis?.takeIf { it > now }?.let { resetsAt ->
            scheduleAlarm(app, "5h", resetsAt, REQUEST_5H)
        }
        snapshot.weekly?.resetsAtMillis?.takeIf { it > now }?.let { resetsAt ->
            scheduleAlarm(app, "7d", resetsAt, REQUEST_WEEKLY)
        }
    }

    fun scheduleImmediateRefresh(context: Context) {
        val app = context.applicationContext
        if (!ClaudeUsageRepository.isEnabled(app) || !ClaudeUsageRepository.hasCredentials(app)) return
        val request = OneTimeWorkRequestBuilder<ClaudeUsageWorker>()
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

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }

    private fun enqueuePeriodic(app: Context) {
        val request = PeriodicWorkRequestBuilder<ClaudeUsageWorker>(
            POLL_INTERVAL_MINUTES,
            TimeUnit.MINUTES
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
    }

    private fun scheduleAlarm(
        app: Context,
        windowKey: String,
        resetsAtMillis: Long,
        requestCode: Int
    ) {
        val alarmManager = app.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = resetPendingIntent(
            app,
            windowKey,
            resetsAtMillis,
            requestCode,
            PendingIntent.FLAG_UPDATE_CURRENT
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resetsAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resetsAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, resetsAtMillis, pendingIntent)
            }
        }
    }

    private fun cancelResetAlarms(app: Context) {
        val alarmManager = app.getSystemService(AlarmManager::class.java) ?: return
        listOf(
            "5h" to REQUEST_5H,
            "7d" to REQUEST_WEEKLY
        ).forEach { (windowKey, requestCode) ->
            runCatching {
                val pending = resetPendingIntent(
                    app,
                    windowKey,
                    0L,
                    requestCode,
                    PendingIntent.FLAG_UPDATE_CURRENT
                )
                alarmManager.cancel(pending)
                pending.cancel()
            }
        }
    }

    private fun resetPendingIntent(
        app: Context,
        windowKey: String,
        resetsAtMillis: Long,
        requestCode: Int,
        flags: Int
    ): PendingIntent {
        val intent = Intent(app, ClaudeUsageResetReceiver::class.java).apply {
            action = ACTION_RESET
            putExtra(EXTRA_WINDOW, windowKey)
            putExtra(EXTRA_RESETS_AT, resetsAtMillis)
        }
        return PendingIntent.getBroadcast(
            app,
            requestCode,
            intent,
            flags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
