package com.chicoestudioso.listapp.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AutoCapitalize
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Priority
import com.chicoestudioso.listapp.data.Recurrence
import com.chicoestudioso.listapp.data.RecurrenceSchedule
import com.chicoestudioso.listapp.data.SubTask
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

private val categorySuggestions = listOf("General", "Personal", "Trabajo", "Estudios", "Salud", "Hogar")

@Composable
fun GoalEditorDialog(
    goal: Goal?,
    onDismiss: () -> Unit,
    onSave: (Goal) -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current

    var title by remember { mutableStateOf(goal?.title ?: "") }
    var category by remember { mutableStateOf(goal?.category ?: "General") }
    var priority by remember { mutableStateOf(goal?.priority ?: Priority.MEDIUM) }
    var dueDate by remember { mutableStateOf(goal?.dueDate) }
    var recurrence by remember { mutableStateOf(goal?.recurrence ?: Recurrence.NONE) }
    var recurrenceDays by remember {
        mutableStateOf(
            goal?.recurrenceDays?.filter { it in 1..7 }?.distinct()?.sorted()
                ?.takeIf { it.isNotEmpty() }
                ?: listOf(1, 2, 3, 4, 5)
        )
    }
    var recurrenceInterval by remember {
        mutableStateOf((goal?.recurrenceInterval ?: 2).coerceIn(1, 365))
    }
    var tags by remember { mutableStateOf(goal?.tags ?: emptyList()) }
    var tagInput by remember { mutableStateOf("") }
    var subtasks by remember { mutableStateOf(goal?.subtasks ?: emptyList()) }
    var subtaskInput by remember { mutableStateOf("") }
    var reminderAt by remember { mutableStateOf(goal?.reminderAt) }
    var showTitleError by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateTimeFormat = remember { SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()) }

    ComicAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (goal == null) "Nuevo objetivo" else "Editar objetivo",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                DictationTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        showTitleError = false
                    },
                    label = { Text("¿Qué quieres lograr?") },
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        {
                            Text(
                                "Escribe un título para el objetivo",
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        }
                    } else {
                        null
                    },
                    fieldDescription = "el título del objetivo",
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("Categoría", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categorySuggestions.forEach { suggestion ->
                        FilterChip(
                            selected = category == suggestion,
                            onClick = { category = suggestion },
                            label = { Text(suggestion) }
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = AutoCapitalize.apply(category, it) },
                    label = { Text("O escribe otra categoría") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )

                Spacer(Modifier.height(12.dp))
                Text("Prioridad", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Priority.entries.forEach { option ->
                        FilterChip(
                            selected = priority == option,
                            onClick = { priority = option },
                            label = { Text(priorityLabel(option)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Repetición", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Recurrence.entries.forEach { option ->
                        FilterChip(
                            selected = recurrence == option,
                            onClick = {
                                recurrence = option
                                if (option != Recurrence.NONE && dueDate == null) {
                                    val now = System.currentTimeMillis()
                                    val preview = Goal(
                                        title = "",
                                        recurrence = option,
                                        recurrenceDays = recurrenceDays,
                                        recurrenceInterval = recurrenceInterval,
                                        createdAt = goal?.createdAt ?: now
                                    )
                                    dueDate = RecurrenceSchedule.periodEnd(preview, now)
                                }
                            },
                            label = { Text(recurrenceLabel(option)) }
                        )
                    }
                }
                if (recurrence == Recurrence.WEEKDAYS) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Elige los días de la semana",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        RecurrenceSchedule.weekdayLabels.forEach { (day, label) ->
                            FilterChip(
                                selected = day in recurrenceDays,
                                onClick = {
                                    recurrenceDays = if (day in recurrenceDays) {
                                        val next = recurrenceDays - day
                                        if (next.isEmpty()) recurrenceDays else next
                                    } else {
                                        (recurrenceDays + day).sorted()
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.semantics {
                                    contentDescription = RecurrenceSchedule.weekdayNames[day] ?: label
                                    stateDescription = if (day in recurrenceDays) "Seleccionado" else "No seleccionado"
                                }
                            )
                        }
                    }
                }
                if (recurrence == Recurrence.INTERVAL) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Repetir cada cuántos días",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 4, 5, 7, 10, 14, 30).forEach { days ->
                            FilterChip(
                                selected = recurrenceInterval == days,
                                onClick = { recurrenceInterval = days },
                                label = { Text("$days días") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Fecha límite", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ComicOutlinedButton(onClick = {
                        val calendar = Calendar.getInstance().apply {
                            dueDate?.let { timeInMillis = it }
                        }
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                dueDate = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, year)
                                    set(Calendar.MONTH, month)
                                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                    set(Calendar.HOUR_OF_DAY, 23)
                                    set(Calendar.MINUTE, 59)
                                    set(Calendar.SECOND, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }.timeInMillis
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Text(dueDate?.let { "📅 " + dateFormat.format(Date(it)) } ?: "Sin fecha")
                    }
                    if (dueDate != null) {
                        TextButton(onClick = { dueDate = null }) { Text("Quitar") }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Subtareas", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DictationTextField(
                        value = subtaskInput,
                        onValueChange = { subtaskInput = it },
                        label = { Text("Añadir subtarea") },
                        fieldDescription = "la nueva subtarea",
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    ComicButton(onClick = {
                        val text = subtaskInput.trim()
                        if (text.isNotEmpty()) {
                            subtasks = subtasks + SubTask(id = UUID.randomUUID().toString(), title = text)
                            subtaskInput = ""
                        }
                    }) { Text("Añadir") }
                }
                subtasks.forEach { subtask ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = subtask.done,
                            onCheckedChange = { checked ->
                                subtasks = subtasks.map {
                                    if (it.id == subtask.id) it.copy(done = checked) else it
                                }
                            },
                            modifier = Modifier.semantics {
                                contentDescription = "Subtarea ${subtask.title}"
                                stateDescription = if (subtask.done) "Hecha" else "Pendiente"
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = comic.green,
                                checkmarkColor = comic.onColor(comic.green),
                                uncheckedColor = comic.ink
                            )
                        )
                        Text(
                            text = subtask.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = comic.ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { subtasks = subtasks.filterNot { it.id == subtask.id } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Quitar subtarea ${subtask.title}",
                                tint = comic.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Etiquetas", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        label = { Text("Añadir etiqueta") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    ComicButton(onClick = {
                        val tag = tagInput.trim().removePrefix("#")
                        if (tag.isNotEmpty() && !tags.contains(tag)) {
                            tags = tags + tag
                            tagInput = ""
                        }
                    }) { Text("Añadir") }
                }
                if (tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tags.forEach { tag ->
                            FilterChip(
                                selected = false,
                                onClick = { tags = tags.filterNot { it == tag } },
                                label = { Text("#$tag ✕") }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Recordatorio", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Avisarme con una notificación individual",
                            style = MaterialTheme.typography.bodySmall,
                            color = comic.muted
                        )
                    }
                    Switch(
                        checked = reminderAt != null,
                        onCheckedChange = { enabled ->
                            reminderAt = if (enabled) defaultReminderTime() else null
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Activar recordatorio del objetivo"
                        }
                    )
                }
                reminderAt?.let { reminder ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        ComicOutlinedButton(onClick = {
                            val base = Calendar.getInstance().apply { timeInMillis = reminder }
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    reminderAt = Calendar.getInstance().apply {
                                        timeInMillis = reminder
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                },
                                base.get(Calendar.YEAR),
                                base.get(Calendar.MONTH),
                                base.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }) {
                            Text("📅 " + dateFormat.format(Date(reminder)))
                        }
                        Spacer(Modifier.width(6.dp))
                        ComicOutlinedButton(onClick = {
                            val base = Calendar.getInstance().apply { timeInMillis = reminder }
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    reminderAt = Calendar.getInstance().apply {
                                        timeInMillis = reminder
                                        set(Calendar.HOUR_OF_DAY, hour)
                                        set(Calendar.MINUTE, minute)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                },
                                base.get(Calendar.HOUR_OF_DAY),
                                base.get(Calendar.MINUTE),
                                true
                            ).show()
                        }) {
                            Text("⏰ " + dateTimeFormat.format(Date(reminder)).substringAfter(" "))
                        }
                    }
                }
            }
        },
        confirmButton = {
            ComicButton(onClick = {
                if (title.isBlank()) {
                    showTitleError = true
                } else {
                    val now = System.currentTimeMillis()
                    val draft = Goal(
                        id = goal?.id ?: UUID.randomUUID().toString(),
                        title = title.trim(),
                        category = category.ifBlank { "General" }.trim(),
                        priority = priority,
                        dueDate = dueDate,
                        completed = goal?.completed ?: false,
                        createdAt = goal?.createdAt ?: now,
                        subtasks = subtasks,
                        recurrence = recurrence,
                        recurrenceDays = if (recurrence == Recurrence.WEEKDAYS) recurrenceDays else emptyList(),
                        recurrenceInterval = recurrenceInterval.coerceIn(1, 365),
                        tags = tags.distinct(),
                        order = goal?.order ?: 0,
                        streak = goal?.streak ?: 0,
                        bestStreak = goal?.bestStreak ?: 0,
                        lastCompletedAt = goal?.lastCompletedAt,
                        completedAt = goal?.completedAt,
                        reminderAt = reminderAt,
                        completionLog = goal?.completionLog ?: emptyList()
                    )
                    val finalDue = if (recurrence != Recurrence.NONE) {
                        RecurrenceSchedule.periodEnd(draft, now)
                    } else {
                        dueDate
                    }
                    onSave(
                        draft.copy(dueDate = finalDue)
                    )
                }
            }) {
                Text(if (goal == null) "Añadir" else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun defaultReminderTime(): Long = Calendar.getInstance().apply {
    add(Calendar.HOUR_OF_DAY, 1)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun priorityLabel(priority: Priority): String = when (priority) {
    Priority.HIGH -> "Alta"
    Priority.MEDIUM -> "Media"
    Priority.LOW -> "Baja"
}

private fun recurrenceLabel(recurrence: Recurrence): String = when (recurrence) {
    Recurrence.NONE -> "Ninguna"
    Recurrence.DAILY -> "Diaria"
    Recurrence.WEEKLY -> "Semanal"
    Recurrence.WEEKDAYS -> "Días"
    Recurrence.WEEKEND -> "Fin de semana"
    Recurrence.INTERVAL -> "Cada X días"
    Recurrence.MONTHLY -> "Mensual"
}
