package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.db.HomeItemEntity
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.LauncherSettings
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAetherPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceOverviewOverlay(
  visible: Boolean,
  settings: LauncherSettings,
  currentPage: Int,
  homeItems: List<HomeItemEntity>,
  onSelectPage: (Int) -> Unit,
  onChangePageCount: (Int) -> Unit,
  onSelectExperienceMode: (ExperienceMode) -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalAetherPalette.current
  AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(palette.scrim)
        .windowInsetsPadding(WindowInsets.systemBars)
        .padding(16.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column {
            Text("Workspace Overview", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            Text("${settings.homePageCount} Home Pages • Pinch or tap to jump", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Close Overview", tint = palette.textPrimary)
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          items(settings.homePageCount) { page ->
            val count = homeItems.count { !it.isDock && it.pageIndex == page }
            val isCurrent = page == currentPage
            GlassCard(
              elevated = isCurrent,
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                .width(150.dp)
                .height(230.dp)
                .then(
                  if (isCurrent) Modifier.border(2.dp, palette.accent, RoundedCornerShape(24.dp))
                  else Modifier
                )
                .clickable {
                  onSelectPage(page)
                  onDismiss()
                }
            ) {
              Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                  .fillMaxSize()
                  .padding(14.dp)
              ) {
                Text("Page ${page + 1}", style = MaterialTheme.typography.titleMedium, color = palette.accent)
                Text("$count items", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Text(
                  if (isCurrent) "Active" else "Tap to Open",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.textPrimary
                )
              }
            }
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          GlassCard(
            modifier = Modifier.clickable {
              if (settings.homePageCount > 1) onChangePageCount(settings.homePageCount - 1)
            }
          ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
              Icon(Icons.Rounded.Remove, contentDescription = "Remove Page", tint = palette.textPrimary)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Remove Page", color = palette.textPrimary)
            }
          }
          GlassCard(
            modifier = Modifier.clickable {
              if (settings.homePageCount < 5) onChangePageCount(settings.homePageCount + 1)
            }
          ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
              Icon(Icons.Rounded.Add, contentDescription = "Add Page", tint = palette.accent)
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Page", color = palette.accent)
            }
          }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text("Experience Mode", style = MaterialTheme.typography.labelMedium, color = palette.accent)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ExperienceMode.entries.forEach { mode ->
                FilterChip(
                  selected = settings.experienceMode == mode,
                  onClick = { onSelectExperienceMode(mode) },
                  label = { Text(mode.displayName) }
                )
              }
            }
          }
        }
      }
    }
  }
}
