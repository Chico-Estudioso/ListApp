package com.chicoestudioso.listapp

import android.app.Application
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler

class ListApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        // Reaplica el recordatorio diario tras reinicios/actualizaciones.
        ReminderScheduler.apply(this)
    }
}
