package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeScheduleTest {

    @Test
    fun tramoNocturnoNormal() {
        // Oscuro desde las 20:00 hasta las 07:00
        val darkStart = 20 * 60
        val lightStart = 7 * 60
        assertTrue(ThemeSchedule.isDark(23 * 60, darkStart, lightStart))
        assertTrue(ThemeSchedule.isDark(2 * 60, darkStart, lightStart))
        assertFalse(ThemeSchedule.isDark(12 * 60, darkStart, lightStart))
        assertTrue(ThemeSchedule.isDark(20 * 60, darkStart, lightStart))
        assertFalse(ThemeSchedule.isDark(7 * 60, darkStart, lightStart))
    }

    @Test
    fun tramoDentroDelMismoDia() {
        // Oscuro solo de 01:00 a 06:00
        val darkStart = 60
        val lightStart = 6 * 60
        assertTrue(ThemeSchedule.isDark(2 * 60, darkStart, lightStart))
        assertFalse(ThemeSchedule.isDark(23 * 60, darkStart, lightStart))
        assertFalse(ThemeSchedule.isDark(6 * 60, darkStart, lightStart))
    }

    @Test
    fun formatoDeHora() {
        assertEquals("20:05", ThemeSchedule.formatMinute(20 * 60 + 5))
        assertEquals("00:00", ThemeSchedule.formatMinute(0))
        assertEquals("23:59", ThemeSchedule.formatMinute(2000))
    }
}
