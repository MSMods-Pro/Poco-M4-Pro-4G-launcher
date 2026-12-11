package com.example.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.core.os.bundleOf

class WidgetHostManager(private val context: Context) {

  companion object {
    const val APPWIDGET_HOST_ID = 0xAE7E4
  }

  val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
  val appWidgetHost: AppWidgetHost = AppWidgetHost(context, APPWIDGET_HOST_ID)

  fun startListening() {
    runCatching { appWidgetHost.startListening() }
  }

  fun stopListening() {
    runCatching { appWidgetHost.stopListening() }
  }

  fun getInstalledProviders(): List<AppWidgetProviderInfo> {
    return runCatching {
      appWidgetManager.installedProviders.sortedBy {
        it.loadLabel(context.packageManager).lowercase()
      }
    }.getOrDefault(emptyList())
  }

  fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

  fun deleteAppWidgetId(appWidgetId: Int) {
    if (appWidgetId != -1) {
      runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }
  }

  fun bindWidgetIfAllowed(appWidgetId: Int, provider: ComponentName): Boolean {
    return runCatching {
      appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider)
    }.getOrDefault(false)
  }

  fun createBindIntent(appWidgetId: Int, provider: ComponentName): Intent {
    return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
    }
  }

  fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
    return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
  }

  fun createHostView(appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView {
    return appWidgetHost.createView(context, appWidgetId, info).apply {
      setAppWidget(appWidgetId, info)
    }
  }

  fun updateWidgetSize(view: AppWidgetHostView, minWidthDp: Int, minHeightDp: Int) {
    val options: Bundle = bundleOf(
      AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH to minWidthDp,
      AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH to minWidthDp,
      AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT to minHeightDp,
      AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT to minHeightDp
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      view.updateAppWidgetOptions(options)
    } else {
      @Suppress("DEPRECATION")
      view.updateAppWidgetSize(options, minWidthDp, minHeightDp, minWidthDp, minHeightDp)
    }
  }
}
