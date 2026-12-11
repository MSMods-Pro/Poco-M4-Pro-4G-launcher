package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.db.AppMetaEntity
import com.example.data.db.SearchHistoryEntity
import com.example.data.preferences.LauncherSettings
import com.example.system.AppRepository
import com.example.system.ContactResult
import com.example.system.InstalledApp
import com.example.system.SystemControlHelper
import com.example.ui.components.AppIconItem
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAetherPalette

private data class LauncherSettingShortcut(
  val title: String,
  val keywords: String,
  val onClickAction: () -> Unit
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSearchOverlay(
  visible: Boolean,
  settings: LauncherSettings,
  installedApps: List<InstalledApp>,
  appMetaMap: Map<String, AppMetaEntity>,
  searchHistory: List<SearchHistoryEntity>,
  contactResults: List<ContactResult>,
  appRepository: AppRepository,
  systemHelper: SystemControlHelper,
  onQueryChangeForContacts: (String) -> Unit,
  onRecordQuery: (String) -> Unit,
  onClearHistory: () -> Unit,
  onEnableContactsSearch: () -> Unit,
  onLaunchApp: (InstalledApp) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenStudio: () -> Unit,
  onOpenControlCenter: () -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalAetherPalette.current
  var query by remember { mutableStateOf("") }
  val hasContactsPerm = systemHelper.hasContactsPermission()

  val contactsPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      onEnableContactsSearch()
      if (query.isNotBlank()) onQueryChangeForContacts(query)
    }
  }

  LaunchedEffect(query, settings.searchIncludeContacts) {
    if (settings.searchIncludeContacts && query.isNotBlank()) {
      onQueryChangeForContacts(query)
    }
  }

  val settingShortcuts = remember(onOpenSettings, onOpenStudio, onOpenControlCenter) {
    listOf(
      LauncherSettingShortcut("Personalization Studio", "theme glass blur wallpaper font icon", onOpenStudio),
      LauncherSettingShortcut("Aether Glass Settings", "settings gestures layout performance backup", onOpenSettings),
      LauncherSettingShortcut("Control Center", "wifi bluetooth flashlight brightness battery", onOpenControlCenter)
    )
  }

  val filteredApps = remember(query, installedApps, appMetaMap) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) {
      emptyList()
    } else {
      installedApps.filter { app ->
        val meta = appMetaMap[app.packageName]
        val label = meta?.customLabel ?: app.defaultLabel
        (meta?.isHidden != true) &&
          (label.lowercase().contains(q) || app.packageName.lowercase().contains(q))
      }.take(20)
    }
  }

  val recentApps = remember(installedApps, appMetaMap) {
    installedApps
      .filter { (appMetaMap[it.packageName]?.lastLaunchedMs ?: 0L) > 0L }
      .sortedByDescending { appMetaMap[it.packageName]?.lastLaunchedMs ?: 0L }
      .take(4)
  }

  val frequentApps = remember(installedApps, appMetaMap) {
    installedApps
      .sortedByDescending {
        (appMetaMap[it.packageName]?.launchCount ?: 0) * 10 + it.systemUsageCount
      }
      .take(4)
  }

  val filteredSettings = remember(query, settingShortcuts) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) emptyList()
    else settingShortcuts.filter { it.title.lowercase().contains(q) || it.keywords.contains(q) }
  }

  AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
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
          .widthIn(max = 580.dp)
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
          ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        GlassCard(
          elevated = true,
          shape = RoundedCornerShape(if (settings.searchPillRounded) 28.dp else 14.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            OutlinedTextField(
              value = query,
              onValueChange = { query = it },
              placeholder = { Text("Search apps, contacts, settings…", color = palette.textSecondary) },
              leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent) },
              trailingIcon = {
                IconButton(
                  onClick = {
                    if (query.isNotEmpty()) query = "" else onDismiss()
                  },
                  modifier = Modifier.testTag("search_clear_or_close")
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear or close", tint = palette.textSecondary)
                }
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
              keyboardActions = KeyboardActions(
                onSearch = {
                  onRecordQuery(query)
                  filteredApps.firstOrNull()?.let { onLaunchApp(it) }
                }
              ),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent.copy(alpha = 0.0f),
                unfocusedBorderColor = palette.accent.copy(alpha = 0.0f),
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("quick_search_input")
            )
          }
        }

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          if (query.isBlank()) {
            if (settings.searchShowHistory && searchHistory.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Recent Searches", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                      }
                      TextButton(onClick = onClearHistory) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear", color = palette.accent)
                      }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      searchHistory.forEach { entry ->
                        AssistChip(
                          onClick = { query = entry.query },
                          label = { Text(entry.query) }
                        )
                      }
                    }
                  }
                }
              }
            }

            if (frequentApps.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text("Frequently Used", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      frequentApps.forEach { app ->
                        val label = appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel
                        AppIconItem(
                          packageName = app.packageName,
                          activityName = app.activityName,
                          label = label,
                          appRepository = appRepository,
                          showLabel = true,
                          iconSizeDp = 48.dp,
                          onClick = { onLaunchApp(app) },
                          modifier = Modifier.weight(1f)
                        )
                      }
                    }
                  }
                }
              }
            }

            if (recentApps.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text("Recently Opened", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth()
                    ) {
                      recentApps.forEach { app ->
                        val label = appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel
                        AppIconItem(
                          packageName = app.packageName,
                          activityName = app.activityName,
                          label = label,
                          appRepository = appRepository,
                          showLabel = true,
                          iconSizeDp = 48.dp,
                          onClick = { onLaunchApp(app) },
                          modifier = Modifier.weight(1f)
                        )
                      }
                    }
                  }
                }
              }
            }

            if (!hasContactsPerm || !settings.searchIncludeContacts) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 16.dp, vertical = 12.dp)
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                      Icon(Icons.Rounded.Contacts, contentDescription = null, tint = palette.accent)
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text("Search Contacts", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("Optional permission to find contacts quickly", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                      }
                    }
                    TextButton(onClick = {
                      if (hasContactsPerm) {
                        onEnableContactsSearch()
                      } else {
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                      }
                    }) {
                      Text("Enable", color = palette.accent)
                    }
                  }
                }
              }
            }
          } else {
            if (filteredApps.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text("Applications", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                      filteredApps.forEach { app ->
                        val label = appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel
                        AppIconItem(
                          packageName = app.packageName,
                          activityName = app.activityName,
                          label = label,
                          appRepository = appRepository,
                          showLabel = true,
                          iconSizeDp = 48.dp,
                          onClick = {
                            onRecordQuery(query)
                            onLaunchApp(app)
                          }
                        )
                      }
                    }
                  }
                }
              }
            }

            if (contactResults.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text("Contacts", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    contactResults.forEach { contact ->
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                          .fillMaxWidth()
                          .clickable {
                            onRecordQuery(query)
                            systemHelper.dialContact(contact.phoneNumber)
                          }
                          .padding(vertical = 8.dp)
                      ) {
                        Column {
                          Text(contact.displayName, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                          contact.phoneNumber?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                          }
                        }
                        Icon(Icons.Rounded.Call, contentDescription = "Dial contact", tint = palette.accent)
                      }
                    }
                  }
                }
              }
            }

            if (filteredSettings.isNotEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text("Launcher Controls", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    Spacer(modifier = Modifier.height(6.dp))
                    filteredSettings.forEach { shortcut ->
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                          .fillMaxWidth()
                          .clickable {
                            onRecordQuery(query)
                            shortcut.onClickAction()
                          }
                          .padding(vertical = 8.dp)
                      ) {
                        Icon(
                          imageVector = when {
                            shortcut.title.contains("Studio") -> Icons.Rounded.Palette
                            shortcut.title.contains("Control") -> Icons.Rounded.Tune
                            else -> Icons.Rounded.Settings
                          },
                          contentDescription = null,
                          tint = palette.accent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(shortcut.title, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary)
                      }
                    }
                  }
                }
              }
            }

            if (filteredApps.isEmpty() && contactResults.isEmpty() && filteredSettings.isEmpty()) {
              item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(24.dp)
                  ) {
                    Text("No matching apps, contacts, or launcher settings", color = palette.textSecondary)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
