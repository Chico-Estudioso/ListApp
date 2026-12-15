package com.chicoestudioso.listapp.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.chicoestudioso.listapp.data.NoteColor
import com.chicoestudioso.listapp.ui.theme.LocalComicColors

@Composable
fun noteColorContainer(color: NoteColor): Color {
    val comic = LocalComicColors.current
    return when (color) {
        NoteColor.DEFAULT -> comic.card
        NoteColor.YELLOW -> comic.yellow.copy(alpha = if (comic.isDark) 0.20f else 0.36f)
        NoteColor.PINK -> comic.pink.copy(alpha = if (comic.isDark) 0.24f else 0.18f)
        NoteColor.BLUE -> comic.blue.copy(alpha = if (comic.isDark) 0.26f else 0.14f)
        NoteColor.GREEN -> comic.green.copy(alpha = if (comic.isDark) 0.24f else 0.20f)
        NoteColor.PURPLE -> comic.purple.copy(alpha = if (comic.isDark) 0.26f else 0.16f)
    }
}
