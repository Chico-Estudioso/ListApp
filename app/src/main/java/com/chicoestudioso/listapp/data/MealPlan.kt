package com.chicoestudioso.listapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class MealPlanEntry(
    val id: String = UUID.randomUUID().toString(),
    /** Día en formato yyyy-MM-dd. */
    val date: String,
    val recipeId: String
)

object MealPlanJson {
    fun encode(entries: List<MealPlanEntry>): String = JSONArray().apply {
        entries.forEach { entry ->
            put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("date", entry.date)
                    put("recipeId", entry.recipeId)
                }
            )
        }
    }.toString()

    fun decode(raw: String?): List<MealPlanEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val date = obj.optString("date")
                    val recipeId = obj.optString("recipeId")
                    if (date.isBlank() || recipeId.isBlank()) continue
                    add(
                        MealPlanEntry(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            date = date,
                            recipeId = recipeId
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

class MealPlanRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): List<MealPlanEntry> = MealPlanJson.decode(prefs.getString(KEY_ENTRIES, null))

    fun save(entries: List<MealPlanEntry>) {
        prefs.edit().putString(KEY_ENTRIES, MealPlanJson.encode(entries)).apply()
    }

    companion object {
        private const val PREFS_NAME = "listapp_meal_plan"
        private const val KEY_ENTRIES = "entries"
    }
}

/** Utilidades para calcular los días de la semana actual del menú semanal. */
object MealPlanDates {
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun dayKey(time: Long): String = keyFormat.format(Date(time))

    fun weekDays(reference: Long = System.currentTimeMillis()): List<Pair<String, Long>> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = reference
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = (dayOfWeek + 5) % 7
        cal.add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        return (0 until 7).map { offset ->
            val day = Calendar.getInstance().apply {
                timeInMillis = cal.timeInMillis
                add(Calendar.DAY_OF_YEAR, offset)
            }
            dayKey(day.timeInMillis) to day.timeInMillis
        }
    }

    fun displayName(date: String): String = runCatching {
        val parsed = keyFormat.parse(date) ?: return date
        SimpleDateFormat("EEE dd MMM", Locale.getDefault()).format(parsed)
    }.getOrDefault(date)
}
