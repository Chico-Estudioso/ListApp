package com.chicoestudioso.listapp.data

/**
 * Autocorrige la mayúscula al empezar un texto o una frase después de un signo de
 * puntuación, sin tocar el texto que ya existía ni las ediciones que no insertan
 * caracteres (borrados o simples cambios de cursor).
 */
object AutoCapitalize {

    fun apply(previousText: String, newText: String): String {
        if (newText == previousText || newText.isEmpty()) return newText

        var prefix = 0
        val maxPrefix = minOf(previousText.length, newText.length)
        while (prefix < maxPrefix && previousText[prefix] == newText[prefix]) {
            prefix++
        }
        var suffix = 0
        while (suffix < newText.length - prefix &&
            suffix < previousText.length - prefix &&
            previousText[previousText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) {
            suffix++
        }

        // Solo actuamos sobre el texto insertado (no en borrados o cambios de cursor).
        val insertedEnd = newText.length - suffix
        if (insertedEnd <= prefix) return newText

        var changed = false
        val chars = newText.toCharArray()
        for (index in prefix until insertedEnd) {
            val current = chars[index]
            if (current.isLowerCase() && isSentenceStart(newText, index)) {
                chars[index] = current.uppercaseChar()
                changed = true
            }
        }
        return if (changed) String(chars) else newText
    }

    private fun isSentenceStart(text: String, index: Int): Boolean {
        // No estropear enlaces escritos al principio del texto o tras un espacio.
        if (text.startsWith("http://", index, ignoreCase = true) ||
            text.startsWith("https://", index, ignoreCase = true) ||
            text.startsWith("www.", index, ignoreCase = true)
        ) {
            return false
        }
        if (index == 0) return true
        var i = index - 1
        while (i >= 0 && (text[i] == ' ' || text[i] == '\t')) {
            i--
        }
        if (i < 0) return true
        val hadWhitespaceAfter = i < index - 1
        return when (text[i]) {
            '\n' -> true
            '!', '?', '…', '¡', '¿' -> true
            // Punto seguido de espacio (o de nuevas líneas). Un punto pegado a la
            // siguiente letra suele ser un dominio, una extensión o un decimal.
            '.' -> hadWhitespaceAfter
            else -> false
        }
    }
}
