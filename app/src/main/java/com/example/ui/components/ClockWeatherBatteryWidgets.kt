package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.ClockStyleOption
import com.example.data.weather.WeatherState
import com.example.system.BatteryTelemetry
import com.example.ui.theme.AetherFonts
import com.example.ui.theme.LocalAetherPalette
import com.example.ui.theme.LocalAetherSettings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AetherClockWidget(
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val settings = LocalAetherSettings.current
  val palette = LocalAetherPalette.current
  var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

  LaunchedEffect(settings.showClockSeconds) {
    val interval = if (settings.showClockSeconds) 1_000L else 15_000L
    while (true) {
      nowMs = System.currentTimeMillis()
      delay(interval)
    }
  }

  val pattern = when {
    settings.use24HourClock && settings.showClockSeconds -> "HH:mm:ss"
    settings.use24HourClock -> "HH:mm"
    settings.showClockSeconds -> "h:mm:ss"
    else -> "h:mm"
  }
  val timeStr = remember(nowMs, pattern) {
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMs))
  }
  val amPm = remember(nowMs, settings.use24HourClock) {
    if (settings.use24HourClock) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(nowMs))
  }
  val dateStr = remember(nowMs) {
    SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(nowMs))
  }
  val clockFont = AetherFonts.forClock(settings.clockStyle, settings.fontOption)

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = RoundedCornerShape(24.dp)
  ) {
    when (settings.clockStyle) {
      ClockStyleOption.MONO_TELEMETRY -> {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
          Text(
            text = "SYS // LOCAL TIME",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = AetherFonts.JetBrainsMono),
            color = palette.accent
          )
          Spacer(modifier = Modifier.height(2.dp))
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = timeStr,
              fontFamily = clockFont,
              fontSize = 36.sp,
              fontWeight = FontWeight.Bold,
              color = palette.textPrimary
            )
            if (amPm.isNotEmpty()) {
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = amPm,
                fontFamily = clockFont,
                fontSize = 13.sp,
                color = palette.accent,
                modifier = Modifier.padding(bottom = 5.dp)
              )
            }
          }
          Text(
            text = dateStr.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = AetherFonts.JetBrainsMono),
            color = palette.textSecondary
          )
        }
      }
      ClockStyleOption.EDITORIAL_LARGE -> {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp, horizontal = 16.dp)
        ) {
          Text(
            text = timeStr,
            fontFamily = clockFont,
            fontSize = 46.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.2).sp,
            color = palette.textPrimary
          )
          Text(
            text = dateStr,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textSecondary
          )
        }
      }
      ClockStyleOption.MINIMAL_DIGITAL -> {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
          Column {
            Text(
              text = timeStr,
              fontFamily = clockFont,
              fontSize = 36.sp,
              fontWeight = FontWeight.Medium,
              color = palette.textPrimary
            )
            Text(
              text = dateStr,
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary
            )
          }
          if (amPm.isNotEmpty()) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accent.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
              Text(
                text = amPm,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
              )
            }
          }
        }
      }
      ClockStyleOption.FUTURISTIC_DUAL -> {
        val hourOfDay = remember(nowMs) {
          Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.HOUR_OF_DAY)
        }
        val greeting = when (hourOfDay) {
          in 5..11 -> "GOOD MORNING"
          in 12..16 -> "GOOD AFTERNOON"
          in 17..21 -> "GOOD EVENING"
          else -> "NIGHT MODE"
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
          Column {
            Text(
              text = greeting,
              style = MaterialTheme.typography.labelSmall.copy(fontFamily = AetherFonts.JetBrainsMono),
              color = palette.accent
            )
            Row(verticalAlignment = Alignment.Bottom) {
              Text(
                text = timeStr,
                fontFamily = clockFont,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp,
                color = palette.textPrimary
              )
              if (amPm.isNotEmpty()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = amPm,
                  style = MaterialTheme.typography.labelMedium,
                  color = palette.accent,
                  modifier = Modifier.padding(bottom = 7.dp)
                )
              }
            }
            Text(
              text = dateStr,
              style = MaterialTheme.typography.bodyMedium,
              color = palette.textSecondary
            )
          }
          Box(
            modifier = Modifier
              .size(width = 4.dp, height = 50.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(
                Brush.verticalGradient(listOf(palette.gradientStart, palette.gradientEnd))
              )
          )
        }
      }
    }
  }
}

@Composable
fun AetherWeatherWidget(
  weather: WeatherState,
  onRefresh: () -> Unit,
  onOpenCityPicker: () -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = LocalAetherPalette.current
  val unitSymbol = if (weather.isCelsius) "°C" else "°F"
  val icon = when (weather.weatherCode) {
    0, 1 -> Icons.Rounded.WbSunny
    45, 48, 2, 3 -> Icons.Rounded.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
  }

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenCityPicker),
    shape = RoundedCornerShape(22.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent.copy(alpha = 0.16f))
        ) {
          Icon(
            imageVector = icon,
            contentDescription = weather.conditionLabel,
            tint = palette.accent,
            modifier = Modifier.size(22.dp)
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
          Row(verticalAlignment = Alignment.Bottom) {
            Text(
              text = weather.temperature?.let { "${it.roundToInt()}$unitSymbol" } ?: "--$unitSymbol",
              style = MaterialTheme.typography.titleLarge,
              color = palette.textPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = weather.conditionLabel,
              style = MaterialTheme.typography.bodyMedium,
              color = palette.accent,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            text = buildString {
              append(weather.cityName)
              weather.feelsLike?.let { append(" • Feels ${it.roundToInt()}$unitSymbol") }
              weather.humidity?.let { append(" • $it%") }
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      IconButton(onClick = onRefresh, modifier = Modifier.size(40.dp)) {
        if (weather.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = palette.accent
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = "Refresh weather",
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
          )
        }
      }
    }
  }
}

@Composable
fun AetherBatteryWidget(
  telemetry: BatteryTelemetry,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = LocalAetherPalette.current
  val barFraction = (telemetry.levelPercent / 100f).coerceIn(0.04f, 1f)

  GlassCard(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(22.dp)
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
            contentDescription = "Battery",
            tint = palette.accent,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${telemetry.levelPercent}% • ${telemetry.statusLabel}",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
          )
        }
        Text(
          text = "${"%.1f".format(telemetry.temperatureC)}°C • ${"%.2f".format(telemetry.voltageV)}V",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = AetherFonts.JetBrainsMono),
          color = palette.textSecondary
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp))
          .background(palette.textSecondary.copy(alpha = 0.2f))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(barFraction)
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
              Brush.horizontalGradient(listOf(palette.gradientStart, palette.gradientEnd))
            )
        )
      }
    }
  }
}
