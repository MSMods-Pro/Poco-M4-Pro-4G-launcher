package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.AppMetaEntity
import com.example.data.db.FolderEntity
import com.example.data.preferences.DrawerSortOrder
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.LauncherSettings
import com.example.system.AppRepository
import com.example.system.InstalledApp
import com.example.ui.components.AppIconItem
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAetherPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppDrawerScreen(
  visible: Boolean,
  settings: LauncherSettings,
  installedApps: List<InstalledApp>,
  appMetaMap: Map<String, AppMetaEntity>,
  categories: List<String>,
  drawerFolders: List<FolderEntity>,
  appRepository: AppRepository,
  onLaunchApp: (InstalledApp) -> Unit,
  onPinToHome: (InstalledApp, Boolean) -> Unit,
  onUpdateAppMeta: (String, (AppMetaEntity) -> AppMetaEntity) -> Unit,
  onCreateDrawerFolder: (String, List<String>) -> Unit,
  onDeleteFolder: (FolderEntity) -> Unit,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit
) {
  val palette = LocalAetherPalette.current
  val scope = rememberCoroutineScope()
  val gridState = rememberLazyGridState()

  var searchQuery by remember { mutableStateOf("") }
  var selectedTab by remember { mutableStateOf("All") }
  var selectedAppForSheet by remember { mutableStateOf<InstalledApp?>(null) }
  var appToEdit by remember { mutableStateOf<InstalledApp?>(null) }
  var appToHideConfirm by remember { mutableStateOf<InstalledApp?>(null) }
  var appToUninstallConfirm by remember { mutableStateOf<InstalledApp?>(null) }
  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var openedDrawerFolder by remember { mutableStateOf<FolderEntity?>(null) }
  var activeScrubLetter by remember { mutableStateOf<Char?>(null) }

  val tabs = remember(categories, settings.showHiddenAppsInDrawer) {
    buildList {
      add("All")
      add("Favorites")
      add("Frequent")
      add("Recent")
      addAll(categories)
      add("Hidden")
    }
  }

  val displayedApps = remember(installedApps, appMetaMap, searchQuery, selectedTab, settings.drawerSortOrder, settings.showHiddenAppsInDrawer) {
    val q = searchQuery.trim().lowercase()
    val base = installedApps.filter { app ->
      val meta = appMetaMap[app.packageName]
      val isHidden = meta?.isHidden == true
      val label = meta?.customLabel ?: app.defaultLabel
      val effectiveCat = meta?.customCategory ?: app.autoCategory

      val matchesTab = when (selectedTab) {
        "All" -> !isHidden || settings.showHiddenAppsInDrawer
        "Hidden" -> isHidden
        "Favorites" -> meta?.isFavorite == true && !isHidden
        "Frequent" -> !isHidden
        "Recent" -> !isHidden
        else -> effectiveCat == selectedTab && !isHidden
      }
      val matchesQuery = q.isEmpty() || label.lowercase().contains(q) || app.packageName.lowercase().contains(q)
      matchesTab && matchesQuery
    }

    when {
      selectedTab == "Frequent" || settings.drawerSortOrder == DrawerSortOrder.FREQUENT ->
        base.sortedByDescending { (appMetaMap[it.packageName]?.launchCount ?: 0) * 10 + it.systemUsageCount }
      selectedTab == "Recent" || settings.drawerSortOrder == DrawerSortOrder.RECENT ->
        base.sortedByDescending { it.firstInstallTimeMs }
      else -> base.sortedBy { (appMetaMap[it.packageName]?.customLabel ?: it.defaultLabel).lowercase() }
    }
  }

  val alphabetIndexMap = remember(displayedApps, appMetaMap) {
    val map = linkedMapOf<Char, Int>()
    displayedApps.forEachIndexed { idx, app ->
      val label = appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel
      val ch = label.firstOrNull()?.uppercaseChar() ?: '#'
      val letter = if (ch in 'A'..'Z') ch else '#'
      if (!map.containsKey(letter)) {
        map[letter] = idx
      }
    }
    map
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn() + slideInVertically { it / 5 },
    exit = fadeOut() + slideOutVertically { it / 5 }
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(palette.scrim)
        .windowInsetsPadding(WindowInsets.systemBars)
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = settings.screenMarginDp.dp)
      ) {
        // Top Drawer Bar (Crisp 48dp search pill + actions)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp)
        ) {
          GlassCard(
            elevated = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp)
            ) {
              Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.accent, modifier = Modifier.size(19.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                contentAlignment = Alignment.CenterStart,
                modifier = Modifier.weight(1f)
              ) {
                if (searchQuery.isEmpty()) {
                  Text(
                    text = "Search ${installedApps.size} apps…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                BasicTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                  cursorBrush = SolidColor(palette.accent),
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_search_input")
                )
              }
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.size(36.dp)
                ) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
          IconButton(
            onClick = { showCreateFolderDialog = true },
            modifier = Modifier
              .size(42.dp)
              .testTag("drawer_new_folder_btn")
          ) {
            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create Drawer Folder", tint = palette.textPrimary)
          }
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(42.dp)
          ) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary)
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(42.dp)
              .testTag("drawer_close_btn")
          ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close Drawer", tint = palette.textPrimary)
          }
        }

        // Category / Smart Organization Tabs
        if (settings.experienceMode != ExperienceMode.MINIMAL) {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 10.dp)
          ) {
            items(tabs) { tab ->
              val selected = selectedTab == tab
              FilterChip(
                selected = selected,
                onClick = { selectedTab = tab },
                label = { Text(tab) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = palette.accent.copy(alpha = 0.24f),
                  selectedLabelColor = palette.textPrimary
                )
              )
            }
          }
        }

        // Main App Grid + Optional Adaptive A-Z Scrubber
        val drawerIconDp = if (settings.drawerColumns >= 5) {
          settings.iconSizeDp.coerceAtMost(48).dp
        } else {
          settings.iconSizeDp.coerceIn(44, 56).dp
        }
        Row(modifier = Modifier.weight(1f)) {
          LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(settings.drawerColumns),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(settings.iconSpacingDp.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .weight(1f)
              .navigationBarsPadding()
              .testTag("app_drawer_grid")
          ) {
            if (selectedTab == "All" && searchQuery.isBlank() && drawerFolders.isNotEmpty()) {
              item(span = { GridItemSpan(settings.drawerColumns) }) {
                Column {
                  Text("Smart Folders", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                  Spacer(modifier = Modifier.height(6.dp))
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(drawerFolders, key = { it.id }) { folder ->
                      GlassCard(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                          .height(44.dp)
                          .clickable { openedDrawerFolder = folder }
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp)
                        ) {
                          Icon(Icons.Rounded.Folder, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                          Spacer(modifier = Modifier.width(8.dp))
                          Text(folder.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, maxLines = 1)
                        }
                      }
                    }
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                }
              }
            }

            if (displayedApps.isEmpty()) {
              item(span = { GridItemSpan(settings.drawerColumns) }) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
                  Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                  ) {
                    Text("No apps in this view", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      "Try clearing your filter or switching categories.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = palette.textSecondary
                    )
                  }
                }
              }
            } else {
              items(displayedApps, key = { it.componentKey }) { app ->
                val meta = appMetaMap[app.packageName]
                val label = meta?.customLabel ?: app.defaultLabel
                AppIconItem(
                  packageName = app.packageName,
                  activityName = app.activityName,
                  label = label,
                  appRepository = appRepository,
                  showLabel = settings.showDrawerLabels,
                  iconSizeDp = drawerIconDp,
                  onClick = { onLaunchApp(app) },
                  onLongClick = { selectedAppForSheet = app }
                )
              }
            }
          }

          // Fast A-Z Alphabet Rail (Height-adaptive so all letters always fit cleanly)
          if (settings.showAlphabetRail && alphabetIndexMap.isNotEmpty()) {
            BoxWithConstraints(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .fillMaxHeight()
                .width(24.dp)
                .padding(start = 2.dp, bottom = 16.dp)
            ) {
              val slotHeight = ((maxHeight - 16.dp) / alphabetIndexMap.size.coerceAtLeast(1)).coerceIn(13.dp, 22.dp)
              Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                alphabetIndexMap.entries.forEach { (letter, targetIndex) ->
                  val isSelected = activeScrubLetter == letter
                  Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                      .size(width = 20.dp, height = slotHeight)
                      .clip(CircleShape)
                      .background(if (isSelected) palette.accent.copy(alpha = 0.25f) else androidx.compose.ui.graphics.Color.Transparent)
                      .clickable {
                        activeScrubLetter = letter
                        scope.launch {
                          gridState.animateScrollToItem(targetIndex)
                          kotlinx.coroutines.delay(900L)
                          if (activeScrubLetter == letter) activeScrubLetter = null
                        }
                      }
                  ) {
                    Text(
                      text = letter.toString(),
                      style = MaterialTheme.typography.labelSmall,
                      color = palette.accent
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Floating Glass Letter Preview Bubble
      activeScrubLetter?.let { ch ->
        GlassCard(
          elevated = true,
          shape = CircleShape,
          modifier = Modifier
            .align(Alignment.Center)
            .size(72.dp)
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
              text = ch.toString(),
              style = MaterialTheme.typography.displayMedium,
              color = palette.accent
            )
          }
        }
      }
    }
  }

  // App Action Sheet
  selectedAppForSheet?.let { app ->
    val meta = appMetaMap[app.packageName]
    val displayLabel = meta?.customLabel ?: app.defaultLabel
    val isHidden = meta?.isHidden == true
    val isFav = meta?.isFavorite == true
    val shortcuts = remember(app.packageName) { appRepository.getAppShortcuts(app.packageName) }

    ModalBottomSheet(onDismissRequest = { selectedAppForSheet = null }) {
      Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp)
          .navigationBarsPadding()
      ) {
        Text(displayLabel, style = MaterialTheme.typography.titleLarge)
        Text("${meta?.customCategory ?: app.autoCategory} • ${app.packageName}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Spacer(modifier = Modifier.height(6.dp))

        if (shortcuts.isNotEmpty()) {
          Text("App Shortcuts", style = MaterialTheme.typography.labelMedium, color = palette.accent)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            shortcuts.forEach { sc ->
              FilterChip(
                selected = false,
                onClick = {
                  selectedAppForSheet = null
                  appRepository.launchAppShortcut(sc.packageName, sc.id)
                },
                label = { Text(sc.label) }
              )
            }
          }
        }

        DrawerSheetActionRow(Icons.Rounded.AddToHomeScreen, "Pin to Home Screen") {
          onPinToHome(app, false)
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(Icons.Rounded.Dock, "Pin to Dock") {
          onPinToHome(app, true)
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(
          if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
          if (isFav) "Remove from Favorites" else "Add to Favorites"
        ) {
          onUpdateAppMeta(app.packageName) { it.copy(isFavorite = !isFav) }
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(Icons.Rounded.Edit, "Customize Label & Category") {
          appToEdit = app
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(
          if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
          if (isHidden) "Unhide App" else "Hide App from Drawer"
        ) {
          if (isHidden) {
            onUpdateAppMeta(app.packageName) { it.copy(isHidden = false) }
          } else {
            appToHideConfirm = app
          }
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(Icons.Rounded.Info, "App Info") {
          appRepository.openAppInfo(app.packageName)
          selectedAppForSheet = null
        }
        DrawerSheetActionRow(Icons.Rounded.Delete, "Uninstall App") {
          appToUninstallConfirm = app
          selectedAppForSheet = null
        }
      }
    }
  }

  // Edit Label & Category Dialog
  appToEdit?.let { app ->
    val meta = appMetaMap[app.packageName]
    var labelInput by remember(app) { mutableStateOf(meta?.customLabel ?: app.defaultLabel) }
    var categoryInput by remember(app) { mutableStateOf(meta?.customCategory ?: app.autoCategory) }
    AlertDialog(
      onDismissRequest = { appToEdit = null },
      title = { Text("Customize App") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = labelInput,
            onValueChange = { labelInput = it },
            label = { Text("Custom Label") },
            singleLine = true
          )
          OutlinedTextField(
            value = categoryInput,
            onValueChange = { categoryInput = it },
            label = { Text("Category") },
            singleLine = true
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          onUpdateAppMeta(app.packageName) {
            it.copy(
              customLabel = labelInput.trim().takeIf { s -> s.isNotEmpty() && s != app.defaultLabel },
              customCategory = categoryInput.trim().takeIf { s -> s.isNotEmpty() && s != app.autoCategory }
            )
          }
          appToEdit = null
        }) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { appToEdit = null }) { Text("Cancel") }
      }
    )
  }

  // Confirm Hide Dialog
  appToHideConfirm?.let { app ->
    AlertDialog(
      onDismissRequest = { appToHideConfirm = null },
      title = { Text("Hide ${app.defaultLabel}?") },
      text = { Text("It will move to the Hidden tab in the App Drawer and won't appear in All Apps.") },
      confirmButton = {
        TextButton(onClick = {
          onUpdateAppMeta(app.packageName) { it.copy(isHidden = true) }
          appToHideConfirm = null
        }) { Text("Hide") }
      },
      dismissButton = {
        TextButton(onClick = { appToHideConfirm = null }) { Text("Cancel") }
      }
    )
  }

  // Confirm Uninstall Dialog
  appToUninstallConfirm?.let { app ->
    AlertDialog(
      onDismissRequest = { appToUninstallConfirm = null },
      title = { Text("Uninstall ${app.defaultLabel}?") },
      text = { Text("Android will ask you to confirm removing this application from your device.") },
      confirmButton = {
        TextButton(onClick = {
          appRepository.requestUninstall(app.packageName)
          appToUninstallConfirm = null
        }) { Text("Continue") }
      },
      dismissButton = {
        TextButton(onClick = { appToUninstallConfirm = null }) { Text("Cancel") }
      }
    )
  }

  // Create Drawer Folder Dialog
  if (showCreateFolderDialog) {
    var title by remember { mutableStateOf("My Apps") }
    val picked = remember { mutableStateListOf<String>() }
    AlertDialog(
      onDismissRequest = { showCreateFolderDialog = false },
      title = { Text("New Smart Drawer Folder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Folder Name") },
            singleLine = true
          )
          Text("Select apps (${picked.size} chosen):", style = MaterialTheme.typography.labelMedium)
          Column(modifier = Modifier.height(200.dp)) {
            androidx.compose.foundation.lazy.LazyColumn {
              items(installedApps.take(40), key = { it.componentKey }) { app ->
                val checked = app.packageName in picked
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      if (checked) picked.remove(app.packageName) else picked.add(app.packageName)
                    }
                    .padding(vertical = 6.dp)
                ) {
                  androidx.compose.material3.Checkbox(checked = checked, onCheckedChange = null)
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(app.defaultLabel)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = {
          onCreateDrawerFolder(title, picked.toList())
          showCreateFolderDialog = false
        }) { Text("Create") }
      },
      dismissButton = {
        TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
      }
    )
  }

  // Open Drawer Folder Dialog
  openedDrawerFolder?.let { folder ->
    val pkgSet = remember(folder) { folder.packageNamesCsv.split(",").filter { it.isNotBlank() }.toSet() }
    val folderApps = remember(installedApps, pkgSet) { installedApps.filter { it.packageName in pkgSet } }
    AlertDialog(
      onDismissRequest = { openedDrawerFolder = null },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(folder.title)
          IconButton(onClick = {
            onDeleteFolder(folder)
            openedDrawerFolder = null
          }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete Folder")
          }
        }
      },
      text = {
        if (folderApps.isEmpty()) {
          Text("No installed apps in this folder.")
        } else {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            folderApps.forEach { app ->
              AppIconItem(
                packageName = app.packageName,
                activityName = app.activityName,
                label = appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel,
                appRepository = appRepository,
                showLabel = true,
                iconSizeDp = 46.dp,
                onClick = {
                  openedDrawerFolder = null
                  onLaunchApp(app)
                }
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { openedDrawerFolder = null }) { Text("Close") }
      }
    )
  }
}

@Composable
private fun DrawerSheetActionRow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp)
  ) {
    Icon(icon, contentDescription = null, tint = LocalAetherPalette.current.accent)
    Spacer(modifier = Modifier.width(12.dp))
    Text(label, style = MaterialTheme.typography.bodyLarge)
  }
}
