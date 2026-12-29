package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RecurrenceScheduleTest {

    private fun millis(date: LocalDate, hour: Int = 12): Long =
        LocalDateTime.of(date, java.time.LocalTime.of(hour, 0))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private fun goal(
        recurrence: Recurrence,
        days: List<Int> = emptyList(),
        interval: Int = 2,
        created: Long = System.currentTimeMillis()
    ) = Goal(
        title = "Prueba",
        recurrence = recurrence,
        recurrenceDays = days,
        recurrenceInterval = interval,
        createdAt = created
    )

    @Test
    fun diariaCubreElDiaActual() {
        val monday = LocalDate.of(2026, 3, 2) // lunes
        val period = RecurrenceSchedule.period(goal(Recurrence.DAILY), millis(monday))
        assertEquals(monday, java.time.Instant.ofEpochMilli(period.start)
            .atZone(ZoneId.systemDefault()).toLocalDate())
        assertEquals(monday, java.time.Instant.ofEpochMilli(period.end)
            .atZone(ZoneId.systemDefault()).toLocalDate())
    }

    @Test
    fun semanalVaDeLunesADomingo() {
        val wednesday = LocalDate.of(2026, 3, 4)
        val period = RecurrenceSchedule.period(goal(Recurrence.WEEKLY), millis(wednesday))
        val start = java.time.Instant.ofEpochMilli(period.start)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val end = java.time.Instant.ofEpochMilli(period.end)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(DayOfWeek.MONDAY, start.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, end.dayOfWeek)
        assertEquals(LocalDate.of(2026, 3, 2), start)
        assertEquals(LocalDate.of(2026, 3, 8), end)
    }

    @Test
    fun diasConcretosUsaElUltimoDiaSeleccionado() {
        val tuesday = LocalDate.of(2026, 3, 3)
        val goal = goal(Recurrence.WEEKDAYS, days = listOf(1, 3, 5))
        val period = RecurrenceSchedule.period(goal, millis(tuesday))
        val start = java.time.Instant.ofEpochMilli(period.start)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(LocalDate.of(2026, 3, 2), start)
        val previous = RecurrenceSchedule.previousPeriodStart(goal, period.start)
        assertEquals(
            LocalDate.of(2026, 2, 27),
            java.time.Instant.ofEpochMilli(previous).atZone(ZoneId.systemDefault()).toLocalDate()
        )
    }

    @Test
    fun finDeSemanaEsUnSoloPeriodo() {
        val saturday = LocalDate.of(2026, 3, 7)
        val sunday = LocalDate.of(2026, 3, 8)
        val goal = goal(Recurrence.WEEKEND)
        val satPeriod = RecurrenceSchedule.period(goal, millis(saturday))
        val sunPeriod = RecurrenceSchedule.period(goal, millis(sunday))
        assertEquals(satPeriod.start, sunPeriod.start)
        assertEquals(satPeriod.end, sunPeriod.end)
        val start = java.time.Instant.ofEpochMilli(satPeriod.start)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val end = java.time.Instant.ofEpochMilli(satPeriod.end)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(saturday, start)
        assertEquals(sunday, end)
    }

    @Test
    fun cadaXDialogosSeAnclaEnLaCreacion() {
        val created = LocalDate.of(2026, 3, 1)
        val goal = goal(Recurrence.INTERVAL, interval = 3, created = millis(created, 9))
        val day7 = LocalDate.of(2026, 3, 7)
        val period = RecurrenceSchedule.period(goal, millis(day7))
        val start = java.time.Instant.ofEpochMilli(period.start)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val end = java.time.Instant.ofEpochMilli(period.end)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(LocalDate.of(2026, 3, 7), start)
        assertEquals(LocalDate.of(2026, 3, 9), end)
        assertEquals("Cada 3 días", RecurrenceSchedule.label(goal))
    }

    @Test
    fun mensualCubreElMesNatural() {
        val day = LocalDate.of(2026, 2, 18)
        val period = RecurrenceSchedule.period(goal(Recurrence.MONTHLY), millis(day))
        val start = java.time.Instant.ofEpochMilli(period.start)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        val end = java.time.Instant.ofEpochMilli(period.end)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(LocalDate.of(2026, 2, 1), start)
        assertEquals(LocalDate.of(2026, 2, 28), end)
    }

    @Test
    fun etiquetasLegibles() {
        assertEquals("No se repite", Recurrence.NONE.label)
        assertTrue(RecurrenceSchedule.label(goal(Recurrence.WEEKDAYS, listOf(1, 3, 5)))
            .contains("Lun, Mié, Vie"))
        assertFalse(RecurrenceSchedule.label(goal(Recurrence.WEEKDAYS, emptyList())).isBlank())
        assertEquals("Fin de semana", RecurrenceSchedule.label(goal(Recurrence.WEEKEND)))
        assertEquals("Cada 2 días", RecurrenceSchedule.label(goal(Recurrence.INTERVAL, interval = 2)))
        assertEquals("Cada mes", RecurrenceSchedule.label(goal(Recurrence.MONTHLY)))
    }
}
