package com.chicoestudioso.listapp

import android.app.Application
import com.chicoestudioso.listapp.backup.BackupScheduler
import com.chicoestudioso.listapp.claude.ClaudeUsageScheduler
import com.chicoestudioso.listapp.focus.FocusManager
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler
import com.chicoestudioso.listapp.repos.ReposScheduler

class ListApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        // Reaplica el recordatorio diario tras reinicios/actualizaciones.
        ReminderScheduler.apply(this)
        // Si una sesión de enfoque terminó mientras la app estaba cerrada, la registra.
        FocusManager.syncFinished(this)
        // Reaplica la copia de seguridad automática si estaba activada.
        BackupScheduler.apply(this)
        // Restaura las alarmas de reinicio del monitor de Claude Code.
        ClaudeUsageScheduler.apply(this)
        // Programa la consulta periódica de novedades de repositorios.
        ReposScheduler.apply(this)
    }
}
