package com.chicoestudioso.listapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Persistencia simple basada en SharedPreferences + JSON.
 * Se eligió a propósito para no añadir Room/KSP y mantener el build ligero.
 */
class GoalRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGoals(): List<Goal> {
        val raw = prefs.getString(KEY_GOALS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        Goal(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = obj.optString("title"),
                            category = obj.optString("category", "General"),
                            priority = runCatching {
                                Priority.valueOf(obj.optString("priority", Priority.MEDIUM.name))
                            }.getOrDefault(Priority.MEDIUM),
                            dueDate = if (obj.isNull("dueDate")) null else obj.optLong("dueDate"),
                            completed = obj.optBoolean("completed", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveGoals(goals: List<Goal>) {
        val array = JSONArray()
        goals.forEach { goal ->
            array.put(
                JSONObject().apply {
                    put("id", goal.id)
                    put("title", goal.title)
                    put("category", goal.category)
                    put("priority", goal.priority.name)
                    if (goal.dueDate == null) put("dueDate", JSONObject.NULL) else put("dueDate", goal.dueDate)
                    put("completed", goal.completed)
                    put("createdAt", goal.createdAt)
                }
            )
        }
        prefs.edit().putString(KEY_GOALS, array.toString()).apply()
    }

    fun toggleGoal(id: String): List<Goal> {
        val updated = loadGoals().map {
            if (it.id == id) it.copy(completed = !it.completed) else it
        }
        saveGoals(updated)
        return updated
    }

    companion object {
        private const val PREFS_NAME = "listapp_goals"
        private const val KEY_GOALS = "goals"
    }
}
