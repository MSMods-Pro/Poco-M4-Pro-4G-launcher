package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.system.WidgetHostManager
import com.example.ui.theme.LocalAetherPalette

@Composable
fun NativeWidgetHostCard(
  appWidgetId: Int,
  providerComponent: String?,
  widgetHostManager: WidgetHostManager,
  onRemoveWidget: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val palette = LocalAetherPalette.current
  val providerInfo = remember(appWidgetId) {
    if (appWidgetId != -1) widgetHostManager.getProviderInfo(appWidgetId) else null
  }

  GlassCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp)
  ) {
    if (appWidgetId != -1 && providerInfo != null) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .padding(6.dp)
      ) {
        val widthDp = maxWidth.value.toInt().coerceAtLeast(120)
        val heightDp = maxHeight.value.toInt().coerceAtLeast(80)
        AndroidView(
          factory = {
            widgetHostManager.createHostView(appWidgetId, providerInfo).apply {
              widgetHostManager.updateWidgetSize(this, widthDp, heightDp)
            }
          },
          update = { view ->
            widgetHostManager.updateWidgetSize(view, widthDp, heightDp)
          },
          modifier = Modifier.fillMaxSize()
        )
      }
    } else {
      Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Rounded.Widgets,
            contentDescription = null,
            tint = palette.accent
          )
          Spacer(modifier = Modifier.padding(horizontal = 4.dp))
          Text(
            text = providerComponent?.substringAfterLast("/") ?: "Widget needs rebinding",
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Restored widgets must be re-added from Widget Picker on this device.",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.textSecondary
        )
        TextButton(onClick = onRemoveWidget) {
          Text("Remove Slot", color = palette.accent)
        }
      }
    }
  }
}
