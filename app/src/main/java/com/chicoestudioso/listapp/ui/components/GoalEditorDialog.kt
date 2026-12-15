package com.chicoestudioso.listapp.ui.components

import android.app.DatePickerDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Priority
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
    var title by remember { mutableStateOf(goal?.title ?: "") }
    var category by remember { mutableStateOf(goal?.category ?: "General") }
    var priority by remember { mutableStateOf(goal?.priority ?: Priority.MEDIUM) }
    var dueDate by remember { mutableStateOf(goal?.dueDate) }
    var showTitleError by remember { mutableStateOf(false) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    AlertDialog(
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
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        showTitleError = false
                    },
                    label = { Text("¿Qué quieres lograr?") },
                    isError = showTitleError,
                    supportingText = if (showTitleError) {
                        { Text("Escribe un título para el objetivo") }
                    } else {
                        null
                    },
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
                    onValueChange = { category = it },
                    label = { Text("O escribe otra categoría") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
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
                Text("Fecha límite", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = {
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
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    showTitleError = true
                } else {
                    onSave(
                        Goal(
                            id = goal?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            category = category.ifBlank { "General" }.trim(),
                            priority = priority,
                            dueDate = dueDate,
                            completed = goal?.completed ?: false,
                            createdAt = goal?.createdAt ?: System.currentTimeMillis()
                        )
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

private fun priorityLabel(priority: Priority): String = when (priority) {
    Priority.HIGH -> "Alta"
    Priority.MEDIUM -> "Media"
    Priority.LOW -> "Baja"
}
