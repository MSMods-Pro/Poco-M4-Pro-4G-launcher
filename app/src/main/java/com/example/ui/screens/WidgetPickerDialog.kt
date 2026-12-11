package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.HomeItemType
import com.example.data.weather.GeocodingCityDto
import com.example.system.SystemControlHelper
import com.example.system.WidgetHostManager
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAetherPalette

@Composable
fun WidgetPickerScreen(
  widgetHostManager: WidgetHostManager,
  onAddBuiltInWidget: (HomeItemType) -> Unit,
  onSelectNativeWidget: (AppWidgetProviderInfo) -> Unit,
  onClose: () -> Unit
) {
  val context = LocalContext.current
  val palette = LocalAetherPalette.current
  var filter by remember { mutableStateOf("") }
  val providers = remember { widgetHostManager.getInstalledProviders() }
  val filteredProviders = remember(filter, providers) {
    val q = filter.trim().lowercase()
    if (q.isEmpty()) providers
    else providers.filter {
      it.loadLabel(context.packageManager).lowercase().contains(q) ||
        it.provider.packageName.lowercase().contains(q)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.scrim)
      .windowInsetsPadding(WindowInsets.systemBars)
      .padding(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text("Add Glass or Native Widget", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        IconButton(onClick = onClose) {
          Icon(Icons.Rounded.Close, contentDescription = "Close Widget Picker", tint = palette.textPrimary)
        }
      }

      OutlinedTextField(
        value = filter,
        onValueChange = { filter = it },
        placeholder = { Text("Filter widgets…") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent) },
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
      )

      LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
          Text("AETHER GLASS WIDGETS", style = MaterialTheme.typography.labelMedium, color = palette.accent)
        }
        item {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            BuiltInWidgetOption("Clock", Icons.Rounded.AccessTime, { onAddBuiltInWidget(HomeItemType.BUILT_IN_CLOCK) }, Modifier.weight(1f))
            BuiltInWidgetOption("Weather", Icons.Rounded.WbSunny, { onAddBuiltInWidget(HomeItemType.BUILT_IN_WEATHER) }, Modifier.weight(1f))
            BuiltInWidgetOption("Battery", Icons.Rounded.BatteryChargingFull, { onAddBuiltInWidget(HomeItemType.BUILT_IN_BATTERY) }, Modifier.weight(1f))
          }
        }
        item {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            "ANDROID SYSTEM & APP WIDGETS (${filteredProviders.size})",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accent
          )
        }
        items(filteredProviders, key = { it.provider.flattenToString() }) { info ->
          val label = remember(info) { info.loadLabel(context.packageManager) }
          GlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectNativeWidget(info) }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
            ) {
              Icon(Icons.Rounded.Widgets, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text(
                  text = "${info.provider.packageName} • ${info.minWidth}x${info.minHeight}dp",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textSecondary
                )
              }
              Text("Add", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BuiltInWidgetOption(
  title: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = LocalAetherPalette.current
  GlassCard(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp)
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp, horizontal = 8.dp)
    ) {
      Icon(icon, contentDescription = title, tint = palette.accent)
      Spacer(modifier = Modifier.height(6.dp))
      Text(title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
    }
  }
}

@Composable
fun WeatherCityPickerScreen(
  currentCity: String,
  results: List<GeocodingCityDto>,
  systemHelper: SystemControlHelper,
  onSearch: (String) -> Unit,
  onSelectCity: (GeocodingCityDto) -> Unit,
  onUseLocation: () -> Unit,
  onClose: () -> Unit
) {
  val palette = LocalAetherPalette.current
  var query by remember { mutableStateOf("") }
  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) onUseLocation()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.scrim)
      .windowInsetsPadding(WindowInsets.systemBars)
      .padding(16.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
      ) {
        Column {
          Text("Weather Location", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
          Text("Current: $currentCity", style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
        IconButton(onClick = onClose) {
          Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textPrimary)
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
          value = query,
          onValueChange = {
            query = it
            onSearch(it)
          },
          placeholder = { Text("Search city (e.g. Tokyo, London)…") },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("weather_city_input")
        )
        Button(onClick = {
          if (systemHelper.hasLocationPermission()) onUseLocation()
          else locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }) {
          Icon(Icons.Rounded.MyLocation, contentDescription = "Use coarse location")
        }
      }

      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(results) { city ->
          GlassCard(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectCity(city) }
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(city.name, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
              Text(
                listOfNotNull(city.admin1, city.country).joinToString(", "),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
              )
            }
          }
        }
      }
    }
  }
}
