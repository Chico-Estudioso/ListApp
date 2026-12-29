package com.chicoestudioso.listapp.data

import java.util.UUID

enum class Priority { LOW, MEDIUM, HIGH }

enum class Recurrence(val label: String) {
    NONE("No se repite"),
    DAILY("Cada día"),
    WEEKLY("Cada semana"),
    WEEKDAYS("Días concretos"),
    WEEKEND("Fin de semana"),
    INTERVAL("Cada X días"),
    MONTHLY("Cada mes")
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
    /** Días ISO (1 = lunes ... 7 = domingo) para [Recurrence.WEEKDAYS]. */
    val recurrenceDays: List<Int> = emptyList(),
    /** Cada cuántos días se repite [Recurrence.INTERVAL]. */
    val recurrenceInterval: Int = 2,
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

/** Inicio del periodo en curso para una repetición simple (sin días/intervalo propios). */
fun periodStart(recurrence: Recurrence, time: Long): Long =
    RecurrenceSchedule.period(recurrence, emptyList(), 2, time, time).start

/** Último instante del periodo en curso para una repetición simple. */
fun periodEnd(recurrence: Recurrence, time: Long): Long =
    RecurrenceSchedule.period(recurrence, emptyList(), 2, time, time).end
