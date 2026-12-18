package com.chicoestudioso.listapp.data

import java.util.UUID

/**
 * Utilidades para guías en Markdown.
 *
 * Las guías pueden llevar un bloque opcional de metadatos al principio (front matter):
 *
 * ```
 * ---
 * topic: Web y Firebase
 * title: Desplegar una web con Firebase
 * summary: Resumen corto
 * tags: firebase, hosting, deploy
 * order: 4
 * sourceUrl: https://...
 * ---
 * ```
 *
 * Si no hay front matter, el título se toma del primer encabezado `#` y el resumen del
 * primer párrafo. Así se pueden importar archivos `.md` normales.
 */
object GuideMarkdown {

    data class Parsed(
        val topic: String,
        val title: String,
        val summary: String,
        val tags: List<String>,
        val content: String,
        val sourceUrl: String = "",
        val order: Int? = null
    ) {
        fun toGuide(id: String = UUID.randomUUID().toString(), defaultOrder: Int = 0): Guide {
            val now = System.currentTimeMillis()
            return Guide(
                id = id,
                topic = topic,
                title = title,
                summary = summary,
                content = content,
                tags = tags,
                order = order ?: defaultOrder,
                sourceUrl = sourceUrl,
                createdAt = now,
                updatedAt = now
            )
        }
    }

    private val H1_REGEX = Regex("""(?m)^#\s+(.+?)\s*#*\s*$""")
    private val FRONT_MATTER_KEYS = setOf(
        "topic", "title", "summary", "tags", "order", "sourceurl"
    )

    fun parse(
        raw: String,
        fallbackTopic: String = "",
        fallbackTitle: String = ""
    ): Parsed {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        val meta = mutableMapOf<String, String>()
        var body = normalized

        if (normalized.startsWith("---\n")) {
            val closing = findFrontMatterEnd(normalized)
            if (closing != null) {
                val header = normalized.substring(4, closing)
                val lines = header.lines()
                val validHeader = lines.all { line ->
                    val trimmed = line.trim()
                    trimmed.isEmpty() || trimmed.startsWith("#") ||
                        (trimmed.contains(':') &&
                            trimmed.substringBefore(':').trim().lowercase() in FRONT_MATTER_KEYS)
                }
                if (validHeader) {
                    lines.forEach { line ->
                        val idx = line.indexOf(':')
                        if (idx > 0) {
                            val key = line.substring(0, idx).trim().lowercase()
                            val value = line.substring(idx + 1).trim()
                                .removeSurrounding("\"")
                                .removeSurrounding("'")
                            meta[key] = value
                        }
                    }
                    var restStart = closing + 4
                    if (restStart < normalized.length && normalized[restStart] == '\n') {
                        restStart++
                    }
                    body = normalized.substring(restStart)
                }
            }
        }

        body = body.trim()

        val h1Match = H1_REGEX.find(body)
        val headingTitle = h1Match?.groupValues?.get(1)?.trim().orEmpty()
        val title = meta["title"]?.takeIf { it.isNotBlank() }
            ?: headingTitle.takeIf { it.isNotBlank() }
            ?: fallbackTitle.ifBlank { "Guía sin título" }

        // Quitamos el primer H1 del contenido si es la primera línea: la UI ya muestra el título.
        val strippedBody = stripLeadingHeading(body)
        val content = strippedBody.trim()

        val derivedSummary = deriveSummary(content)
        val summary = meta["summary"]?.takeIf { it.isNotBlank() } ?: derivedSummary
        val tags = meta["tags"]
            ?.split(',', ';', '|')
            ?.map { it.trim().removePrefix("#") }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            ?.take(12)
            ?.toList()
            ?: emptyList()

        return Parsed(
            topic = meta["topic"]?.trim().orEmpty().ifBlank { fallbackTopic },
            title = title,
            summary = summary,
            tags = tags,
            content = content,
            sourceUrl = meta["sourceurl"]?.trim().orEmpty(),
            order = meta["order"]?.trim()?.toIntOrNull()
        )
    }

    private fun findFrontMatterEnd(text: String): Int? {
        var searchFrom = 4
        while (true) {
            val idx = text.indexOf("\n---", searchFrom)
            if (idx < 0) return null
            val after = idx + 4
            if (after >= text.length || text[after] == '\n' || text[after] == ' ') {
                return idx
            }
            searchFrom = idx + 1
        }
    }

    private fun stripLeadingHeading(body: String): String {
        val lines = body.lines()
        val firstNonBlank = lines.indexOfFirst { it.isNotBlank() }
        if (firstNonBlank < 0) return ""
        if (H1_REGEX.matches(lines[firstNonBlank].trim())) {
            return lines.drop(firstNonBlank + 1).joinToString("\n").trimStart('\n')
        }
        return body
    }

    private fun deriveSummary(content: String): String {
        var inCodeFence = false
        for (line in content.lines()) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                inCodeFence = !inCodeFence
                continue
            }
            if (inCodeFence) continue
            if (trimmed.isEmpty()) continue
            if (trimmed.startsWith("#") || trimmed.startsWith("|") ||
                trimmed.startsWith(">") || trimmed == "---"
            ) continue
            if (trimmed.startsWith("- ") || trimmed.startsWith("* ") ||
                trimmed.matches(Regex("""^\d+[.)]\s+.*"""))
            ) continue
            val plain = trimmed
                .replace(Regex("""!\[([^\]]*)]\([^)]*\)"""), "$1")
                .replace(Regex("""\[([^\]]*)]\([^)]*\)"""), "$1")
                .replace(Regex("""[`*_~]"""), "")
                .trim()
            if (plain.isNotEmpty()) {
                return if (plain.length > 180) plain.take(177).trimEnd() + "…" else plain
            }
        }
        return ""
    }
}
