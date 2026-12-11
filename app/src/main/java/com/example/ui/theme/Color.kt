package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AetherGlassPalette(
  val isLight: Boolean,
  val accent: Color,
  val secondaryAccent: Color,
  val glassBase: Color,
  val glassElevated: Color,
  val glassBorderStart: Color,
  val glassBorderEnd: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val scrim: Color,
  val gradientStart: Color,
  val gradientEnd: Color
)

object AetherPalettes {
  val CyanAccent = Color(0xFF00E5FF)
  val IndigoAccent = Color(0xFF6366F1)
  val VioletAccent = Color(0xFFA855F7)
  val EmeraldAccent = Color(0xFF10B981)
  val AmberAccent = Color(0xFFF59E0B)
  val RoseAccent = Color(0xFFF43F5E)

  val PresetAccentColors = listOf(
    0xFF00E5FFL to "Cyan",
    0xFF6366F1L to "Indigo",
    0xFFA855F7L to "Violet",
    0xFF38BDF8L to "Sky",
    0xFF10B981L to "Emerald",
    0xFFF59E0BL to "Amber",
    0xFFF43F5EL to "Rose"
  )
}
