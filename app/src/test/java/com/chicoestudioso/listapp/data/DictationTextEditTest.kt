package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DictationTextEditTest {

    @Test
    fun insertsAtEndWithSeparatingSpace() {
        val result = DictationTextEdit.insert("Primera línea", 13, 13, "segunda")
        assertEquals("Primera línea segunda", result.text)
        assertEquals(result.text.length, result.cursor)
    }

    @Test
    fun insertsAtCursorOnSecondLine() {
        val base = "Línea 1\nLínea 2"
        val cursor = "Línea 1\n".length
        val result = DictationTextEdit.insert(base, cursor, cursor, "dictada")
        assertEquals("Línea 1\ndictada Línea 2", result.text)
        assertEquals("Línea 1\ndictada".length, result.cursor)
    }

    @Test
    fun insertsInMiddleWithoutDuplicatingSpaces() {
        val result = DictationTextEdit.insert("hola mundo", 5, 5, "gran")
        assertEquals("hola gran mundo", result.text)
        assertEquals("hola gran".length, result.cursor)
    }

    @Test
    fun replacesSelectedText() {
        val base = "revisar mañana la tarea"
        val start = base.indexOf("mañana")
        val end = start + "mañana".length
        val result = DictationTextEdit.insert(base, start, end, "hoy")
        assertEquals("revisar hoy la tarea", result.text)
        assertEquals("revisar hoy".length, result.cursor)
    }

    @Test
    fun insertsIntoEmptyTextWithoutSpaces() {
        val result = DictationTextEdit.insert("", 0, 0, "hola")
        assertEquals("hola", result.text)
        assertEquals(4, result.cursor)
    }

    @Test
    fun clampsOutOfBoundsSelection() {
        val result = DictationTextEdit.insert("abc", 99, 99, "def")
        assertEquals("abc def", result.text)
        assertEquals("abc def".length, result.cursor)
    }
}
