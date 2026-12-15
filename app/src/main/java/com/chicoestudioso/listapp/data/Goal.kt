package com.chicoestudioso.listapp.data

import java.util.Calendar
import java.util.UUID

enum class Priority { LOW, MEDIUM, HIGH }

enum class Recurrence(val label: String) {
    NONE("No se repite"),
    DAILY("Cada día"),
    WEEKLY("Cada semana")
}

data class SubTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val done: Boolean = false
)

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = "General",
    val priority: Priority = Priority.MEDIUM,
    val dueDate: Long? = null,
    val completed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val subtasks: List<SubTask> = emptyList(),
    val recurrence: Recurrence = Recurrence.NONE,
    val tags: List<String> = emptyList(),
    val order: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedAt: Long? = null,
    val completedAt: Long? = null,
    val reminderAt: Long? = null,
    val completionLog: List<Long> = emptyList()
) {
    fun isOverdue(now: Long = System.currentTimeMillis()): Boolean =
        !completed && dueDate != null && dueDate < now
}

/** Inicio del día (DAILY) o del lunes (WEEKLY) que contiene [time]. */
fun periodStart(recurrence: Recurrence, time: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    if (recurrence == Recurrence.WEEKLY) {
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = (dayOfWeek + 5) % 7
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
    }
    return cal.timeInMillis
}

/** Último instante del día/semana en curso. */
fun periodEnd(recurrence: Recurrence, time: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = periodStart(recurrence, time)
        if (recurrence == Recurrence.DAILY) {
            add(Calendar.DAY_OF_YEAR, 1)
        } else {
            add(Calendar.DAY_OF_YEAR, 7)
        }
        add(Calendar.MILLISECOND, -1)
    }
    return cal.timeInMillis
}
