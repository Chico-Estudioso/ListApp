package com.chicoestudioso.listapp.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Sombra dura de cómic (sin desenfoque): desplaza la silueta de la tarjeta en tinta.
 * Se aplica antes de la tarjeta, con elevación 0 para no mezclar sombras borrosas de Material.
 */
fun Modifier.comicShadow(
    color: Color,
    shape: Shape,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp
): Modifier = drawBehind {
    val outline = shape.createOutline(size, layoutDirection, this)
    val shadowPath = when (outline) {
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
    }
    translate(left = offsetX.toPx(), top = offsetY.toPx()) {
        drawPath(shadowPath, color)
    }
}

/**
 * Línea de tinta horizontal en el borde inferior (por defecto) o superior del componente.
 * Se dibuja encima del contenido para que se vea aunque el componente pinte su propio fondo.
 */
fun Modifier.comicInkLine(
    color: Color,
    width: Dp = 2.5.dp,
    atTop: Boolean = false
): Modifier = drawWithContent {
    drawContent()
    val stroke = width.toPx()
    val y = if (atTop) stroke / 2f else size.height - stroke / 2f
    drawLine(
        color = color,
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = stroke
    )
}

/**
 * Borde de tinta dibujado por encima del contenido, siguiendo la silueta del componente.
 * Útil cuando la superficie interna pinta su propio fondo y taparía un borde normal.
 */
fun Modifier.comicOutline(
    color: Color,
    shape: Shape,
    width: Dp = 2.5.dp
): Modifier = drawWithContent {
    drawContent()
    val outline = shape.createOutline(size, layoutDirection, this)
    val borderPath = when (outline) {
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Generic -> outline.path
    }
    drawPath(borderPath, color, style = Stroke(width.toPx()))
}
