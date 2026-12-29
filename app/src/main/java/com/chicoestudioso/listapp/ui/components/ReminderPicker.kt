package com.chicoestudioso.listapp.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Selector reutilizable de fecha y hora para recordatorios individuales. */
@Composable
fun ReminderPicker(
    reminderAt: Long?,
    onReminderChange: (Long?) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Recordatorio"
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val format = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }

    fun pickTime(baseMillis: Long) {
        val cal = Calendar.getInstance().apply { timeInMillis = baseMillis }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = baseMillis
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onReminderChange(updated.timeInMillis)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            true
        ).show()
    }

    fun pickDateAndTime() {
        val base = reminderAt ?: Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val cal = Calendar.getInstance().apply { timeInMillis = base }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val selected = Calendar.getInstance().apply {
                    timeInMillis = base
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }.timeInMillis
                pickTime(selected)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = comic.ink)
        if (reminderAt != null) {
            Text(
                "⏰ " + format.format(Date(reminderAt)),
                style = MaterialTheme.typography.bodyMedium,
                color = comic.ink
            )
        } else {
            Text(
                "Sin recordatorio programado",
                style = MaterialTheme.typography.bodySmall,
                color = comic.muted
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ComicOutlinedButton(
                onClick = {
                    if (reminderAt == null) pickDateAndTime() else pickTime(reminderAt)
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = if (reminderAt == null) {
                            "Añadir recordatorio"
                        } else {
                            "Cambiar hora del recordatorio"
                        }
                    }
            ) {
                Text(if (reminderAt == null) "⏰ Añadir recordatorio" else "Cambiar hora")
            }
            if (reminderAt != null) {
                TextButton(
                    onClick = { onReminderChange(null) },
                    modifier = Modifier.semantics { contentDescription = "Quitar recordatorio" }
                ) {
                    Text("Quitar")
                }
            }
        }
    }
}
