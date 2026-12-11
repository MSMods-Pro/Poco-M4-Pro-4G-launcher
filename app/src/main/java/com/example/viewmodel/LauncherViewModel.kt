package com.example.viewmodel

import android.app.Application
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.RestoreSummary
import com.example.data.db.AetherDatabase
import com.example.data.db.AppMetaEntity
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.db.SearchHistoryEntity
import com.example.data.preferences.AetherThemePreset
import com.example.data.preferences.ColorAppearanceMode
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.GestureAction
import com.example.data.preferences.LauncherSettings
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.WallpaperSource
import com.example.data.weather.GeocodingCityDto
import com.example.data.weather.WeatherRepository
import com.example.data.weather.WeatherState
import com.example.system.AppRepository
import com.example.system.BatteryTelemetry
import com.example.system.ContactResult
import com.example.system.InstalledApp
import com.example.system.SystemControlHelper
import com.example.system.SystemStatusSnapshot
import com.example.system.WidgetHostManager
import com.example.ui.components.wallpaperDrawableRes
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActiveOverlay {
  NONE,
  APP_DRAWER,
  CONTROL_CENTER,
  QUICK_SEARCH,
  HOME_EDITOR,
  WORKSPACE_OVERVIEW,
  PERSONALIZATION_STUDIO,
  SETTINGS,
  WIDGET_PICKER,
  WEATHER_CITY_PICKER
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AetherDatabase.getInstance(application)
  private val homeDao = db.homeItemDao()
  private val folderDao = db.folderDao()
  private val appMetaDao = db.appMetaDao()
  private val searchDao = db.searchHistoryDao()

  val settingsStore = SettingsDataStore(application)
  val appRepository = AppRepository(application)
  val widgetHostManager = WidgetHostManager(application)
  val systemHelper = SystemControlHelper(application)
  private val weatherRepository = WeatherRepository()
  private val backupManager = BackupManager(application, widgetHostManager)

  val settings: StateFlow<LauncherSettings> = settingsStore.settingsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

  private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
  val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

  val appMetaMap: StateFlow<Map<String, AppMetaEntity>> = appMetaDao.observeAllAppMeta()
    .map { list -> list.associateBy { it.packageName } }
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

  val homeItems: StateFlow<List<HomeItemEntity>> = homeDao.observeAllHomeItems()
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val folders: StateFlow<List<FolderEntity>> = folderDao.observeFolders()
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val searchHistory: StateFlow<List<SearchHistoryEntity>> = searchDao.observeRecentQueries()
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val batteryTelemetry: StateFlow<BatteryTelemetry> = systemHelper.observeBatteryTelemetry()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BatteryTelemetry())

  val torchEnabled: StateFlow<Boolean> = systemHelper.observeTorchState()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

  private val _systemSnapshot = MutableStateFlow(systemHelper.readSystemSnapshot())
  val systemSnapshot: StateFlow<SystemStatusSnapshot> = _systemSnapshot.asStateFlow()

  private val _weatherState = MutableStateFlow(WeatherState())
  val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

  private val _citySearchResults = MutableStateFlow<List<GeocodingCityDto>>(emptyList())
  val citySearchResults: StateFlow<List<GeocodingCityDto>> = _citySearchResults.asStateFlow()

  private val _contactResults = MutableStateFlow<List<ContactResult>>(emptyList())
  val contactResults: StateFlow<List<ContactResult>> = _contactResults.asStateFlow()

  private val _extractedAccent = MutableStateFlow<Long?>(null)
  val extractedAccent: StateFlow<Long?> = _extractedAccent.asStateFlow()

  private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
  val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

  private val _currentPage = MutableStateFlow(0)
  val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

  private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val statusMessage = _statusMessage.asSharedFlow()

  // Pending widget allocation state for Activity Result bind flow
  private var pendingBindWidgetId: Int = -1
  private var pendingBindProvider: AppWidgetProviderInfo? = null
  private var pendingWidgetTargetPage: Int = 0

  val appCategories: StateFlow<List<String>> = combine(_installedApps, appMetaMap) { apps, meta ->
    apps.map { app -> meta[app.packageName]?.customCategory ?: app.autoCategory }
      .distinct()
      .sorted()
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    refreshInstalledAppsAndSeed()
    observePackageEvents()
    refreshSystemSnapshot()
    viewModelScope.launch {
      val s = settingsStore.settingsFlow.first()
      extractAccentForCurrentWallpaper(s)
      refreshWeather(force = false)
    }
  }

  private fun observePackageEvents() {
    viewModelScope.launch {
      appRepository.observePackageChanges().collect {
        refreshInstalledAppsAndSeed()
      }
    }
  }

  fun refreshInstalledAppsAndSeed() {
    viewModelScope.launch {
      val apps = appRepository.loadInstalledApps()
      _installedApps.value = apps
      seedInitialHomeLayoutIfEmpty(apps)
    }
  }

  private suspend fun seedInitialHomeLayoutIfEmpty(apps: List<InstalledApp>) {
    if (homeDao.countHomeItems() > 0) return
    val initial = mutableListOf<HomeItemEntity>()
    // Page 0: Clock, Weather, Battery widgets
    initial.add(
      HomeItemEntity(
        itemType = HomeItemType.BUILT_IN_CLOCK.name,
        pageIndex = 0,
        cellX = 0,
        cellY = 0,
        spanX = 4,
        spanY = 2
      )
    )
    initial.add(
      HomeItemEntity(
        itemType = HomeItemType.BUILT_IN_WEATHER.name,
        pageIndex = 0,
        cellX = 0,
        cellY = 2,
        spanX = 4,
        spanY = 1
      )
    )
    initial.add(
      HomeItemEntity(
        itemType = HomeItemType.BUILT_IN_BATTERY.name,
        pageIndex = 0,
        cellX = 0,
        cellY = 3,
        spanX = 4,
        spanY = 1
      )
    )

    // Dock: up to 4 real installed apps
    apps.take(4).forEachIndexed { idx, app ->
      initial.add(
        HomeItemEntity(
          itemType = HomeItemType.APP.name,
          pageIndex = 0,
          cellX = idx,
          cellY = 0,
          isDock = true,
          dockOrder = idx,
          packageName = app.packageName,
          activityName = app.activityName
        )
      )
    }

    // Page 0 bottom row & Page 1: up to 12 more real installed apps
    apps.drop(4).take(4).forEachIndexed { idx, app ->
      initial.add(
        HomeItemEntity(
          itemType = HomeItemType.APP.name,
          pageIndex = 0,
          cellX = idx,
          cellY = 4,
          packageName = app.packageName,
          activityName = app.activityName
        )
      )
    }
    apps.drop(8).take(8).forEachIndexed { idx, app ->
      initial.add(
        HomeItemEntity(
          itemType = HomeItemType.APP.name,
          pageIndex = 1,
          cellX = idx % 4,
          cellY = idx / 4,
          packageName = app.packageName,
          activityName = app.activityName
        )
      )
    }

    if (initial.isNotEmpty()) {
      homeDao.insertItems(initial)
    }
  }

  fun setOverlay(overlay: ActiveOverlay) {
    if (overlay == ActiveOverlay.CONTROL_CENTER || overlay == ActiveOverlay.SETTINGS) {
      refreshSystemSnapshot()
    }
    _activeOverlay.value = overlay
  }

  fun closeOverlay() {
    _activeOverlay.value = ActiveOverlay.NONE
  }

  fun setCurrentPage(page: Int) {
    _currentPage.value = page.coerceAtLeast(0)
  }

  fun refreshSystemSnapshot() {
    _systemSnapshot.value = systemHelper.readSystemSnapshot()
  }

  fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
    viewModelScope.launch {
      val prev = settings.value
      settingsStore.updateSettings(transform)
      val next = transform(prev)
      if (prev.wallpaperSource != next.wallpaperSource ||
        prev.customWallpaperUri != next.customWallpaperUri
      ) {
        extractAccentForCurrentWallpaper(next)
      }
      if (prev.weatherUseCelsius != next.weatherUseCelsius) {
        refreshWeather(force = true)
      }
    }
  }

  fun applyThemePreset(preset: AetherThemePreset) {
    updateSettings { current ->
      when (preset) {
        AetherThemePreset.DARK_GLASS -> current.copy(
          themePreset = preset,
          colorMode = ColorAppearanceMode.DARK,
          accentColorHex = 0xFF00E5FF,
          wallpaperSource = if (current.wallpaperSource == WallpaperSource.CRYSTAL) WallpaperSource.OBSIDIAN else current.wallpaperSource
        )
        AetherThemePreset.CRYSTAL_LIGHT -> current.copy(
          themePreset = preset,
          colorMode = ColorAppearanceMode.LIGHT,
          accentColorHex = 0xFF0284C7,
          wallpaperSource = WallpaperSource.CRYSTAL
        )
        AetherThemePreset.AURORA_GLASS -> current.copy(
          themePreset = preset,
          colorMode = ColorAppearanceMode.DARK,
          accentColorHex = 0xFF38BDF8,
          wallpaperSource = WallpaperSource.AURORA
        )
        AetherThemePreset.MIDNIGHT -> current.copy(
          themePreset = preset,
          colorMode = ColorAppearanceMode.DARK,
          accentColorHex = 0xFF818CF8,
          wallpaperSource = WallpaperSource.MIDNIGHT
        )
      }
    }
  }

  fun applyExperienceMode(mode: ExperienceMode) {
    // Switching experience modes preserves underlying user preferences!
    updateSettings { it.copy(experienceMode = mode) }
    emitStatus("${mode.displayName} activated")
  }

  private fun extractAccentForCurrentWallpaper(s: LauncherSettings) {
    viewModelScope.launch {
      val res = wallpaperDrawableRes(s.wallpaperSource)
      val uri = if (s.wallpaperSource == WallpaperSource.CUSTOM_GALLERY) s.customWallpaperUri else null
      _extractedAccent.value = systemHelper.extractWallpaperAccent(res, uri)
    }
  }

  fun launchApp(packageName: String, activityName: String? = null) {
    systemHelper.performHaptic(settings.value.hapticFeedback)
    val launched = appRepository.launchApp(packageName, activityName)
    if (launched) {
      viewModelScope.launch {
        val existing = appMetaDao.getByPackage(packageName) ?: AppMetaEntity(packageName = packageName)
        appMetaDao.upsert(
          existing.copy(
            launchCount = existing.launchCount + 1,
            lastLaunchedMs = System.currentTimeMillis()
          )
        )
      }
      if (_activeOverlay.value == ActiveOverlay.APP_DRAWER || _activeOverlay.value == ActiveOverlay.QUICK_SEARCH) {
        _activeOverlay.value = ActiveOverlay.NONE
      }
    } else {
      emitStatus("Unable to launch application")
    }
  }

  fun executeGesture(action: GestureAction) {
    systemHelper.performHaptic(settings.value.hapticFeedback)
    when (action) {
      GestureAction.APP_DRAWER -> setOverlay(ActiveOverlay.APP_DRAWER)
      GestureAction.CONTROL_CENTER -> setOverlay(ActiveOverlay.CONTROL_CENTER)
      GestureAction.QUICK_SEARCH -> setOverlay(ActiveOverlay.QUICK_SEARCH)
      GestureAction.HOME_EDITOR -> setOverlay(ActiveOverlay.HOME_EDITOR)
      GestureAction.WORKSPACE_OVERVIEW -> setOverlay(ActiveOverlay.WORKSPACE_OVERVIEW)
      GestureAction.SETTINGS -> setOverlay(ActiveOverlay.SETTINGS)
      GestureAction.NOTIFICATION_SHADE -> {
        val expanded = systemHelper.expandNotificationShade()
        if (!expanded) {
          emitStatus("Android restricts notification shade expansion for third-party launchers; opening Control Center instead.")
          setOverlay(ActiveOverlay.CONTROL_CENTER)
        }
      }
      GestureAction.LOCK_SCREEN -> {
        val locked = systemHelper.lockScreenOrRequestAdmin()
        if (!locked) {
          emitStatus("Enable Device Admin to use Double-Tap screen lock")
        }
      }
      GestureAction.NONE -> Unit
    }
  }

  // Home Screen & Folder Operations
  fun pinAppToHome(app: InstalledApp, pageIndex: Int = _currentPage.value, toDock: Boolean = false) {
    viewModelScope.launch {
      val items = homeDao.getAllHomeItemsOnce()
      if (toDock) {
        val dockItems = items.filter { it.isDock }
        if (dockItems.size >= settings.value.dockCount) {
          emitStatus("Dock is full (${settings.value.dockCount} icons). Increase dock size or remove an icon.")
          return@launch
        }
        homeDao.insertItem(
          HomeItemEntity(
            itemType = HomeItemType.APP.name,
            pageIndex = 0,
            cellX = dockItems.size,
            cellY = 0,
            isDock = true,
            dockOrder = dockItems.size,
            packageName = app.packageName,
            activityName = app.activityName
          )
        )
        emitStatus("${app.defaultLabel} pinned to Dock")
      } else {
        val cols = settings.value.homeColumns
        val pageItems = items.filter { !it.isDock && it.pageIndex == pageIndex }
        val nextSlot = pageItems.size
        homeDao.insertItem(
          HomeItemEntity(
            itemType = HomeItemType.APP.name,
            pageIndex = pageIndex,
            cellX = nextSlot % cols,
            cellY = nextSlot / cols,
            packageName = app.packageName,
            activityName = app.activityName
          )
        )
        emitStatus("${app.defaultLabel} added to Page ${pageIndex + 1}")
      }
    }
  }

  fun addBuiltInWidget(type: HomeItemType, pageIndex: Int = _currentPage.value) {
    viewModelScope.launch {
      val spanY = if (type == HomeItemType.BUILT_IN_CLOCK) 2 else 1
      homeDao.insertItem(
        HomeItemEntity(
          itemType = type.name,
          pageIndex = pageIndex,
          cellX = 0,
          cellY = 0,
          spanX = settings.value.homeColumns,
          spanY = spanY
        )
      )
      emitStatus("Widget added to Page ${pageIndex + 1}")
    }
  }

  fun removeHomeItem(item: HomeItemEntity) {
    viewModelScope.launch {
      if (item.appWidgetId != -1) {
        widgetHostManager.deleteAppWidgetId(item.appWidgetId)
      }
      homeDao.deleteItemById(item.id)
    }
  }

  fun moveHomeItem(item: HomeItemEntity, targetPage: Int, deltaOrder: Int) {
    viewModelScope.launch {
      val newPage = targetPage.coerceIn(0, (settings.value.homePageCount - 1).coerceAtLeast(0))
      val nextCellY = (item.cellY + deltaOrder).coerceAtLeast(0)
      homeDao.updateItem(item.copy(pageIndex = newPage, cellY = nextCellY))
    }
  }

  fun swapHomeItems(first: HomeItemEntity, second: HomeItemEntity) {
    viewModelScope.launch {
      homeDao.updateItem(first.copy(pageIndex = second.pageIndex, cellX = second.cellX, cellY = second.cellY, dockOrder = second.dockOrder))
      homeDao.updateItem(second.copy(pageIndex = first.pageIndex, cellX = first.cellX, cellY = first.cellY, dockOrder = first.dockOrder))
    }
  }

  fun resizeWidgetItem(item: HomeItemEntity, spanX: Int, spanY: Int) {
    viewModelScope.launch {
      homeDao.updateItem(
        item.copy(
          spanX = spanX.coerceIn(1, settings.value.homeColumns),
          spanY = spanY.coerceIn(1, 4)
        )
      )
    }
  }

  fun createFolder(
    title: String,
    packageNames: List<String>,
    addToHomePage: Int? = _currentPage.value,
    isDrawerFolder: Boolean = false
  ) {
    viewModelScope.launch {
      val cleanTitle = title.trim().ifEmpty { "Folder" }
      val folderId = folderDao.insertFolder(
        FolderEntity(
          title = cleanTitle,
          colorHex = settings.value.accentColorHex,
          packageNamesCsv = packageNames.distinct().joinToString(","),
          isDrawerFolder = isDrawerFolder
        )
      )
      if (addToHomePage != null && !isDrawerFolder) {
        homeDao.insertItem(
          HomeItemEntity(
            itemType = HomeItemType.FOLDER.name,
            pageIndex = addToHomePage,
            cellX = 0,
            cellY = 0,
            customTitle = cleanTitle,
            folderId = folderId
          )
        )
      }
      emitStatus("Folder '$cleanTitle' created")
    }
  }

  fun updateFolderPackages(folder: FolderEntity, packages: List<String>, newTitle: String? = null) {
    viewModelScope.launch {
      folderDao.updateFolder(
        folder.copy(
          title = newTitle?.trim()?.ifEmpty { folder.title } ?: folder.title,
          packageNamesCsv = packages.distinct().joinToString(",")
        )
      )
    }
  }

  fun deleteFolder(folder: FolderEntity) {
    viewModelScope.launch {
      val items = homeDao.getAllHomeItemsOnce().filter { it.folderId == folder.id }
      items.forEach { homeDao.deleteItemById(it.id) }
      folderDao.deleteFolderById(folder.id)
    }
  }

  // App Meta Operations (Custom labels, categories, favorites, hiding)
  fun updateAppMeta(packageName: String, transform: (AppMetaEntity) -> AppMetaEntity) {
    viewModelScope.launch {
      val existing = appMetaDao.getByPackage(packageName) ?: AppMetaEntity(packageName = packageName)
      appMetaDao.upsert(transform(existing))
    }
  }

  // Native AppWidget Host Flow
  fun prepareAddNativeWidget(
    provider: AppWidgetProviderInfo,
    pageIndex: Int,
    onNeedBindPermission: (android.content.Intent) -> Unit,
    onNeedConfigure: (android.content.Intent) -> Unit
  ) {
    val widgetId = widgetHostManager.allocateAppWidgetId()
    pendingBindWidgetId = widgetId
    pendingBindProvider = provider
    pendingWidgetTargetPage = pageIndex

    if (widgetHostManager.bindWidgetIfAllowed(widgetId, provider.provider)) {
      finalizeOrConfigureWidget(widgetId, provider, pageIndex, onNeedConfigure)
    } else {
      onNeedBindPermission(widgetHostManager.createBindIntent(widgetId, provider.provider))
    }
  }

  fun onWidgetBindResult(
    granted: Boolean,
    onNeedConfigure: (android.content.Intent) -> Unit
  ) {
    val widgetId = pendingBindWidgetId
    val provider = pendingBindProvider
    val page = pendingWidgetTargetPage
    if (!granted || widgetId == -1 || provider == null) {
      widgetHostManager.deleteAppWidgetId(widgetId)
      pendingBindWidgetId = -1
      pendingBindProvider = null
      emitStatus("Widget binding cancelled")
      return
    }
    finalizeOrConfigureWidget(widgetId, provider, page, onNeedConfigure)
  }

  private fun finalizeOrConfigureWidget(
    widgetId: Int,
    provider: AppWidgetProviderInfo,
    pageIndex: Int,
    onNeedConfigure: (android.content.Intent) -> Unit
  ) {
    if (provider.configure != null) {
      val intent = android.content.Intent(android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
        component = provider.configure
        putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
      }
      onNeedConfigure(intent)
    } else {
      commitNativeWidget(widgetId, provider.provider, pageIndex)
    }
  }

  fun onWidgetConfigureResult(granted: Boolean) {
    val widgetId = pendingBindWidgetId
    val provider = pendingBindProvider
    val page = pendingWidgetTargetPage
    if (granted && widgetId != -1 && provider != null) {
      commitNativeWidget(widgetId, provider.provider, page)
    } else {
      widgetHostManager.deleteAppWidgetId(widgetId)
    }
    pendingBindWidgetId = -1
    pendingBindProvider = null
  }

  private fun commitNativeWidget(widgetId: Int, provider: ComponentName, pageIndex: Int) {
    viewModelScope.launch {
      homeDao.insertItem(
        HomeItemEntity(
          itemType = HomeItemType.NATIVE_WIDGET.name,
          pageIndex = pageIndex,
          cellX = 0,
          cellY = 0,
          spanX = settings.value.homeColumns,
          spanY = 2,
          appWidgetId = widgetId,
          widgetProviderComponent = provider.flattenToString()
        )
      )
      pendingBindWidgetId = -1
      pendingBindProvider = null
      _activeOverlay.value = ActiveOverlay.NONE
      emitStatus("Native widget added")
    }
  }

  // Weather
  fun refreshWeather(force: Boolean = true) {
    viewModelScope.launch {
      val currentSettings = settings.value
      val current = _weatherState.value
      val cacheAgeMs = System.currentTimeMillis() - current.lastUpdatedMs
      if (!force && currentSettings.limitBackgroundRefresh && current.temperature != null && cacheAgeMs < 30 * 60_000L) {
        return@launch
      }
      _weatherState.value = current.copy(isLoading = true, errorMessage = null)
      val res = weatherRepository.fetchWeather(
        cityName = currentSettings.weatherCityName,
        lat = currentSettings.weatherLat,
        lon = currentSettings.weatherLon,
        useCelsius = currentSettings.weatherUseCelsius
      )
      res.onSuccess { _weatherState.value = it }
        .onFailure {
          _weatherState.value = current.copy(
            isLoading = false,
            errorMessage = "Offline or weather unavailable"
          )
        }
    }
  }

  fun searchWeatherCities(query: String) {
    viewModelScope.launch {
      weatherRepository.searchCities(query).onSuccess {
        _citySearchResults.value = it
      }
    }
  }

  fun selectWeatherCity(city: GeocodingCityDto) {
    updateSettings {
      it.copy(
        weatherCityName = city.name,
        weatherLat = city.latitude,
        weatherLon = city.longitude
      )
    }
    viewModelScope.launch {
      _weatherState.value = _weatherState.value.copy(isLoading = true)
      weatherRepository.fetchWeather(
        cityName = city.name,
        lat = city.latitude,
        lon = city.longitude,
        useCelsius = settings.value.weatherUseCelsius
      ).onSuccess { _weatherState.value = it }
    }
    _activeOverlay.value = ActiveOverlay.NONE
  }

  @Suppress("MissingPermission")
  fun useDeviceCoarseLocationForWeather() {
    if (!systemHelper.hasLocationPermission()) {
      emitStatus("Location permission required")
      return
    }
    val lm = getApplication<Application>().getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val loc = runCatching {
      lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
    }.getOrNull()

    if (loc != null) {
      updateSettings {
        it.copy(
          weatherCityName = "Local Coordinates",
          weatherLat = loc.latitude,
          weatherLon = loc.longitude
        )
      }
      refreshWeather(force = true)
      _activeOverlay.value = ActiveOverlay.NONE
    } else {
      emitStatus("Last known coarse location unavailable; pick a city below")
    }
  }

  // Quick Search
  fun recordSearchQuery(query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      searchDao.insertQuery(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
    }
  }

  fun clearSearchHistory() {
    viewModelScope.launch { searchDao.clearHistory() }
  }

  fun searchContacts(query: String) {
    viewModelScope.launch {
      if (settings.value.searchIncludeContacts && systemHelper.hasContactsPermission()) {
        _contactResults.value = systemHelper.searchContacts(query)
      } else {
        _contactResults.value = emptyList()
      }
    }
  }

  // Backup & Restore
  suspend fun exportBackupJson(): String {
    return backupManager.serializeBackup(
      settings = settings.value,
      homeItems = homeDao.getAllHomeItemsOnce(),
      folders = folderDao.getAllFoldersOnce(),
      appMeta = appMetaDao.getAllAppMetaOnce()
    )
  }

  suspend fun restoreBackupJson(json: String): Result<RestoreSummary> {
    val parsed = backupManager.parseAndValidateBackup(json)
    return parsed.map { validated ->
      val p = validated.payload
      settingsStore.updateSettings { p.settings }
      homeDao.clearAll()
      folderDao.clearAll()
      appMetaDao.clearAll()
      if (p.folders.isNotEmpty()) p.folders.forEach { folderDao.insertFolder(it) }
      if (p.homeItems.isNotEmpty()) homeDao.insertItems(p.homeItems)
      if (p.appMeta.isNotEmpty()) appMetaDao.upsertAll(p.appMeta)
      validated.summary
    }
  }

  fun resetHomeLayoutToDefault() {
    viewModelScope.launch {
      homeDao.clearAll()
      folderDao.clearAll()
      seedInitialHomeLayoutIfEmpty(_installedApps.value)
      emitStatus("Home layout reset to default")
    }
  }

  fun emitStatus(message: String) {
    _statusMessage.tryEmit(message)
  }

  override fun onCleared() {
    super.onCleared()
    appRepository.clearIconCache()
  }
}
