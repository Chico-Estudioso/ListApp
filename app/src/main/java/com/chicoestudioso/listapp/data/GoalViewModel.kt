package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.chicoestudioso.listapp.notifications.GoalReminderScheduler
import com.chicoestudioso.listapp.notifications.NotificationHelper
import com.chicoestudioso.listapp.widget.GoalsWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GoalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GoalRepository(application)
    private val app: Application get() = getApplication()

    private val _goals = MutableStateFlow(repository.loadGoals())
    val goals: StateFlow<List<Goal>> = _goals.asStateFlow()

    fun addGoal(goal: Goal) {
        val nextOrder = (_goals.value.maxOfOrNull { it.order } ?: -1) + 1
        val newGoal = goal.copy(order = nextOrder)
        persist(_goals.value + newGoal)
        syncReminder(newGoal)
    }

    fun updateGoal(goal: Goal) {
        persist(_goals.value.map { if (it.id == goal.id) goal else it })
        syncReminder(goal)
    }

    fun deleteGoal(id: String) {
        val target = _goals.value.firstOrNull { it.id == id } ?: return
        TrashStore.move(
            context = app,
            type = TrashType.GOAL,
            itemId = target.id,
            title = target.title.ifBlank { "Objetivo sin título" },
            payload = GoalJson.encode(listOf(target))
        )
        GoalReminderScheduler.cancel(app, id)
        NotificationHelper.cancelGoalNotification(app, id)
        persist(_goals.value.filterNot { it.id == id })
    }

    fun restoreGoal(goal: Goal) {
        val exists = _goals.value.any { it.id == goal.id }
        val updated = if (exists) {
            _goals.value.map { if (it.id == goal.id) goal else it }
        } else {
            _goals.value + goal.copy(order = (_goals.value.maxOfOrNull { it.order } ?: -1) + 1)
        }
        persist(updated)
        updated.firstOrNull { it.id == goal.id }?.let { syncReminder(it) }
    }

    fun toggleGoal(id: String) {
        val updated = repository.toggleGoal(id)
        _goals.value = updated
        val goal = updated.firstOrNull { it.id == id }
        if (goal != null) {
            syncReminder(goal)
            if (goal.completed) NotificationHelper.cancelGoalNotification(app, id)
        }
        afterChange()
    }

    fun toggleSubtask(goalId: String, subtaskId: String) {
        val updated = _goals.value.map { goal ->
            if (goal.id != goalId) {
                goal
            } else {
                goal.copy(
                    subtasks = goal.subtasks.map { subtask ->
                        if (subtask.id == subtaskId) subtask.copy(done = !subtask.done) else subtask
                    }
                )
            }
        }
        persist(updated)
    }

    fun clearCompleted() {
        _goals.value.filter { it.completed }.forEach {
            TrashStore.move(
                context = app,
                type = TrashType.GOAL,
                itemId = it.id,
                title = it.title.ifBlank { "Objetivo sin título" },
                payload = GoalJson.encode(listOf(it))
            )
            GoalReminderScheduler.cancel(app, it.id)
            NotificationHelper.cancelGoalNotification(app, it.id)
        }
        persist(_goals.value.filterNot { it.completed })
    }

    /** Reordena el orden manual moviendo [fromId] a la posición de [toId]. */
    fun moveGoal(fromId: String, toId: String) {
        val ordered = _goals.value.sortedBy { it.order }.toMutableList()
        val from = ordered.indexOfFirst { it.id == fromId }
        val to = ordered.indexOfFirst { it.id == toId }
        if (from < 0 || to < 0 || from == to) return
        val moved = ordered.removeAt(from)
        ordered.add(to, moved)
        persist(ordered.mapIndexed { index, goal -> goal.copy(order = index) })
    }

    fun replaceAll(goals: List<Goal>) {
        val oldIds = _goals.value.map { it.id }.toSet()
        val reindexed = goals.mapIndexed { index, goal -> goal.copy(order = index) }
        val newIds = reindexed.map { it.id }.toSet()
        (oldIds - newIds).forEach {
            GoalReminderScheduler.cancel(app, it)
            NotificationHelper.cancelGoalNotification(app, it)
        }
        persist(reindexed)
        reindexed.forEach { syncReminder(it) }
    }

    fun refresh() {
        _goals.value = repository.loadGoals()
    }

    private fun syncReminder(goal: Goal) {
        val reminder = goal.reminderAt
        if (reminder != null && !goal.completed) {
            GoalReminderScheduler.schedule(app, goal.id, reminder)
        } else {
            GoalReminderScheduler.cancel(app, goal.id)
        }
    }

    private fun persist(goals: List<Goal>) {
        _goals.value = goals
        repository.saveGoals(goals)
        afterChange()
    }

    private fun afterChange() {
        NotificationHelper.syncIfActive(app)
        GoalsWidgetProvider.updateAll(app)
    }
}
