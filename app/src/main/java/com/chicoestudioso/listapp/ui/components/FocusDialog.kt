package com.chicoestudioso.listapp.ui.components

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.AppSettings
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.focus.FocusManager
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import kotlinx.coroutines.delay

private val FOCUS_DURATIONS = listOf(15, 25, 45, 60)

/** Diálogo de modo enfoque / Pomodoro vinculado a un objetivo. */
@Composable
fun FocusDialog(
    goals: List<Goal>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val comic = LocalComicColors.current
    val pendingGoals = remember(goals) { goals.filterNot { it.completed } }
    var active by remember { mutableStateOf(FocusManager.active(context)) }
    var selectedGoalId by remember(active) {
        mutableStateOf(active?.goalId ?: pendingGoals.firstOrNull()?.id)
    }
    var minutes by remember {
        mutableIntStateOf(AppSettings.focusDurationMinutes(context).takeIf { it in FOCUS_DURATIONS } ?: 25)
    }
    var finishedMessage by remember { mutableStateOf<String?>(null) }

    if (active != null) {
        val session = active!!
        val goalTitle = goals.firstOrNull { it.id == session.goalId }?.title ?: "Objetivo"
        var remaining by remember(session.startedAt) {
            mutableStateOf(session.remainingMillis())
        }

        LaunchedEffect(session.startedAt) {
            while (true) {
                val left = session.remainingMillis()
                remaining = left
                if (left <= 0L) {
                    FocusManager.complete(context, goalTitle)
                    active = null
                    finishedMessage = "¡Sesión completada! ${session.minutes} minutos enfocado en «$goalTitle»."
                    break
                }
                delay(1000L)
            }
        }

        val total = session.durationMillis.coerceAtLeast(1L)
        val progress = (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val totalSeconds = (remaining / 1000L).toInt()
        val minutesLeft = totalSeconds / 60
        val secondsLeft = totalSeconds % 60

        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Modo enfoque", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "⏳ ${"%02d:%02d".format(minutesLeft, secondsLeft)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = comic.ink,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.semantics {
                            contentDescription =
                                "Quedan $minutesLeft minutos y $secondsLeft segundos de enfoque en $goalTitle"
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Enfocado en: $goalTitle",
                        style = MaterialTheme.typography.bodyLarge,
                        color = comic.ink
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Al terminar te avisaré con una notificación y quedará registrado en tus estadísticas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = comic.muted
                    )
                }
            },
            confirmButton = {
                Button(onClick = onDismiss) { Text("Seguir con la app") }
            },
            dismissButton = {
                TextButton(onClick = {
                    FocusManager.cancel(context)
                    active = null
                }) {
                    Text("Cancelar sesión")
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Modo enfoque / Pomodoro", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                finishedMessage?.let { message ->
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.green,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                Text("Objetivo", style = MaterialTheme.typography.titleMedium, color = comic.ink)
                if (pendingGoals.isEmpty()) {
                    Text(
                        "No tienes objetivos pendientes. Añade uno o desmarca alguno para enfocarte en él.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = comic.muted
                    )
                } else {
                    pendingGoals.forEach { goal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = selectedGoalId == goal.id,
                                    onClick = { selectedGoalId = goal.id }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedGoalId == goal.id,
                                onClick = { selectedGoalId = goal.id }
                            )
                            Text(
                                goal.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = comic.ink
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text("Duración", style = MaterialTheme.typography.titleMedium, color = comic.ink)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FOCUS_DURATIONS.forEach { option ->
                        FilterChip(
                            selected = minutes == option,
                            onClick = { minutes = option },
                            label = { Text("$option min") }
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    "Totales: ${AppSettings.focusTotalSessions(context)} sesiones · ${AppSettings.focusTotalMinutes(context)} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = comic.muted
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val goalId = selectedGoalId
                    if (goalId != null) {
                        FocusManager.start(context, goalId, minutes)
                        finishedMessage = null
                        active = FocusManager.active(context)
                    }
                },
                enabled = selectedGoalId != null
            ) {
                Text("Empezar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
