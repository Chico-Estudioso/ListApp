package com.chicoestudioso.listapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.chicoestudioso.listapp.data.NoteColor
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

/** Fondo opaco teñido para las tarjetas de notas, legible con `comic.ink` en claro y oscuro. */
@Composable
fun noteColorContainer(color: NoteColor): Color {
    val comic = LocalComicColors.current
    // En modo oscuro se aclara un poco la tinta de la tarjeta con el color de la nota; en claro
    // se tiñe la tarjeta blanca con un tono pastel. Siempre opaco para no mezclar con el halftone.
    val fraction = if (comic.isDark) 0.24f else 0.22f
    return when (color) {
        NoteColor.DEFAULT -> comic.card
        NoteColor.YELLOW -> lerp(comic.card, comic.yellow, if (comic.isDark) 0.22f else 0.34f)
        NoteColor.PINK -> lerp(comic.card, comic.pink, fraction)
        NoteColor.BLUE -> lerp(comic.card, comic.blue, if (comic.isDark) 0.26f else 0.18f)
        NoteColor.GREEN -> lerp(comic.card, comic.green, fraction)
        NoteColor.PURPLE -> lerp(comic.card, comic.purple, fraction)
    }
}

/** Color de acento puro de la nota para el punto indicador del selector. */
@Composable
fun noteColorAccent(color: NoteColor): Color {
    val comic = LocalComicColors.current
    return when (color) {
        NoteColor.DEFAULT -> comic.muted
        NoteColor.YELLOW -> comic.yellow
        NoteColor.PINK -> comic.pink
        NoteColor.BLUE -> comic.blue
        NoteColor.GREEN -> comic.green
        NoteColor.PURPLE -> comic.purple
    }
}
