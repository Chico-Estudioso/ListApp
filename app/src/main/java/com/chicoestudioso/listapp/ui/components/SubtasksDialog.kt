package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.onColor

@Composable
fun SubtasksDialog(
    goal: Goal,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val comic = LocalComicColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subtareas", style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink
                )
                Spacer(Modifier.height(8.dp))
                if (goal.subtasks.isEmpty()) {
                    Text(
                        text = "Este objetivo no tiene subtareas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    goal.subtasks.forEach { subtask ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = subtask.done,
                                onCheckedChange = { onToggle(subtask.id) },
                                modifier = Modifier.semantics {
                                    contentDescription = if (subtask.done) {
                                        "Marcar subtarea ${subtask.title} como pendiente"
                                    } else {
                                        "Marcar subtarea ${subtask.title} como hecha"
                                    }
                                    stateDescription = if (subtask.done) "Hecha" else "Pendiente"
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = comic.green,
                                    checkmarkColor = comic.onColor(comic.green),
                                    uncheckedColor = comic.ink
                                )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = subtask.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = comic.ink,
                                textDecoration = if (subtask.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
