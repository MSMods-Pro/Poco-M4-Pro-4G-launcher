package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.AppMetaEntity
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.GestureAction
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.PageTransitionStyle
import com.example.data.weather.WeatherState
import com.example.system.AppRepository
import com.example.system.BatteryTelemetry
import com.example.system.InstalledApp
import com.example.system.SystemStatusSnapshot
import com.example.system.WidgetHostManager
import com.example.ui.components.AetherBatteryWidget
import com.example.ui.components.AetherClockWidget
import com.example.ui.components.AetherWallpaperBackground
import com.example.ui.components.AetherWeatherWidget
import com.example.ui.components.AppIconItem
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPill
import com.example.ui.components.NativeWidgetHostCard
import com.example.ui.theme.LocalAetherPalette
import com.example.viewmodel.ActiveOverlay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  settings: LauncherSettings,
  installedApps: List<InstalledApp>,
  appMetaMap: Map<String, AppMetaEntity>,
  homeItems: List<HomeItemEntity>,
  folders: List<FolderEntity>,
  weatherState: WeatherState,
  batteryTelemetry: BatteryTelemetry,
  systemSnapshot: SystemStatusSnapshot,
  activeOverlay: ActiveOverlay,
  currentPage: Int,
  appRepository: AppRepository,
  widgetHostManager: WidgetHostManager,
  onPageChanged: (Int) -> Unit,
  onExecuteGesture: (GestureAction) -> Unit,
  onLaunchApp: (String, String?) -> Unit,
  onPinAppToHome: (InstalledApp, Int, Boolean) -> Unit,
  onCreateFolder: (String, List<String>, Int) -> Unit,
  onDeleteFolder: (FolderEntity) -> Unit,
  onRemoveHomeItem: (HomeItemEntity) -> Unit,
  onMoveHomeItem: (HomeItemEntity, Int, Int) -> Unit,
  onSwapHomeItems: (HomeItemEntity, HomeItemEntity) -> Unit,
  onResizeWidget: (HomeItemEntity, Int, Int) -> Unit,
  onRefreshWeather: () -> Unit,
  onOpenWeatherCityPicker: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onOpenDefaultHomeSettings: () -> Unit,
  onDismissOnboardingBanner: () -> Unit,
  onOpenOverlay: (ActiveOverlay) -> Unit,
  onCloseEditor: () -> Unit
) {
  val palette = LocalAetherPalette.current
  val scope = rememberCoroutineScope()
  val isEditing = activeOverlay == ActiveOverlay.HOME_EDITOR
  val pageCount = settings.homePageCount.coerceIn(1, 5)
  val pagerState = rememberPagerState(initialPage = currentPage.coerceIn(0, pageCount - 1)) { pageCount }

  LaunchedEffect(pagerState.currentPage) {
    onPageChanged(pagerState.currentPage)
  }
  LaunchedEffect(currentPage) {
    val safePage = currentPage.coerceIn(0, pageCount - 1)
    if (pagerState.currentPage != safePage) {
      pagerState.animateScrollToPage(safePage)
    }
  }

  val appMap = remember(installedApps) { installedApps.associateBy { it.packageName } }
  val folderMap = remember(folders) { folders.associateBy { it.id } }
  val dockItems = remember(homeItems, settings.dockCount) {
    homeItems.filter { it.isDock }.sortedBy { it.dockOrder }.take(settings.dockCount)
  }

  var openedFolder by remember { mutableStateOf<FolderEntity?>(null) }
  var selectedItemForMove by remember { mutableStateOf<HomeItemEntity?>(null) }
  var showAddAppDialog by remember { mutableStateOf(false) }
  var showCreateFolderDialog by remember { mutableStateOf(false) }
  var widgetToResize by remember { mutableStateOf<HomeItemEntity?>(null) }

  // Cumulative gesture trackers
  var dragDeltaY by remember { mutableStateOf(0f) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      // Double-tap & Long-press gesture detector
      .pointerInput(settings.doubleTapAction, settings.longPressAction, isEditing) {
        detectTapGestures(
          onDoubleTap = {
            if (!isEditing) onExecuteGesture(settings.doubleTapAction)
          },
          onLongPress = {
            if (!isEditing) onExecuteGesture(settings.longPressAction)
          }
        )
      }
      // Swipe up / Swipe down gesture detector
      .pointerInput(settings.swipeUpAction, settings.swipeDownAction, isEditing) {
        detectDragGestures(
          onDragStart = { dragDeltaY = 0f },
          onDragEnd = {
            if (!isEditing) {
              if (dragDeltaY < -110f) {
                onExecuteGesture(settings.swipeUpAction)
              } else if (dragDeltaY > 110f) {
                onExecuteGesture(settings.swipeDownAction)
              }
            }
            dragDeltaY = 0f
          },
          onDragCancel = { dragDeltaY = 0f },
          onDrag = { _, dragAmount ->
            if (abs(dragAmount.y) > abs(dragAmount.x)) {
              dragDeltaY += dragAmount.y
            }
          }
        )
      }
      // Pinch & two-finger swipe detector
      .pointerInput(settings.pinchAction, settings.twoFingerSwipeAction, isEditing) {
        detectTransformGestures { _, pan, zoom, _ ->
          if (!isEditing) {
            if (zoom < 0.86f || zoom > 1.18f) {
              onExecuteGesture(settings.pinchAction)
            } else if (pan.y > 48f || pan.y < -48f) {
              onExecuteGesture(settings.twoFingerSwipeAction)
            }
          }
        }
      }
  ) {
    // 1. Wallpaper Engine with Parallax & Adaptive Blur when overlay open
    val pageFraction = pagerState.currentPage + pagerState.currentPageOffsetFraction
    AetherWallpaperBackground(
      settings = settings,
      pageOffsetFraction = pageFraction / pageCount.toFloat().coerceAtLeast(1f),
      applyOverlayBlur = activeOverlay != ActiveOverlay.NONE && activeOverlay != ActiveOverlay.HOME_EDITOR
    )

    // 2. Main Foreground Workspace
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.systemBars)
        .padding(horizontal = settings.screenMarginDp.dp)
    ) {
      // Top Ambient Utility Strip (Non-intrusive, crisp glass pills)
      if (settings.experienceMode != ExperienceMode.IMMERSIVE) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp)
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassPill(
              onClick = { onOpenOverlay(ActiveOverlay.CONTROL_CENTER) },
              modifier = Modifier.testTag("home_control_center_pill")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Control Center", tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Control", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
              }
            }
            GlassPill(
              onClick = { onOpenOverlay(ActiveOverlay.WORKSPACE_OVERVIEW) },
              modifier = Modifier.testTag("home_overview_pill")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
              ) {
                Icon(Icons.Rounded.GridView, contentDescription = "Workspace Overview", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${pagerState.currentPage + 1}/$pageCount", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlassPill(
              onClick = { onOpenOverlay(ActiveOverlay.PERSONALIZATION_STUDIO) },
              modifier = Modifier.testTag("home_studio_pill")
            ) {
              Box(modifier = Modifier.padding(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = "Personalization Studio", tint = palette.accent, modifier = Modifier.size(18.dp))
              }
            }
            GlassPill(
              onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) },
              modifier = Modifier.testTag("home_settings_pill")
            ) {
              Box(modifier = Modifier.padding(8.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      } else {
        Spacer(modifier = Modifier.height(14.dp))
      }

      // Optional Default Launcher prompt banner (only when not default & not dismissed)
      if (!systemSnapshot.isDefaultLauncher && !settings.onboardingDismissed && !isEditing && settings.experienceMode != ExperienceMode.IMMERSIVE) {
        GlassCard(
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(Icons.Rounded.Home, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Set Aether Glass as Default Home",
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary
              )
            }
            TextButton(onClick = onOpenDefaultHomeSettings) {
              Text("Set", color = palette.accent)
            }
            IconButton(onClick = onDismissOnboardingBanner, modifier = Modifier.size(32.dp)) {
              Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      // Multi-page HorizontalPager
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) { page ->
        val pageItems = remember(homeItems, page, settings.experienceMode) {
          val raw = homeItems.filter { !it.isDock && it.pageIndex == page }
          when (settings.experienceMode) {
            ExperienceMode.IMMERSIVE -> raw.filter { it.itemType == HomeItemType.BUILT_IN_CLOCK.name }
            ExperienceMode.MINIMAL -> raw.filter {
              it.itemType == HomeItemType.BUILT_IN_CLOCK.name ||
                it.itemType == HomeItemType.BUILT_IN_WEATHER.name ||
                it.itemType == HomeItemType.APP.name ||
                it.itemType == HomeItemType.FOLDER.name
            }
            else -> raw
          }
        }

        LazyVerticalGrid(
          columns = GridCells.Fixed(settings.homeColumns),
          contentPadding = PaddingValues(vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(settings.widgetSpacingDp.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
              val offset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
              when (settings.pageTransition) {
                PageTransitionStyle.DEPTH_GLASS -> {
                  val scale = 1f - (abs(offset) * 0.08f).coerceAtMost(0.14f)
                  scaleX = scale
                  scaleY = scale
                  alpha = 1f - (abs(offset) * 0.35f).coerceAtMost(0.5f)
                }
                PageTransitionStyle.FADE_SCALE -> {
                  alpha = 1f - abs(offset).coerceIn(0f, 1f)
                }
                PageTransitionStyle.SLIDE -> Unit
              }
            }
            .testTag("home_page_grid_$page")
        ) {
          if (pageItems.isEmpty()) {
            item(span = { GridItemSpan(settings.homeColumns) }) {
              GlassCard(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 36.dp)
                  .clickable { onOpenOverlay(ActiveOverlay.HOME_EDITOR) }
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier.padding(24.dp)
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.accent, modifier = Modifier.size(32.dp))
                  Spacer(modifier = Modifier.height(8.dp))
                  Text("Blank Glass Canvas", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                  Text(
                    "Long press anywhere or tap here to add widgets, apps, or folders.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                  )
                }
              }
            }
          } else {
            items(
              items = pageItems,
              key = { it.id },
              span = { item ->
                val isFullWidget = item.itemType != HomeItemType.APP.name && item.itemType != HomeItemType.FOLDER.name
                val span = if (isFullWidget) item.spanX.coerceIn(1, settings.homeColumns) else 1
                GridItemSpan(span)
              }
            ) { item ->
              val type = runCatching { HomeItemType.valueOf(item.itemType) }.getOrDefault(HomeItemType.APP)
              Column(modifier = Modifier.fillMaxWidth()) {
                when (type) {
                  HomeItemType.BUILT_IN_CLOCK -> {
                    AetherClockWidget(
                      onClick = { if (isEditing) widgetToResize = item }
                    )
                  }
                  HomeItemType.BUILT_IN_WEATHER -> {
                    AetherWeatherWidget(
                      weather = weatherState,
                      onRefresh = onRefreshWeather,
                      onOpenCityPicker = onOpenWeatherCityPicker
                    )
                  }
                  HomeItemType.BUILT_IN_BATTERY -> {
                    AetherBatteryWidget(
                      telemetry = batteryTelemetry,
                      onClick = onOpenBatterySettings
                    )
                  }
                  HomeItemType.NATIVE_WIDGET -> {
                    val heightDp = (item.spanY.coerceIn(1, 4) * 92).dp
                    NativeWidgetHostCard(
                      appWidgetId = item.appWidgetId,
                      providerComponent = item.widgetProviderComponent,
                      widgetHostManager = widgetHostManager,
                      onRemoveWidget = { onRemoveHomeItem(item) },
                      modifier = Modifier.height(heightDp)
                    )
                  }
                  HomeItemType.FOLDER -> {
                    val folder = item.folderId?.let { folderMap[it] }
                    FolderTile(
                      title = folder?.title ?: item.customTitle ?: "Folder",
                      iconSizeDp = settings.iconSizeDp.dp,
                      showLabel = settings.showHomeLabels,
                      onClick = {
                        if (isEditing) selectedItemForMove = item
                        else if (folder != null) openedFolder = folder
                      },
                      onLongClick = { onOpenOverlay(ActiveOverlay.HOME_EDITOR) }
                    )
                  }
                  HomeItemType.APP -> {
                    val pkg = item.packageName.orEmpty()
                    val app = appMap[pkg]
                    val label = appMetaMap[pkg]?.customLabel ?: item.customTitle ?: app?.defaultLabel ?: pkg
                    val isSwapTarget = selectedItemForMove != null && selectedItemForMove?.id != item.id
                    Box(
                      modifier = Modifier
                        .then(
                          if (selectedItemForMove?.id == item.id) {
                            Modifier.border(2.dp, palette.accent, RoundedCornerShape(18.dp))
                          } else if (isSwapTarget) {
                            Modifier.border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                          } else Modifier
                        )
                    ) {
                      AppIconItem(
                        packageName = pkg,
                        activityName = item.activityName ?: app?.activityName,
                        label = label,
                        appRepository = appRepository,
                        showLabel = settings.showHomeLabels,
                        onClick = {
                          if (isEditing) {
                            val pending = selectedItemForMove
                            if (pending == null) {
                              selectedItemForMove = item
                            } else if (pending.id == item.id) {
                              selectedItemForMove = null
                            } else {
                              onSwapHomeItems(pending, item)
                              selectedItemForMove = null
                            }
                          } else {
                            onLaunchApp(pkg, item.activityName ?: app?.activityName)
                          }
                        },
                        onLongClick = {
                          selectedItemForMove = item
                          onOpenOverlay(ActiveOverlay.HOME_EDITOR)
                        }
                      )
                    }
                  }
                }

                if (isEditing) {
                  Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(top = 2.dp)
                  ) {
                    if (type == HomeItemType.NATIVE_WIDGET || type == HomeItemType.BUILT_IN_CLOCK) {
                      IconButton(onClick = { widgetToResize = item }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Rounded.AspectRatio, contentDescription = "Resize", tint = palette.accent, modifier = Modifier.size(16.dp))
                      }
                    }
                    if (page > 0) {
                      IconButton(onClick = { onMoveHomeItem(item, page - 1, 0) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move Left Page", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                      }
                    }
                    if (page < pageCount - 1) {
                      IconButton(onClick = { onMoveHomeItem(item, page + 1, 0) }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move Right Page", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                      }
                    }
                    IconButton(onClick = { onRemoveHomeItem(item) }, modifier = Modifier.size(30.dp)) {
                      Icon(Icons.Rounded.Delete, contentDescription = "Remove Item", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Page Indicators
      if (pageCount > 1 && !isEditing) {
        Row(
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
        ) {
          repeat(pageCount) { idx ->
            val selected = pagerState.currentPage == idx
            Box(
              modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(width = if (selected) 18.dp else 7.dp, height = 7.dp)
                .clip(CircleShape)
                .background(if (selected) palette.accent else palette.textSecondary.copy(alpha = 0.35f))
                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
            )
          }
        }
      }

      // Custom Search Bar on Home
      if (settings.showHomeSearchBar && !isEditing && settings.experienceMode != ExperienceMode.MINIMAL) {
        GlassPill(
          onClick = { onOpenOverlay(ActiveOverlay.QUICK_SEARCH) },
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .testTag("home_search_bar")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Search, contentDescription = "Quick Search", tint = palette.accent, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(10.dp))
              Text("Search apps, contacts, settings…", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
            IconButton(
              onClick = { onOpenOverlay(ActiveOverlay.APP_DRAWER) },
              modifier = Modifier
                .size(28.dp)
                .testTag("home_open_drawer_btn")
            ) {
              Icon(Icons.Rounded.Apps, contentDescription = "Open App Drawer", tint = palette.accent, modifier = Modifier.size(20.dp))
            }
          }
        }
      }

      // Favorite App Dock OR Immersive Floating Action Pill OR Home Editor Toolbar
      if (isEditing) {
        GlassCard(
          elevated = true,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 10.dp)
            .testTag("home_editor_bar")
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth()
            ) {
              Text(
                text = if (selectedItemForMove != null) "Tap another app to swap" else "Home Studio (Page ${pagerState.currentPage + 1})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent
              )
              TextButton(onClick = onCloseEditor) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Done", color = palette.accent)
              }
            }
            Row(
              horizontalArrangement = Arrangement.SpaceAround,
              modifier = Modifier.fillMaxWidth()
            ) {
              EditorToolButton(Icons.Rounded.Widgets, "Widgets") { onOpenOverlay(ActiveOverlay.WIDGET_PICKER) }
              EditorToolButton(Icons.Rounded.Apps, "Add App") { showAddAppDialog = true }
              EditorToolButton(Icons.Rounded.CreateNewFolder, "Folder") { showCreateFolderDialog = true }
              EditorToolButton(Icons.Rounded.Wallpaper, "Wallpaper") { onOpenOverlay(ActiveOverlay.PERSONALIZATION_STUDIO) }
              EditorToolButton(Icons.Rounded.Settings, "Grid") { onOpenOverlay(ActiveOverlay.SETTINGS) }
            }
          }
        }
      } else if (settings.experienceMode == ExperienceMode.IMMERSIVE) {
        Row(
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 14.dp)
        ) {
          GlassPill(
            elevated = true,
            onClick = { onOpenOverlay(ActiveOverlay.APP_DRAWER) }
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
              Icon(Icons.Rounded.Apps, contentDescription = "Apps", tint = palette.accent)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Apps", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
            }
          }
        }
      } else if (settings.showDock && dockItems.isNotEmpty()) {
        GlassCard(
          elevated = true,
          shape = RoundedCornerShape(28.dp),
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 10.dp)
            .testTag("home_dock")
        ) {
          Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp)
          ) {
            dockItems.forEach { dockItem ->
              val pkg = dockItem.packageName.orEmpty()
              val app = appMap[pkg]
              val label = appMetaMap[pkg]?.customLabel ?: app?.defaultLabel ?: pkg
              AppIconItem(
                packageName = pkg,
                activityName = dockItem.activityName ?: app?.activityName,
                label = label,
                appRepository = appRepository,
                showLabel = false,
                iconSizeDp = (settings.iconSizeDp - 2).coerceAtLeast(42).dp,
                onClick = { onLaunchApp(pkg, dockItem.activityName ?: app?.activityName) },
                onLongClick = { onOpenOverlay(ActiveOverlay.HOME_EDITOR) },
                modifier = Modifier.weight(1f)
              )
            }
          }
        }
      }
    }
  }

  // Folder Popup Dialog
  openedFolder?.let { folder ->
    val pkgs = remember(folder) { folder.packageNamesCsv.split(",").filter { it.isNotBlank() } }
    AlertDialog(
      onDismissRequest = { openedFolder = null },
      title = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(folder.title)
          IconButton(onClick = {
            onDeleteFolder(folder)
            openedFolder = null
          }) {
            Icon(Icons.Rounded.Delete, contentDescription = "Delete Folder")
          }
        }
      },
      text = {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          pkgs.forEach { pkg ->
            val app = appMap[pkg]
            if (app != null) {
              AppIconItem(
                packageName = app.packageName,
                activityName = app.activityName,
                label = appMetaMap[pkg]?.customLabel ?: app.defaultLabel,
                appRepository = appRepository,
                showLabel = true,
                iconSizeDp = 46.dp,
                onClick = {
                  openedFolder = null
                  onLaunchApp(app.packageName, app.activityName)
                }
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { openedFolder = null }) { Text("Close") }
      }
    )
  }

  // Add App to Home Dialog
  if (showAddAppDialog) {
    AlertDialog(
      onDismissRequest = { showAddAppDialog = false },
      title = { Text("Add App to Page ${pagerState.currentPage + 1}") },
      text = {
        LazyColumn(modifier = Modifier.height(320.dp)) {
          items(installedApps, key = { it.componentKey }) { app ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onPinAppToHome(app, pagerState.currentPage, false)
                  showAddAppDialog = false
                }
                .padding(vertical = 8.dp)
            ) {
              Text(appMetaMap[app.packageName]?.customLabel ?: app.defaultLabel, modifier = Modifier.weight(1f))
              TextButton(onClick = {
                onPinAppToHome(app, pagerState.currentPage, true)
                showAddAppDialog = false
              }) {
                Text("Dock")
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAddAppDialog = false }) { Text("Close") }
      }
    )
  }

  // Create Folder on Home Dialog
  if (showCreateFolderDialog) {
    var title by remember { mutableStateOf("Workspace") }
    val selected = remember { mutableStateListOf<String>() }
    AlertDialog(
      onDismissRequest = { showCreateFolderDialog = false },
      title = { Text("Create Home Folder") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Folder Name") },
            singleLine = true
          )
          LazyColumn(modifier = Modifier.height(220.dp)) {
            items(installedApps.take(40), key = { it.componentKey }) { app ->
              val checked = app.packageName in selected
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable {
                    if (checked) selected.remove(app.packageName) else selected.add(app.packageName)
                  }
                  .padding(vertical = 4.dp)
              ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(app.defaultLabel)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = {
          onCreateFolder(title, selected.toList(), pagerState.currentPage)
          showCreateFolderDialog = false
        }) { Text("Create") }
      },
      dismissButton = {
        TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
      }
    )
  }

  // Resize Widget Dialog
  widgetToResize?.let { item ->
    var spanX by remember(item) { mutableStateOf(item.spanX) }
    var spanY by remember(item) { mutableStateOf(item.spanY) }
    AlertDialog(
      onDismissRequest = { widgetToResize = null },
      title = { Text("Resize Widget") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Width Columns: $spanX / ${settings.homeColumns}")
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { spanX = (spanX - 1).coerceAtLeast(1) }) { Text("-") }
            Button(onClick = { spanX = (spanX + 1).coerceAtMost(settings.homeColumns) }) { Text("+") }
          }
          Text("Height Rows: $spanY / 4")
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { spanY = (spanY - 1).coerceAtLeast(1) }) { Text("-") }
            Button(onClick = { spanY = (spanY + 1).coerceAtMost(4) }) { Text("+") }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = {
          onResizeWidget(item, spanX, spanY)
          widgetToResize = null
        }) { Text("Apply") }
      },
      dismissButton = {
        TextButton(onClick = { widgetToResize = null }) { Text("Cancel") }
      }
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderTile(
  title: String,
  iconSizeDp: androidx.compose.ui.unit.Dp,
  showLabel: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit
) {
  val palette = LocalAetherPalette.current
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(18.dp))
      .combinedClickable(onClick = onClick, onLongClick = onLongClick)
      .padding(vertical = 4.dp)
  ) {
    GlassCard(
      elevated = true,
      shape = RoundedCornerShape(18.dp),
      modifier = Modifier.size(iconSizeDp)
    ) {
      Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Icon(Icons.Rounded.Folder, contentDescription = title, tint = palette.accent, modifier = Modifier.size(iconSizeDp * 0.56f))
      }
    }
    if (showLabel) {
      Spacer(modifier = Modifier.height(5.dp))
      Text(title, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary, maxLines = 1)
    }
  }
}

@Composable
private fun EditorToolButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit
) {
  val palette = LocalAetherPalette.current
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 6.dp)
  ) {
    Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(22.dp))
    Spacer(modifier = Modifier.height(3.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
  }
}
