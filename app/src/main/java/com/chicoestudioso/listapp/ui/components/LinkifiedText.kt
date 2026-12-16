package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

private val URL_REGEX = Regex(
    """(?i)\b((?:https?://|www\.)[^\s<>()\[\]{}"']+)"""
)
private val TRAILING_CHARS = charArrayOf('.', ',', ';', ':', '!', '?', ')', ']', '}', '»', '"', '\'')

/**
 * Texto con detección de enlaces: las URL se muestran subrayadas y se abren
 * en el navegador del sistema al tocarlas.
 */
@Composable
fun LinkifiedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LocalComicColors.current.ink,
    linkColor: Color = LocalComicColors.current.blue,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
    selectable: Boolean = false
) {
    val annotated = remember(text, linkColor) { linkified(text, linkColor) }
    val content = @Composable {
        Text(
            text = annotated,
            modifier = modifier,
            color = color,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign
        )
    }
    if (selectable) {
        SelectionContainer { content() }
    } else {
        content()
    }
}

/** Construye un [AnnotatedString] con los enlaces de [text] listos para pulsar. */
fun linkified(text: String, linkColor: Color): AnnotatedString = buildAnnotatedString {
    val styles = TextLinkStyles(
        style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
    )
    var lastIndex = 0
    URL_REGEX.findAll(text).forEach { match ->
        val display = match.value.trimEnd(*TRAILING_CHARS)
        if (display.isEmpty()) return@forEach
        append(text.substring(lastIndex, match.range.first))
        val url = if (display.startsWith("www.", ignoreCase = true)) {
            "https://$display"
        } else {
            display
        }
        withLink(LinkAnnotation.Url(url = url, styles = styles)) {
            append(display)
        }
        lastIndex = match.range.first + display.length
    }
    if (lastIndex < text.length) append(text.substring(lastIndex))
}
