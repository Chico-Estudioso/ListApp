package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

private val HEADING_REGEX = Regex("""^(#{1,6})\s+(.*?)\s*#*\s*$""")
private val RULE_REGEX = Regex("""^(-{3,}|\*{3,}|_{3,})$""")
private val LIST_REGEX = Regex("""^(\s*)([-*+]|\d+[.)])\s+(.*)$""")
private val TASK_REGEX = Regex("""^\[([ xX])\]\s+(.*)$""")
private val SEPARATOR_REGEX = Regex("""^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?\s*$""")
private val URL_START_REGEX = Regex("""(?i)^(?:https?://|www\.)[^\s<>()\[\]{}"']+""")
private val TRAILING_URL_CHARS = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '»', '"', '\'')

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class ListItem(
        val marker: String,
        val indent: Int,
        val text: String,
        val checked: Boolean?
    ) : MdBlock
    data class Table(val header: List<String>, val rows: List<List<String>>) : MdBlock
    data object Rule : MdBlock
}

private data class InlineColors(
    val link: Color,
    val code: Color,
    val codeBackground: Color
)

/**
 * Renderizador Markdown ligero para Compose.
 *
 * Soporta encabezados, párrafos, énfasis, código en línea y en bloque, listas (incluidas
 * casillas), citas, reglas horizontales, tablas y enlaces pulsables. Se usa en Guías.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    linkColor: Color? = null
) {
    val comic = LocalComicColors.current
    val textColor = color ?: comic.ink
    val resolvedLink = linkColor ?: comic.blue
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }
    val inlineColors = InlineColors(
        link = resolvedLink,
        code = comic.ink,
        codeBackground = comic.yellow.copy(alpha = 0.35f)
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.headlineMedium
                        2 -> MaterialTheme.typography.titleLarge
                        3 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall
                    }
                    Text(
                        text = buildInline(block.text, inlineColors),
                        style = style,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(
                            top = if (block.level <= 2) 6.dp else 2.dp
                        )
                    )
                }

                is MdBlock.Paragraph -> Text(
                    text = buildInline(block.text, inlineColors),
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )

                is MdBlock.CodeBlock -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(comic.card, RoundedCornerShape(12.dp))
                        .border(2.dp, comic.ink.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = block.code,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp
                        ),
                        color = textColor
                    )
                }

                is MdBlock.Quote -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(comic.blue.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(20.dp)
                            .background(resolvedLink, RoundedCornerShape(2.dp))
                    )
                    Box(Modifier.width(10.dp))
                    Text(
                        text = buildInline(block.text, inlineColors),
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MdBlock.ListItem -> Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (block.indent * 14).dp),
                    verticalAlignment = Alignment.Top
                ) {
                    val marker = when (block.checked) {
                        true -> "☑"
                        false -> "☐"
                        null -> block.marker
                    }
                    Text(
                        text = marker,
                        style = MaterialTheme.typography.bodyLarge,
                        color = when (block.checked) {
                            true -> comic.green
                            else -> textColor
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(26.dp)
                    )
                    Text(
                        text = buildInline(block.text, inlineColors),
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                is MdBlock.Table -> MarkdownTable(block, inlineColors, textColor)

                MdBlock.Rule -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(2.dp)
                        .background(comic.ink.copy(alpha = 0.2f))
                )
            }
        }
    }
}

@Composable
private fun MarkdownTable(
    table: MdBlock.Table,
    inlineColors: InlineColors,
    textColor: Color
) {
    val comic = LocalComicColors.current
    val columns = table.header.size.coerceAtLeast(1)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, comic.ink.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .background(comic.card, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(comic.yellow.copy(alpha = 0.4f))
        ) {
            for (col in 0 until columns) {
                val cell = table.header.getOrElse(col) { "" }
                Text(
                    text = buildInline(cell, inlineColors),
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(8.dp)
                )
            }
        }
        table.rows.forEachIndexed { rowIndex, row ->
            if (rowIndex == 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(comic.ink.copy(alpha = 0.25f))
                )
            }
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until columns) {
                    val cell = row.getOrElse(col) { "" }
                    Text(
                        text = buildInline(cell, inlineColors),
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        modifier = Modifier
                            .weight(1f)
                            .padding(8.dp)
                    )
                }
            }
            if (rowIndex < table.rows.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(comic.ink.copy(alpha = 0.15f))
                )
            }
        }
    }
}

private fun parseMarkdownBlocks(markdown: String): List<MdBlock> {
    val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MdBlock>()
    var i = 0

    while (i < lines.size) {
        val rawLine = lines[i].replace("\t", "    ")
        val trimmed = rawLine.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(MdBlock.CodeBlock(language, codeLines.joinToString("\n")))
            continue
        }

        val heading = HEADING_REGEX.matchEntire(trimmed)
        if (heading != null) {
            blocks.add(MdBlock.Heading(heading.groupValues[1].length, heading.groupValues[2]))
            i++
            continue
        }

        if (RULE_REGEX.matches(trimmed)) {
            blocks.add(MdBlock.Rule)
            i++
            continue
        }

        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            blocks.add(MdBlock.Quote(quoteLines.joinToString("\n").trim()))
            continue
        }

        if (trimmed.contains("|") && i + 1 < lines.size &&
            SEPARATOR_REGEX.matches(lines[i + 1].trim())
        ) {
            val header = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i].trim()
                if (rowLine.isEmpty() || !rowLine.contains("|")) break
                val cells = splitTableRow(rowLine)
                rows.add(List(header.size) { idx -> cells.getOrElse(idx) { "" } })
                i++
            }
            blocks.add(MdBlock.Table(header, rows))
            continue
        }

        val listMatch = LIST_REGEX.matchEntire(rawLine)
        if (listMatch != null) {
            val indent = (listMatch.groupValues[1].length / 2).coerceIn(0, 4)
            val rawMarker = listMatch.groupValues[2]
            var itemText = listMatch.groupValues[3].trim()
            var marker = if (rawMarker.first().isDigit()) rawMarker else "•"
            var checked: Boolean? = null
            if (!rawMarker.first().isDigit()) {
                val task = TASK_REGEX.matchEntire(itemText)
                if (task != null) {
                    checked = task.groupValues[1].equals("x", ignoreCase = true)
                    itemText = task.groupValues[2].trim()
                    marker = if (checked) "☑" else "☐"
                }
            }
            blocks.add(MdBlock.ListItem(marker, indent, itemText, checked))
            i++
            continue
        }

        val paragraphLines = mutableListOf<String>()
        while (i < lines.size) {
            val line = lines[i].replace("\t", "    ")
            val lineTrim = line.trim()
            if (lineTrim.isEmpty()) break
            if (paragraphLines.isNotEmpty() && startsNewBlock(lines, i)) break
            if (paragraphLines.isEmpty() && startsNewBlock(lines, i)) {
                // Línea suelta que parece bloque pero no se reconoció: la tratamos como párrafo.
            }
            paragraphLines.add(lineTrim)
            i++
        }
        if (paragraphLines.isNotEmpty()) {
            blocks.add(MdBlock.Paragraph(paragraphLines.joinToString(" ")))
        } else {
            i++
        }
    }
    return blocks
}

private fun startsNewBlock(lines: List<String>, index: Int): Boolean {
    val trimmed = lines[index].trim()
    if (trimmed.startsWith("```")) return true
    if (HEADING_REGEX.matches(trimmed)) return true
    if (RULE_REGEX.matches(trimmed)) return true
    if (trimmed.startsWith(">")) return true
    if (LIST_REGEX.matches(lines[index])) return true
    if (trimmed.contains("|") && index + 1 < lines.size &&
        SEPARATOR_REGEX.matches(lines[index + 1].trim())
    ) return true
    return false
}

private fun splitTableRow(line: String): List<String> {
    var body = line.trim()
    if (body.startsWith("|")) body = body.removePrefix("|")
    if (body.endsWith("|")) body = body.removeSuffix("|")
    return body.split("|").map { it.trim() }
}

private fun buildInline(text: String, colors: InlineColors): AnnotatedString =
    buildAnnotatedString {
        appendMarkdownInline(text, colors)
    }

private fun AnnotatedString.Builder.appendMarkdownInline(text: String, colors: InlineColors) {
    var i = 0
    while (i < text.length) {
        val c = text[i]
        when {
            c == '\\' && i + 1 < text.length -> {
                append(text[i + 1])
                i += 2
            }

            c == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = colors.code,
                            background = colors.codeBackground
                        )
                    )
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                } else {
                    append(c)
                    i++
                }
            }

            text.startsWith("![", i) -> {
                val closeBracket = text.indexOf(']', i + 2)
                if (closeBracket > 0 && closeBracket + 1 < text.length && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > 0) {
                        val alt = text.substring(i + 2, closeBracket)
                        append(alt.ifBlank { "imagen" })
                        i = closeParen + 1
                    } else {
                        append("![")
                        i += 2
                    }
                } else {
                    append("![")
                    i += 2
                }
            }

            c == '[' -> {
                val closeBracket = text.indexOf(']', i + 1)
                if (closeBracket > 0 && closeBracket + 1 < text.length && text[closeBracket + 1] == '(') {
                    val closeParen = text.indexOf(')', closeBracket + 2)
                    if (closeParen > 0) {
                        val label = text.substring(i + 1, closeBracket)
                        val url = text.substring(closeBracket + 2, closeParen).trim()
                        val shown = label.ifBlank { url }
                        val styles = TextLinkStyles(
                            style = SpanStyle(
                                color = colors.link,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        withLink(LinkAnnotation.Url(url = normalizeLinkUrl(url), styles = styles)) {
                            appendMarkdownInline(shown, colors)
                        }
                        i = closeParen + 1
                        continue
                    }
                }
                append(c)
                i++
            }

            (c == '*' && text.startsWith("**", i)) || (c == '_' && text.startsWith("__", i)) -> {
                val token = text.substring(i, i + 2)
                val end = text.indexOf(token, i + 2)
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    appendMarkdownInline(text.substring(i + 2, end), colors)
                    pop()
                    i = end + 2
                } else {
                    append(c)
                    i++
                }
            }

            c == '~' && text.startsWith("~~", i) -> {
                val end = text.indexOf("~~", i + 2)
                if (end > i + 1) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    appendMarkdownInline(text.substring(i + 2, end), colors)
                    pop()
                    i = end + 2
                } else {
                    append(c)
                    i++
                }
            }

            c == '*' -> {
                val end = findClosingDelimiter(text, i + 1, '*')
                if (end > i + 1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendMarkdownInline(text.substring(i + 1, end), colors)
                    pop()
                    i = end + 1
                } else {
                    append(c)
                    i++
                }
            }

            c == '_' -> {
                val prev = if (i == 0) ' ' else text[i - 1]
                val next = if (i + 1 < text.length) text[i + 1] else ' '
                if (!prev.isLetterOrDigit() && !next.isWhitespace() && next != '_') {
                    val end = findClosingUnderscore(text, i + 1)
                    if (end > i + 1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        appendMarkdownInline(text.substring(i + 1, end), colors)
                        pop()
                        i = end + 1
                    } else {
                        append(c)
                        i++
                    }
                } else {
                    append(c)
                    i++
                }
            }

            isUrlStart(text, i) -> {
                val match = URL_START_REGEX.find(text.substring(i))
                if (match != null) {
                    val display = match.value.trimEnd(*TRAILING_URL_CHARS)
                    if (display.isNotEmpty()) {
                        val styles = TextLinkStyles(
                            style = SpanStyle(
                                color = colors.link,
                                textDecoration = TextDecoration.Underline
                            )
                        )
                        withLink(LinkAnnotation.Url(url = normalizeLinkUrl(display), styles = styles)) {
                            append(display)
                        }
                        i += display.length
                        continue
                    }
                }
                append(c)
                i++
            }

            else -> {
                append(c)
                i++
            }
        }
    }
}

private fun findClosingDelimiter(text: String, from: Int, delimiter: Char): Int {
    var j = from
    while (j < text.length) {
        if (text[j] == delimiter && !text[j - 1].isWhitespace()) {
            return j
        }
        j++
    }
    return -1
}

private fun findClosingUnderscore(text: String, from: Int): Int {
    var j = from
    while (j < text.length) {
        if (text[j] == '_' && !text[j - 1].isWhitespace()) {
            val after = if (j + 1 < text.length) text[j + 1] else ' '
            if (!after.isLetterOrDigit()) return j
        }
        j++
    }
    return -1
}

private fun isUrlStart(text: String, index: Int): Boolean {
    if (index > 0 && (text[index - 1].isLetterOrDigit() || text[index - 1] == '/')) return false
    val rest = text.substring(index)
    return rest.startsWith("https://", ignoreCase = true) ||
        rest.startsWith("http://", ignoreCase = true) ||
        rest.startsWith("www.", ignoreCase = true)
}

private fun normalizeLinkUrl(url: String): String {
    val clean = url.trim()
    return if (clean.startsWith("www.", ignoreCase = true)) "https://$clean" else clean
}
