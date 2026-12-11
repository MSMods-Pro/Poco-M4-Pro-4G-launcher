package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.db.AppMetaEntity
import com.example.data.db.FolderEntity
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.preferences.AetherThemePreset
import com.example.data.preferences.ExperienceMode
import com.example.data.preferences.LauncherSettings
import com.example.data.weather.WeatherRepository
import com.example.system.QuickMathEvaluator
import com.example.system.WidgetHostManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches Aether Glass`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Aether Glass", appName)
  }

  @Test
  fun `experience mode preserves underlying settings`() {
    val custom = LauncherSettings(
      themePreset = AetherThemePreset.AURORA_GLASS,
      blurIntensityDp = 18f,
      glassTransparency = 0.42f,
      experienceMode = ExperienceMode.PERFORMANCE
    )
    assertEquals(0f, custom.effectiveBlurDp)
    assertEquals(false, custom.effectiveShadowsEnabled)
    // Underlying blurIntensityDp remains untouched when switching back to GLASS
    val restored = custom.copy(experienceMode = ExperienceMode.GLASS)
    assertEquals(18f, restored.effectiveBlurDp)
    assertEquals(true, restored.effectiveShadowsEnabled)
  }

  @Test
  fun `backup serialize and restore handles missing apps and unavailable widgets safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val widgetHostManager = WidgetHostManager(context)
    val backupManager = BackupManager(context, widgetHostManager)

    val settings = LauncherSettings(
      themePreset = AetherThemePreset.MIDNIGHT,
      homeColumns = 5
    )
    val items = listOf(
      HomeItemEntity(itemType = HomeItemType.BUILT_IN_CLOCK.name, pageIndex = 0, cellX = 0, cellY = 0, spanX = 5, spanY = 2),
      HomeItemEntity(itemType = HomeItemType.APP.name, pageIndex = 0, cellX = 0, cellY = 2, packageName = "com.nonexistent.fake.pkg"),
      HomeItemEntity(itemType = HomeItemType.NATIVE_WIDGET.name, pageIndex = 1, cellX = 0, cellY = 0, appWidgetId = 42, widgetProviderComponent = "com.missing/Widget")
    )
    val folders = listOf(
      FolderEntity(id = 1L, title = "Work", packageNamesCsv = "com.nonexistent.fake.pkg")
    )
    val meta = listOf(
      AppMetaEntity(packageName = "com.nonexistent.fake.pkg", customLabel = "Hidden")
    )

    val json = backupManager.serializeBackup(settings, items, folders, meta)
    val restored = backupManager.parseAndValidateBackup(json).getOrThrow()

    assertEquals(AetherThemePreset.MIDNIGHT, restored.payload.settings.themePreset)
    assertEquals(5, restored.payload.settings.homeColumns)
    assertEquals(1, restored.summary.restoredItems) // clock widget kept
    assertEquals(1, restored.summary.skippedMissingApps)
    assertEquals(1, restored.summary.skippedUnavailableWidgets)
    assertTrue(restored.payload.appMeta.isEmpty())
  }

  @Test
  fun `weather wmo codes map to descriptive conditions`() {
    assertEquals("Clear Sky", WeatherRepository.mapWmoCodeToLabel(0))
    assertEquals("Rain", WeatherRepository.mapWmoCodeToLabel(63))
    assertEquals("Thunderstorm", WeatherRepository.mapWmoCodeToLabel(95))
  }

  @Test
  fun `quick math evaluator computes valid expressions and rejects invalid input`() {
    assertEquals("360", QuickMathEvaluator.evaluateFormatted("24 * 15"))
    assertEquals("25", QuickMathEvaluator.evaluateFormatted("(100 - 25) / 3"))
    assertEquals("8.7", QuickMathEvaluator.evaluateFormatted("5.5 + 3.2"))
    assertNull(QuickMathEvaluator.evaluateFormatted("42"))
    assertNull(QuickMathEvaluator.evaluateFormatted("10 / 0"))
    assertNull(QuickMathEvaluator.evaluateFormatted("camera"))
  }
}
