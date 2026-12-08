package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import com.example.domain.model.InstalledAppEntry
import com.example.domain.model.NetworkStatus
import com.example.domain.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class PhoneControlManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    var flashlightOn: Boolean = false
        private set

    fun getBatteryInfo(): Pair<Int, Boolean> {
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else {
            batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        }
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    fun getNetworkStatus(): NetworkStatus {
        val network = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(network)
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkStatus(connected = false, transportLabel = "Offline")
        }
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Online"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular 4G/5G"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet Online"
            else -> "Connected"
        }
        return NetworkStatus(connected = true, transportLabel = label)
    }

    fun getCurrentTimeAndDate(): String {
        val fmt = SimpleDateFormat("EEEE, MMM d, yyyy • h:mm a", Locale.getDefault())
        return fmt.format(Date())
    }

    fun getMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setMediaVolumePercent(percent: Int): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
        runCatching { audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0) }
        return getMediaVolumePercent()
    }

    fun adjustVolume(action: String, levelParam: String): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        runCatching {
            when (action.uppercase(Locale.US)) {
                "UP" -> audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
                "DOWN" -> audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
                "MUTE" -> audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
                "SET" -> {
                    val pct = levelParam.filter { it.isDigit() }.toIntOrNull()
                    if (pct != null) return setMediaVolumePercent(pct)
                }
                else -> {
                    val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (cur + 1).coerceAtMost(max), 0)
                }
            }
        }
        return getMediaVolumePercent()
    }

    fun toggleFlashlight(targetState: Boolean? = null): Result<Boolean> {
        return try {
            if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
                return Result.failure(IllegalStateException("Flashlight hardware is unavailable on this device."))
            }
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(IllegalStateException("No camera flash unit found."))

            val next = targetState ?: !flashlightOn
            cameraManager.setTorchMode(cameraId, next)
            flashlightOn = next
            Result.success(next)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getInstalledApps(): List<InstalledAppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = appContext.packageManager.queryIntentActivities(intent, 0)
        return resolved
            .map { info ->
                InstalledAppEntry(
                    label = info.loadLabel(appContext.packageManager).toString(),
                    packageName = info.activityInfo.packageName
                )
            }
            .filter { it.packageName != appContext.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    fun findBestMatchingApp(query: String): InstalledAppEntry? {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) return null
        val apps = getInstalledApps()
        return apps.firstOrNull { it.label.lowercase(Locale.getDefault()) == q }
            ?: apps.firstOrNull { it.label.lowercase(Locale.getDefault()).contains(q) }
            ?: apps.firstOrNull { q.contains(it.label.lowercase(Locale.getDefault())) }
    }

    fun launchApp(packageName: String): Result<Unit> {
        return try {
            val launchIntent = appContext.packageManager.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("Unable to launch application."))
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(launchIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun setAlarm(title: String, timeHhMm: String): Result<Unit> {
        return try {
            val parts = timeHhMm.split(":").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
            val hour = parts.getOrNull(0)?.coerceIn(0, 23) ?: 7
            val minute = parts.getOrNull(1)?.coerceIn(0, 59) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, title.ifBlank { "Alexa Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun setTimer(label: String, secondsRaw: String): Result<Unit> {
        return try {
            val seconds = secondsRaw.filter(Char::isDigit).toIntOrNull()?.coerceIn(1, 86400) ?: 60
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Alexa Timer" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openCamera(): Result<Unit> {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchDialer(phoneNumberOrTarget: String): Result<Unit> {
        return try {
            val sanitized = phoneNumberOrTarget.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
            val uri = if (sanitized.isNotBlank()) Uri.parse("tel:$sanitized") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun controlMusicPlayback(command: String): String {
        val keyCode = when (command.uppercase(Locale.US)) {
            "NEXT" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "PREVIOUS", "PREV" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            "STOP" -> KeyEvent.KEYCODE_MEDIA_STOP
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        val now = SystemClock.uptimeMillis()
        runCatching {
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> "Skipped to next track"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "Returned to previous track"
            KeyEvent.KEYCODE_MEDIA_STOP -> "Stopped media playback"
            else -> "Toggled play/pause"
        }
    }

    fun openSettingsPage(target: String): Result<Unit> {
        return try {
            val action = when (target.uppercase(Locale.US)) {
                "WIFI" -> Settings.ACTION_WIFI_SETTINGS
                "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS
                "DISPLAY" -> Settings.ACTION_DISPLAY_SETTINGS
                "SOUND" -> Settings.ACTION_SOUND_SETTINGS
                "BATTERY" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                "NOTIFICATIONS" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                else -> Settings.ACTION_SETTINGS
            }
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            appContext.startActivity(intent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openWebSearch(query: String): Result<Unit> {
        return try {
            val encoded = URLEncoder.encode(query.ifBlank { "Alexa AI" }, "UTF-8")
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=$encoded")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(browserIntent)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchLiveWeather(): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        try {
            var lat = 23.8103 // Dhaka default fallback if location permission is not granted
            var lon = 90.4125
            var locationLabel = "Default Metro Grid"

            val hasCoarse = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (hasCoarse) {
                val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val providers = lm.getProviders(true)
                val lastLoc = providers.firstNotNullOfOrNull { provider ->
                    runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
                }
                if (lastLoc != null) {
                    lat = lastLoc.latitude
                    lon = lastLoc.longitude
                    locationLabel = String.format(Locale.US, "GPS %.2f, %.2f", lat, lon)
                }
            }

            val url =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Weather HTTP ${resp.code}"))
                }
                val root = JSONObject(resp.body?.string().orEmpty())
                val current = root.getJSONObject("current")
                val temp = current.getDouble("temperature_2m")
                val humidity = current.getInt("relative_humidity_2m")
                val wind = current.getDouble("wind_speed_10m")
                val code = current.getInt("weather_code")
                Result.success(
                    WeatherSnapshot(
                        temperatureC = temp,
                        conditionLabel = weatherCodeToLabel(code),
                        windKmh = wind,
                        humidityPercent = humidity,
                        locationLabel = locationLabel
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Light Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Atmospheric"
    }
}
