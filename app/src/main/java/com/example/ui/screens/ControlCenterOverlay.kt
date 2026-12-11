package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ColorAppearanceMode
import com.example.data.preferences.LauncherSettings
import com.example.system.BatteryTelemetry
import com.example.system.SystemControlHelper
import com.example.system.SystemStatusSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.theme.AetherFonts
import com.example.ui.theme.LocalAetherPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ControlCenterOverlay(
  visible: Boolean,
  settings: LauncherSettings,
  snapshot: SystemStatusSnapshot,
  battery: BatteryTelemetry,
  torchEnabled: Boolean,
  systemHelper: SystemControlHelper,
  onToggleDarkMode: () -> Unit,
  onOpenStudio: () -> Unit,
  onOpenSettings: () -> Unit,
  onRefreshSnapshot: () -> Unit,
  onNotify: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalAetherPalette.current
  var sliderBrightness by remember(snapshot.brightness01) { mutableFloatStateOf(snapshot.brightness01) }
  val enabledIds = remember(settings.ccShortcutsCsv) {
    settings.ccShortcutsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + slideInVertically { -it / 4 },
    exit = fadeOut() + slideOutVertically { -it / 4 }
  ) {
    Box(
      contentAlignment = Alignment.TopCenter,
      modifier = Modifier
        .fillMaxSize()
        .background(palette.scrim)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss
        )
        .windowInsetsPadding(WindowInsets.systemBars)
        .padding(16.dp)
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 560.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
          ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Header
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column {
            Text(
              text = "AETHER CONTROL",
              style = MaterialTheme.typography.labelMedium.copy(fontFamily = AetherFonts.JetBrainsMono),
              color = palette.accent
            )
            Text(
              text = "System & Quick Toggles",
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary
            )
          }
          Row {
            IconButton(
              onClick = onOpenStudio,
              modifier = Modifier.testTag("cc_studio_btn")
            ) {
              Icon(Icons.Rounded.Palette, contentDescription = "Personalization Studio", tint = palette.textPrimary)
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("cc_settings_btn")
            ) {
              Icon(Icons.Rounded.Settings, contentDescription = "Aether Settings", tint = palette.textPrimary)
            }
            IconButton(
              onClick = onDismiss,
              modifier = Modifier.testTag("cc_close_btn")
            ) {
              Icon(Icons.Rounded.Close, contentDescription = "Close Control Center", tint = palette.textPrimary)
            }
          }
        }

        // Connectivity & Quick Toggles Grid
        GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 3,
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp)
          ) {
            if ("wifi" in enabledIds) {
              ControlTile(
                title = "Wi-Fi",
                subtitle = if (snapshot.isWifiEnabled) "Connected" else "Open Panel",
                icon = Icons.Rounded.Wifi,
                active = snapshot.isWifiEnabled,
                onClick = {
                  systemHelper.openWifiPanel()
                  onRefreshSnapshot()
                },
                modifier = Modifier.weight(1f)
              )
            }
            if ("bluetooth" in enabledIds) {
              ControlTile(
                title = "Bluetooth",
                subtitle = if (snapshot.isBluetoothEnabled) "Enabled" else "Settings",
                icon = Icons.Rounded.Bluetooth,
                active = snapshot.isBluetoothEnabled,
                onClick = {
                  systemHelper.openBluetoothSettings()
                  onRefreshSnapshot()
                },
                modifier = Modifier.weight(1f)
              )
            }
            if ("flashlight" in enabledIds) {
              ControlTile(
                title = "Flashlight",
                subtitle = if (torchEnabled) "On" else "Off",
                icon = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                active = torchEnabled,
                onClick = {
                  val ok = systemHelper.toggleFlashlight(!torchEnabled)
                  if (!ok) onNotify("Flashlight hardware unavailable on this device")
                },
                modifier = Modifier.weight(1f)
              )
            }
            if ("airplane" in enabledIds) {
              ControlTile(
                title = "Airplane",
                subtitle = if (snapshot.isAirplaneModeOn) "On" else "Settings",
                icon = Icons.Rounded.AirplanemodeActive,
                active = snapshot.isAirplaneModeOn,
                onClick = { systemHelper.openAirplaneModeSettings() },
                modifier = Modifier.weight(1f)
              )
            }
            if ("sound" in enabledIds) {
              ControlTile(
                title = "Sound",
                subtitle = snapshot.ringerModeLabel,
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                active = snapshot.ringerModeLabel == "Normal",
                onClick = { systemHelper.openSoundPanel() },
                modifier = Modifier.weight(1f)
              )
            }
            if ("darkmode" in enabledIds) {
              val isDark = settings.colorMode == ColorAppearanceMode.DARK ||
                (settings.colorMode == ColorAppearanceMode.AUTO && snapshot.isNightModeOn)
              ControlTile(
                title = "Dark Mode",
                subtitle = if (isDark) "Dark Glass" else "Light Glass",
                icon = Icons.Rounded.DarkMode,
                active = isDark,
                onClick = onToggleDarkMode,
                modifier = Modifier.weight(1f)
              )
            }
          }
        }

        // Brightness Control Card
        if ("brightness" in enabledIds) {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Brightness6, contentDescription = "Brightness", tint = palette.accent)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Display Brightness", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                if (!snapshot.canWriteSettings) {
                  TextButton(onClick = { systemHelper.openWriteSettingsPermission() }) {
                    Text("Grant Access", color = palette.accent)
                  }
                } else {
                  Text(
                    "${(sliderBrightness * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = AetherFonts.JetBrainsMono),
                    color = palette.accent
                  )
                }
              }
              Slider(
                value = sliderBrightness,
                onValueChange = { v ->
                  sliderBrightness = v
                  if (snapshot.canWriteSettings) {
                    systemHelper.setSystemBrightness(v)
                  }
                },
                colors = SliderDefaults.colors(
                  thumbColor = palette.accent,
                  activeTrackColor = palette.accent
                ),
                modifier = Modifier.testTag("cc_brightness_slider")
              )
              if (!snapshot.canWriteSettings) {
                Text(
                  text = "Android requires Modify System Settings permission to adjust system brightness directly.",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textSecondary
                )
              }
            }
          }
        }

        // Battery Telemetry Card
        if (settings.ccShowBatteryTelemetry) {
          GlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { systemHelper.openBatterySettings() }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                  contentDescription = "Battery Status",
                  tint = palette.accent,
                  modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "${battery.levelPercent}% • ${battery.statusLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                  )
                  Text(
                    text = "Health: ${battery.healthLabel} • ${"%.1f".format(battery.temperatureC)}°C • ${"%.2f".format(battery.voltageV)}V",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                  )
                }
              }
              Text("Details", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            }
          }
        }

        // System Shortcuts Row
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          if ("display" in enabledIds) {
            GlassCard(
              modifier = Modifier
                .weight(1f)
                .clickable { systemHelper.openDisplaySettings() }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
              ) {
                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Display Settings", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
              }
            }
          }
          if ("settings" in enabledIds) {
            GlassCard(
              modifier = Modifier
                .weight(1f)
                .clickable { systemHelper.openDeviceSettings() }
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
              ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Device Settings", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ControlTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = LocalAetherPalette.current
  val containerBg = if (active) palette.accent.copy(alpha = 0.22f) else palette.glassBase
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(containerBg)
      .clickable(onClick = onClick)
      .padding(12.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .background(if (active) palette.accent else palette.textSecondary.copy(alpha = 0.18f))
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (active) MaterialTheme.colorScheme.onPrimary else palette.textPrimary,
        modifier = Modifier.size(18.dp)
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
  }
}
