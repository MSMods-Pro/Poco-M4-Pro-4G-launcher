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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ColorAppearanceMode
import com.example.data.preferences.LauncherSettings
import com.example.system.BatteryTelemetry
import com.example.system.SystemControlHelper
import com.example.system.SystemStatusSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.theme.AetherFonts
import com.example.ui.theme.LocalAetherPalette

private data class CcTileSpec(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val active: Boolean,
  val onClick: () -> Unit
)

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
  var sliderMediaVolume by remember(snapshot.mediaVolume01) { mutableFloatStateOf(snapshot.mediaVolume01) }
  val enabledIds = remember(settings.ccShortcutsCsv) {
    settings.ccShortcutsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
  }

  val tileSpecs = remember(enabledIds, snapshot, torchEnabled, settings.colorMode) {
    buildList {
      if ("wifi" in enabledIds) {
        add(
          CcTileSpec(
            title = "Wi-Fi",
            subtitle = if (snapshot.isWifiEnabled) "Connected" else "Open Panel",
            icon = Icons.Rounded.Wifi,
            active = snapshot.isWifiEnabled,
            onClick = {
              systemHelper.openWifiPanel()
              onRefreshSnapshot()
            }
          )
        )
      }
      if ("bluetooth" in enabledIds) {
        add(
          CcTileSpec(
            title = "Bluetooth",
            subtitle = if (snapshot.isBluetoothEnabled) "Enabled" else "Settings",
            icon = Icons.Rounded.Bluetooth,
            active = snapshot.isBluetoothEnabled,
            onClick = {
              systemHelper.openBluetoothSettings()
              onRefreshSnapshot()
            }
          )
        )
      }
      if ("flashlight" in enabledIds) {
        add(
          CcTileSpec(
            title = "Flashlight",
            subtitle = if (torchEnabled) "On" else "Off",
            icon = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
            active = torchEnabled,
            onClick = {
              val ok = systemHelper.toggleFlashlight(!torchEnabled)
              if (!ok) onNotify("Flashlight hardware unavailable on this device")
            }
          )
        )
      }
      if ("airplane" in enabledIds) {
        add(
          CcTileSpec(
            title = "Airplane",
            subtitle = if (snapshot.isAirplaneModeOn) "On" else "Settings",
            icon = Icons.Rounded.AirplanemodeActive,
            active = snapshot.isAirplaneModeOn,
            onClick = { systemHelper.openAirplaneModeSettings() }
          )
        )
      }
      if ("sound" in enabledIds) {
        add(
          CcTileSpec(
            title = "Sound",
            subtitle = snapshot.ringerModeLabel,
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            active = snapshot.ringerModeLabel == "Normal",
            onClick = { systemHelper.openSoundPanel() }
          )
        )
      }
      if ("darkmode" in enabledIds) {
        val isDark = settings.colorMode == ColorAppearanceMode.DARK ||
          (settings.colorMode == ColorAppearanceMode.AUTO && snapshot.isNightModeOn)
        add(
          CcTileSpec(
            title = "Dark Mode",
            subtitle = if (isDark) "Dark Glass" else "Light Glass",
            icon = Icons.Rounded.DarkMode,
            active = isDark,
            onClick = onToggleDarkMode
          )
        )
      }
    }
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
              text = "Control Center",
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

        // Uniform 3-Column Connectivity & Quick Toggles Grid
        if (tileSpecs.isNotEmpty()) {
          GlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
            ) {
              tileSpecs.chunked(3).forEach { rowTiles ->
                Row(
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  rowTiles.forEach { tile ->
                    ControlTile(
                      title = tile.title,
                      subtitle = tile.subtitle,
                      icon = tile.icon,
                      active = tile.active,
                      onClick = tile.onClick,
                      modifier = Modifier.weight(1f)
                    )
                  }
                  repeat(3 - rowTiles.size) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }
          }
        }

        // Brightness Control Card (Compact uniform height)
        if ("brightness" in enabledIds) {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.Brightness6, contentDescription = "Brightness", tint = palette.accent, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Display Brightness", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                if (!snapshot.canWriteSettings) {
                  TextButton(onClick = { systemHelper.openWriteSettingsPermission() }) {
                    Text("Grant", color = palette.accent)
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
            }
          }
        }

        // Media Volume Slider Card (Matches Brightness height)
        if ("sound" in enabledIds) {
          GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Media Volume", tint = palette.accent, modifier = Modifier.size(20.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Media Volume", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                }
                Text(
                  "${(sliderMediaVolume * 100).toInt()}%",
                  style = MaterialTheme.typography.labelMedium.copy(fontFamily = AetherFonts.JetBrainsMono),
                  color = palette.accent
                )
              }
              Slider(
                value = sliderMediaVolume,
                onValueChange = { v ->
                  sliderMediaVolume = v
                  systemHelper.setMediaVolume(v)
                },
                colors = SliderDefaults.colors(
                  thumbColor = palette.accent,
                  activeTrackColor = palette.accent
                ),
                modifier = Modifier.testTag("cc_volume_slider")
              )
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
                .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                  imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                  contentDescription = "Battery Status",
                  tint = palette.accent,
                  modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                  Text(
                    text = "${battery.levelPercent}% • ${battery.statusLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${battery.healthLabel} • ${"%.1f".format(battery.temperatureC)}°C • ${"%.2f".format(battery.voltageV)}V",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text("Details", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            }
          }
        }

        // System Shortcuts Row (Equal 50dp height cards)
        if ("display" in enabledIds || "settings" in enabledIds) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            if ("display" in enabledIds) {
              GlassCard(
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .clickable { systemHelper.openDisplaySettings() }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                ) {
                  Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Display", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
                }
              }
            }
            if ("settings" in enabledIds) {
              GlassCard(
                modifier = Modifier
                  .weight(1f)
                  .height(50.dp)
                  .clickable { systemHelper.openDeviceSettings() }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp)
                ) {
                  Icon(Icons.Rounded.Tune, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("Device Settings", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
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
    verticalArrangement = Arrangement.SpaceBetween,
    modifier = modifier
      .height(84.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(containerBg)
      .clickable(onClick = onClick)
      .padding(11.dp)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(32.dp)
        .clip(CircleShape)
        .background(if (active) palette.accent else palette.textSecondary.copy(alpha = 0.18f))
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = if (active) MaterialTheme.colorScheme.onPrimary else palette.textPrimary,
        modifier = Modifier.size(17.dp)
      )
    }
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = palette.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = palette.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
