package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Priority
import com.chicoestudioso.listapp.data.Recurrence
import com.chicoestudioso.listapp.data.RecurrenceSchedule
import com.chicoestudioso.listapp.ui.theme.ComicColors
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.LocalCompactMode
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.theme.onColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GoalCard(
    goal: Goal,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSubtasks: () -> Unit = {},
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = false,
    dragHandleModifier: Modifier = Modifier
) {
    val comic = LocalComicColors.current
    val compact = LocalCompactMode.current
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val dateTimeFormat = remember { SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()) }
    val priorityColor = when (goal.priority) {
        Priority.HIGH -> comic.orange
        Priority.MEDIUM -> comic.blue
        Priority.LOW -> comic.green
    }
    val priorityLabel = when (goal.priority) {
        Priority.HIGH -> "ALTA"
        Priority.MEDIUM -> "MEDIA"
        Priority.LOW -> "BAJA"
    }
    val overdue = goal.isOverdue()
    val shape = RoundedCornerShape(if (compact) 14.dp else 20.dp)
    val shadowOffset = if (compact) 2.dp else 4.dp

    Card(
        modifier = modifier
            .fillMaxWidth()
            .comicShadow(comic.ink, shape, shadowOffset, shadowOffset),
        shape = shape,
        border = BorderStroke(if (compact) 1.5.dp else 2.5.dp, comic.ink),
        colors = CardDefaults.cardColors(
            containerColor = if (goal.completed) comic.cardCompleted else comic.card
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 8.dp,
                    end = 4.dp,
                    top = if (compact) 2.dp else 8.dp,
                    bottom = if (compact) 2.dp else 8.dp
                )
                .alpha(if (goal.completed) 0.68f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = goal.completed,
                onCheckedChange = { onToggle() },
                modifier = Modifier.semantics {
                    contentDescription = if (goal.completed) {
                        "Marcar ${goal.title} como pendiente"
                    } else {
                        "Marcar ${goal.title} como hecho"
                    }
                    stateDescription = if (goal.completed) "Completado" else "Pendiente"
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = comic.green,
                    checkmarkColor = comic.onColor(comic.green),
                    uncheckedColor = comic.ink
                )
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp)
            ) {
                Text(
                    text = goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = comic.ink,
                    textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryPill(goal.category, comic)
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(8.dp).background(priorityColor, CircleShape))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = priorityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = priorityColor,
                        fontWeight = FontWeight.Bold
                    )
                    if (goal.dueDate != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "📅 " + dateFormat.format(Date(goal.dueDate)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdue) comic.danger else comic.muted,
                            fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                if (goal.subtasks.isNotEmpty() && !compact) {
                    val doneSubs = goal.subtasks.count { it.done }
                    val totalSubs = goal.subtasks.size
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .heightIn(min = 48.dp)
                            .semantics {
                                contentDescription =
                                    "Ver subtareas de ${goal.title}: $doneSubs de $totalSubs completadas"
                                role = Role.Button
                            }
                            .clickable(onClickLabel = "Abrir subtareas", onClick = onSubtasks),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Subtareas",
                            tint = if (doneSubs == totalSubs) comic.green else comic.muted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "$doneSubs/$totalSubs subtareas",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (doneSubs == totalSubs) comic.green else comic.blue
                        )
                    }
                }

                val indicators = mutableListOf<String>()
                if (goal.recurrence != Recurrence.NONE) {
                    indicators.add("🔁 " + RecurrenceSchedule.label(goal))
                }
                if (goal.streak > 0) {
                    indicators.add("🔥 Racha ${goal.streak}")
                }
                goal.reminderAt?.let {
                    indicators.add("⏰ " + dateTimeFormat.format(Date(it)))
                }
                if (indicators.isNotEmpty() && !compact) {
                    Text(
                        text = indicators.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = comic.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (goal.tags.isNotEmpty() && !compact) {
                    Row(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        goal.tags.forEach { tag -> TagPill(tag, comic) }
                    }
                }
            }

            if (showDragHandle) {
                val accessibilityActions = buildList {
                    onMoveUp?.let { move ->
                        add(CustomAccessibilityAction("Mover ${goal.title} arriba") {
                            move()
                            true
                        })
                    }
                    onMoveDown?.let { move ->
                        add(CustomAccessibilityAction("Mover ${goal.title} abajo") {
                            move()
                            true
                        })
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .then(dragHandleModifier)
                        .semantics {
                            contentDescription = "Reordenar ${goal.title}"
                            if (accessibilityActions.isNotEmpty()) {
                                customActions = accessibilityActions
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = null,
                        tint = comic.muted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar ${goal.title}",
                    tint = comic.blue,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar ${goal.title}",
                    tint = comic.danger,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryPill(category: String, comic: ComicColors) {
    Box(
        modifier = Modifier
            .background(comic.purple.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.labelSmall,
            color = comic.purple,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TagPill(tag: String, comic: ComicColors) {
    Box(
        modifier = Modifier
            .background(comic.blue.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = "#$tag",
            style = MaterialTheme.typography.labelSmall,
            color = comic.blue
        )
    }
}
