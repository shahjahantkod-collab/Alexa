package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.preferences.UserPreferences
import com.example.domain.model.AiEngineMode
import com.example.domain.model.AlexaLanguage
import com.example.domain.model.AlexaThemeId
import com.example.domain.model.VoiceGender
import com.example.system.AlexaNotificationListenerService
import com.example.ui.AlexaViewModel
import com.example.ui.theme.LocalAlexaHoloColors
import com.example.ui.theme.holoColorsFor

import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.PrivacyTip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: AlexaViewModel,
    prefs: UserPreferences,
    notificationAccessGranted: Boolean,
    onOpenThemeStudio: () -> Unit,
    onDismiss: () -> Unit
) {
    val holo = LocalAlexaHoloColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var nameInput by remember(prefs.preferredTitle) { mutableStateOf(prefs.preferredTitle) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = holo.bgElevated,
        contentColor = holo.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "ALEXA CORE SETTINGS",
                style = MaterialTheme.typography.titleLarge,
                color = holo.primaryGlow
            )

            // 5 Themes Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionLabel(Icons.Default.Palette, "5 Premium Themes")
                OutlinedButton(
                    onClick = onOpenThemeStudio,
                    modifier = Modifier.testTag("settings_open_theme_studio")
                ) {
                    Text("Live Preview")
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AlexaThemeId.entries.forEach { themeId ->
                    val preview = holoColorsFor(themeId)
                    val selected = prefs.themeId == themeId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(preview.cardShape)
                            .clickable { viewModel.setTheme(themeId) }
                            .testTag("settings_theme_${themeId.name.lowercase()}"),
                        shape = preview.cardShape,
                        color = if (selected) holo.primaryGlow.copy(alpha = 0.14f) else holo.chipSurface,
                        border = BorderStroke(
                            if (selected) 1.6.dp else 1.dp,
                            if (selected) preview.primaryGlow else holo.borderGlow.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(preview.swatchPreviewStart, preview.swatchPreviewEnd)
                                        )
                                    )
                                    .border(1.dp, holo.textPrimary.copy(alpha = 0.4f), CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(themeId.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${themeId.subtitle} • ${themeId.badge}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = holo.textMuted
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Active", tint = preview.primaryGlow)
                            }
                        }
                    }
                }
            }

            // Language Selection
            SectionLabel(Icons.Default.Translate, "Language (Bangla / English / Hindi)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlexaLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = prefs.language == lang,
                        onClick = { viewModel.setLanguage(lang) },
                        label = { Text("${lang.nativeLabel} (${lang.code})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = holo.primaryGlow.copy(alpha = 0.25f),
                            selectedLabelColor = holo.primaryGlow
                        ),
                        modifier = Modifier.testTag("lang_chip_${lang.code.lowercase()}")
                    )
                }
            }

            // Voice Gender
            SectionLabel(Icons.Default.RecordVoiceOver, "AI Voice Profile")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoiceGender.entries.forEach { gender ->
                    FilterChip(
                        selected = prefs.voiceGender == gender,
                        onClick = { viewModel.setVoiceGender(gender) },
                        label = { Text(gender.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = holo.primaryGlow.copy(alpha = 0.25f),
                            selectedLabelColor = holo.primaryGlow
                        ),
                        modifier = Modifier.testTag("voice_gender_${gender.name.lowercase()}")
                    )
                }
            }

            // AI Brain Engine
            SectionLabel(Icons.Default.Memory, "AI Brain Engine")
            var proxyUrlInput by remember(prefs.backendProxyUrl) { mutableStateOf(prefs.backendProxyUrl) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AiEngineMode.entries.forEach { mode ->
                    val selected = prefs.aiEngineMode == mode
                    val readyLabel = if (mode == AiEngineMode.OPENAI_CHATGPT && prefs.backendProxyUrl.isBlank()) {
                        "${mode.subtitle} (Set HTTPS Function URL below)"
                    } else {
                        mode.subtitle
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.setAiEngineMode(mode) }
                            .testTag("engine_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) holo.primaryGlow.copy(alpha = 0.14f) else holo.chipSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) holo.primaryGlow else holo.borderGlow.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleMedium)
                                Text(readyLabel, style = MaterialTheme.typography.bodyMedium, color = holo.textMuted)
                            }
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = holo.primaryGlow)
                            }
                        }
                    }
                }

                if (prefs.aiEngineMode == AiEngineMode.OPENAI_CHATGPT) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = proxyUrlInput,
                            onValueChange = { proxyUrlInput = it },
                            label = { Text("HTTPS Cloud Function URL") },
                            placeholder = { Text("https://.../alexaChatProxy") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("proxy_url_input")
                        )
                        Button(
                            onClick = { viewModel.setBackendProxyUrl(proxyUrlInput) },
                            modifier = Modifier.testTag("save_proxy_url_button")
                        ) {
                            Text("Save")
                        }
                    }
                }
            }

            // Voice & Hands-Free Toggles
            ToggleRow(
                title = "Wake Word: \"Hey Alexa\"",
                subtitle = "Hands-free foreground listening",
                checked = prefs.wakeWordEnabled,
                onCheckedChange = { viewModel.setWakeWordEnabled(it) },
                testTag = "toggle_wake_word"
            )
            ToggleRow(
                title = "Continuous Conversation Mode",
                subtitle = "Automatically listen after Alexa replies",
                checked = prefs.continuousConversation,
                onCheckedChange = { viewModel.setContinuousConversation(it) },
                testTag = "toggle_continuous_mode"
            )
            ToggleRow(
                title = "Speak Answers Aloud",
                subtitle = "Voice playback for typed & spoken prompts",
                checked = prefs.autoSpeakReplies,
                onCheckedChange = { viewModel.setAutoSpeakReplies(it) },
                testTag = "toggle_auto_speak"
            )

            // Preferred Title
            SectionLabel(Icons.Default.Person, "Personalized Greeting Name")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Your Name / Title") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("preferred_name_input")
                )
                Button(
                    onClick = { viewModel.setPreferredTitle(nameInput) },
                    modifier = Modifier.testTag("save_name_button")
                ) {
                    Text("Save")
                }
            }

            // Notification Listener Access
            SectionLabel(Icons.Default.NotificationsActive, "Notification Reader Access")
            OutlinedButton(
                onClick = { AlexaNotificationListenerService.openNotificationAccessSettings(context) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_notification_access_button")
            ) {
                Text(
                    if (notificationAccessGranted) {
                        "Notification Access Enabled (Manage)"
                    } else {
                        "Enable Notification Reader Permission"
                    }
                )
            }

            // Privacy & Play Data Safety Disclosure
            SectionLabel(Icons.Default.PrivacyTip, "Privacy & Permissions")
            Surface(
                shape = holo.cardShape,
                color = holo.chipSurface,
                border = BorderStroke(1.dp, holo.borderGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("privacy_disclosure_card")
            ) {
                Text(
                    text = "ALEXA requests Microphone only for voice commands, Coarse Location only for local weather, and optional Notification Access only when you ask to read alerts aloud. Chat history, tasks, reminders, notes, and smart-home configs are stored privately under your Google account via Firebase Firestore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = holo.textMuted,
                    modifier = Modifier.padding(14.dp)
                )
            }

            // Developer Branding
            SectionLabel(Icons.Default.Code, "Developer")
            Surface(
                shape = holo.cardShape,
                color = holo.chipSurface,
                border = BorderStroke(1.dp, holo.borderGlow),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        runCatching {
                            val fbIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.facebook.com/yourlovetheking")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(fbIntent)
                        }
                    }
                    .testTag("developer_branding_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Made Shahjahan",
                            style = MaterialTheme.typography.titleMedium,
                            color = holo.primaryGlow
                        )
                        Text(
                            text = "Facebook: yourlovetheking",
                            style = MaterialTheme.typography.bodyMedium,
                            color = holo.textMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open Facebook profile yourlovetheking",
                        tint = holo.primaryGlow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = {
                    signOutUser(credentialManager, scope) {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}

@Composable
private fun SectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    val holo = LocalAlexaHoloColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = holo.primaryGlow, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = holo.primaryGlow)
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val holo = LocalAlexaHoloColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = holo.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
