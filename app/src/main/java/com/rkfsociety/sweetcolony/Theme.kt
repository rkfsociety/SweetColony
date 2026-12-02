package com.rkfsociety.sweetcolony

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** Палитра уровня: цвета сахара/муравьёв делятся между картиной и гнёздами. */
val levelPalette: List<Color> = listOf(
    Color(0xFFE53935), // красный
    Color(0xFFFDD835), // жёлтый
    Color(0xFF43A047), // зелёный
    Color(0xFF1E88E5), // синий
    Color(0xFF8E24AA), // фиолетовый
    Color(0xFFFB8C00), // оранжевый
    Color(0xFFEC407A), // розовый
    Color(0xFF00ACC1), // голубой
    Color(0xFFC0CA33), // салатовый
    Color(0xFF795548), // коричневый
    Color(0xFFF5F5F5), // сахарно-белый
    Color(0xFF3949AB), // тёмно-синий
)

object SweetPalette {
    val bgTop = Color(0xFF2D1910)
    val bgBottom = Color(0xFF170B06)
    val boardBg = Color(0xFF21110A)
    val boardBorder = Color(0xFF5A3921)
    val dockBg = Color(0xFF1B0E08)
    val slotBg = Color(0xFF2E1A10)
    val slotBorder = Color(0xFF6B462A)
    val honey = Color(0xFFFFB830)
    val honeyDark = Color(0xFFE08A00)
    val cream = Color(0xFFFFF4E3)
    val cocoaText = Color(0xFF1E1008)

    val screenBrush = Brush.verticalGradient(listOf(bgTop, bgBottom))
}

fun Color.lighten(amount: Float): Color = Color(
    red = (red + (1f - red) * amount).coerceIn(0f, 1f),
    green = (green + (1f - green) * amount).coerceIn(0f, 1f),
    blue = (blue + (1f - blue) * amount).coerceIn(0f, 1f),
    alpha = alpha,
)

fun Color.darken(amount: Float): Color = Color(
    red = (red * (1f - amount)).coerceIn(0f, 1f),
    green = (green * (1f - amount)).coerceIn(0f, 1f),
    blue = (blue * (1f - amount)).coerceIn(0f, 1f),
    alpha = alpha,
)

fun contrastTextColor(bg: Color): Color =
    if (bg.luminance() > 0.36f) SweetPalette.cocoaText else SweetPalette.cream

fun sweetColors(): ColorScheme = darkColorScheme(
    primary = SweetPalette.honey,
    secondary = SweetPalette.honeyDark,
    background = SweetPalette.bgBottom,
    surface = Color(0xFF332012),
    surfaceVariant = Color(0xFF4A2E18),
    onPrimary = SweetPalette.cocoaText,
    onBackground = SweetPalette.cream,
    onSurface = SweetPalette.cream,
    onSurfaceVariant = Color(0xFFD7C2B0),
)
