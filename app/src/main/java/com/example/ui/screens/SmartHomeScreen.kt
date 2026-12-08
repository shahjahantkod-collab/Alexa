package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WindPower
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AutomationRoutine
import com.example.domain.model.DeviceProtocol
import com.example.domain.model.SmartDevice
import com.example.domain.model.SmartDeviceType
import com.example.domain.model.UiState
import com.example.ui.AlexaViewModel
import com.example.ui.components.HoloGlassCard
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun SmartHomeScreen(
    viewModel: AlexaViewModel,
    devicesState: UiState<List<SmartDevice>>,
    routinesState: UiState<List<AutomationRoutine>>
) {
    val holo = LocalAlexaHoloColors.current
    var protocolFilter by remember { mutableStateOf<String?>(null) }
    var showAddDevice by remember { mutableStateOf(false) }
    var showAddRoutine by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("SMART HOME & MATTER", style = MaterialTheme.typography.titleLarge, color = holo.primaryGlow)
                    Text("Wi-Fi, Matter & Custom Routines", style = MaterialTheme.typography.labelSmall, color = holo.textMuted)
                }
                Button(
                    onClick = { showAddDevice = true },
                    colors = ButtonDefaults.buttonColors(containerColor = holo.primaryGlow, contentColor = holo.onAccent),
                    modifier = Modifier.testTag("add_device_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Device")
                }
            }

            // Protocol filter chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = protocolFilter == null,
                    onClick = { protocolFilter = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = protocolFilter == "WIFI",
                    onClick = { protocolFilter = "WIFI" },
                    label = { Text("Wi-Fi") }
                )
                FilterChip(
                    selected = protocolFilter == "MATTER",
                    onClick = { protocolFilter = "MATTER" },
                    label = { Text("Matter") }
                )
            }

            when (devicesState) {
                is UiState.Loading -> CircularProgressIndicator(color = holo.primaryGlow)
                is UiState.Error -> Text(devicesState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    val filtered = devicesState.data.filter {
                        protocolFilter == null || it.protocol == protocolFilter
                    }
                    if (filtered.isEmpty()) {
                        HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No Smart Home devices registered yet.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Tap '+ Device' to pair a Wi-Fi or Matter smart light, plug, fan, AC, or TV for voice & HUD control.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = holo.textMuted
                            )
                        }
                    } else {
                        filtered.forEach { device ->
                            SmartDeviceCard(device = device, viewModel = viewModel)
                        }
                    }
                }
            }

            // Automation Routines
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("AUTOMATION ROUTINES", style = MaterialTheme.typography.titleLarge, color = holo.secondaryGlow)
                OutlinedButton(
                    onClick = { showAddRoutine = true },
                    modifier = Modifier.testTag("add_routine_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Routine")
                }
            }

            when (routinesState) {
                is UiState.Loading -> CircularProgressIndicator(color = holo.secondaryGlow)
                is UiState.Error -> Text(routinesState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    if (routinesState.data.isEmpty()) {
                        HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "Create voice routines like \"Good Night\" or \"Focus Mode\" to control multiple devices at once.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = holo.textMuted
                            )
                        }
                    } else {
                        routinesState.data.forEach { routine ->
                            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(routine.name, style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                                        Text(
                                            "Trigger: \"${routine.triggerPhrase}\"",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = holo.secondaryGlow
                                        )
                                        Text(
                                            routine.actionSummary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = holo.textMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.runRoutineNow(routine) },
                                        modifier = Modifier.testTag("run_routine_${routine.id}")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Run routine", tint = holo.primaryGlow)
                                    }
                                    IconButton(onClick = { viewModel.deleteRoutine(routine.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete routine", tint = holo.textMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAddDevice) {
        AddDeviceDialog(
            onDismiss = { showAddDevice = false },
            onConfirm = { name, type, proto, room ->
                viewModel.addSmartDevice(name, type, proto, room)
                showAddDevice = false
            }
        )
    }

    if (showAddRoutine) {
        AddRoutineDialog(
            onDismiss = { showAddRoutine = false },
            onConfirm = { name, trigger, summary, target ->
                viewModel.addRoutine(name, trigger, summary, target)
                showAddRoutine = false
            }
        )
    }
}

@Composable
private fun SmartDeviceCard(
    device: SmartDevice,
    viewModel: AlexaViewModel
) {
    val holo = LocalAlexaHoloColors.current
    val icon = when (SmartDeviceType.fromRaw(device.deviceType)) {
        SmartDeviceType.LIGHT -> Icons.Default.Lightbulb
        SmartDeviceType.PLUG -> Icons.Default.Power
        SmartDeviceType.FAN -> Icons.Default.WindPower
        SmartDeviceType.AC -> Icons.Default.AcUnit
        SmartDeviceType.TV -> Icons.Default.Tv
    }

    HoloGlassCard(glowBorder = device.powerOn, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = device.deviceType,
                tint = if (device.powerOn) holo.primaryGlow else holo.textMuted,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(device.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${device.room} • ${device.protocol} • ${device.deviceType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = holo.textMuted
                )
            }
            Switch(
                checked = device.powerOn,
                onCheckedChange = { on -> viewModel.updateSmartDevice(device, powerOn = on) },
                modifier = Modifier.testTag("device_switch_${device.id}")
            )
            IconButton(onClick = { viewModel.deleteSmartDevice(device.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Remove device", tint = holo.textMuted)
            }
        }

        if (device.deviceType == "LIGHT" || device.deviceType == "FAN" || device.deviceType == "TV") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when (device.deviceType) {
                    "LIGHT" -> "Brightness: ${device.level}%"
                    "FAN" -> "Speed: ${device.level}%"
                    else -> "Volume: ${device.level}%"
                },
                style = MaterialTheme.typography.labelMedium,
                color = holo.textMuted
            )
            Slider(
                value = device.level / 100f,
                onValueChange = { v ->
                    viewModel.updateSmartDevice(device, level = (v * 100).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = holo.primaryGlow,
                    activeTrackColor = holo.primaryGlow
                )
            )
        } else if (device.deviceType == "AC") {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Target Temp:", style = MaterialTheme.typography.bodyMedium, color = holo.textMuted)
                IconButton(
                    onClick = {
                        viewModel.updateSmartDevice(device, temperature = (device.temperature - 1).coerceAtLeast(16))
                    }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease temp", tint = holo.primaryGlow)
                }
                Text("${device.temperature}°C", style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
                IconButton(
                    onClick = {
                        viewModel.updateSmartDevice(device, temperature = (device.temperature + 1).coerceAtMost(32))
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase temp", tint = holo.primaryGlow)
                }
            }
        }
    }
}

@Composable
private fun AddDeviceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: String, protocol: String, room: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var room by remember { mutableStateOf("Living Room") }
    var selectedType by remember { mutableStateOf(SmartDeviceType.LIGHT) }
    var selectedProto by remember { mutableStateOf(DeviceProtocol.MATTER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Smart Device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Device Name (e.g. Halo Lamp)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room") },
                    singleLine = true
                )
                Text("Type", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmartDeviceType.entries.take(3).forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.name) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmartDeviceType.entries.drop(3).forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t.name) }
                        )
                    }
                }
                Text("Protocol", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DeviceProtocol.entries.forEach { p ->
                        FilterChip(
                            selected = selectedProto == p,
                            onClick = { selectedProto = p },
                            label = { Text(p.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name, selectedType.name, selectedProto.name, room)
                }
            ) {
                Text("Pair")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRoutineDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, trigger: String, summary: String, target: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("Turn on lights and fan") }
    var target by remember { mutableStateOf("ALL") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Automation Routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true)
                OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Voice Trigger Phrase") }, singleLine = true)
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Action Summary") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "LIGHT", "AC", "FAN").forEach { t ->
                        FilterChip(selected = target == t, onClick = { target = t }, label = { Text(t) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && trigger.isNotBlank()) onConfirm(name, trigger, summary, target)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
