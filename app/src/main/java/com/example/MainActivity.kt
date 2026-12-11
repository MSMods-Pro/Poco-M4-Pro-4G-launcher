package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.preferences.ColorAppearanceMode
import com.example.ui.screens.AppDrawerScreen
import com.example.ui.screens.ControlCenterOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PersonalizationStudioScreen
import com.example.ui.screens.QuickSearchOverlay
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherCityPickerScreen
import com.example.ui.screens.WidgetPickerScreen
import com.example.ui.screens.WorkspaceOverviewOverlay
import com.example.ui.theme.AetherGlassTheme
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.LauncherViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: LauncherViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AetherGlassApp(viewModel = viewModel)
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.widgetHostManager.startListening()
    viewModel.refreshSystemSnapshot()
  }

  override fun onStop() {
    super.onStop()
    viewModel.widgetHostManager.stopListening()
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshSystemSnapshot()
    viewModel.refreshWeather(force = false)
  }
}

@Composable
fun AetherGlassApp(viewModel: LauncherViewModel) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val appMetaMap by viewModel.appMetaMap.collectAsStateWithLifecycle()
  val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
  val folders by viewModel.folders.collectAsStateWithLifecycle()
  val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
  val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
  val batteryTelemetry by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
  val torchEnabled by viewModel.torchEnabled.collectAsStateWithLifecycle()
  val systemSnapshot by viewModel.systemSnapshot.collectAsStateWithLifecycle()
  val extractedAccent by viewModel.extractedAccent.collectAsStateWithLifecycle()
  val contactResults by viewModel.contactResults.collectAsStateWithLifecycle()
  val cityResults by viewModel.citySearchResults.collectAsStateWithLifecycle()
  val categories by viewModel.appCategories.collectAsStateWithLifecycle()
  val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
  val currentPage by viewModel.currentPage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.statusMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val configureWidgetLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    viewModel.onWidgetConfigureResult(result.resultCode == Activity.RESULT_OK)
  }

  val bindWidgetLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
  ) { result ->
    viewModel.onWidgetBindResult(
      granted = result.resultCode == Activity.RESULT_OK,
      onNeedConfigure = { cfgIntent -> configureWidgetLauncher.launch(cfgIntent) }
    )
  }

  // Handle Back press across all overlays and sub-screens cleanly
  BackHandler(enabled = activeOverlay != ActiveOverlay.NONE) {
    viewModel.closeOverlay()
  }

  AetherGlassTheme(
    settings = settings,
    extractedWallpaperAccent = extractedAccent
  ) {
    Scaffold(
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      containerColor = androidx.compose.ui.graphics.Color.Transparent
    ) { innerPadding ->
      // Keep edge-to-edge full bleed while snackbar uses innerPadding safely
      Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(
          settings = settings,
          installedApps = installedApps,
          appMetaMap = appMetaMap,
          homeItems = homeItems,
          folders = folders,
          weatherState = weatherState,
          batteryTelemetry = batteryTelemetry,
          systemSnapshot = systemSnapshot,
          activeOverlay = activeOverlay,
          currentPage = currentPage,
          appRepository = viewModel.appRepository,
          widgetHostManager = viewModel.widgetHostManager,
          onPageChanged = viewModel::setCurrentPage,
          onExecuteGesture = viewModel::executeGesture,
          onLaunchApp = viewModel::launchApp,
          onPinAppToHome = { app, page, toDock -> viewModel.pinAppToHome(app, page, toDock) },
          onCreateFolder = { title, pkgs, page -> viewModel.createFolder(title, pkgs, page, false) },
          onUpdateFolder = { folder, pkgs, title -> viewModel.updateFolderPackages(folder, pkgs, title) },
          onDeleteFolder = viewModel::deleteFolder,
          onRemoveHomeItem = viewModel::removeHomeItem,
          onMoveHomeItem = viewModel::moveHomeItem,
          onSwapHomeItems = viewModel::swapHomeItems,
          onResizeWidget = viewModel::resizeWidgetItem,
          onRefreshWeather = { viewModel.refreshWeather(force = true) },
          onOpenWeatherCityPicker = { viewModel.setOverlay(ActiveOverlay.WEATHER_CITY_PICKER) },
          onOpenBatterySettings = { viewModel.systemHelper.openBatterySettings() },
          onOpenClockApp = { viewModel.systemHelper.openClockApp() },
          onOpenDefaultHomeSettings = { viewModel.systemHelper.openDefaultHomeSettings() },
          onDismissOnboardingBanner = {
            viewModel.updateSettings { it.copy(onboardingDismissed = true) }
          },
          onOpenOverlay = viewModel::setOverlay,
          onCloseEditor = viewModel::closeOverlay
        )

        AppDrawerScreen(
          visible = activeOverlay == ActiveOverlay.APP_DRAWER,
          settings = settings,
          installedApps = installedApps,
          appMetaMap = appMetaMap,
          categories = categories,
          drawerFolders = folders.filter { it.isDrawerFolder },
          appRepository = viewModel.appRepository,
          onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
          onPinToHome = { app, toDock -> viewModel.pinAppToHome(app, currentPage, toDock) },
          onUpdateAppMeta = viewModel::updateAppMeta,
          onCreateDrawerFolder = { title, pkgs -> viewModel.createFolder(title, pkgs, null, true) },
          onDeleteFolder = viewModel::deleteFolder,
          onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
          onDismiss = viewModel::closeOverlay
        )

        ControlCenterOverlay(
          visible = activeOverlay == ActiveOverlay.CONTROL_CENTER,
          settings = settings,
          snapshot = systemSnapshot,
          battery = batteryTelemetry,
          torchEnabled = torchEnabled,
          systemHelper = viewModel.systemHelper,
          onToggleDarkMode = {
            viewModel.updateSettings { cur ->
              val nextMode = if (cur.colorMode == ColorAppearanceMode.LIGHT) {
                ColorAppearanceMode.DARK
              } else {
                ColorAppearanceMode.LIGHT
              }
              cur.copy(colorMode = nextMode)
            }
          },
          onOpenStudio = { viewModel.setOverlay(ActiveOverlay.PERSONALIZATION_STUDIO) },
          onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
          onRefreshSnapshot = viewModel::refreshSystemSnapshot,
          onNotify = viewModel::emitStatus,
          onDismiss = viewModel::closeOverlay
        )

        QuickSearchOverlay(
          visible = activeOverlay == ActiveOverlay.QUICK_SEARCH,
          settings = settings,
          installedApps = installedApps,
          appMetaMap = appMetaMap,
          searchHistory = searchHistory,
          contactResults = contactResults,
          appRepository = viewModel.appRepository,
          systemHelper = viewModel.systemHelper,
          onQueryChangeForContacts = viewModel::searchContacts,
          onRecordQuery = viewModel::recordSearchQuery,
          onClearHistory = viewModel::clearSearchHistory,
          onEnableContactsSearch = {
            viewModel.updateSettings { it.copy(searchIncludeContacts = true) }
          },
          onLaunchApp = { app -> viewModel.launchApp(app.packageName, app.activityName) },
          onOpenSettings = { viewModel.setOverlay(ActiveOverlay.SETTINGS) },
          onOpenStudio = { viewModel.setOverlay(ActiveOverlay.PERSONALIZATION_STUDIO) },
          onOpenControlCenter = { viewModel.setOverlay(ActiveOverlay.CONTROL_CENTER) },
          onDismiss = viewModel::closeOverlay
        )

        WorkspaceOverviewOverlay(
          visible = activeOverlay == ActiveOverlay.WORKSPACE_OVERVIEW,
          settings = settings,
          currentPage = currentPage,
          homeItems = homeItems,
          onSelectPage = viewModel::setCurrentPage,
          onChangePageCount = { count -> viewModel.updateSettings { it.copy(homePageCount = count) } },
          onSelectExperienceMode = viewModel::applyExperienceMode,
          onDismiss = viewModel::closeOverlay
        )

        if (activeOverlay == ActiveOverlay.PERSONALIZATION_STUDIO) {
          PersonalizationStudioScreen(
            settings = settings,
            systemHelper = viewModel.systemHelper,
            onApplyThemePreset = viewModel::applyThemePreset,
            onApplyExperienceMode = viewModel::applyExperienceMode,
            onUpdateSettings = viewModel::updateSettings,
            onNotify = viewModel::emitStatus,
            onBack = viewModel::closeOverlay
          )
        }

        if (activeOverlay == ActiveOverlay.SETTINGS) {
          SettingsScreen(
            settings = settings,
            installedAppsCount = installedApps.size,
            systemSnapshot = systemSnapshot,
            systemHelper = viewModel.systemHelper,
            appRepository = viewModel.appRepository,
            onUpdateSettings = viewModel::updateSettings,
            onApplyThemePreset = viewModel::applyThemePreset,
            onApplyExperienceMode = viewModel::applyExperienceMode,
            onOpenStudio = { viewModel.setOverlay(ActiveOverlay.PERSONALIZATION_STUDIO) },
            onOpenWidgetPicker = { viewModel.setOverlay(ActiveOverlay.WIDGET_PICKER) },
            onOpenWeatherCityPicker = { viewModel.setOverlay(ActiveOverlay.WEATHER_CITY_PICKER) },
            onResetHomeLayout = viewModel::resetHomeLayoutToDefault,
            onExportBackupJson = viewModel::exportBackupJson,
            onRestoreBackupJson = viewModel::restoreBackupJson,
            onNotify = viewModel::emitStatus,
            onBack = viewModel::closeOverlay
          )
        }

        if (activeOverlay == ActiveOverlay.WIDGET_PICKER) {
          WidgetPickerScreen(
            widgetHostManager = viewModel.widgetHostManager,
            onAddBuiltInWidget = { type ->
              viewModel.addBuiltInWidget(type, currentPage)
              viewModel.closeOverlay()
            },
            onSelectNativeWidget = { info ->
              viewModel.prepareAddNativeWidget(
                provider = info,
                pageIndex = currentPage,
                onNeedBindPermission = { bindIntent -> bindWidgetLauncher.launch(bindIntent) },
                onNeedConfigure = { cfgIntent -> configureWidgetLauncher.launch(cfgIntent) }
              )
            },
            onClose = viewModel::closeOverlay
          )
        }

        if (activeOverlay == ActiveOverlay.WEATHER_CITY_PICKER) {
          WeatherCityPickerScreen(
            currentCity = settings.weatherCityName,
            results = cityResults,
            systemHelper = viewModel.systemHelper,
            onSearch = viewModel::searchWeatherCities,
            onSelectCity = viewModel::selectWeatherCity,
            onUseLocation = viewModel::useDeviceCoarseLocationForWeather,
            onClose = viewModel::closeOverlay
          )
        }

        Box(modifier = Modifier.padding(innerPadding))
      }
    }
  }
}
