package com.example.data.backup

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.db.AppMetaEntity
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.preferences.LauncherSettings
import com.example.system.WidgetHostManager
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class AetherBackupPayload(
  val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
  val exportedAtMs: Long = System.currentTimeMillis(),
  val appName: String = "Aether Glass",
  val settings: LauncherSettings,
  val homeItems: List<HomeItemEntity>,
  val folders: List<FolderEntity>,
  val appMeta: List<AppMetaEntity>
) {
  companion object {
    const val CURRENT_SCHEMA_VERSION = 1
  }
}

data class RestoreSummary(
  val restoredItems: Int,
  val skippedMissingApps: Int,
  val skippedUnavailableWidgets: Int,
  val restoredFolders: Int,
  val restoredAppMeta: Int
)

class BackupManager(
  private val context: Context,
  private val widgetHostManager: WidgetHostManager
) {

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  private val adapter = moshi.adapter(AetherBackupPayload::class.java).indent("  ")

  fun serializeBackup(
    settings: LauncherSettings,
    homeItems: List<HomeItemEntity>,
    folders: List<FolderEntity>,
    appMeta: List<AppMetaEntity>
  ): String {
    val payload = AetherBackupPayload(
      schemaVersion = AetherBackupPayload.CURRENT_SCHEMA_VERSION,
      exportedAtMs = System.currentTimeMillis(),
      settings = settings,
      homeItems = homeItems,
      folders = folders,
      appMeta = appMeta
    )
    return adapter.toJson(payload)
  }

  fun parseAndValidateBackup(json: String): Result<ValidatedBackup> = runCatching {
    val payload = adapter.fromJson(json) ?: error("Invalid backup JSON")
    if (payload.schemaVersion <= 0 || payload.schemaVersion > AetherBackupPayload.CURRENT_SCHEMA_VERSION) {
      error("Unsupported backup version: ${payload.schemaVersion}")
    }

    val installedPackages = getInstalledPackageSet()
    val installedWidgetComponents = widgetHostManager.getInstalledProviders()
      .map { it.provider.flattenToString() }
      .toSet()

    var skippedApps = 0
    var skippedWidgets = 0
    val safeItems = mutableListOf<HomeItemEntity>()

    for (item in payload.homeItems) {
      val type = runCatching { HomeItemType.valueOf(item.itemType) }.getOrNull() ?: continue
      when (type) {
        HomeItemType.APP -> {
          val pkg = item.packageName
          if (pkg != null && pkg in installedPackages) {
            safeItems.add(item.copy(id = 0L))
          } else {
            skippedApps++
          }
        }
        HomeItemType.NATIVE_WIDGET -> {
          val comp = item.widgetProviderComponent
          if (comp != null && comp in installedWidgetComponents) {
            // Re-keep metadata safely; appWidgetId cannot be reused across devices without re-binding
            safeItems.add(item.copy(id = 0L, appWidgetId = -1))
          } else {
            skippedWidgets++
          }
        }
        else -> safeItems.add(item.copy(id = 0L))
      }
    }

    val safeFolders = payload.folders.map { folder ->
      val validPkgs = folder.packageNamesCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() && it in installedPackages }
        .joinToString(",")
      folder.copy(packageNamesCsv = validPkgs)
    }

    val safeMeta = payload.appMeta.filter { it.packageName in installedPackages }

    ValidatedBackup(
      payload = payload.copy(
        homeItems = safeItems,
        folders = safeFolders,
        appMeta = safeMeta
      ),
      summary = RestoreSummary(
        restoredItems = safeItems.size,
        skippedMissingApps = skippedApps,
        skippedUnavailableWidgets = skippedWidgets,
        restoredFolders = safeFolders.size,
        restoredAppMeta = safeMeta.size
      )
    )
  }

  private fun getInstalledPackageSet(): Set<String> {
    val pm = context.packageManager
    val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
    } else {
      @Suppress("DEPRECATION")
      pm.getInstalledPackages(0)
    }
    return packages.map { it.packageName }.toSet()
  }
}

data class ValidatedBackup(
  val payload: AetherBackupPayload,
  val summary: RestoreSummary
)
