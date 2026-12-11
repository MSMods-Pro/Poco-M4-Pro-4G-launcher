package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.backup.RestoreSummary
import com.example.data.preferences.AetherThemePreset
import com.example.data.preferences.DrawerSortOrder
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.GestureAction
import com.example.data.preferences.IconPackStyle
import com.example.data.preferences.IconShapeOption
import com.example.data.preferences.LauncherSettings
import com.example.system.AppRepository
import com.example.system.SystemControlHelper
import com.example.system.SystemStatusSnapshot
import com.example.ui.components.AetherWallpaperBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAetherPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: LauncherSettings,
  installedAppsCount: Int,
  systemSnapshot: SystemStatusSnapshot,
  systemHelper: SystemControlHelper,
  appRepository: AppRepository,
  onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
  onApplyThemePreset: (AetherThemePreset) -> Unit,
  onApplyExperienceMode: (ExperienceMode) -> Unit,
  onOpenStudio: () -> Unit,
  onOpenWidgetPicker: () -> Unit,
  onOpenWeatherCityPicker: () -> Unit,
  onResetHomeLayout: () -> Unit,
  onExportBackupJson: suspend () -> String,
  onRestoreBackupJson: suspend (String) -> Result<RestoreSummary>,
  onNotify: (String) -> Unit,
  onBack: () -> Unit
) {
  val context = LocalContext.current
  val palette = LocalAetherPalette.current
  val scope = rememberCoroutineScope()
  var restoreDialogSummary by remember { mutableStateOf<RestoreSummary?>(null) }
  var showResetConfirm by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val json = onExportBackupJson()
        val ok = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(json.toByteArray(Charsets.UTF_8))
            }
            true
          }.getOrDefault(false)
        }
        onNotify(if (ok) "Backup exported successfully" else "Failed to export backup")
      }
    }
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val json = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          }.getOrNull()
        }
        if (json.isNullOrBlank()) {
          onNotify("Could not read backup file")
          return@launch
        }
        onRestoreBackupJson(json)
          .onSuccess { summary -> restoreDialogSummary = summary }
          .onFailure { err -> onNotify(err.message ?: "Invalid backup format") }
      }
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    AetherWallpaperBackground(settings = settings, applyOverlayBlur = true)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(palette.scrim.copy(alpha = 0.72f))
        .windowInsetsPadding(WindowInsets.systemBars)
        .navigationBarsPadding()
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp)
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
        }
        Column {
          Text("Aether Glass Settings", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Text("12-Section System & Personalization Console", style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
      }

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .widthIn(max = 600.dp)
          .align(Alignment.CenterHorizontally)
          .fillMaxSize()
          .padding(horizontal = 16.dp)
          .testTag("settings_list")
      ) {
        // 1. General
        item {
          SettingsSectionCard("1. General", Icons.Rounded.Settings) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Default Home Launcher", color = palette.textPrimary)
                Text(
                  if (systemSnapshot.isDefaultLauncher) "Aether Glass is your active Home app" else "Tap to set Aether Glass as Default Home",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textSecondary
                )
              }
              Button(onClick = { systemHelper.openDefaultHomeSettings() }) {
                Text(if (systemSnapshot.isDefaultLauncher) "Active" else "Choose")
              }
            }
            SettingsToggleRow("Show Home Search Bar", settings.showHomeSearchBar) { c ->
              onUpdateSettings { it.copy(showHomeSearchBar = c) }
            }
            SettingsToggleRow("Rounded Pill Search Bar", settings.searchPillRounded) { c ->
              onUpdateSettings { it.copy(searchPillRounded = c) }
            }
            SettingsToggleRow("Search Contacts (with Permission)", settings.searchIncludeContacts) { c ->
              onUpdateSettings { it.copy(searchIncludeContacts = c) }
            }
            SettingsToggleRow("Save Search History", settings.searchShowHistory) { c ->
              onUpdateSettings { it.copy(searchShowHistory = c) }
            }
          }
        }

        // 2. Home Screen
        item {
          SettingsSectionCard("2. Home Screen", Icons.Rounded.Home) {
            Text("Home Pages: ${settings.homePageCount}", color = palette.textPrimary)
            Slider(
              value = settings.homePageCount.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(homePageCount = v.toInt()) } },
              valueRange = 1f..5f,
              steps = 3
            )
            Text("Grid Columns: ${settings.homeColumns}", color = palette.textPrimary)
            Slider(
              value = settings.homeColumns.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(homeColumns = v.toInt()) } },
              valueRange = 4f..6f,
              steps = 1
            )
            Text("Dock Icons: ${settings.dockCount}", color = palette.textPrimary)
            Slider(
              value = settings.dockCount.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(dockCount = v.toInt()) } },
              valueRange = 3f..6f,
              steps = 2
            )
            SettingsToggleRow("Show Dock", settings.showDock) { c ->
              onUpdateSettings { it.copy(showDock = c) }
            }
            SettingsToggleRow("Show Home App Labels", settings.showHomeLabels) { c ->
              onUpdateSettings { it.copy(showHomeLabels = c) }
            }
            Text("Screen Margin: ${settings.screenMarginDp}dp", color = palette.textPrimary)
            Slider(
              value = settings.screenMarginDp.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(screenMarginDp = v.toInt()) } },
              valueRange = 8f..28f
            )
            OutlinedButton(
              onClick = { showResetConfirm = true },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
            ) {
              Text("Reset Home Screen Arrangement")
            }
          }
        }

        // 3. App Drawer
        item {
          SettingsSectionCard("3. App Drawer", Icons.Rounded.Apps) {
            Text("Default Sort Order", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DrawerSortOrder.entries.forEach { order ->
                FilterChip(
                  selected = settings.drawerSortOrder == order,
                  onClick = { onUpdateSettings { it.copy(drawerSortOrder = order) } },
                  label = { Text(order.displayName) }
                )
              }
            }
            SettingsToggleRow("Show A–Z Alphabet Scrubber", settings.showAlphabetRail) { c ->
              onUpdateSettings { it.copy(showAlphabetRail = c) }
            }
            SettingsToggleRow("Show App Labels in Drawer", settings.showDrawerLabels) { c ->
              onUpdateSettings { it.copy(showDrawerLabels = c) }
            }
            SettingsToggleRow("Include Hidden Apps in All Tab", settings.showHiddenAppsInDrawer) { c ->
              onUpdateSettings { it.copy(showHiddenAppsInDrawer = c) }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("System Usage Access", color = palette.textPrimary)
                Text(
                  if (appRepository.hasUsageStatsPermission()) "Granted (System-wide Frequent Apps)"
                  else "Optional: falls back to Aether launch history",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textSecondary
                )
              }
              TextButton(onClick = { systemHelper.openUsageAccessSettings() }) {
                Text("Configure", color = palette.accent)
              }
            }
          }
        }

        // 4. Control Center
        item {
          SettingsSectionCard("4. Control Center", Icons.Rounded.Tune) {
            SettingsToggleRow("Show Battery Telemetry Card", settings.ccShowBatteryTelemetry) { c ->
              onUpdateSettings { it.copy(ccShowBatteryTelemetry = c) }
            }
            val currentSet = settings.ccShortcutsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val allShortcuts = listOf(
              "wifi" to "Wi-Fi",
              "bluetooth" to "Bluetooth",
              "flashlight" to "Flashlight",
              "brightness" to "Brightness",
              "sound" to "Sound",
              "airplane" to "Airplane",
              "darkmode" to "Dark Mode",
              "display" to "Display",
              "settings" to "Device Settings"
            )
            Text("Visible Control Tiles", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              allShortcuts.forEach { (id, label) ->
                val enabled = id in currentSet
                FilterChip(
                  selected = enabled,
                  onClick = {
                    val next = if (enabled) currentSet - id else currentSet + id
                    onUpdateSettings { it.copy(ccShortcutsCsv = next.joinToString(",")) }
                  },
                  label = { Text(label) }
                )
              }
            }
          }
        }

        // 5. Appearance
        item {
          SettingsSectionCard("5. Appearance", Icons.Rounded.Palette) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              AetherThemePreset.entries.forEach { preset ->
                FilterChip(
                  selected = settings.themePreset == preset,
                  onClick = { onApplyThemePreset(preset) },
                  label = { Text(preset.displayName) }
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = onOpenStudio,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
            ) {
              Text("Open Full Personalization Studio")
            }
          }
        }

        // 6. Icons
        item {
          SettingsSectionCard("6. Icons", Icons.Rounded.Apps) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              IconShapeOption.entries.forEach { shape ->
                FilterChip(
                  selected = settings.iconShape == shape,
                  onClick = { onUpdateSettings { it.copy(iconShape = shape) } },
                  label = { Text(shape.displayName) }
                )
              }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              IconPackStyle.entries.forEach { style ->
                FilterChip(
                  selected = settings.iconPackStyle == style,
                  onClick = { onUpdateSettings { it.copy(iconPackStyle = style) } },
                  label = { Text(style.displayName) }
                )
              }
            }
            Text("Icon Size: ${settings.iconSizeDp}dp", color = palette.textPrimary)
            Slider(
              value = settings.iconSizeDp.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.toInt()) } },
              valueRange = 42f..68f
            )
          }
        }

        // 7. Widgets
        item {
          SettingsSectionCard("7. Widgets", Icons.Rounded.Widgets) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = onOpenWidgetPicker,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
              ) {
                Text("Add Widget")
              }
              OutlinedButton(
                onClick = onOpenWeatherCityPicker,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
              ) {
                Text("Weather City")
              }
            }
            SettingsToggleRow("Use Celsius (°C) for Weather", settings.weatherUseCelsius) { c ->
              onUpdateSettings { it.copy(weatherUseCelsius = c) }
            }
            Text("Widget Spacing: ${settings.widgetSpacingDp}dp", color = palette.textPrimary)
            Slider(
              value = settings.widgetSpacingDp.toFloat(),
              onValueChange = { v -> onUpdateSettings { it.copy(widgetSpacingDp = v.toInt()) } },
              valueRange = 6f..22f
            )
          }
        }

        // 8. Gestures
        item {
          SettingsSectionCard("8. Gestures", Icons.Rounded.Gesture) {
            GestureDropdownRow("Swipe Up", settings.swipeUpAction) { a -> onUpdateSettings { it.copy(swipeUpAction = a) } }
            GestureDropdownRow("Swipe Down", settings.swipeDownAction) { a -> onUpdateSettings { it.copy(swipeDownAction = a) } }
            GestureDropdownRow("Double Tap", settings.doubleTapAction) { a -> onUpdateSettings { it.copy(doubleTapAction = a) } }
            GestureDropdownRow("Two-Finger Swipe", settings.twoFingerSwipeAction) { a -> onUpdateSettings { it.copy(twoFingerSwipeAction = a) } }
            GestureDropdownRow("Long Press Empty Area", settings.longPressAction) { a -> onUpdateSettings { it.copy(longPressAction = a) } }
            GestureDropdownRow("Pinch Workspace", settings.pinchAction) { a -> onUpdateSettings { it.copy(pinchAction = a) } }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Android System Notes: Double-tap Screen Lock uses Device Admin (${if (systemSnapshot.isDeviceAdminActive) "Active" else "Not Enabled"}). Swipe-down Notification Shade expansion may be restricted by Android 12+ on non-system launchers, automatically falling back to Aether Control Center.",
              style = MaterialTheme.typography.labelSmall,
              color = palette.textSecondary
            )
            if (!systemSnapshot.isDeviceAdminActive) {
              TextButton(onClick = { systemHelper.lockScreenOrRequestAdmin() }) {
                Text("Activate Screen-Lock Device Admin", color = palette.accent)
              }
            }
          }
        }

        // 9. Experience Modes
        item {
          SettingsSectionCard("9. Experience Modes", Icons.Rounded.Layers) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ExperienceMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.experienceMode == mode,
                  onClick = { onApplyExperienceMode(mode) },
                  label = { Text(mode.displayName) }
                )
              }
            }
            Text(settings.experienceMode.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
          }
        }

        // 10. Performance
        item {
          SettingsSectionCard("10. Performance", Icons.Rounded.Speed) {
            val cachedIcons = remember(installedAppsCount, settings.experienceMode) { appRepository.cachedIconCount() }
            if (systemSnapshot.totalRamMb > 0L) {
              Text(
                text = "System RAM: ${systemSnapshot.availableRamMb} MB free / ${systemSnapshot.totalRamMb} MB • Cached Icons: $cachedIcons / 180",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent
              )
            }
            SettingsToggleRow("Reduce Blur Rendering", settings.reduceBlur) { c ->
              onUpdateSettings { it.copy(reduceBlur = c) }
            }
            SettingsToggleRow("Reduce Glass Shadows", settings.reduceShadows) { c ->
              onUpdateSettings { it.copy(reduceShadows = c) }
            }
            SettingsToggleRow("Battery-Aware Weather Cache (30m)", settings.limitBackgroundRefresh) { c ->
              onUpdateSettings { it.copy(limitBackgroundRefresh = c) }
            }
            Button(
              onClick = {
                onUpdateSettings {
                  it.copy(
                    experienceMode = ExperienceMode.PERFORMANCE,
                    reduceBlur = true,
                    reduceShadows = true,
                    limitBackgroundRefresh = true
                  )
                }
                onNotify("Mid-range optimization preset applied")
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
            ) {
              Text("Apply Mid-Range Optimization Preset")
            }
            OutlinedButton(
              onClick = {
                appRepository.clearIconCache()
                onNotify("Icon LRU memory cache cleared")
              },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
            ) {
              Text("Clear Icon Memory Cache ($installedAppsCount apps indexed)")
            }
          }
        }

        // 11. Backup and Restore
        item {
          SettingsSectionCard("11. Backup & Restore", Icons.Rounded.Backup) {
            Text(
              "Exports home layout, folders, widget placement metadata, themes, gestures, and customization settings as versioned JSON.",
              style = MaterialTheme.typography.labelSmall,
              color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = { exportLauncher.launch("aether_glass_backup_v1.json") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .testTag("export_backup_btn")
              ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Export")
              }
              OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .testTag("import_backup_btn")
              ) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Restore")
              }
            }
          }
        }

        // 12. About AETHER GLASS
        item {
          SettingsSectionCard("12. About AETHER GLASS", Icons.Rounded.Info) {
            Text("Aether Glass v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
            Text("Package: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text("Device: ${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text("Native Jetpack Compose + Material 3 + Room + DataStore + AppWidgetHost", style = MaterialTheme.typography.labelSmall, color = palette.accent)
          }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
      }
    }
  }

  restoreDialogSummary?.let { summary ->
    AlertDialog(
      onDismissRequest = { restoreDialogSummary = null },
      title = { Text("Backup Restored") },
      text = {
        Text(
          "Restored ${summary.restoredItems} home items, ${summary.restoredFolders} folders, and ${summary.restoredAppMeta} app preferences.\n" +
            "Safely skipped ${summary.skippedMissingApps} missing apps and ${summary.skippedUnavailableWidgets} unavailable widgets."
        )
      },
      confirmButton = {
        TextButton(onClick = { restoreDialogSummary = null }) { Text("Done") }
      }
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("Reset Home Layout?") },
      text = { Text("This restores the default widgets and initial app arrangement without deleting your theme settings.") },
      confirmButton = {
        TextButton(onClick = {
          onResetHomeLayout()
          showResetConfirm = false
        }) { Text("Reset") }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  icon: ImageVector,
  content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
  val palette = LocalAetherPalette.current
  GlassCard(modifier = Modifier.fillMaxWidth()) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(16.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = palette.accent)
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = palette.accent)
      }
      content()
    }
  }
}

@Composable
private fun SettingsToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  val palette = LocalAetherPalette.current
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier.fillMaxWidth()
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun GestureDropdownRow(
  label: String,
  current: GestureAction,
  onSelect: (GestureAction) -> Unit
) {
  val palette = LocalAetherPalette.current
  var expanded by remember { mutableStateOf(false) }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = Modifier
      .fillMaxWidth()
      .clickable { expanded = true }
      .padding(vertical = 6.dp)
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
    Box {
      Text(current.displayName, style = MaterialTheme.typography.labelMedium, color = palette.accent)
      DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        GestureAction.entries.forEach { action ->
          DropdownMenuItem(
            text = { Text(action.displayName) },
            onClick = {
              onSelect(action)
              expanded = false
            }
          )
        }
      }
    }
  }
}
