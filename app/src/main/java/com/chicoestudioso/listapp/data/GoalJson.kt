package com.chicoestudioso.listapp.data

import org.json.JSONArray
import org.json.JSONObject

object GoalJson {

    fun encode(goals: List<Goal>): String {
        val array = JSONArray()
        goals.forEach { goal ->
            array.put(
                JSONObject().apply {
                    put("id", goal.id)
                    put("title", goal.title)
                    put("category", goal.category)
                    put("priority", goal.priority.name)
                    putNullableLong("dueDate", goal.dueDate)
                    put("completed", goal.completed)
                    put("createdAt", goal.createdAt)
                    put("recurrence", goal.recurrence.name)
                    put("recurrenceDays", JSONArray(goal.recurrenceDays))
                    put("recurrenceInterval", goal.recurrenceInterval)
                    put("order", goal.order)
                    put("streak", goal.streak)
                    put("bestStreak", goal.bestStreak)
                    putNullableLong("lastCompletedAt", goal.lastCompletedAt)
                    putNullableLong("completedAt", goal.completedAt)
                    putNullableLong("reminderAt", goal.reminderAt)
                    put("tags", JSONArray(goal.tags))
                    put(
                        "subtasks",
                        JSONArray().apply {
                            goal.subtasks.forEach { subtask ->
                                put(
                                    JSONObject().apply {
                                        put("id", subtask.id)
                                        put("title", subtask.title)
                                        put("done", subtask.done)
                                    }
                                )
                            }
                        }
                    )
                    put("completionLog", JSONArray(goal.completionLog))
                }
            )
        }
        return array.toString()
    }

    fun decode(raw: String): List<Goal> {
        val array = JSONArray(raw)
        val goals = mutableListOf<Goal>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            goals.add(
                Goal(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    title = obj.optString("title"),
                    category = obj.optString("category", "General"),
                    priority = runCatching {
                        Priority.valueOf(obj.optString("priority", Priority.MEDIUM.name))
                    }.getOrDefault(Priority.MEDIUM),
                    dueDate = obj.optNullableLong("dueDate"),
                    completed = obj.optBoolean("completed", false),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    subtasks = parseSubtasks(obj.optJSONArray("subtasks")),
                    recurrence = runCatching {
                        Recurrence.valueOf(obj.optString("recurrence", Recurrence.NONE.name))
                    }.getOrDefault(Recurrence.NONE),
                    recurrenceDays = parseIntList(obj.optJSONArray("recurrenceDays")),
                    recurrenceInterval = obj.optInt("recurrenceInterval", 2).coerceIn(1, 365),
                    tags = parseStringList(obj.optJSONArray("tags")),
                    order = if (obj.has("order")) obj.optInt("order", i) else i,
                    streak = obj.optInt("streak", 0),
                    bestStreak = obj.optInt("bestStreak", 0),
                    lastCompletedAt = obj.optNullableLong("lastCompletedAt"),
                    completedAt = obj.optNullableLong("completedAt"),
                    reminderAt = obj.optNullableLong("reminderAt"),
                    completionLog = parseLongList(obj.optJSONArray("completionLog"))
                )
            )
        }
        return goals
    }

    private fun parseSubtasks(array: JSONArray?): List<SubTask> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title")
                if (title.isBlank()) continue
                add(
                    SubTask(
                        id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        title = title,
                        done = obj.optBoolean("done", false)
                    )
                )
            }
        }
    }

    private fun parseStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optString(i)
                if (value.isNotBlank()) add(value)
            }
        }
    }

    private fun parseIntList(array: JSONArray?): List<Int> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optInt(i, -1)
                if (value in 1..7 && !contains(value)) add(value)
            }
        }.sorted()
    }

    private fun parseLongList(array: JSONArray?): List<Long> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optLong(i, -1L)
                if (value > 0) add(value)
            }
        }
    }

    private fun JSONObject.putNullableLong(key: String, value: Long?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key) else null
}
