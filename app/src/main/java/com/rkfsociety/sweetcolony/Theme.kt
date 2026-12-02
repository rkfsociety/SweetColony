package com.rkfsociety.sweetcolony

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/** Палитра уровня: цвета сахара/муравьёв делятся между картиной и гнёздами. */
val levelPalette: List<Color> = listOf(
    Color(0xFFE53935), // красный
    Color(0xFFFDD835), // жёлтый
    Color(0xFF43A047), // зелёный
    Color(0xFF1E88E5), // синий
    Color(0xFF8E24AA), // фиолетовый
    Color(0xFFFB8C00), // оранжевый
)

fun sweetColors(): ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB300),
    secondary = Color(0xFFFF8F00),
    background = Color(0xFF26150E),       // тёплый тёмно-коричневый
    surface = Color(0xFF33200F),
    surfaceVariant = Color(0xFF4A2E15),
    onPrimary = Color(0xFF33200F),
    onBackground = Color(0xFFFFF3E0),
    onSurface = Color(0xFFFFF3E0),
    onSurfaceVariant = Color(0xFFD7CCC8),
)
