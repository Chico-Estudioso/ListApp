package com.chicoestudioso.listapp.data

/** Resultado de insertar un texto dictado en una posición o selección concreta. */
data class DictationInsertionResult(
    val text: String,
    val cursor: Int
)

/**
 * Inserta el texto dictado entre [selectionStart] y [selectionEnd] del texto base,
 * sustituyendo la selección si la hubiera y añadiendo espacios de separación cuando
 * hace falta para no pegar palabras con el texto vecino. El cursor queda justo después
 * del texto insertado para que el siguiente dictado continúe en ese punto.
 */
object DictationTextEdit {

    fun insert(
        base: String,
        selectionStart: Int,
        selectionEnd: Int,
        spoken: String
    ): DictationInsertionResult {
        val length = base.length
        val rawStart = minOf(selectionStart, selectionEnd).coerceIn(0, length)
        val rawEnd = maxOf(selectionStart, selectionEnd).coerceIn(rawStart, length)
        val before = base.substring(0, rawStart)
        val after = base.substring(rawEnd)
        val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        val suffix = if (after.isNotEmpty() && !after.first().isWhitespace()) " " else ""
        val newText = before + prefix + spoken + suffix + after
        val cursor = (before.length + prefix.length + spoken.length).coerceIn(0, newText.length)
        return DictationInsertionResult(text = newText, cursor = cursor)
    }
}
