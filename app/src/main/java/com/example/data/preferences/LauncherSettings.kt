package com.example.data.preferences

import com.squareup.moshi.JsonClass

enum class AetherThemePreset(val displayName: String) {
  DARK_GLASS("Dark Glass"),
  CRYSTAL_LIGHT("Crystal Light"),
  AURORA_GLASS("Aurora Glass"),
  MIDNIGHT("Midnight")
}

enum class ColorAppearanceMode(val displayName: String) {
  DARK("Dark"),
  LIGHT("Light"),
  AUTO("Automatic")
}

enum class ExperienceMode(val displayName: String, val subtitle: String) {
  GLASS("Glass Mode", "Frosted glass, dynamic gradients & floating panels"),
  MINIMAL("Minimal Mode", "Clean home screen, essential widgets & calm layout"),
  PERFORMANCE("Performance Mode", "Reduced blur & shadows, lightweight rendering"),
  IMMERSIVE("Immersive Mode", "Full-screen wallpaper showcase & floating controls")
}

enum class GradientPreset(val displayName: String, val startHex: Long, val endHex: Long) {
  AURORA_CYAN("Aurora Cyan", 0xFF00E5FF, 0xFF6366F1),
  NEBULA_VIOLET("Nebula Violet", 0xFFA855F7, 0xFFEC4899),
  ARCTIC_ICE("Arctic Ice", 0xFF38BDF8, 0xFF2DD4BF),
  SOLAR_AMBER("Solar Amber", 0xFFF59E0B, 0xFFEF4444),
  OBSIDIAN_MONO("Obsidian Mono", 0xFF94A3B8, 0xFF475569)
}

enum class SurfaceStyle(val displayName: String) {
  FROSTED("Frosted"),
  CRYSTAL("Crystal"),
  MATTE("Matte"),
  CLEAR("Clear")
}

enum class WallpaperSource(val displayName: String) {
  AURORA("Aurora Ribbons"),
  OBSIDIAN("Obsidian Shards"),
  CRYSTAL("Crystal Refraction"),
  MIDNIGHT("Midnight Orbit"),
  CUSTOM_GALLERY("Gallery Image"),
  SYSTEM_WALLPAPER("System / Live Wallpaper")
}

enum class IconShapeOption(val displayName: String) {
  SQUIRCLE("Squircle"),
  CIRCLE("Circle"),
  ROUNDED_SQUARE("Rounded"),
  TEARDROP("Teardrop"),
  HEXAGON("Hexagon")
}

enum class IconPackStyle(val displayName: String) {
  SYSTEM("System Icons"),
  GLASS_FRAME("Aether Glass Frame"),
  MONOCHROME_TINT("Adaptive Tint")
}

enum class AnimationSpeed(val displayName: String, val durationMs: Int) {
  FAST("Fast", 160),
  BALANCED("Balanced", 260),
  CINEMATIC("Cinematic", 380)
}

enum class PageTransitionStyle(val displayName: String) {
  SLIDE("Smooth Slide"),
  DEPTH_GLASS("Depth Glass"),
  FADE_SCALE("Fade & Scale")
}

enum class AetherFontOption(val displayName: String) {
  PLUS_JAKARTA("Plus Jakarta Sans"),
  SPACE_GROTESK("Space Grotesk"),
  OUTFIT("Outfit"),
  JETBRAINS_MONO("JetBrains Mono")
}

enum class ClockStyleOption(val displayName: String) {
  FUTURISTIC_DUAL("Futuristic Dual"),
  MINIMAL_DIGITAL("Minimal Digital"),
  MONO_TELEMETRY("Mono Telemetry"),
  EDITORIAL_LARGE("Editorial Large")
}

enum class GestureAction(val displayName: String) {
  APP_DRAWER("Open App Drawer"),
  NOTIFICATION_SHADE("Open Notification Shade"),
  CONTROL_CENTER("Open Control Center"),
  QUICK_SEARCH("Open Quick Search"),
  LOCK_SCREEN("Lock Screen"),
  HOME_EDITOR("Open Home Studio"),
  WORKSPACE_OVERVIEW("Workspace Overview"),
  SETTINGS("Open Aether Settings"),
  NONE("Disabled")
}

enum class DrawerSortOrder(val displayName: String) {
  ALPHABETICAL("Alphabetical (A–Z)"),
  FREQUENT("Frequently Used"),
  RECENT("Recently Installed")
}

