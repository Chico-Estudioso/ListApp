package com.chicoestudioso.listapp.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Cálculo puro de periodos para las repeticiones de objetivos.
 *
 * Los periodos no dependen de Android para poder probarlos con JUnit:
 * - Diaria: el día actual.
 * - Semanal: de lunes a domingo.
 * - Días concretos: cada día elegido (lunes..domingo) es su propio periodo.
 * - Fin de semana: sábado y domingo forman un único periodo.
 * - Cada X días: bloques de X días desde la fecha de creación del objetivo.
 * - Mensual: el mes natural en curso.
 */
object RecurrenceSchedule {

    data class Period(val start: Long, val end: Long)

    val weekdayLabels: List<Pair<Int, String>> = listOf(
        1 to "L",
        2 to "M",
        3 to "X",
        4 to "J",
        5 to "V",
        6 to "S",
        7 to "D"
    )

    val weekdayNames: Map<Int, String> = mapOf(
        1 to "Lun",
        2 to "Mar",
        3 to "Mié",
        4 to "Jue",
        5 to "Vie",
        6 to "Sáb",
        7 to "Dom"
    )

    private fun zone(): ZoneId = ZoneId.systemDefault()

    private fun localDate(time: Long): LocalDate =
        Instant.ofEpochMilli(time).atZone(zone()).toLocalDate()

    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone()).toInstant().toEpochMilli()

    private fun endOfDay(date: LocalDate): Long =
        startOfDay(date.plusDays(1)) - 1L

    fun normalizedDays(days: List<Int>): List<Int> {
        val clean = days.filter { it in 1..7 }.distinct().sorted()
        return if (clean.isEmpty()) listOf(1, 2, 3, 4, 5) else clean
    }

    fun period(goal: Goal, time: Long): Period =
        period(
            recurrence = goal.recurrence,
            days = goal.recurrenceDays,
            interval = goal.recurrenceInterval,
            anchor = goal.createdAt,
            time = time
        )

    fun period(
        recurrence: Recurrence,
        days: List<Int>,
        interval: Int,
        anchor: Long,
        time: Long
    ): Period {
        val today = localDate(time)
        return when (recurrence) {
            Recurrence.NONE, Recurrence.DAILY -> Period(startOfDay(today), endOfDay(today))
            Recurrence.WEEKLY -> {
                val monday = today.minusDays((today.dayOfWeek.value - 1).toLong())
                Period(startOfDay(monday), endOfDay(monday.plusDays(6)))
            }
            Recurrence.WEEKDAYS -> {
                val selected = normalizedDays(days)
                var candidate = today
                while (candidate.dayOfWeek.value !in selected) {
                    candidate = candidate.minusDays(1)
                }
                Period(startOfDay(candidate), endOfDay(candidate))
            }
            Recurrence.WEEKEND -> {
                // Sábado (6) y domingo (7) comparten el mismo periodo de fin de semana.
                val daysFromSaturday = (today.dayOfWeek.value - DayOfWeek.SATURDAY.value + 7) % 7
                val saturday = today.minusDays(daysFromSaturday.toLong())
                Period(startOfDay(saturday), endOfDay(saturday.plusDays(1)))
            }
            Recurrence.INTERVAL -> {
                val step = interval.coerceAtLeast(1).toLong()
                var anchorDate = localDate(anchor)
                if (anchorDate.isAfter(today)) anchorDate = today
                val elapsed = ChronoUnit.DAYS.between(anchorDate, today)
                val block = Math.floorDiv(elapsed, step)
                val start = anchorDate.plusDays(block * step)
                Period(startOfDay(start), endOfDay(start.plusDays(step.toLong() - 1)))
            }
            Recurrence.MONTHLY -> {
                val first = today.withDayOfMonth(1)
                val next = first.plusMonths(1)
                Period(startOfDay(first), startOfDay(next) - 1L)
            }
        }
    }

    fun periodStart(goal: Goal, time: Long): Long = period(goal, time).start

    fun periodEnd(goal: Goal, time: Long): Long = period(goal, time).end

    /** Inicio del periodo inmediatamente anterior a [currentStart]. */
    fun previousPeriodStart(goal: Goal, currentStart: Long): Long {
        val date = localDate(currentStart)
        return when (goal.recurrence) {
            Recurrence.NONE, Recurrence.DAILY -> startOfDay(date.minusDays(1))
            Recurrence.WEEKLY -> startOfDay(date.minusWeeks(1))
            Recurrence.WEEKDAYS -> {
                val selected = normalizedDays(goal.recurrenceDays)
                var candidate = date.minusDays(1)
                while (candidate.dayOfWeek.value !in selected) {
                    candidate = candidate.minusDays(1)
                }
                startOfDay(candidate)
            }
            Recurrence.WEEKEND -> startOfDay(date.minusWeeks(1))
            Recurrence.INTERVAL -> {
                val step = goal.recurrenceInterval.coerceAtLeast(1).toLong()
                startOfDay(date.minusDays(step))
            }
            Recurrence.MONTHLY -> startOfDay(date.withDayOfMonth(1).minusMonths(1))
        }
    }

    /** Fecha límite visible para el periodo actual. */
    fun dueDate(goal: Goal, time: Long = System.currentTimeMillis()): Long = periodEnd(goal, time)

    /** Texto corto y legible para tarjetas, notificaciones y accesibilidad. */
    fun label(goal: Goal): String = when (goal.recurrence) {
        Recurrence.NONE -> goal.recurrence.label
        Recurrence.DAILY -> "Cada día"
        Recurrence.WEEKLY -> "Cada semana"
        Recurrence.WEEKDAYS -> {
            val names = normalizedDays(goal.recurrenceDays).mapNotNull { weekdayNames[it] }
            names.joinToString(", ").ifBlank { "Días concretos" }
        }
        Recurrence.WEEKEND -> "Fin de semana"
        Recurrence.INTERVAL -> {
            val interval = goal.recurrenceInterval.coerceAtLeast(1)
            if (interval == 1) "Cada día" else "Cada $interval días"
        }
        Recurrence.MONTHLY -> "Cada mes"
    }
}
