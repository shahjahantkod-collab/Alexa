package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.AssistantStatus
import com.example.domain.model.ChatMessage
import com.example.domain.model.UiState
import com.example.ui.AlexaViewModel
import com.example.ui.DeviceTelemetry
import com.example.ui.components.AnimatedAiCoreOrb
import com.example.ui.components.HoloGlassCard
import com.example.ui.components.SoundWaveVisualizer
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun DashboardScreen(
    viewModel: AlexaViewModel,
    prefs: UserPreferences,
    status: AssistantStatus,
    audioLevel: Float,
    partialTranscript: String,
    telemetry: DeviceTelemetry,
    messagesState: UiState<List<ChatMessage>>,
    statusBanner: String?,
    onOpenThemePicker: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChatTab: () -> Unit
) {
    val holo = LocalAlexaHoloColors.current
    var commandText by remember { mutableStateOf("") }

    val quickPrompts = remember(prefs.language) {
        when (prefs.language) {
            AlexaLanguage.BN -> listOf(
                "আজকের আবহাওয়া কেমন?",
                "টর্চলাইট চালু করো",
                "ব্যাটারি কত শতাংশ?",
                "হিন্দিতে অনুবাদ করো: আমি ভালো আছি",
                "আমার জন্য একটি নোট রাখো"
            )
            AlexaLanguage.HI -> listOf(
                "आज का मौसम कैसा है?",
                "फ्लैशलाइट चालू करो",
                "बैटरी कितनी प्रतिशत है?",
                "बंगाली में अनुवाद करें: मैं ठीक हूँ",
                "एक नया रिमाइंडर सेट करें"
            )
            AlexaLanguage.EN -> listOf(
                "What's the weather today?",
                "Toggle flashlight",
                "Check battery & network",
                "Translate 'Good morning' to Bangla & Hindi",
                "Summarize quantum computing simply",
                "Calculate 18% tip on 2450"
            )
        }
    }

    val latestMessages = (messagesState as? UiState.Success)?.data.orEmpty().takeLast(2)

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
            // Top Futuristic HUD Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ALEXA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = holo.primaryGlow
                    )
                    Text(
                        text = "${prefs.aiEngineMode.label} • ${prefs.themeId.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = holo.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick Language Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = holo.cardGlass,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            val next = when (prefs.language) {
                                AlexaLanguage.EN -> AlexaLanguage.BN
                                AlexaLanguage.BN -> AlexaLanguage.HI
                                AlexaLanguage.HI -> AlexaLanguage.EN
                            }
                            viewModel.setLanguage(next)
                        }
                        .testTag("dashboard_language_cycle")
                ) {
                    Text(
                        text = prefs.language.nativeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = holo.primaryGlow,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                IconButton(
                    onClick = onOpenThemePicker,
                    modifier = Modifier.testTag("dashboard_theme_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Switch Theme",
                        tint = holo.primaryGlow
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Open Settings",
                        tint = holo.textPrimary
                    )
                }
            }

            // Personalized Greeting + Telemetry HUD
            HoloGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = viewModel.personalizedGreeting(),
                    style = MaterialTheme.typography.titleMedium,
                    color = holo.textPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = telemetry.currentTimeDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = holo.secondaryGlow
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryChip(
                        icon = if (telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        text = "${telemetry.batteryPercent}%${if (telemetry.isCharging) " ⚡" else ""}"
                    )
                    TelemetryChip(
                        icon = if (telemetry.networkStatus.connected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        text = telemetry.networkStatus.transportLabel
                    )
                    TelemetryChip(
                        icon = Icons.Default.WbSunny,
                        text = telemetry.weather?.let { "${it.temperatureC}°C ${it.conditionLabel}" }
                            ?: "Weather..."
                    )
                }
            }

            // Error / Status Banner
            AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = holo.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.clearStatusBanner() }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = holo.textPrimary)
                        }
                    }
                }
            }

            // Centerpiece Animated Circular AI Core + Sound Wave Visualizer
            HoloGlassCard(
                glowBorder = status != AssistantStatus.IDLE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = holo.primaryGlow.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "CORE • ${status.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = holo.primaryGlow,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniModeChip(
                                icon = Icons.Default.Hearing,
                                label = "Hey Alexa",
                                active = prefs.wakeWordEnabled,
                                onClick = { viewModel.setWakeWordEnabled(!prefs.wakeWordEnabled) },
                                tag = "wake_word_chip"
                            )
                            MiniModeChip(
                                icon = Icons.Default.Bolt,
                                label = "Continuous",
                                active = prefs.continuousConversation,
                                onClick = { viewModel.setContinuousConversation(!prefs.continuousConversation) },
                                tag = "continuous_chip"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedAiCoreOrb(
                        status = status,
                        audioLevel = audioLevel,
                        size = 204.dp,
                        onClick = {
                            if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
                                viewModel.stopVoiceInput()
                            } else {
                                viewModel.startVoiceInput()
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    SoundWaveVisualizer(
                        status = status,
                        audioLevel = audioLevel
                    )

                    if (partialTranscript.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "\"$partialTranscript\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = holo.tertiaryAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dedicated Glowing Microphone Action Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(holo.buttonShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(holo.primaryGlow, holo.secondaryGlow)
                                    )
                                )
                                .clickable {
                                    if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
                                        viewModel.stopVoiceInput()
                                    } else {
                                        viewModel.startVoiceInput()
                                    }
                                }
                                .testTag("mic_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
                                    Icons.Default.Stop
                                } else {
                                    Icons.Default.Mic
                                },
                                contentDescription = "Microphone",
                                tint = holo.onAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = when (status) {
                                AssistantStatus.IDLE -> "Tap core or mic to speak in ${prefs.language.label}"
                                AssistantStatus.LISTENING -> "Listening... Tap to cancel"
                                AssistantStatus.THINKING -> "Alexa neural brain processing..."
                                AssistantStatus.SPEAKING -> "Speaking reply... Tap to mute"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = holo.textMuted
                        )
                    }
                }
            }

            // Quick Command Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEachIndexed { idx, prompt ->
                    AssistChip(
                        onClick = { viewModel.sendCommand(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.bodyMedium) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = holo.cardGlass,
                            labelColor = holo.textPrimary
                        ),
                        modifier = Modifier.testTag("quick_prompt_$idx")
                    )
                }
            }

            // Direct Text Command Input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = commandText,
                    onValueChange = { commandText = it },
                    placeholder = { Text("Ask Alexa anything in EN / বাংলা / हिन्दी...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (commandText.isNotBlank()) {
                                viewModel.sendCommand(commandText)
                                commandText = ""
                            }
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = holo.primaryGlow,
                        unfocusedBorderColor = holo.borderGlow,
                        focusedContainerColor = holo.cardGlass,
                        unfocusedContainerColor = holo.cardGlass
                    ),
                    shape = holo.buttonShape,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_command_input")
                )
                IconButton(
                    onClick = {
                        if (commandText.isNotBlank()) {
                            viewModel.sendCommand(commandText)
                            commandText = ""
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .clip(holo.buttonShape)
                        .background(holo.primaryGlow)
                        .testTag("dashboard_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send command",
                        tint = holo.onAccent
                    )
                }
            }

            // Recent Conversation Preview
            HoloGlassCard(
                onClick = onOpenChatTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = holo.primaryGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LATEST DIALOG",
                            style = MaterialTheme.typography.labelMedium,
                            color = holo.primaryGlow
                        )
                    }
                    Text(
                        text = "View All",
                        style = MaterialTheme.typography.labelMedium,
                        color = holo.secondaryGlow
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (latestMessages.isEmpty()) {
                    Text(
                        text = "No conversation turns yet. Tap the glowing core or type a command above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = holo.textMuted
                    )
                } else {
                    latestMessages.forEach { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (msg.role == "USER") "YOU: " else "ALEXA: ",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (msg.role == "USER") holo.secondaryGlow else holo.primaryGlow
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = holo.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (msg.role == "ALEXA") {
                                IconButton(
                                    onClick = { viewModel.speakMessageAloud(msg.text, msg.language) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Speak reply",
                                        tint = holo.primaryGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
private fun TelemetryChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    val holo = LocalAlexaHoloColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(holo.chipSurface)
            .border(1.dp, holo.borderGlow, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = holo.primaryGlow, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = holo.textPrimary)
    }
}

@Composable
private fun MiniModeChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val holo = LocalAlexaHoloColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) holo.primaryGlow.copy(alpha = 0.22f) else holo.chipSurface)
            .border(
                1.dp,
                if (active) holo.primaryGlow else holo.borderGlow.copy(alpha = 0.5f),
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) holo.primaryGlow else holo.textMuted,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) holo.primaryGlow else holo.textMuted
        )
    }
}
