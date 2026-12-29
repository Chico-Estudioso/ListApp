package com.chicoestudioso.listapp.data

import java.util.Calendar

/** Cómo se decide el modo claro/oscuro de la app. */
enum class ThemeMode(val label: String) {
    MANUAL("Manual"),
    SYSTEM("Seguir al sistema"),
    SCHEDULE("Por horario")
}

/** Utilidades puras para el modo oscuro programado por horario. */
object ThemeSchedule {

    /** Minutos desde medianoche (0..1439). */
    fun currentMinuteOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    /**
     * True si [minuteOfDay] cae en el tramo nocturno que empieza en [darkStartMinute]
     * y termina en [lightStartMinute]. Si el inicio es anterior al fin (p. ej. 01:00–06:00)
     * se interpreta como un tramo dentro del mismo día.
     */
    fun isDark(minuteOfDay: Int, darkStartMinute: Int, lightStartMinute: Int): Boolean {
        val minute = minuteOfDay.coerceIn(0, 1439)
        val darkStart = darkStartMinute.coerceIn(0, 1439)
        val lightStart = lightStartMinute.coerceIn(0, 1439)
        if (darkStart == lightStart) return minute >= darkStart
        return if (darkStart > lightStart) {
            minute >= darkStart || minute < lightStart
        } else {
            minute >= darkStart && minute < lightStart
        }
    }

    fun formatMinute(minuteOfDay: Int): String {
        val minute = minuteOfDay.coerceIn(0, 1439)
        return "%02d:%02d".format(minute / 60, minute % 60)
    }
}
