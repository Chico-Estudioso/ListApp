package com.chicoestudioso.listapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Paleta "cómic": papel crema, tinta oscura y colores pop.
val Ink = Color(0xFF1B1B2F)
val Paper = Color(0xFFFFF8E7)
val PopYellow = Color(0xFFFFC93C)
val PopPink = Color(0xFFFF5D8F)
val PopBlue = Color(0xFF3D5AFE)
val PopGreen = Color(0xFF2EC4B6)
val PopOrange = Color(0xFFFF7A00)
val PopPurple = Color(0xFF9B5DE5)
val DangerRed = Color(0xFFD7263D)

private val ComicColors = lightColorScheme(
    primary = PopBlue,
    onPrimary = Color.White,
    secondary = PopPink,
    onSecondary = Color.White,
    tertiary = PopGreen,
    onTertiary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFFFEFC7),
    onSurfaceVariant = Ink,
    outline = Ink,
    error = DangerRed
)

private val ComicTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 38.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp
    ),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp)
)

private val ComicShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ListAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ComicColors,
        typography = ComicTypography,
        shapes = ComicShapes,
        content = content
    )
}
