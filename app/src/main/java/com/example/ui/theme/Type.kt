package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.AetherFontOption
import com.example.data.preferences.ClockStyleOption

object AetherFonts {
  val SpaceGrotesk = FontFamily(Font(R.font.space_grotesk, FontWeight.Normal))
  val PlusJakartaSans = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
  val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
  val Outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))

  fun fromOption(option: AetherFontOption): FontFamily = when (option) {
    AetherFontOption.PLUS_JAKARTA -> PlusJakartaSans
    AetherFontOption.SPACE_GROTESK -> SpaceGrotesk
    AetherFontOption.OUTFIT -> Outfit
    AetherFontOption.JETBRAINS_MONO -> JetBrainsMono
  }

  fun forClock(style: ClockStyleOption, fallback: AetherFontOption): FontFamily = when (style) {
    ClockStyleOption.FUTURISTIC_DUAL -> SpaceGrotesk
    ClockStyleOption.MINIMAL_DIGITAL -> Outfit
    ClockStyleOption.MONO_TELEMETRY -> JetBrainsMono
    ClockStyleOption.EDITORIAL_LARGE -> fromOption(fallback)
  }
}

fun buildAetherTypography(fontOption: AetherFontOption, scale: Float): Typography {
  val s = scale.coerceIn(0.85f, 1.2f)
  val bodyFamily = AetherFonts.fromOption(fontOption)
  val displayFamily = if (fontOption == AetherFontOption.PLUS_JAKARTA) AetherFonts.SpaceGrotesk else bodyFamily

  return Typography(
    displayLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (46 * s).sp,
      lineHeight = (52 * s).sp,
      letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (32 * s).sp,
      lineHeight = (38 * s).sp
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (24 * s).sp,
      lineHeight = (30 * s).sp
    ),
    titleLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (20 * s).sp,
      lineHeight = (26 * s).sp
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (16 * s).sp,
      lineHeight = (22 * s).sp
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (15 * s).sp,
      lineHeight = (22 * s).sp
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (13 * s).sp,
      lineHeight = (18 * s).sp
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (12 * s).sp,
      lineHeight = (16 * s).sp,
      letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (11 * s).sp,
      lineHeight = (14 * s).sp,
      letterSpacing = 0.3.sp
    )
  )
}
