package com.chicoestudioso.listapp.ui.components

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.GoalRepository
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.notifications.ReminderScheduler
import com.chicoestudioso.listapp.ui.theme.Ink

@Composable
fun SettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(AppSettings.isReminderEnabled(context)) }
    var hour by remember { mutableIntStateOf(AppSettings.reminderHour(context)) }
    var minute by remember { mutableIntStateOf(AppSettings.reminderMinute(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustes", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recordatorio diario", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Te avisaré con tus objetivos pendientes",
                            style = MaterialTheme.typography.bodySmall,
                            color = Ink.copy(alpha = 0.65f)
                        )
                    }
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                Spacer(Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, selectedHour, selectedMinute ->
                                hour = selectedHour
                                minute = selectedMinute
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Hora del recordatorio: %02d:%02d".format(hour, minute))
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = {
                        NotificationHelper.showGoalsNotification(
                            context,
                            GoalRepository(context).loadGoals()
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mostrar notificación ahora")
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = { NotificationHelper.cancelGoalsNotification(context) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ocultar notificación")
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    "Toca los checkboxes de la notificación desplegada para marcar objetivos completados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink.copy(alpha = 0.65f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                AppSettings.setReminder(context, enabled, hour, minute)
                ReminderScheduler.apply(context)
                onDismiss()
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