@JsonClass(generateAdapter = true)
data class LauncherSettings(
  // Appearance & Themes
  val themePreset: AetherThemePreset = AetherThemePreset.DARK_GLASS,
  val colorMode: ColorAppearanceMode = ColorAppearanceMode.AUTO,
  val experienceMode: ExperienceMode = ExperienceMode.GLASS,
  val accentColorHex: Long = 0xFF00E5FF,
  val useWallpaperAccent: Boolean = false,
  val gradientPreset: GradientPreset = GradientPreset.AURORA_CYAN,
  val glassTransparency: Float = 0.34f,
  val blurIntensityDp: Float = 12f,
  val surfaceStyle: SurfaceStyle = SurfaceStyle.FROSTED,

  // Wallpaper
  val wallpaperSource: WallpaperSource = WallpaperSource.AURORA,
  val customWallpaperUri: String? = null,
  val wallpaperParallax: Boolean = true,

  // Icons
  val iconSizeDp: Int = 54,
  val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
  val iconPackStyle: IconPackStyle = IconPackStyle.GLASS_FRAME,
  val showHomeLabels: Boolean = true,
  val showDrawerLabels: Boolean = true,
  val iconSpacingDp: Int = 10,

  // Layout
  val homeColumns: Int = 4,
  val homeRows: Int = 5,
  val drawerColumns: Int = 4,
  val dockCount: Int = 4,
  val showDock: Boolean = true,
  val showHomeSearchBar: Boolean = true,
  val widgetSpacingDp: Int = 12,
  val screenMarginDp: Int = 16,
  val homePageCount: Int = 2,

  // Animations
  val animationSpeed: AnimationSpeed = AnimationSpeed.BALANCED,
  val pageTransition: PageTransitionStyle = PageTransitionStyle.DEPTH_GLASS,
  val hapticFeedback: Boolean = true,
  val animationIntensity: Float = 0.85f,

  // Typography
  val fontOption: AetherFontOption = AetherFontOption.PLUS_JAKARTA,
  val clockStyle: ClockStyleOption = ClockStyleOption.FUTURISTIC_DUAL,
  val use24HourClock: Boolean = false,
  val showClockSeconds: Boolean = false,
  val uiTextScale: Float = 1.0f,

  // Gestures
  val swipeUpAction: GestureAction = GestureAction.APP_DRAWER,
  val swipeDownAction: GestureAction = GestureAction.NOTIFICATION_SHADE,
  val doubleTapAction: GestureAction = GestureAction.LOCK_SCREEN,
  val twoFingerSwipeAction: GestureAction = GestureAction.SETTINGS,
  val longPressAction: GestureAction = GestureAction.HOME_EDITOR,
  val pinchAction: GestureAction = GestureAction.WORKSPACE_OVERVIEW,

  // Drawer & Search
  val drawerSortOrder: DrawerSortOrder = DrawerSortOrder.ALPHABETICAL,
  val showAlphabetRail: Boolean = true,
  val searchIncludeContacts: Boolean = false,
  val searchShowHistory: Boolean = true,
  val searchPillRounded: Boolean = true,

  // Control Center
  val ccShowBatteryTelemetry: Boolean = true,
  val ccShortcutsCsv: String = "wifi,bluetooth,flashlight,brightness,sound,airplane,darkmode,display,settings",

  // Weather
  val weatherCityName: String = "San Francisco",
  val weatherLat: Double = 37.7749,
  val weatherLon: Double = -122.4194,
  val weatherUseCelsius: Boolean = true,

  // Performance
  val reduceBlur: Boolean = false,
  val reduceShadows: Boolean = false,
  val limitBackgroundRefresh: Boolean = true,

  // General
  val showHiddenAppsInDrawer: Boolean = false,
  val onboardingDismissed: Boolean = false
) {
  /** Effective blur factoring in ExperienceMode and explicit Performance toggles */
  val effectiveBlurDp: Float
    get() = when {
      reduceBlur || experienceMode == ExperienceMode.PERFORMANCE -> 0f
      experienceMode == ExperienceMode.MINIMAL -> (blurIntensityDp * 0.4f).coerceAtMost(6f)
      else -> blurIntensityDp
    }

  /** Effective shadow intensity factoring in Performance Mode */
  val effectiveShadowsEnabled: Boolean
    get() = !reduceShadows && experienceMode != ExperienceMode.PERFORMANCE

  /** Effective animation duration in ms */
  val effectiveAnimationDurationMs: Int
    get() = when (experienceMode) {
      ExperienceMode.PERFORMANCE -> 90
      ExperienceMode.MINIMAL -> (animationSpeed.durationMs * 0.7f).toInt()
      else -> animationSpeed.durationMs
    }

  /** Effective glass alpha factoring in ExperienceMode */
  val effectiveGlassAlpha: Float
    get() = when (experienceMode) {
      ExperienceMode.PERFORMANCE -> (glassTransparency + 0.25f).coerceAtMost(0.85f)
      ExperienceMode.MINIMAL -> (glassTransparency * 0.75f).coerceIn(0.14f, 0.65f)
      ExperienceMode.IMMERSIVE -> (glassTransparency * 0.70f).coerceIn(0.12f, 0.55f)
      ExperienceMode.GLASS -> glassTransparency
    }
}
