package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AetherFontOption
import com.example.data.preferences.AetherThemePreset
import com.example.data.preferences.AnimationSpeed
import com.example.data.preferences.ClockStyleOption
import com.example.data.preferences.ColorAppearanceMode
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.GradientPreset
import com.example.data.preferences.IconPackStyle
import com.example.data.preferences.IconShapeOption
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.PageTransitionStyle
import com.example.data.preferences.SurfaceStyle
import com.example.data.preferences.WallpaperSource
import com.example.system.SystemControlHelper
import com.example.ui.components.AetherClockWidget
import com.example.ui.components.AetherWallpaperBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.wallpaperDrawableRes
import com.example.ui.theme.AetherPalettes
import com.example.ui.theme.LocalAetherPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalizationStudioScreen(
  settings: LauncherSettings,
  systemHelper: SystemControlHelper,
  onApplyThemePreset: (AetherThemePreset) -> Unit,
  onApplyExperienceMode: (ExperienceMode) -> Unit,
  onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
  onNotify: (String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val palette = LocalAetherPalette.current
  val scope = rememberCoroutineScope()
  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Themes", "Glass & Color", "Wallpapers", "Icons & Grid", "Typography & Motion")

  // Zero-permission Photo Picker copying chosen image to internal app storage for durable persistence
  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      scope.launch {
        val savedUriString = withContext(Dispatchers.IO) {
          runCatching {
            val dest = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
            context.filesDir.listFiles()?.filter { it.name.startsWith("custom_wallpaper_") }?.forEach { it.delete() }
            context.contentResolver.openInputStream(uri)?.use { input ->
              dest.outputStream().use { output -> input.copyTo(output) }
            }
            Uri.fromFile(dest).toString()
          }.getOrNull()
        }
        if (savedUriString != null) {
          onUpdateSettings {
            it.copy(
              wallpaperSource = WallpaperSource.CUSTOM_GALLERY,
              customWallpaperUri = savedUriString
            )
          }
          onNotify("Gallery wallpaper applied")
        } else {
          onNotify("Could not read selected image")
        }
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AetherWallpaperBackground(settings = settings, applyOverlayBlur = true)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(palette.scrim.copy(alpha = 0.65f))
        .windowInsetsPadding(WindowInsets.systemBars)
        .navigationBarsPadding()
    ) {
      // Top Bar
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp)
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_btn")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
        }
        Column {
          Text("Personalization Studio", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Text("Live Glassmorphism Designer", style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
      }

      // Compact Live Preview Card
      Box(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
      ) {
        GlassCard(
          elevated = true,
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              "LIVE PREVIEW • ${settings.themePreset.displayName.uppercase()} • ${settings.experienceMode.displayName.uppercase()}",
              style = MaterialTheme.typography.labelSmall,
              color = palette.accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            AetherClockWidget()
          }
        }
      }

      ScrollableTabRow(
        selectedTabIndex = selectedTab,
        containerColor = Color.Transparent,
        contentColor = palette.accent,
        edgePadding = 16.dp
      ) {
        tabs.forEachIndexed { index, title ->
          Tab(
            selected = selectedTab == index,
            onClick = { selectedTab = index },
            text = { Text(title, color = if (selectedTab == index) palette.accent else palette.textSecondary) }
          )
        }
      }

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .widthIn(max = 600.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        when (selectedTab) {
          0 -> {
            item {
              StudioSectionCard("Built-in Glass Themes") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  AetherThemePreset.entries.forEach { preset ->
                    FilterChip(
                      selected = settings.themePreset == preset,
                      onClick = { onApplyThemePreset(preset) },
                      label = { Text(preset.displayName) }
                    )
                  }
                }
              }
            }
            item {
              StudioSectionCard("Color Appearance Mode") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  ColorAppearanceMode.entries.forEach { mode ->
                    FilterChip(
                      selected = settings.colorMode == mode,
                      onClick = { onUpdateSettings { it.copy(colorMode = mode) } },
                      label = { Text(mode.displayName) }
                    )
                  }
                }
              }
            }
            item {
              StudioSectionCard("Experience Modes (Preserves Preferences)") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  ExperienceMode.entries.forEach { mode ->
                    val active = settings.experienceMode == mode
                    GlassCard(
                      elevated = active,
                      shape = RoundedCornerShape(16.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .then(if (active) Modifier.border(1.5.dp, palette.accent, RoundedCornerShape(16.dp)) else Modifier)
                        .clickable { onApplyExperienceMode(mode) }
                    ) {
                      Column(modifier = Modifier.padding(12.dp)) {
                        Text(mode.displayName, style = MaterialTheme.typography.titleMedium, color = if (active) palette.accent else palette.textPrimary)
                        Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                      }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            item {
              StudioSectionCard("Accent Color & Wallpaper Extraction") {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text("Adaptive Wallpaper Accent", color = palette.textPrimary)
                  Switch(
                    checked = settings.useWallpaperAccent,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(useWallpaperAccent = checked) } }
                  )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  AetherPalettes.PresetAccentColors.forEach { (hex, _) ->
                    val selected = settings.accentColorHex == hex && !settings.useWallpaperAccent
                    Box(
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(hex.toInt()))
                        .then(if (selected) Modifier.border(3.dp, Color.White, CircleShape) else Modifier)
                        .clickable {
                          onUpdateSettings { it.copy(accentColorHex = hex, useWallpaperAccent = false) }
                        }
                    )
                  }
                }
              }
            }
            item {
              StudioSectionCard("Gradient Presets & Surface Finish") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  GradientPreset.entries.forEach { preset ->
                    FilterChip(
                      selected = settings.gradientPreset == preset,
                      onClick = { onUpdateSettings { it.copy(gradientPreset = preset) } },
                      label = { Text(preset.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Surface Appearance", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  SurfaceStyle.entries.forEach { style ->
                    FilterChip(
                      selected = settings.surfaceStyle == style,
                      onClick = { onUpdateSettings { it.copy(surfaceStyle = style) } },
                      label = { Text(style.displayName) }
                    )
                  }
                }
              }
            }
            item {
              StudioSectionCard("Glass Transparency & Blur Intensity") {
                Text("Glass Opacity: ${(settings.glassTransparency * 100).toInt()}%", color = palette.textPrimary)
                Slider(
                  value = settings.glassTransparency,
                  onValueChange = { v -> onUpdateSettings { it.copy(glassTransparency = v) } },
                  valueRange = 0.14f..0.85f
                )
                Text("Overlay Blur Radius: ${settings.blurIntensityDp.toInt()}dp", color = palette.textPrimary)
                Slider(
                  value = settings.blurIntensityDp,
                  onValueChange = { v -> onUpdateSettings { it.copy(blurIntensityDp = v) } },
                  valueRange = 0f..24f
                )
              }
            }
          }

          2 -> {
            item {
              StudioSectionCard("Built-In Original Wallpapers") {
                val builtIns = listOf(
                  WallpaperSource.AURORA,
                  WallpaperSource.OBSIDIAN,
                  WallpaperSource.CRYSTAL,
                  WallpaperSource.MIDNIGHT
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                  items(builtIns) { source ->
                    val res = wallpaperDrawableRes(source)
                    val selected = settings.wallpaperSource == source
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      modifier = Modifier
                        .width(108.dp)
                        .clickable { onUpdateSettings { it.copy(wallpaperSource = source) } }
                    ) {
                      if (res != null) {
                        Image(
                          painter = painterResource(id = res),
                          contentDescription = source.displayName,
                          contentScale = ContentScale.Crop,
                          modifier = Modifier
                            .height(170.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .then(if (selected) Modifier.border(2.5.dp, palette.accent, RoundedCornerShape(18.dp)) else Modifier)
                        )
                      }
                      Spacer(modifier = Modifier.height(6.dp))
                      Text(source.displayName, style = MaterialTheme.typography.labelSmall, color = if (selected) palette.accent else palette.textPrimary)
                    }
                  }
                }
              }
            }
            item {
              StudioSectionCard("Gallery, System & Parallax") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Button(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(46.dp)
                  ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Choose from Gallery")
                  }
                  OutlinedButton(
                    onClick = {
                      onUpdateSettings { it.copy(wallpaperSource = WallpaperSource.SYSTEM_WALLPAPER) }
                      systemHelper.openLiveWallpaperChooser()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(46.dp)
                  ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use System / Live Wallpaper")
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                  ) {
                    Text("Wallpaper Parallax Effect", color = palette.textPrimary)
                    Switch(
                      checked = settings.wallpaperParallax,
                      onCheckedChange = { checked -> onUpdateSettings { it.copy(wallpaperParallax = checked) } }
                    )
                  }
                }
              }
            }
          }

          3 -> {
            item {
              StudioSectionCard("Icons & Style") {
                Text("Icon Shape", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  IconShapeOption.entries.forEach { shape ->
                    FilterChip(
                      selected = settings.iconShape == shape,
                      onClick = { onUpdateSettings { it.copy(iconShape = shape) } },
                      label = { Text(shape.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Icon Pack Style", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  IconPackStyle.entries.forEach { style ->
                    FilterChip(
                      selected = settings.iconPackStyle == style,
                      onClick = { onUpdateSettings { it.copy(iconPackStyle = style) } },
                      label = { Text(style.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Icon Size: ${settings.iconSizeDp}dp", color = palette.textPrimary)
                Slider(
                  value = settings.iconSizeDp.toFloat(),
                  onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.toInt()) } },
                  valueRange = 42f..68f
                )
                Text("Icon Spacing: ${settings.iconSpacingDp}dp", color = palette.textPrimary)
                Slider(
                  value = settings.iconSpacingDp.toFloat(),
                  onValueChange = { v -> onUpdateSettings { it.copy(iconSpacingDp = v.toInt()) } },
                  valueRange = 4f..20f
                )
              }
            }
            item {
              StudioSectionCard("Home & Drawer Grid") {
                Text("Home Columns: ${settings.homeColumns}", color = palette.textPrimary)
                Slider(
                  value = settings.homeColumns.toFloat(),
                  onValueChange = { v -> onUpdateSettings { it.copy(homeColumns = v.toInt()) } },
                  valueRange = 4f..6f,
                  steps = 1
                )
                Text("Drawer Columns: ${settings.drawerColumns}", color = palette.textPrimary)
                Slider(
                  value = settings.drawerColumns.toFloat(),
                  onValueChange = { v -> onUpdateSettings { it.copy(drawerColumns = v.toInt()) } },
                  valueRange = 4f..5f,
                  steps = 0
                )
                Text("Dock App Count: ${settings.dockCount}", color = palette.textPrimary)
                Slider(
                  value = settings.dockCount.toFloat(),
                  onValueChange = { v -> onUpdateSettings { it.copy(dockCount = v.toInt()) } },
                  valueRange = 3f..6f,
                  steps = 2
                )
              }
            }
          }

          4 -> {
            item {
              StudioSectionCard("Typography & Clock") {
                Text("Interface Font", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  AetherFontOption.entries.forEach { opt ->
                    FilterChip(
                      selected = settings.fontOption == opt,
                      onClick = { onUpdateSettings { it.copy(fontOption = opt) } },
                      label = { Text(opt.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Clock Typography", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  ClockStyleOption.entries.forEach { cs ->
                    FilterChip(
                      selected = settings.clockStyle == cs,
                      onClick = { onUpdateSettings { it.copy(clockStyle = cs) } },
                      label = { Text(cs.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Text Scale: ${"%.2f".format(settings.uiTextScale)}x", color = palette.textPrimary)
                Slider(
                  value = settings.uiTextScale,
                  onValueChange = { v -> onUpdateSettings { it.copy(uiTextScale = v) } },
                  valueRange = 0.85f..1.20f
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text("24-Hour Clock", color = palette.textPrimary)
                  Switch(
                    checked = settings.use24HourClock,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(use24HourClock = c) } }
                  )
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text("Show Seconds", color = palette.textPrimary)
                  Switch(
                    checked = settings.showClockSeconds,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(showClockSeconds = c) } }
                  )
                }
              }
            }
            item {
              StudioSectionCard("Animations & Tactile Feedback") {
                Text("Animation Speed", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  AnimationSpeed.entries.forEach { spd ->
                    FilterChip(
                      selected = settings.animationSpeed == spd,
                      onClick = { onUpdateSettings { it.copy(animationSpeed = spd) } },
                      label = { Text(spd.displayName) }
                    )
                  }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Page Transition", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  PageTransitionStyle.entries.forEach { tr ->
                    FilterChip(
                      selected = settings.pageTransition == tr,
                      onClick = { onUpdateSettings { it.copy(pageTransition = tr) } },
                      label = { Text(tr.displayName) }
                    )
                  }
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text("Haptic Touch Feedback", color = palette.textPrimary)
                  Switch(
                    checked = settings.hapticFeedback,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(hapticFeedback = c) } }
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudioSectionCard(
  title: String,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
  val palette = LocalAetherPalette.current
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.accent)
      Spacer(modifier = Modifier.height(10.dp))
      content()
    }
  }
}
