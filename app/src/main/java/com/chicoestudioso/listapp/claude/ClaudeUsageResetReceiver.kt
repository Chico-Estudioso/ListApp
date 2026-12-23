package com.chicoestudioso.listapp.claude

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlin.math.abs

/** Recibe las alarmas de reinicio de límite y el arranque del dispositivo. */
class ClaudeUsageResetReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> ClaudeUsageScheduler.apply(app)

            ClaudeUsageScheduler.ACTION_RESET -> {
                if (!ClaudeUsageRepository.isEnabled(app)) return
                val windowKey = intent.getStringExtra(ClaudeUsageScheduler.EXTRA_WINDOW) ?: return
                val resetsAt = intent.getLongExtra(ClaudeUsageScheduler.EXTRA_RESETS_AT, 0L)
                val snapshot = ClaudeUsageRepository.loadSnapshot(app)
                val currentResets = when (windowKey) {
                    "5h" -> snapshot?.fiveHour?.resetsAtMillis
                    "7d" -> snapshot?.weekly?.resetsAtMillis
                    else -> null
                }
                if (currentResets != null && resetsAt > 0L && abs(currentResets - resetsAt) > 60_000L) {
                    return
                }
                if (ClaudeUsageRepository.notifyReset(app)) {
                    ClaudeUsageNotifier.showResetNotification(app, windowKey, resetsAt)
                }
                ClaudeUsageRepository.setThresholdState(app, windowKey, resetsAt, 0)
                ClaudeUsageScheduler.scheduleImmediateRefresh(app)
            }
        }
    }
}
