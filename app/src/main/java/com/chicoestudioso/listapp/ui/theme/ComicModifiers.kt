package com.chicoestudioso.listapp.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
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
