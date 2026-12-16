package com.chicoestudioso.listapp.data

/**
 * Conversor genérico de texto plano a Markdown.
 *
 * Detecta títulos, listas, etiquetas tipo «Clave: valor», párrafos y enlaces
 * sueltos para devolver un Markdown limpio y legible. No necesita dependencias.
 */
object TextToMarkdown {

    private val bulletRegex = Regex("^\\s*[•·▪◦*+\\-]\\s+(.*)$")
    private val numberedRegex = Regex("^\\s*(\\d+)[.)]\\s+(.*)$")
    private val labelRegex = Regex("^([A-Za-zÁÉÍÓÚÜÑáéíóúüñ][A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 /_-]{1,30}):\\s+(.+)$")
    private val urlRegex = Regex(
        """(?i)(?<![(<])\b((?:https?://|www\.)[^\s<>()\[\]{}"']+)"""
    )
    private val hrRegex = Regex("^([-*_])\\1{2,}$")

    fun convert(raw: String): String {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isEmpty()) return ""

        val output = mutableListOf<String>()
        val paragraph = StringBuilder()
        var inCodeBlock = false

        fun flushParagraph() {
            if (paragraph.isNotEmpty()) {
                output.add(paragraph.toString().trim())
                paragraph.clear()
            }
        }

        normalized.lines().forEach { rawLine ->
            val line = rawLine.trimEnd()
            val trimmed = line.trim()

            when {
                trimmed.startsWith("```") -> {
                    flushParagraph()
                    output.add(trimmed)
                    inCodeBlock = !inCodeBlock
                }

                inCodeBlock -> output.add(line)

                trimmed.isEmpty() -> flushParagraph()

                isExistingMarkdown(trimmed) -> {
                    flushParagraph()
                    output.add(linkifyUrls(trimmed))
                }

                bulletRegex.matches(trimmed) -> {
                    flushParagraph()
                    val content = bulletRegex.matchEntire(trimmed)!!.groupValues[1].trim()
                    output.add("- ${linkifyUrls(content)}")
                }

                numberedRegex.matches(trimmed) -> {
                    flushParagraph()
                    val match = numberedRegex.matchEntire(trimmed)!!
                    output.add("${match.groupValues[1]}. ${linkifyUrls(match.groupValues[2].trim())}")
                }

                labelRegex.matches(trimmed) -> {
                    flushParagraph()
                    val match = labelRegex.matchEntire(trimmed)!!
                    output.add(
                        "**${match.groupValues[1].trim()}:** ${linkifyUrls(match.groupValues[2].trim())}"
                    )
                }

                isHeadingLike(trimmed) -> {
                    flushParagraph()
                    output.add("## ${trimmed.trimEnd(':').trim()}")
                }

                else -> {
                    if (paragraph.isNotEmpty()) paragraph.append(' ')
                    paragraph.append(linkifyUrls(trimmed))
                }
            }
        }
        flushParagraph()

        return buildString {
            output.forEachIndexed { index, block ->
                if (index > 0) {
                    val previous = output[index - 1]
                    append(if (sameListType(previous, block)) "\n" else "\n\n")
                }
                append(block)
            }
        }.trim().plus("\n")
    }

    private fun sameListType(first: String, second: String): Boolean {
        val orderedRegex = Regex("^\\d+\\. ")
        val bothOrdered = orderedRegex.containsMatchIn(first) && orderedRegex.containsMatchIn(second)
        val bothBullets = first.startsWith("- ") && second.startsWith("- ")
        return bothOrdered || bothBullets
    }

    private fun isExistingMarkdown(line: String): Boolean =
        line.startsWith("#") ||
            line.startsWith(">") ||
            line.startsWith("|") ||
            hrRegex.matches(line)

    private fun isHeadingLike(line: String): Boolean {
        if (line.length > 70) return false
        if (line.endsWith('.') || line.endsWith(',') || line.endsWith(';')) return false
        val words = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty() || words.size > 10) return false
        val letters = line.filter { it.isLetter() }
        if (letters.isEmpty()) return false
        val uppercaseRatio = letters.count { it.isUpperCase() }.toFloat() / letters.length
        return line.endsWith(':') || (uppercaseRatio >= 0.6f && words.size <= 8)
    }

    /** Convierte enlaces sueltos en enlaces Markdown automáticos (`<https://...>`). */
    private fun linkifyUrls(text: String): String = urlRegex.replace(text) { match ->
        val value = match.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}')
        val url = if (value.startsWith("www.", ignoreCase = true)) "https://$value" else value
        "<$url>"
    }
}
