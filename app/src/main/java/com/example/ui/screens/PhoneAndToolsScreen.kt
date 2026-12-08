package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.CapturedNotification
import com.example.domain.model.InstalledAppEntry
import com.example.system.AlexaNotificationListenerService
import com.example.ui.AlexaViewModel
import com.example.ui.DeviceTelemetry
import com.example.ui.components.HoloGlassCard
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun PhoneAndToolsScreen(
    viewModel: AlexaViewModel,
    telemetry: DeviceTelemetry,
    installedApps: List<InstalledAppEntry>,
    notifications: List<CapturedNotification>
) {
    val holo = LocalAlexaHoloColors.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("") }
    var callTarget by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "PHONE & SYSTEM MATRIX",
                style = MaterialTheme.typography.titleLarge,
                color = holo.primaryGlow
            )

            // Quick Hardware & System Controls Grid
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Device Controls", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        icon = if (telemetry.flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        label = if (telemetry.flashlightOn) "Torch ON" else "Torch OFF",
                        active = telemetry.flashlightOn,
                        onClick = { viewModel.toggleFlashlightDirect() },
                        modifier = Modifier.weight(1f).testTag("tile_flashlight")
                    )
                    QuickActionTile(
                        icon = Icons.Default.CameraAlt,
                        label = "Camera",
                        active = false,
                        onClick = { viewModel.phoneControl.openCamera() },
                        modifier = Modifier.weight(1f).testTag("tile_camera")
                    )
                    QuickActionTile(
                        icon = Icons.Default.Alarm,
                        label = "Alarm 7AM",
                        active = false,
                        onClick = { viewModel.phoneControl.setAlarm("Alexa Alarm", "07:00") },
                        modifier = Modifier.weight(1f).testTag("tile_alarm")
                    )
                    QuickActionTile(
                        icon = Icons.Default.Timer,
                        label = "Timer 5m",
                        active = false,
                        onClick = { viewModel.phoneControl.setTimer("Alexa Timer", "300") },
                        modifier = Modifier.weight(1f).testTag("tile_timer")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Media Volume Slider
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = holo.primaryGlow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Media Volume: ${telemetry.mediaVolumePercent}%", style = MaterialTheme.typography.bodyMedium)
                }
                Slider(
                    value = telemetry.mediaVolumePercent / 100f,
                    onValueChange = { viewModel.setVolumeDirect((it * 100).toInt()) },
                    colors = SliderDefaults.colors(
                        thumbColor = holo.primaryGlow,
                        activeTrackColor = holo.primaryGlow
                    ),
                    modifier = Modifier.testTag("volume_slider")
                )

                // Music Playback Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Music Playback", style = MaterialTheme.typography.bodyMedium, color = holo.textMuted)
                    IconButton(onClick = { viewModel.controlMusicDirect("PREVIOUS") }) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", tint = holo.primaryGlow)
                    }
                    IconButton(onClick = { viewModel.controlMusicDirect("PLAY_PAUSE") }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play or pause", tint = holo.primaryGlow)
                    }
                    IconButton(onClick = { viewModel.controlMusicDirect("NEXT") }) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next track", tint = holo.primaryGlow)
                    }
                }
            }

            // Battery, Network, Weather Telemetry
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Live Diagnostics & Weather", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BatteryChargingFull, null, tint = holo.primaryGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "Battery"})")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Wifi, null, tint = holo.secondaryGlow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(telemetry.networkStatus.transportLabel)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.WbSunny, null, tint = holo.tertiaryAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = telemetry.weather?.let {
                                "${it.temperatureC}°C • ${it.conditionLabel} • Wind ${it.windKmh} km/h"
                            } ?: (telemetry.weatherError ?: "Loading weather..."),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    OutlinedButton(onClick = { viewModel.refreshWeather() }) {
                        Text("Refresh")
                    }
                }
            }

            // Phone Call with Confirmation + Web Search
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Confirmed Call & Web Search", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = callTarget,
                        onValueChange = { callTarget = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("call_number_input")
                    )
                    Button(
                        onClick = {
                            if (callTarget.isNotBlank()) {
                                viewModel.sendCommand("Call $callTarget")
                                callTarget = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
                        modifier = Modifier.testTag("call_confirm_trigger")
                    ) {
                        Icon(Icons.Default.Call, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Web search query") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("web_search_input")
                    )
                    Button(
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                viewModel.phoneControl.openWebSearch(searchQuery)
                            }
                        },
                        modifier = Modifier.testTag("web_search_button")
                    ) {
                        Icon(Icons.Default.Search, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Search")
                    }
                }
            }

            // Settings Page Shortcuts
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("System Settings Shortcuts", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "WIFI" to Icons.Default.Wifi,
                        "BLUETOOTH" to Icons.Default.Bluetooth,
                        "DISPLAY" to Icons.Default.WbSunny,
                        "SOUND" to Icons.AutoMirrored.Filled.VolumeUp,
                        "GENERAL" to Icons.Default.Settings
                    ).forEach { (key, icon) ->
                        OutlinedButton(onClick = { viewModel.phoneControl.openSettingsPage(key) }) {
                            Icon(icon, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(key)
                        }
                    }
                }
            }

            // Notification Reader
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = holo.primaryGlow)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Notification Reader", style = MaterialTheme.typography.titleMedium)
                    }
                    OutlinedButton(
                        onClick = { AlexaNotificationListenerService.openNotificationAccessSettings(context) }
                    ) {
                        Text(if (telemetry.notificationAccessGranted) "Enabled" else "Grant Access")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = if (telemetry.notificationAccessGranted) {
                            "No recent notifications captured yet. Notifications are buffered locally in memory only while ALEXA runs."
                        } else {
                            "Disclosure: Notification Access is optional and used strictly on-device when you ask ALEXA to read incoming alerts aloud. Notification contents are never synced to the cloud unless you ask a follow-up prompt."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = holo.textMuted
                    )
                } else {
                    notifications.take(5).forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = holo.chipSurface,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${n.appName} • ${n.title}", style = MaterialTheme.typography.labelMedium, color = holo.primaryGlow)
                                if (n.text.isNotBlank()) {
                                    Text(n.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Installed Applications Launcher
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Apps, null, tint = holo.primaryGlow)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Installed Applications (${installedApps.size})", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    placeholder = { Text("Filter installed apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                val filtered = installedApps.filter {
                    appFilter.isBlank() || it.label.contains(appFilter, ignoreCase = true)
                }.take(16)
                if (filtered.isEmpty()) {
                    Text("No matching launchable apps found.", style = MaterialTheme.typography.bodyMedium, color = holo.textMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filtered.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { app ->
                                    OutlinedButton(
                                        onClick = { viewModel.phoneControl.launchApp(app.packageName) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val holo = LocalAlexaHoloColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (active) holo.primaryGlow.copy(alpha = 0.22f) else holo.chipSurface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) holo.primaryGlow else holo.textPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) holo.primaryGlow else holo.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
