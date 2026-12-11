package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aetherDataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_glass_prefs")

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val THEME_PRESET = stringPreferencesKey("theme_preset")
    val COLOR_MODE = stringPreferencesKey("color_mode")
    val EXPERIENCE_MODE = stringPreferencesKey("experience_mode")
    val ACCENT_HEX = longPreferencesKey("accent_hex")
    val USE_WALLPAPER_ACCENT = booleanPreferencesKey("use_wallpaper_accent")
    val GRADIENT_PRESET = stringPreferencesKey("gradient_preset")
    val GLASS_TRANSPARENCY = floatPreferencesKey("glass_transparency")
    val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
    val SURFACE_STYLE = stringPreferencesKey("surface_style")

    val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
    val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
    val WALLPAPER_PARALLAX = booleanPreferencesKey("wallpaper_parallax")

    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val ICON_PACK_STYLE = stringPreferencesKey("icon_pack_style")
    val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
    val SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")
    val ICON_SPACING_DP = intPreferencesKey("icon_spacing_dp")

    val HOME_COLUMNS = intPreferencesKey("home_columns")
    val HOME_ROWS = intPreferencesKey("home_rows")
    val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
    val DOCK_COUNT = intPreferencesKey("dock_count")
    val SHOW_DOCK = booleanPreferencesKey("show_dock")
    val SHOW_HOME_SEARCH_BAR = booleanPreferencesKey("show_home_search_bar")
    val WIDGET_SPACING_DP = intPreferencesKey("widget_spacing_dp")
    val SCREEN_MARGIN_DP = intPreferencesKey("screen_margin_dp")
    val HOME_PAGE_COUNT = intPreferencesKey("home_page_count")

    val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
    val PAGE_TRANSITION = stringPreferencesKey("page_transition")
    val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
    val ANIMATION_INTENSITY = floatPreferencesKey("animation_intensity")

    val FONT_OPTION = stringPreferencesKey("font_option")
    val CLOCK_STYLE = stringPreferencesKey("clock_style")
    val USE_24H_CLOCK = booleanPreferencesKey("use_24h_clock")
    val SHOW_CLOCK_SECONDS = booleanPreferencesKey("show_clock_seconds")
    val UI_TEXT_SCALE = floatPreferencesKey("ui_text_scale")

    val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action")
    val SWIPE_DOWN_ACTION = stringPreferencesKey("swipe_down_action")
    val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
    val TWO_FINGER_SWIPE_ACTION = stringPreferencesKey("two_finger_swipe_action")
    val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
    val PINCH_ACTION = stringPreferencesKey("pinch_action")

    val DRAWER_SORT_ORDER = stringPreferencesKey("drawer_sort_order")
    val SHOW_ALPHABET_RAIL = booleanPreferencesKey("show_alphabet_rail")
    val SEARCH_INCLUDE_CONTACTS = booleanPreferencesKey("search_include_contacts")
    val SEARCH_SHOW_HISTORY = booleanPreferencesKey("search_show_history")
    val SEARCH_PILL_ROUNDED = booleanPreferencesKey("search_pill_rounded")

    val CC_SHOW_BATTERY = booleanPreferencesKey("cc_show_battery")
    val CC_SHORTCUTS_CSV = stringPreferencesKey("cc_shortcuts_csv")

    val WEATHER_CITY = stringPreferencesKey("weather_city")
    val WEATHER_LAT = doublePreferencesKey("weather_lat")
    val WEATHER_LON = doublePreferencesKey("weather_lon")
    val WEATHER_CELSIUS = booleanPreferencesKey("weather_celsius")

    val REDUCE_BLUR = booleanPreferencesKey("reduce_blur")
    val REDUCE_SHADOWS = booleanPreferencesKey("reduce_shadows")
    val LIMIT_BG_REFRESH = booleanPreferencesKey("limit_bg_refresh")

    val SHOW_HIDDEN_APPS = booleanPreferencesKey("show_hidden_apps")
    val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
  }

  val settingsFlow: Flow<LauncherSettings> = context.aetherDataStore.data.map { prefs ->
    LauncherSettings(
      themePreset = enumOrDefault(prefs[Keys.THEME_PRESET], AetherThemePreset.DARK_GLASS),
      colorMode = enumOrDefault(prefs[Keys.COLOR_MODE], ColorAppearanceMode.AUTO),
      experienceMode = enumOrDefault(prefs[Keys.EXPERIENCE_MODE], ExperienceMode.GLASS),
      accentColorHex = prefs[Keys.ACCENT_HEX] ?: 0xFF00E5FF,
      useWallpaperAccent = prefs[Keys.USE_WALLPAPER_ACCENT] ?: false,
      gradientPreset = enumOrDefault(prefs[Keys.GRADIENT_PRESET], GradientPreset.AURORA_CYAN),
      glassTransparency = prefs[Keys.GLASS_TRANSPARENCY] ?: 0.34f,
      blurIntensityDp = prefs[Keys.BLUR_INTENSITY] ?: 12f,
      surfaceStyle = enumOrDefault(prefs[Keys.SURFACE_STYLE], SurfaceStyle.FROSTED),

      wallpaperSource = enumOrDefault(prefs[Keys.WALLPAPER_SOURCE], WallpaperSource.AURORA),
      customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
      wallpaperParallax = prefs[Keys.WALLPAPER_PARALLAX] ?: true,

      iconSizeDp = prefs[Keys.ICON_SIZE_DP] ?: 54,
      iconShape = enumOrDefault(prefs[Keys.ICON_SHAPE], IconShapeOption.SQUIRCLE),
      iconPackStyle = enumOrDefault(prefs[Keys.ICON_PACK_STYLE], IconPackStyle.GLASS_FRAME),
      showHomeLabels = prefs[Keys.SHOW_HOME_LABELS] ?: true,
      showDrawerLabels = prefs[Keys.SHOW_DRAWER_LABELS] ?: true,
      iconSpacingDp = prefs[Keys.ICON_SPACING_DP] ?: 10,

      homeColumns = prefs[Keys.HOME_COLUMNS] ?: 4,
      homeRows = prefs[Keys.HOME_ROWS] ?: 5,
      drawerColumns = prefs[Keys.DRAWER_COLUMNS] ?: 4,
      dockCount = prefs[Keys.DOCK_COUNT] ?: 4,
      showDock = prefs[Keys.SHOW_DOCK] ?: true,
      showHomeSearchBar = prefs[Keys.SHOW_HOME_SEARCH_BAR] ?: true,
      widgetSpacingDp = prefs[Keys.WIDGET_SPACING_DP] ?: 12,
      screenMarginDp = prefs[Keys.SCREEN_MARGIN_DP] ?: 16,
      homePageCount = prefs[Keys.HOME_PAGE_COUNT] ?: 2,

      animationSpeed = enumOrDefault(prefs[Keys.ANIMATION_SPEED], AnimationSpeed.BALANCED),
      pageTransition = enumOrDefault(prefs[Keys.PAGE_TRANSITION], PageTransitionStyle.DEPTH_GLASS),
      hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
      animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 0.85f,

      fontOption = enumOrDefault(prefs[Keys.FONT_OPTION], AetherFontOption.PLUS_JAKARTA),
      clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyleOption.FUTURISTIC_DUAL),
      use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
      showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: false,
      uiTextScale = prefs[Keys.UI_TEXT_SCALE] ?: 1.0f,

      swipeUpAction = enumOrDefault(prefs[Keys.SWIPE_UP_ACTION], GestureAction.APP_DRAWER),
      swipeDownAction = enumOrDefault(prefs[Keys.SWIPE_DOWN_ACTION], GestureAction.NOTIFICATION_SHADE),
      doubleTapAction = enumOrDefault(prefs[Keys.DOUBLE_TAP_ACTION], GestureAction.LOCK_SCREEN),
      twoFingerSwipeAction = enumOrDefault(prefs[Keys.TWO_FINGER_SWIPE_ACTION], GestureAction.SETTINGS),
      longPressAction = enumOrDefault(prefs[Keys.LONG_PRESS_ACTION], GestureAction.HOME_EDITOR),
      pinchAction = enumOrDefault(prefs[Keys.PINCH_ACTION], GestureAction.WORKSPACE_OVERVIEW),

      drawerSortOrder = enumOrDefault(prefs[Keys.DRAWER_SORT_ORDER], DrawerSortOrder.ALPHABETICAL),
      showAlphabetRail = prefs[Keys.SHOW_ALPHABET_RAIL] ?: true,
      searchIncludeContacts = prefs[Keys.SEARCH_INCLUDE_CONTACTS] ?: false,
      searchShowHistory = prefs[Keys.SEARCH_SHOW_HISTORY] ?: true,
      searchPillRounded = prefs[Keys.SEARCH_PILL_ROUNDED] ?: true,

      ccShowBatteryTelemetry = prefs[Keys.CC_SHOW_BATTERY] ?: true,
      ccShortcutsCsv = prefs[Keys.CC_SHORTCUTS_CSV]
        ?: "wifi,bluetooth,flashlight,brightness,sound,airplane,darkmode,display,settings",

      weatherCityName = prefs[Keys.WEATHER_CITY] ?: "San Francisco",
      weatherLat = prefs[Keys.WEATHER_LAT] ?: 37.7749,
      weatherLon = prefs[Keys.WEATHER_LON] ?: -122.4194,
      weatherUseCelsius = prefs[Keys.WEATHER_CELSIUS] ?: true,

      reduceBlur = prefs[Keys.REDUCE_BLUR] ?: false,
      reduceShadows = prefs[Keys.REDUCE_SHADOWS] ?: false,
      limitBackgroundRefresh = prefs[Keys.LIMIT_BG_REFRESH] ?: true,

      showHiddenAppsInDrawer = prefs[Keys.SHOW_HIDDEN_APPS] ?: false,
      onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false
    )
  }

  suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
    context.aetherDataStore.edit { prefs ->
      val current = LauncherSettings(
        themePreset = enumOrDefault(prefs[Keys.THEME_PRESET], AetherThemePreset.DARK_GLASS),
        colorMode = enumOrDefault(prefs[Keys.COLOR_MODE], ColorAppearanceMode.AUTO),
        experienceMode = enumOrDefault(prefs[Keys.EXPERIENCE_MODE], ExperienceMode.GLASS),
        accentColorHex = prefs[Keys.ACCENT_HEX] ?: 0xFF00E5FF,
        useWallpaperAccent = prefs[Keys.USE_WALLPAPER_ACCENT] ?: false,
        gradientPreset = enumOrDefault(prefs[Keys.GRADIENT_PRESET], GradientPreset.AURORA_CYAN),
        glassTransparency = prefs[Keys.GLASS_TRANSPARENCY] ?: 0.34f,
        blurIntensityDp = prefs[Keys.BLUR_INTENSITY] ?: 12f,
        surfaceStyle = enumOrDefault(prefs[Keys.SURFACE_STYLE], SurfaceStyle.FROSTED),
        wallpaperSource = enumOrDefault(prefs[Keys.WALLPAPER_SOURCE], WallpaperSource.AURORA),
        customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
        wallpaperParallax = prefs[Keys.WALLPAPER_PARALLAX] ?: true,
        iconSizeDp = prefs[Keys.ICON_SIZE_DP] ?: 54,
        iconShape = enumOrDefault(prefs[Keys.ICON_SHAPE], IconShapeOption.SQUIRCLE),
        iconPackStyle = enumOrDefault(prefs[Keys.ICON_PACK_STYLE], IconPackStyle.GLASS_FRAME),
        showHomeLabels = prefs[Keys.SHOW_HOME_LABELS] ?: true,
        showDrawerLabels = prefs[Keys.SHOW_DRAWER_LABELS] ?: true,
        iconSpacingDp = prefs[Keys.ICON_SPACING_DP] ?: 10,
        homeColumns = prefs[Keys.HOME_COLUMNS] ?: 4,
        homeRows = prefs[Keys.HOME_ROWS] ?: 5,
        drawerColumns = prefs[Keys.DRAWER_COLUMNS] ?: 4,
        dockCount = prefs[Keys.DOCK_COUNT] ?: 4,
        showDock = prefs[Keys.SHOW_DOCK] ?: true,
        showHomeSearchBar = prefs[Keys.SHOW_HOME_SEARCH_BAR] ?: true,
        widgetSpacingDp = prefs[Keys.WIDGET_SPACING_DP] ?: 12,
        screenMarginDp = prefs[Keys.SCREEN_MARGIN_DP] ?: 16,
        homePageCount = prefs[Keys.HOME_PAGE_COUNT] ?: 2,
        animationSpeed = enumOrDefault(prefs[Keys.ANIMATION_SPEED], AnimationSpeed.BALANCED),
        pageTransition = enumOrDefault(prefs[Keys.PAGE_TRANSITION], PageTransitionStyle.DEPTH_GLASS),
        hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
        animationIntensity = prefs[Keys.ANIMATION_INTENSITY] ?: 0.85f,
        fontOption = enumOrDefault(prefs[Keys.FONT_OPTION], AetherFontOption.PLUS_JAKARTA),
        clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyleOption.FUTURISTIC_DUAL),
        use24HourClock = prefs[Keys.USE_24H_CLOCK] ?: false,
        showClockSeconds = prefs[Keys.SHOW_CLOCK_SECONDS] ?: false,
        uiTextScale = prefs[Keys.UI_TEXT_SCALE] ?: 1.0f,
        swipeUpAction = enumOrDefault(prefs[Keys.SWIPE_UP_ACTION], GestureAction.APP_DRAWER),
        swipeDownAction = enumOrDefault(prefs[Keys.SWIPE_DOWN_ACTION], GestureAction.NOTIFICATION_SHADE),
        doubleTapAction = enumOrDefault(prefs[Keys.DOUBLE_TAP_ACTION], GestureAction.LOCK_SCREEN),
        twoFingerSwipeAction = enumOrDefault(prefs[Keys.TWO_FINGER_SWIPE_ACTION], GestureAction.SETTINGS),
        longPressAction = enumOrDefault(prefs[Keys.LONG_PRESS_ACTION], GestureAction.HOME_EDITOR),
        pinchAction = enumOrDefault(prefs[Keys.PINCH_ACTION], GestureAction.WORKSPACE_OVERVIEW),
        drawerSortOrder = enumOrDefault(prefs[Keys.DRAWER_SORT_ORDER], DrawerSortOrder.ALPHABETICAL),
        showAlphabetRail = prefs[Keys.SHOW_ALPHABET_RAIL] ?: true,
        searchIncludeContacts = prefs[Keys.SEARCH_INCLUDE_CONTACTS] ?: false,
        searchShowHistory = prefs[Keys.SEARCH_SHOW_HISTORY] ?: true,
        searchPillRounded = prefs[Keys.SEARCH_PILL_ROUNDED] ?: true,
        ccShowBatteryTelemetry = prefs[Keys.CC_SHOW_BATTERY] ?: true,
        ccShortcutsCsv = prefs[Keys.CC_SHORTCUTS_CSV]
          ?: "wifi,bluetooth,flashlight,brightness,sound,airplane,darkmode,display,settings",
        weatherCityName = prefs[Keys.WEATHER_CITY] ?: "San Francisco",
        weatherLat = prefs[Keys.WEATHER_LAT] ?: 37.7749,
        weatherLon = prefs[Keys.WEATHER_LON] ?: -122.4194,
        weatherUseCelsius = prefs[Keys.WEATHER_CELSIUS] ?: true,
        reduceBlur = prefs[Keys.REDUCE_BLUR] ?: false,
        reduceShadows = prefs[Keys.REDUCE_SHADOWS] ?: false,
        limitBackgroundRefresh = prefs[Keys.LIMIT_BG_REFRESH] ?: true,
        showHiddenAppsInDrawer = prefs[Keys.SHOW_HIDDEN_APPS] ?: false,
        onboardingDismissed = prefs[Keys.ONBOARDING_DISMISSED] ?: false
      )
      val next = transform(current)
      prefs[Keys.THEME_PRESET] = next.themePreset.name
      prefs[Keys.COLOR_MODE] = next.colorMode.name
      prefs[Keys.EXPERIENCE_MODE] = next.experienceMode.name
      prefs[Keys.ACCENT_HEX] = next.accentColorHex
      prefs[Keys.USE_WALLPAPER_ACCENT] = next.useWallpaperAccent
      prefs[Keys.GRADIENT_PRESET] = next.gradientPreset.name
      prefs[Keys.GLASS_TRANSPARENCY] = next.glassTransparency
      prefs[Keys.BLUR_INTENSITY] = next.blurIntensityDp
      prefs[Keys.SURFACE_STYLE] = next.surfaceStyle.name
      prefs[Keys.WALLPAPER_SOURCE] = next.wallpaperSource.name
      if (next.customWallpaperUri != null) {
        prefs[Keys.CUSTOM_WALLPAPER_URI] = next.customWallpaperUri
      } else {
        prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
      }
      prefs[Keys.WALLPAPER_PARALLAX] = next.wallpaperParallax
      prefs[Keys.ICON_SIZE_DP] = next.iconSizeDp
      prefs[Keys.ICON_SHAPE] = next.iconShape.name
      prefs[Keys.ICON_PACK_STYLE] = next.iconPackStyle.name
      prefs[Keys.SHOW_HOME_LABELS] = next.showHomeLabels
      prefs[Keys.SHOW_DRAWER_LABELS] = next.showDrawerLabels
      prefs[Keys.ICON_SPACING_DP] = next.iconSpacingDp
      prefs[Keys.HOME_COLUMNS] = next.homeColumns
      prefs[Keys.HOME_ROWS] = next.homeRows
      prefs[Keys.DRAWER_COLUMNS] = next.drawerColumns
      prefs[Keys.DOCK_COUNT] = next.dockCount
      prefs[Keys.SHOW_DOCK] = next.showDock
      prefs[Keys.SHOW_HOME_SEARCH_BAR] = next.showHomeSearchBar
      prefs[Keys.WIDGET_SPACING_DP] = next.widgetSpacingDp
      prefs[Keys.SCREEN_MARGIN_DP] = next.screenMarginDp
      prefs[Keys.HOME_PAGE_COUNT] = next.homePageCount
      prefs[Keys.ANIMATION_SPEED] = next.animationSpeed.name
      prefs[Keys.PAGE_TRANSITION] = next.pageTransition.name
      prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
      prefs[Keys.ANIMATION_INTENSITY] = next.animationIntensity
      prefs[Keys.FONT_OPTION] = next.fontOption.name
      prefs[Keys.CLOCK_STYLE] = next.clockStyle.name
      prefs[Keys.USE_24H_CLOCK] = next.use24HourClock
      prefs[Keys.SHOW_CLOCK_SECONDS] = next.showClockSeconds
      prefs[Keys.UI_TEXT_SCALE] = next.uiTextScale
      prefs[Keys.SWIPE_UP_ACTION] = next.swipeUpAction.name
      prefs[Keys.SWIPE_DOWN_ACTION] = next.swipeDownAction.name
      prefs[Keys.DOUBLE_TAP_ACTION] = next.doubleTapAction.name
      prefs[Keys.TWO_FINGER_SWIPE_ACTION] = next.twoFingerSwipeAction.name
      prefs[Keys.LONG_PRESS_ACTION] = next.longPressAction.name
      prefs[Keys.PINCH_ACTION] = next.pinchAction.name
      prefs[Keys.DRAWER_SORT_ORDER] = next.drawerSortOrder.name
      prefs[Keys.SHOW_ALPHABET_RAIL] = next.showAlphabetRail
      prefs[Keys.SEARCH_INCLUDE_CONTACTS] = next.searchIncludeContacts
      prefs[Keys.SEARCH_SHOW_HISTORY] = next.searchShowHistory
      prefs[Keys.SEARCH_PILL_ROUNDED] = next.searchPillRounded
      prefs[Keys.CC_SHOW_BATTERY] = next.ccShowBatteryTelemetry
      prefs[Keys.CC_SHORTCUTS_CSV] = next.ccShortcutsCsv
      prefs[Keys.WEATHER_CITY] = next.weatherCityName
      prefs[Keys.WEATHER_LAT] = next.weatherLat
      prefs[Keys.WEATHER_LON] = next.weatherLon
      prefs[Keys.WEATHER_CELSIUS] = next.weatherUseCelsius
      prefs[Keys.REDUCE_BLUR] = next.reduceBlur
      prefs[Keys.REDUCE_SHADOWS] = next.reduceShadows
      prefs[Keys.LIMIT_BG_REFRESH] = next.limitBackgroundRefresh
      prefs[Keys.SHOW_HIDDEN_APPS] = next.showHiddenAppsInDrawer
      prefs[Keys.ONBOARDING_DISMISSED] = next.onboardingDismissed
    }
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
    if (raw == null) return default
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
  }
}
