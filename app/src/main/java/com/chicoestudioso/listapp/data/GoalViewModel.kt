package com.chicoestudioso.listapp.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GoalViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GoalRepository(application)

    private val _goals = MutableStateFlow(repository.loadGoals())
    val goals: StateFlow<List<Goal>> = _goals.asStateFlow()

    fun addGoal(goal: Goal) = persist(_goals.value + goal)

    fun updateGoal(goal: Goal) = persist(
        _goals.value.map { if (it.id == goal.id) goal else it }
    )

    fun deleteGoal(id: String) = persist(_goals.value.filterNot { it.id == id })

    fun toggleGoal(id: String) = persist(
        _goals.value.map { if (it.id == id) it.copy(completed = !it.completed) else it }
    )

    fun clearCompleted() = persist(_goals.value.filterNot { it.completed })

    fun refresh() {
        _goals.value = repository.loadGoals()
    }

    private fun persist(goals: List<Goal>) {
        _goals.value = goals
        repository.saveGoals(goals)
    }
}
