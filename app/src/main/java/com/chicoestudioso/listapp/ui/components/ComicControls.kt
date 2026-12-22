package com.chicoestudioso.listapp.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButtonElevation
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.chicoestudioso.listapp.ui.theme.LocalComicColors
import com.chicoestudioso.listapp.ui.theme.comicInkLine
import com.chicoestudioso.listapp.ui.theme.comicOutline
import com.chicoestudioso.listapp.ui.theme.comicShadow
import com.chicoestudioso.listapp.ui.theme.onColor

private val ComicButtonShape = RoundedCornerShape(16.dp)
private val ComicDialogShape = RoundedCornerShape(24.dp)

/**
 * `AlertDialog` con estética de viñeta: borde de tinta, esquina redondeada y sombra dura.
 * Se usa igual que el AlertDialog de Material3.
 */
@Composable
fun ComicAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = ComicDialogShape,
    containerColor: Color = Color.Unspecified,
    iconContentColor: Color = Color.Unspecified,
    titleContentColor: Color = Color.Unspecified,
    textContentColor: Color = Color.Unspecified,
    tonalElevation: Dp = 0.dp,
    properties: DialogProperties = DialogProperties()
) {
    val comic = LocalComicColors.current
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier
            .comicShadow(comic.ink, shape, 5.dp, 5.dp)
            .comicOutline(comic.ink, shape, 2.5.dp),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        shape = shape,
        containerColor = if (containerColor == Color.Unspecified) comic.card else containerColor,
        iconContentColor = if (iconContentColor == Color.Unspecified) comic.ink else iconContentColor,
        titleContentColor = if (titleContentColor == Color.Unspecified) comic.ink else titleContentColor,
        textContentColor = if (textContentColor == Color.Unspecified) comic.ink else textContentColor,
        tonalElevation = tonalElevation,
        properties = properties
    )
}

/** Botón relleno con borde de tinta y sombra dura de cómic. */
@Composable
fun ComicButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ComicButtonShape,
    colors: ButtonColors? = null,
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val comic = LocalComicColors.current
    Button(
        onClick = onClick,
        modifier = modifier.comicShadow(comic.ink, shape, 2.5.dp, 2.5.dp),
        enabled = enabled,
        shape = shape,
        colors = colors ?: ButtonDefaults.buttonColors(
            containerColor = comic.blue,
            contentColor = comic.onColor(comic.blue)
        ),
        elevation = elevation,
        border = border ?: BorderStroke(2.dp, comic.ink),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/** Botón contorneado con borde de tinta grueso y sombra dura de cómic. */
@Composable
fun ComicOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ComicButtonShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val comic = LocalComicColors.current
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.comicShadow(comic.ink, shape, 2.5.dp, 2.5.dp),
        enabled = enabled,
        shape = shape,
        colors = colors,
        elevation = elevation,
        border = border ?: BorderStroke(2.dp, comic.ink),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * Barra superior con línea de tinta en el borde inferior. Si no se pasan colores usa
 * la barra amarilla de la paleta con texto e iconos legibles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    colors: TopAppBarColors? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null
) {
    val comic = LocalComicColors.current
    val barColors = colors ?: TopAppBarDefaults.topAppBarColors(
        containerColor = comic.yellow,
        titleContentColor = comic.onColor(comic.yellow),
        navigationIconContentColor = comic.onColor(comic.yellow),
        actionIconContentColor = comic.onColor(comic.yellow)
    )
    TopAppBar(
        title = title,
        modifier = modifier.comicInkLine(comic.ink),
        navigationIcon = navigationIcon,
        actions = actions,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors = barColors,
        scrollBehavior = scrollBehavior
    )
}

/** Botón flotante redondo con borde de tinta y sombra dura, sin elevación borrosa. */
@Composable
fun ComicFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    containerColor: Color = FloatingActionButtonDefaults.containerColor,
    contentColor: Color = contentColorFor(containerColor),
    elevation: FloatingActionButtonElevation = FloatingActionButtonDefaults.elevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp
    ),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit
) {
    val comic = LocalComicColors.current
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .comicShadow(comic.ink, shape, 3.dp, 3.dp)
            .comicOutline(comic.ink, shape, 2.5.dp),
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        elevation = elevation,
        interactionSource = interactionSource,
        content = content
    )
}
