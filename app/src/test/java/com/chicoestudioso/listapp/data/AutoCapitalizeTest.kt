package com.chicoestudioso.listapp.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoCapitalizeTest {

    @Test
    fun capitalizesFirstLetterAtTextStart() {
        assertEquals("H", AutoCapitalize.apply("", "h"))
        assertEquals("Hola", AutoCapitalize.apply("", "hola"))
        assertEquals("Ho", AutoCapitalize.apply("H", "Ho"))
    }

    @Test
    fun capitalizesAfterSentencePunctuation() {
        assertEquals("Hola. M", AutoCapitalize.apply("Hola. ", "Hola. m"))
        assertEquals("Hola! A", AutoCapitalize.apply("Hola! ", "Hola! a"))
        assertEquals("¿C", AutoCapitalize.apply("¿", "¿c"))
        assertEquals("Línea 1\nL", AutoCapitalize.apply("Línea 1\n", "Línea 1\nl"))
        assertEquals("Hola. M", AutoCapitalize.apply("Hola.", "Hola. m"))
        assertEquals("Hola!A", AutoCapitalize.apply("Hola!", "Hola!a"))
    }

    @Test
    fun capitalizesEverySentenceInPastedOrDictatedBlock() {
        assertEquals("Hola. Mundo", AutoCapitalize.apply("", "hola. mundo"))
        assertEquals("Hola. Mundo feliz", AutoCapitalize.apply("Hola. ", "Hola. mundo feliz"))
    }

    @Test
    fun doesNotCapitalizeInsideSentence() {
        assertEquals("hola m", AutoCapitalize.apply("hola ", "hola m"))
        assertEquals("hola gran mundo", AutoCapitalize.apply("hola mundo", "hola gran mundo"))
        assertEquals("Ho", AutoCapitalize.apply("H", "Ho"))
    }

    @Test
    fun doesNotChangeDeletionsOrCursorChanges() {
        assertEquals("hola", AutoCapitalize.apply("hola.", "hola"))
        assertEquals("hola", AutoCapitalize.apply("hola", "hola"))
    }

    @Test
    fun keepsAccentedUppercase() {
        assertEquals("Á", AutoCapitalize.apply("", "á"))
        assertEquals("Hola. Ñ", AutoCapitalize.apply("Hola. ", "Hola. ñ"))
    }

    @Test
    fun doesNotBreakUrlsOrTechnicalSchemes() {
        assertEquals("https://github.com/a/b", AutoCapitalize.apply("", "https://github.com/a/b"))
        assertEquals("Hola. https://github.com", AutoCapitalize.apply("Hola. ", "Hola. https://github.com"))
        assertEquals("www.ejemplo.com", AutoCapitalize.apply("", "www.ejemplo.com"))
        assertEquals("Visita github.c", AutoCapitalize.apply("Visita github.", "Visita github.c"))
        assertEquals("Hola.m", AutoCapitalize.apply("Hola.", "Hola.m"))
    }
}
