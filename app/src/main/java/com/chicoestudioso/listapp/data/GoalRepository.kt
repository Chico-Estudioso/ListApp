package com.chicoestudioso.listapp.data

import android.content.Context

/**
 * Persistencia simple basada en SharedPreferences + JSON (sin Room/KSP).
 * Incluye migración transparente de los campos nuevos y normalización de
 * objetivos recurrentes al cargar.
 */
class GoalRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGoals(): List<Goal> {
        val raw = prefs.getString(KEY_GOALS, null) ?: return emptyList()
        val goals = runCatching { GoalJson.decode(raw) }.getOrDefault(emptyList())
        return normalizeRecurring(goals)
    }

    fun saveGoals(goals: List<Goal>) {
        prefs.edit().putString(KEY_GOALS, GoalJson.encode(goals)).apply()
    }

    fun toggleGoal(id: String): List<Goal> {
        val now = System.currentTimeMillis()
        val updated = loadGoals().map { goal ->
            if (goal.id == id) toggleInternal(goal, now) else goal
        }
        saveGoals(updated)
        return updated
    }

    fun setReminder(id: String, reminderAt: Long?): List<Goal> {
        val updated = loadGoals().map {
            if (it.id == id) it.copy(reminderAt = reminderAt) else it
        }
        saveGoals(updated)
        return updated
    }

    private fun toggleInternal(goal: Goal, now: Long): Goal {
        if (goal.recurrence == Recurrence.NONE) {
            return if (goal.completed) {
                goal.copy(completed = false, completedAt = null)
            } else {
                goal.copy(
                    completed = true,
                    completedAt = now,
                    lastCompletedAt = now,
                    completionLog = (goal.completionLog + now).takeLast(90)
                )
            }
        }

        return if (!goal.completed) {
            val currentPeriod = RecurrenceSchedule.periodStart(goal, now)
            val last = goal.lastCompletedAt
            val newStreak = when {
                last == null -> 1
                RecurrenceSchedule.periodStart(goal, last) == currentPeriod ->
                    goal.streak.coerceAtLeast(1)
                RecurrenceSchedule.periodStart(goal, last) ==
                    RecurrenceSchedule.previousPeriodStart(goal, currentPeriod) -> goal.streak + 1
                else -> 1
            }
            goal.copy(
                completed = true,
                completedAt = now,
                lastCompletedAt = now,
                streak = newStreak,
                bestStreak = maxOf(goal.bestStreak, newStreak),
                completionLog = (goal.completionLog + now).takeLast(90)
            )
        } else {
            val newStreak = (goal.streak - 1).coerceAtLeast(0)
            goal.copy(completed = false, completedAt = null, streak = newStreak)
        }
    }

    private fun normalizeRecurring(goals: List<Goal>): List<Goal> {
        val now = System.currentTimeMillis()
        var changed = false
        val result = goals.map { original ->
            if (original.recurrence == Recurrence.NONE) {
                original
            } else {
                var goal = original
                val currentStart = RecurrenceSchedule.periodStart(goal, now)
                val currentEnd = RecurrenceSchedule.periodEnd(goal, now)
                val last = goal.lastCompletedAt
                if (goal.completed && last != null &&
                    RecurrenceSchedule.periodStart(goal, last) != currentStart
                ) {
                    goal = goal.copy(
                        completed = false,
                        completedAt = null,
                        dueDate = currentEnd
                    )
                    changed = true
                }
                if (!goal.completed && last != null && goal.streak != 0) {
                    val lastStart = RecurrenceSchedule.periodStart(goal, last)
                    val prevStart = RecurrenceSchedule.previousPeriodStart(goal, currentStart)
                    if (lastStart < prevStart) {
                        goal = goal.copy(streak = 0)
                        changed = true
                    }
                }
                if (goal.dueDate != currentEnd) {
                    goal = goal.copy(dueDate = currentEnd)
                    changed = true
                }
                goal
            }
        }
        if (changed) saveGoals(result)
        return result
    }

    companion object {
        private const val PREFS_NAME = "listapp_goals"
        private const val KEY_GOALS = "goals"
    }
}
