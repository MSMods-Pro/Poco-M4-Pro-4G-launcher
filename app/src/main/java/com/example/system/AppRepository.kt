package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

data class InstalledApp(
  val packageName: String,
  val activityName: String,
  val defaultLabel: String,
  val autoCategory: String,
  val firstInstallTimeMs: Long,
  val lastUpdateTimeMs: Long,
  val systemUsageCount: Int = 0
) {
  val componentKey: String get() = "$packageName/$activityName"
}

data class AppShortcutItem(
  val id: String,
  val packageName: String,
  val label: String
)

class AppRepository(private val context: Context) {

  private val pm: PackageManager = context.packageManager

  // Memory-conscious LRU icon cache tuned for mid-range devices (POCO M4 Pro 4G)
  private val iconCache = object : LruCache<String, ImageBitmap>(180) {}

  fun clearIconCache() {
    iconCache.evictAll()
  }

  fun cachedIconCount(): Int = iconCache.size()

  fun observePackageChanges(): Flow<Unit> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        val pkg = intent?.data?.schemeSpecificPart
        if (pkg != null) {
          // Evict cached icons for changed package
          val snapshot = iconCache.snapshot()
          snapshot.keys.filter { it.startsWith("$pkg/") }.forEach { iconCache.remove(it) }
        }
        trySend(Unit)
      }
    }
    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_PACKAGE_ADDED)
      addAction(Intent.ACTION_PACKAGE_REMOVED)
      addAction(Intent.ACTION_PACKAGE_CHANGED)
      addAction(Intent.ACTION_PACKAGE_REPLACED)
      addDataScheme("package")
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    } else {
      @Suppress("DEPRECATION")
      context.registerReceiver(receiver, filter)
    }
    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  suspend fun loadInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
    val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
      addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolved: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
      @Suppress("DEPRECATION")
      pm.queryIntentActivities(launcherIntent, 0)
    }

    val usageMap = querySystemUsageCounts()

    resolved
      .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
      .distinctBy { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
      .map { info ->
        val pkg = info.activityInfo.packageName
        val act = info.activityInfo.name
        val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrEmpty() } ?: pkg
        val pkgInfo = runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
          } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0)
          }
        }.getOrNull()
        val appInfo = info.activityInfo.applicationInfo
        val category = inferCategory(appInfo, label, pkg)
        InstalledApp(
          packageName = pkg,
          activityName = act,
          defaultLabel = label,
          autoCategory = category,
          firstInstallTimeMs = pkgInfo?.firstInstallTime ?: 0L,
          lastUpdateTimeMs = pkgInfo?.lastUpdateTime ?: 0L,
          systemUsageCount = usageMap[pkg] ?: 0
        )
      }
      .sortedBy { it.defaultLabel.lowercase() }
  }

  suspend fun getAppIcon(packageName: String, activityName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      val key = "$packageName/$activityName"
      iconCache.get(key)?.let { return@withContext it }

      val drawable = runCatching {
        pm.getActivityIcon(ComponentName(packageName, activityName))
      }.getOrElse {
        runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
      } ?: return@withContext null

      val bitmap = drawableToBoundedBitmap(drawable, targetPx = 128)
      val imageBitmap = bitmap.asImageBitmap()
      iconCache.put(key, imageBitmap)
      imageBitmap
    }

  private fun drawableToBoundedBitmap(drawable: Drawable, targetPx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      val src = drawable.bitmap
      if (src.width <= targetPx && src.height <= targetPx) {
        return src
      }
      return Bitmap.createScaledBitmap(src, targetPx, targetPx, true)
    }
    val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(targetPx) ?: targetPx
    val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(targetPx) ?: targetPx
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }

  fun launchApp(packageName: String, activityName: String?): Boolean {
    val intent = if (!activityName.isNullOrBlank()) {
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = ComponentName(packageName, activityName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
      }
    } else {
      pm.getLaunchIntentForPackage(packageName)?.apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
      }
    } ?: return false

    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun openAppInfo(packageName: String): Boolean {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", packageName, null)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun requestUninstall(packageName: String): Boolean {
    val intent = Intent(Intent.ACTION_DELETE).apply {
      data = Uri.parse("package:$packageName")
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return runCatching {
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun getAppShortcuts(packageName: String): List<AppShortcutItem> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
      ?: return emptyList()
    if (!launcherApps.hasShortcutHostPermission()) return emptyList()
    return runCatching {
      val query = LauncherApps.ShortcutQuery().apply {
        setPackage(packageName)
        setQueryFlags(
          LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
            LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
        )
      }
      val shortcuts: List<ShortcutInfo> =
        launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
      shortcuts.take(5).map { s ->
        AppShortcutItem(
          id = s.id,
          packageName = packageName,
          label = s.shortLabel?.toString() ?: s.longLabel?.toString() ?: s.id
        )
      }
    }.getOrDefault(emptyList())
  }

  fun launchAppShortcut(packageName: String, shortcutId: String): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
    val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
      ?: return false
    return runCatching {
      launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
      true
    }.getOrDefault(false)
  }

  fun hasUsageStatsPermission(): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
      )
    } else {
      @Suppress("DEPRECATION")
      appOps.checkOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
      )
    }
    return mode == AppOpsManager.MODE_ALLOWED
  }

  private fun querySystemUsageCounts(): Map<String, Int> {
    if (!hasUsageStatsPermission()) return emptyMap()
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
      ?: return emptyMap()
    val end = System.currentTimeMillis()
    val start = end - 7L * 24L * 60L * 60L * 1000L
    return runCatching {
      val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_WEEKLY, start, end).orEmpty()
      stats.associate { it.packageName to ((it.totalTimeInForeground / 60_000L).toInt().coerceAtLeast(0)) }
    }.getOrDefault(emptyMap())
  }

  private fun inferCategory(appInfo: ApplicationInfo?, label: String, pkg: String): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
      when (appInfo.category) {
        ApplicationInfo.CATEGORY_GAME -> return "Games"
        ApplicationInfo.CATEGORY_AUDIO,
        ApplicationInfo.CATEGORY_VIDEO,
        ApplicationInfo.CATEGORY_IMAGE -> return "Media"
        ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivity"
        ApplicationInfo.CATEGORY_NEWS -> return "News & Reading"
        ApplicationInfo.CATEGORY_MAPS -> return "Navigation"
      }
    }
    val lower = "${label.lowercase()} ${pkg.lowercase()}"
    return when {
      listOf("chat", "message", "mail", "dial", "phone", "whatsapp", "telegram", "signal", "sms")
        .any { it in lower } -> "Communication"
      listOf("music", "spotify", "youtube", "video", "camera", "gallery", "photo", "player", "podcast")
        .any { it in lower } -> "Media"
      listOf("bank", "pay", "wallet", "finance", "money", "crypto")
        .any { it in lower } -> "Finance"
      listOf("game", "play", "puzzle", "arcade", "chess")
        .any { it in lower } -> "Games"
      listOf("docs", "sheet", "note", "calendar", "office", "drive", "todo", "task", "work")
        .any { it in lower } -> "Productivity"
      listOf("insta", "reddit", "twitter", "x.", "tiktok", "facebook", "discord", "threads")
        .any { it in lower } -> "Social"
      else -> "Utilities"
    }
  }
}
