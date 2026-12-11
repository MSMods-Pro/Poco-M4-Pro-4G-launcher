package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

data class BatteryTelemetry(
  val levelPercent: Int = 100,
  val isCharging: Boolean = false,
  val statusLabel: String = "Ready",
  val temperatureC: Float = 0f,
  val voltageV: Float = 0f,
  val healthLabel: String = "Good"
)

data class ContactResult(
  val id: String,
  val displayName: String,
  val phoneNumber: String?
)

data class SystemStatusSnapshot(
  val isWifiEnabled: Boolean = false,
  val isBluetoothEnabled: Boolean = false,
  val isAirplaneModeOn: Boolean = false,
  val isNightModeOn: Boolean = false,
  val brightness01: Float = 0.5f,
  val mediaVolume01: Float = 0.5f,
  val canWriteSettings: Boolean = false,
  val isDefaultLauncher: Boolean = false,
  val isDeviceAdminActive: Boolean = false,
  val ringerModeLabel: String = "Normal",
  val availableRamMb: Long = 0L,
  val totalRamMb: Long = 0L
)

class SystemControlHelper(private val context: Context) {

  private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

  fun observeBatteryTelemetry(): Flow<BatteryTelemetry> = callbackFlow {
    fun readIntent(intent: Intent?): BatteryTelemetry {
      if (intent == null) return BatteryTelemetry()
      val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
      val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
      val pct = if (level >= 0) ((level * 100f) / scale).toInt() else 100
      val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
      val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
      val statusLabel = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not Charging"
        else -> "Active"
      }
      val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
      val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
      val health = intent.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_GOOD)
      val healthLabel = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Normal"
      }
      return BatteryTelemetry(
        levelPercent = pct,
        isCharging = charging,
        statusLabel = statusLabel,
        temperatureC = tempTenths / 10f,
        voltageV = voltageMv / 1000f,
        healthLabel = healthLabel
      )
    }

    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    val sticky = context.registerReceiver(null, filter)
    trySend(readIntent(sticky))

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        trySend(readIntent(intent))
      }
    }
    context.registerReceiver(receiver, filter)
    awaitClose { runCatching { context.unregisterReceiver(receiver) } }
  }

  fun observeTorchState(): Flow<Boolean> = callbackFlow {
    if (cameraManager == null) {
      trySend(false)
      close()
      return@callbackFlow
    }
    val callback = object : CameraManager.TorchCallback() {
      override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
        trySend(enabled)
      }
    }
    runCatching { cameraManager.registerTorchCallback(callback, null) }
    awaitClose { runCatching { cameraManager.unregisterTorchCallback(callback) } }
  }

  fun toggleFlashlight(desiredOn: Boolean): Boolean {
    val cm = cameraManager ?: return false
    return runCatching {
      val backFlashCameraId = cm.cameraIdList.firstOrNull { id ->
        val chars = cm.getCameraCharacteristics(id)
        val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        val facing = chars.get(CameraCharacteristics.LENS_FACING)
        hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
      } ?: cm.cameraIdList.firstOrNull { id ->
        cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
      } ?: return false
      cm.setTorchMode(backFlashCameraId, desiredOn)
      true
    }.getOrDefault(false)
  }

  fun readSystemSnapshot(): SystemStatusSnapshot {
    val wifiEnabled = runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
      val hasWifiTransport = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
      val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      hasWifiTransport || (wm?.isWifiEnabled == true)
    }.getOrDefault(false)

    val btEnabled = runCatching {
      val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
      bm?.adapter?.isEnabled == true
    }.getOrDefault(false)

    val airplaneOn = runCatching {
      Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
    }.getOrDefault(false)

    val nightOn = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES

    val rawBrightness = runCatching {
      Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128)

    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    val ringerLabel = when (audioManager?.ringerMode) {
      AudioManager.RINGER_MODE_SILENT -> "Silent"
      AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
      else -> "Normal"
    }
    val maxVol = (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7

    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    return SystemStatusSnapshot(
      isWifiEnabled = wifiEnabled,
      isBluetoothEnabled = btEnabled,
      isAirplaneModeOn = airplaneOn,
      isNightModeOn = nightOn,
      brightness01 = (rawBrightness / 255f).coerceIn(0.05f, 1f),
      mediaVolume01 = (curVol / maxVol.toFloat()).coerceIn(0f, 1f),
      canWriteSettings = Settings.System.canWrite(context),
      isDefaultLauncher = isDefaultLauncher(),
      isDeviceAdminActive = isDeviceAdminActive(),
      ringerModeLabel = ringerLabel,
      availableRamMb = memInfo.availMem / (1024L * 1024L),
      totalRamMb = memInfo.totalMem / (1024L * 1024L)
    )
  }

  fun setMediaVolume(fraction: Float) {
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val target = (fraction.coerceIn(0f, 1f) * maxVol).toInt()
    runCatching {
      audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }
  }

  fun openClockApp() {
    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openWebSearch(query: String) {
    val clean = query.trim()
    if (clean.isEmpty()) return
    val url = "https://www.google.com/search?q=${Uri.encode(clean)}"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun setSystemBrightness(fraction: Float): Boolean {
    if (!Settings.System.canWrite(context)) return false
    return runCatching {
      Settings.System.putInt(
        context.contentResolver,
        Settings.System.SCREEN_BRIGHTNESS_MODE,
        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
      )
      val value = (fraction.coerceIn(0.05f, 1f) * 255f).toInt()
      Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
      true
    }.getOrDefault(false)
  }

  fun openWriteSettingsPermission() {
    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
      data = Uri.parse("package:${context.packageName}")
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openWifiPanel() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      Intent(Settings.Panel.ACTION_WIFI)
    } else {
      Intent(Settings.ACTION_WIFI_SETTINGS)
    }.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
    runCatching { context.startActivity(intent) }
  }

  fun openBluetoothSettings() {
    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openAirplaneModeSettings() {
    val intent = Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openSoundPanel() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      Intent(Settings.Panel.ACTION_VOLUME)
    } else {
      Intent(Settings.ACTION_SOUND_SETTINGS)
    }.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
    runCatching { context.startActivity(intent) }
  }

  fun openDisplaySettings() {
    val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openBatterySettings() {
    val intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }.onFailure { openDeviceSettings() }
  }

  fun openDeviceSettings() {
    val intent = Intent(Settings.ACTION_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  fun openDefaultHomeSettings() {
    val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }.onFailure { openDeviceSettings() }
  }

  fun openUsageAccessSettings() {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }.onFailure { openDeviceSettings() }
  }

  fun openLiveWallpaperChooser() {
    val intent = Intent(Intent.ACTION_SET_WALLPAPER).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching {
      context.startActivity(Intent.createChooser(intent, "Choose Wallpaper").apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      })
    }
  }

  fun isDefaultLauncher(): Boolean {
    val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
    val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.packageManager.resolveActivity(
        homeIntent,
        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
      )
    } else {
      @Suppress("DEPRECATION")
      context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
    }
    return resolveInfo?.activityInfo?.packageName == context.packageName
  }

  fun isDeviceAdminActive(): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      ?: return false
    val admin = ComponentName(context, AetherDeviceAdminReceiver::class.java)
    return dpm.isAdminActive(admin)
  }

  fun lockScreenOrRequestAdmin(): Boolean {
    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
      ?: return false
    val admin = ComponentName(context, AetherDeviceAdminReceiver::class.java)
    return if (dpm.isAdminActive(admin)) {
      runCatching {
        dpm.lockNow()
        true
      }.getOrDefault(false)
    } else {
      val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
        putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
        putExtra(
          DevicePolicyManager.EXTRA_ADD_EXPLANATION,
          "Enable Device Admin to allow Double-Tap screen lock in Aether Glass."
        )
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
      runCatching { context.startActivity(intent) }
      false
    }
  }

  @SuppressLint("WrongConstant", "PrivateApi")
  fun expandNotificationShade(): Boolean {
    return runCatching {
      val service = context.getSystemService("statusbar") ?: return false
      val statusBarManager = Class.forName("android.app.StatusBarManager")
      val expand = statusBarManager.getMethod("expandNotificationsPanel")
      expand.invoke(service)
      true
    }.getOrDefault(false)
  }

  fun performHaptic(enabled: Boolean) {
    if (!enabled) return
    runCatching {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
      } else {
        @Suppress("DEPRECATION")
        vibrator?.vibrate(18)
      }
    }
  }

  fun hasContactsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun searchContacts(query: String): List<ContactResult> = withContext(Dispatchers.IO) {
    if (!hasContactsPermission() || query.isBlank()) return@withContext emptyList()
    val results = mutableListOf<ContactResult>()
    val projection = arrayOf(
      ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
      ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
      ContactsContract.CommonDataKinds.Phone.NUMBER
    )
    runCatching {
      context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        projection,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
        arrayOf("%${query.trim()}%"),
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
      )?.use { cursor ->
        val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
        val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
        val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
        while (cursor.moveToNext() && results.size < 8) {
          results.add(
            ContactResult(
              id = cursor.getString(idIdx),
              displayName = cursor.getString(nameIdx) ?: "",
              phoneNumber = cursor.getString(numIdx)
            )
          )
        }
      }
    }
    results.distinctBy { it.id }
  }

  fun dialContact(phoneNumber: String?) {
    if (phoneNumber.isNullOrBlank()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber")).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    runCatching { context.startActivity(intent) }
  }

  suspend fun extractWallpaperAccent(@DrawableRes drawableRes: Int?, uriString: String?): Long? =
    withContext(Dispatchers.IO) {
      val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
      val bitmap = runCatching {
        when {
          !uriString.isNullOrBlank() -> {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use {
              BitmapFactory.decodeStream(it, null, opts)
            }
          }
          drawableRes != null -> BitmapFactory.decodeResource(context.resources, drawableRes, opts)
          else -> null
        }
      }.getOrNull() ?: return@withContext null

      try {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var bestColor = Color(0xFF00E5FF)
        var bestScore = -1f
        for (y in 0 until scaled.height) {
          for (x in 0 until scaled.width) {
            val pixel = scaled.getPixel(x, y)
            val c = Color(pixel)
            val max = maxOf(c.red, c.green, c.blue)
            val min = minOf(c.red, c.green, c.blue)
            val sat = if (max == 0f) 0f else (max - min) / max
            val lum = (max + min) / 2f
            // Prefer vibrant accents that aren't too dark or washed-out white
            val score = sat * (1f - kotlin.math.abs(lum - 0.55f))
            if (score > bestScore && lum > 0.22f && lum < 0.88f) {
              bestScore = score
              bestColor = c.copy(alpha = 1f)
            }
          }
        }
        scaled.recycle()
        bestColor.toArgb().toLong() and 0xFFFFFFFFL
      } finally {
        bitmap.recycle()
      }
    }
}
