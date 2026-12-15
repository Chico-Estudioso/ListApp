package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chicoestudioso.listapp.data.Goal
import com.chicoestudioso.listapp.data.Priority
import com.chicoestudioso.listapp.ui.theme.DangerRed
import com.chicoestudioso.listapp.ui.theme.Ink
import com.chicoestudioso.listapp.ui.theme.PopBlue
import com.chicoestudioso.listapp.ui.theme.PopGreen
import com.chicoestudioso.listapp.ui.theme.PopOrange
import com.chicoestudioso.listapp.ui.theme.PopPurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GoalCard(
    goal: Goal,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val priorityColor = when (goal.priority) {
        Priority.HIGH -> PopOrange
        Priority.MEDIUM -> PopBlue
        Priority.LOW -> PopGreen
    }
    val priorityLabel = when (goal.priority) {
        Priority.HIGH -> "ALTA"
        Priority.MEDIUM -> "MEDIA"
        Priority.LOW -> "BAJA"
    }
    val overdue = goal.isOverdue()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(2.dp, Ink),
        colors = CardDefaults.cardColors(
            containerColor = if (goal.completed) Color(0xFFF1F1F4) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                .alpha(if (goal.completed) 0.68f else 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = goal.completed,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = PopGreen,
                    checkmarkColor = Color.White,
                    uncheckedColor = Ink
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
                    color = Ink,
                    textDecoration = if (goal.completed) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryPill(goal.category)
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(priorityColor, CircleShape)
                    )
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
                            color = if (overdue) DangerRed else Ink.copy(alpha = 0.65f),
                            fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar objetivo",
                    tint = PopBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Eliminar objetivo",
                    tint = DangerRed,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CategoryPill(category: String) {
    Box(
        modifier = Modifier
            .background(PopPurple.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = category,
            style = MaterialTheme.typography.labelSmall,
            color = PopPurple,
            fontWeight = FontWeight.Bold
        )
    }
}
