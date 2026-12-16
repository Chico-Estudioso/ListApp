package com.chicoestudioso.listapp.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.chicoestudioso.listapp.ui.theme.ComicColors
import org.json.JSONObject

/** Colores base editables de una paleta personalizada. */
data class CustomPaletteColors(
    val paper: Color,
    val card: Color,
    val ink: Color,
    val yellow: Color,
    val blue: Color,
    val pink: Color,
    val green: Color,
    val danger: Color
) {
    fun toComicColors(dark: Boolean): ComicColors = ComicColors(
        ink = ink,
        paper = paper,
        yellow = yellow,
        pink = pink,
        blue = blue,
        green = green,
        orange = lerp(yellow, danger, 0.45f),
        purple = lerp(blue, pink, 0.55f),
        danger = danger,
        card = card,
        cardCompleted = lerp(card, ink, 0.08f),
        muted = lerp(ink, paper, 0.55f),
        isDark = dark
    )
}

data class CustomTheme(
    val light: CustomPaletteColors,
    val dark: CustomPaletteColors
)

/** Paleta personalizada por defecto (parte de la paleta clásica). */
val DefaultCustomTheme = CustomTheme(
    light = CustomPaletteColors(
        paper = Color(0xFFFFF8E7),
        card = Color(0xFFFFFFFF),
        ink = Color(0xFF1B1B2F),
        yellow = Color(0xFFFFC93C),
        blue = Color(0xFF3D5AFE),
        pink = Color(0xFFFF5D8F),
        green = Color(0xFF2EC4B6),
        danger = Color(0xFFD7263D)
    ),
    dark = CustomPaletteColors(
        paper = Color(0xFF1A1A24),
        card = Color(0xFF242436),
        ink = Color(0xFFF5F1E8),
        yellow = Color(0xFFFFC93C),
        blue = Color(0xFF7C8CFF),
        pink = Color(0xFFFF5D8F),
        green = Color(0xFF3DDBC9),
        danger = Color(0xFFFF6B7D)
    )
)

fun Color.toHexRgb(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

fun parseHexColor(value: String?, fallback: Color): Color {
    val clean = value?.trim()?.removePrefix("#") ?: return fallback
    return runCatching {
        val hex = if (clean.length == 6) "FF$clean" else clean
        Color(hex.toLong(16))
    }.getOrDefault(fallback)
}

object CustomThemeJson {
    fun encode(theme: CustomTheme): String = JSONObject().apply {
        put("light", encodeColors(theme.light))
        put("dark", encodeColors(theme.dark))
    }.toString()

    fun decode(raw: String?): CustomTheme {
        if (raw.isNullOrBlank()) return DefaultCustomTheme
        return runCatching {
            val obj = JSONObject(raw)
            CustomTheme(
                light = decodeColors(obj.optJSONObject("light"), DefaultCustomTheme.light),
                dark = decodeColors(obj.optJSONObject("dark"), DefaultCustomTheme.dark)
            )
        }.getOrDefault(DefaultCustomTheme)
    }

    private fun encodeColors(colors: CustomPaletteColors): JSONObject = JSONObject().apply {
        put("paper", colors.paper.toHexRgb())
        put("card", colors.card.toHexRgb())
        put("ink", colors.ink.toHexRgb())
        put("yellow", colors.yellow.toHexRgb())
        put("blue", colors.blue.toHexRgb())
        put("pink", colors.pink.toHexRgb())
        put("green", colors.green.toHexRgb())
        put("danger", colors.danger.toHexRgb())
    }

    private fun decodeColors(obj: JSONObject?, fallback: CustomPaletteColors): CustomPaletteColors {
        if (obj == null) return fallback
        return CustomPaletteColors(
            paper = parseHexColor(obj.optString("paper"), fallback.paper),
            card = parseHexColor(obj.optString("card"), fallback.card),
            ink = parseHexColor(obj.optString("ink"), fallback.ink),
            yellow = parseHexColor(obj.optString("yellow"), fallback.yellow),
            blue = parseHexColor(obj.optString("blue"), fallback.blue),
            pink = parseHexColor(obj.optString("pink"), fallback.pink),
            green = parseHexColor(obj.optString("green"), fallback.green),
            danger = parseHexColor(obj.optString("danger"), fallback.danger)
        )
    }
}
