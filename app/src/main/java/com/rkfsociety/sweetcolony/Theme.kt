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

// Оформление интерфейса не влияет на levelPalette: сахар и муравьи
// продолжают использовать те же двенадцать игровых цветов.
object SweetPalette {
    val bgTop = Color(0xFF3B2945)
    val bgBottom = Color(0xFF181327)
    val boardBg = Color(0xFF262034)
    val boardBorder = Color(0xFF77566D)
    val dockBg = Color(0xFF21192D)
    val slotBg = Color(0xFF382C45)
    val slotBorder = Color(0xFF81677A)
    val honey = Color(0xFFFFD278)
    val honeyDark = Color(0xFFF4A747)
    val cream = Color(0xFFFFF3E9)
    val cocoaText = Color(0xFF291A23)
    val muted = Color(0xFFD4C1D4)
    val cardTop = Color(0xFF3D2D48)
    val cardBottom = Color(0xFF2A2239)
    val success = Color(0xFF95E2B9)
    val danger = Color(0xFFFFAB9E)

    val screenBrush = Brush.verticalGradient(listOf(bgTop, bgBottom))
    val cardBrush = Brush.verticalGradient(listOf(cardTop, cardBottom))
    val honeyBrush = Brush.verticalGradient(listOf(honey, honeyDark))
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
    surface = SweetPalette.cardBottom,
    surfaceVariant = SweetPalette.slotBg,
    onPrimary = SweetPalette.cocoaText,
    onBackground = SweetPalette.cream,
    onSurface = SweetPalette.cream,
    onSurfaceVariant = SweetPalette.muted,
)
