package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.AetherThemePreset
import com.example.data.preferences.ColorAppearanceMode
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.SurfaceStyle

val LocalAetherPalette = staticCompositionLocalOf {
  AetherGlassPalette(
    isLight = false,
    accent = AetherPalettes.CyanAccent,
    secondaryAccent = AetherPalettes.IndigoAccent,
    glassBase = Color(0x55101828),
    glassElevated = Color(0x771A253B),
    glassBorderStart = Color(0x48FFFFFF),
    glassBorderEnd = Color(0x14FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFB6C2D6),
    scrim = Color(0x99050811),
    gradientStart = Color(0xFF00E5FF),
    gradientEnd = Color(0xFF6366F1)
  )
}

val LocalAetherSettings = staticCompositionLocalOf { LauncherSettings() }

@Composable
fun AetherGlassTheme(
  settings: LauncherSettings,
  extractedWallpaperAccent: Long? = null,
  content: @Composable () -> Unit
) {
  val systemDark = isSystemInDarkTheme()
  val useLight = when (settings.colorMode) {
    ColorAppearanceMode.LIGHT -> true
    ColorAppearanceMode.DARK -> false
    ColorAppearanceMode.AUTO -> settings.themePreset == AetherThemePreset.CRYSTAL_LIGHT || !systemDark && settings.themePreset == AetherThemePreset.CRYSTAL_LIGHT
  }

  val effectiveAccentLong = if (settings.useWallpaperAccent && extractedWallpaperAccent != null) {
    extractedWallpaperAccent
  } else {
    settings.accentColorHex
  }
  val accentColor = Color(effectiveAccentLong.toInt())
  val alpha = settings.effectiveGlassAlpha

  val surfaceTintMultiplier = when (settings.surfaceStyle) {
    SurfaceStyle.FROSTED -> 1.0f
    SurfaceStyle.CRYSTAL -> 0.85f
    SurfaceStyle.MATTE -> 1.35f
    SurfaceStyle.CLEAR -> 0.55f
  }
  val finalAlpha = (alpha * surfaceTintMultiplier).coerceIn(0.12f, 0.92f)

  val palette = when {
    useLight || settings.themePreset == AetherThemePreset.CRYSTAL_LIGHT && settings.colorMode != ColorAppearanceMode.DARK -> {
      AetherGlassPalette(
        isLight = true,
        accent = if (settings.useWallpaperAccent && extractedWallpaperAccent != null) accentColor else Color(0xFF0284C7),
        secondaryAccent = Color(settings.gradientPreset.endHex.toInt()),
        glassBase = Color(0xFFF8FAFC).copy(alpha = (finalAlpha + 0.30f).coerceAtMost(0.88f)),
        glassElevated = Color.White.copy(alpha = (finalAlpha + 0.42f).coerceAtMost(0.94f)),
        glassBorderStart = Color.White.copy(alpha = 0.85f),
        glassBorderEnd = Color(0xFF94A3B8).copy(alpha = 0.30f),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        scrim = Color(0x66E2E8F0),
        gradientStart = Color(settings.gradientPreset.startHex.toInt()),
        gradientEnd = Color(settings.gradientPreset.endHex.toInt())
      )
    }
    settings.themePreset == AetherThemePreset.AURORA_GLASS -> {
      AetherGlassPalette(
        isLight = false,
        accent = accentColor,
        secondaryAccent = AetherPalettes.VioletAccent,
        glassBase = Color(0xFF13112B).copy(alpha = finalAlpha),
        glassElevated = Color(0xFF1D1B42).copy(alpha = (finalAlpha + 0.16f).coerceAtMost(0.92f)),
        glassBorderStart = accentColor.copy(alpha = 0.45f),
        glassBorderEnd = AetherPalettes.VioletAccent.copy(alpha = 0.22f),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFC4B5FD),
        scrim = Color(0xAA07051A),
        gradientStart = Color(settings.gradientPreset.startHex.toInt()),
        gradientEnd = Color(settings.gradientPreset.endHex.toInt())
      )
    }
    settings.themePreset == AetherThemePreset.MIDNIGHT -> {
      AetherGlassPalette(
        isLight = false,
        accent = accentColor,
        secondaryAccent = Color(0xFF64748B),
        glassBase = Color(0xFF06080F).copy(alpha = (finalAlpha + 0.18f).coerceAtMost(0.92f)),
        glassElevated = Color(0xFF0E1320).copy(alpha = (finalAlpha + 0.28f).coerceAtMost(0.95f)),
        glassBorderStart = Color.White.copy(alpha = 0.16f),
        glassBorderEnd = Color.White.copy(alpha = 0.05f),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF94A3B8),
        scrim = Color(0xCC020409),
        gradientStart = Color(settings.gradientPreset.startHex.toInt()),
        gradientEnd = Color(settings.gradientPreset.endHex.toInt())
      )
    }
    else -> {
      // DARK_GLASS
      AetherGlassPalette(
        isLight = false,
        accent = accentColor,
        secondaryAccent = AetherPalettes.IndigoAccent,
        glassBase = Color(0xFF0D1422).copy(alpha = finalAlpha),
        glassElevated = Color(0xFF162033).copy(alpha = (finalAlpha + 0.18f).coerceAtMost(0.92f)),
        glassBorderStart = Color.White.copy(alpha = 0.28f),
        glassBorderEnd = accentColor.copy(alpha = 0.16f),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF9FB0C7),
        scrim = Color(0xAA040812),
        gradientStart = Color(settings.gradientPreset.startHex.toInt()),
        gradientEnd = Color(settings.gradientPreset.endHex.toInt())
      )
    }
  }

  val m3ColorScheme = if (palette.isLight) {
    lightColorScheme(
      primary = palette.accent,
      secondary = palette.secondaryAccent,
      background = Color(0xFFF1F5F9),
      surface = Color.White,
      surfaceVariant = Color(0xFFE2E8F0),
      onPrimary = Color.White,
      onBackground = palette.textPrimary,
      onSurface = palette.textPrimary,
      onSurfaceVariant = palette.textSecondary
    )
  } else {
    darkColorScheme(
      primary = palette.accent,
      secondary = palette.secondaryAccent,
      background = Color(0xFF050811),
      surface = Color(0xFF0F172A),
      surfaceVariant = Color(0xFF1E293B),
      onPrimary = Color(0xFF04101A),
      onBackground = palette.textPrimary,
      onSurface = palette.textPrimary,
      onSurfaceVariant = palette.textSecondary
    )
  }

  val typography = buildAetherTypography(settings.fontOption, settings.uiTextScale)

  CompositionLocalProvider(
    LocalAetherPalette provides palette,
    LocalAetherSettings provides settings
  ) {
    MaterialTheme(
      colorScheme = m3ColorScheme,
      typography = typography,
      content = content
    )
  }
}
