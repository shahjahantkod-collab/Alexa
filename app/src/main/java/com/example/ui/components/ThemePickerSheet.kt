package com.example.ui.components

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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaThemeId
import com.example.domain.model.AssistantStatus
import com.example.ui.theme.LocalAlexaHoloColors
import com.example.ui.theme.holoColorsFor
import com.example.ui.theme.typographyFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePickerSheet(
    currentTheme: AlexaThemeId,
    onSelectTheme: (AlexaThemeId) -> Unit,
    onDismiss: () -> Unit
) {
    val activeHolo = LocalAlexaHoloColors.current
    var previewThemeId by remember(currentTheme) { mutableStateOf(currentTheme) }
    var previewStatus by remember { mutableStateOf(AssistantStatus.LISTENING) }
    val previewHolo = holoColorsFor(previewThemeId)
    val previewTypo = typographyFor(previewThemeId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = activeHolo.bgElevated,
        contentColor = activeHolo.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = activeHolo.primaryGlow
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ALEXA THEME STUDIO",
                        style = MaterialTheme.typography.titleLarge,
                        color = activeHolo.primaryGlow
                    )
                    Text(
                        text = "Preview all 5 complete UI systems live before applying",
                        style = MaterialTheme.typography.bodyMedium,
                        color = activeHolo.textMuted
                    )
                }
            }

            // Live Interactive Theme Preview Card
            Surface(
                shape = previewHolo.cardShape,
                color = previewHolo.bgDeep,
                border = BorderStroke(1.5.dp, previewHolo.primaryGlow.copy(alpha = 0.78f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_live_preview_card")
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(236.dp)) {
                    ThemeAnimatedBackground(overrideHolo = previewHolo) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "ALEXA",
                                        style = previewTypo.titleLarge,
                                        color = previewHolo.primaryGlow
                                    )
                                    Text(
                                        text = "${previewThemeId.title} • ${previewHolo.styleLabel}",
                                        style = previewTypo.labelSmall,
                                        color = previewHolo.textMuted
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = previewHolo.chipSurface,
                                        border = BorderStroke(1.dp, previewHolo.borderGlow)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (previewHolo.isLight) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                contentDescription = null,
                                                tint = previewHolo.primaryGlow,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (previewHolo.isLight) "LIGHT" else "DARK",
                                                style = previewTypo.labelSmall,
                                                color = previewHolo.textPrimary
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = previewHolo.chipSurface,
                                        border = BorderStroke(1.dp, previewHolo.borderGlow)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.BatteryChargingFull, null, tint = previewHolo.primaryGlow, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Icon(Icons.Default.Wifi, null, tint = previewHolo.secondaryGlow, modifier = Modifier.size(12.dp))
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AnimatedAiCoreOrb(
                                    status = previewStatus,
                                    audioLevel = if (previewStatus == AssistantStatus.IDLE) 0.1f else 0.58f,
                                    size = 94.dp,
                                    onClick = {
                                        val states = AssistantStatus.entries
                                        previewStatus = states[(previewStatus.ordinal + 1) % states.size]
                                    },
                                    overrideHolo = previewHolo,
                                    showLabel = false
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    HoloGlassCard(
                                        glowBorder = true,
                                        overrideHolo = previewHolo,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Systems ready (${previewStatus.label})",
                                            style = previewTypo.labelMedium,
                                            color = previewHolo.textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        SoundWaveVisualizer(
                                            status = previewStatus,
                                            audioLevel = 0.62f,
                                            overrideHolo = previewHolo,
                                            modifier = Modifier.height(26.dp)
                                        )
                                    }
                                }
                            }

                            // Animation state preview toggles + sample theme button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AssistantStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = previewStatus == st,
                                            onClick = { previewStatus = st },
                                            label = {
                                                Text(
                                                    st.name.take(4),
                                                    style = previewTypo.labelSmall
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = previewHolo.chipSurface,
                                                labelColor = previewHolo.textMuted,
                                                selectedContainerColor = previewHolo.primaryGlow.copy(alpha = 0.25f),
                                                selectedLabelColor = previewHolo.primaryGlow
                                            )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(previewHolo.buttonShape)
                                        .background(
                                            Brush.linearGradient(listOf(previewHolo.primaryGlow, previewHolo.secondaryGlow))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = previewHolo.onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5 Theme Choices
            AlexaThemeId.entries.forEach { themeId ->
                val itemHolo = holoColorsFor(themeId)
                val isPreviewed = themeId == previewThemeId
                val isApplied = themeId == currentTheme
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemHolo.cardShape)
                        .clickable { previewThemeId = themeId }
                        .testTag("theme_option_${themeId.name.lowercase()}"),
                    shape = itemHolo.cardShape,
                    color = if (isPreviewed) activeHolo.primaryGlow.copy(alpha = 0.14f) else activeHolo.bgDeep.copy(alpha = 0.65f),
                    border = BorderStroke(
                        width = if (isPreviewed) 1.8.dp else 1.dp,
                        color = if (isPreviewed) itemHolo.primaryGlow else activeHolo.borderGlow.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(itemHolo.swatchPreviewStart, itemHolo.swatchPreviewEnd)
                                    )
                                )
                                .border(1.5.dp, activeHolo.textPrimary.copy(alpha = 0.45f), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = themeId.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeHolo.textPrimary
                                )
                                if (isApplied) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = itemHolo.primaryGlow.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = itemHolo.primaryGlow,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${themeId.subtitle} • ${themeId.badge}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = activeHolo.textMuted
                            )
                        }
                        if (isPreviewed) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Previewing theme",
                                tint = itemHolo.primaryGlow
                            )
                        }
                    }
                }
            }

            // Apply / Cancel Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("theme_picker_close_button")
                ) {
                    Text("Close")
                }
                Button(
                    onClick = {
                        onSelectTheme(previewThemeId)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = previewHolo.primaryGlow,
                        contentColor = previewHolo.onAccent
                    ),
                    shape = previewHolo.buttonShape,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("apply_theme_button")
                ) {
                    Text(
                        text = if (previewThemeId == currentTheme) "Keep ${previewThemeId.title}" else "Apply ${previewThemeId.title}"
                    )
                }
            }
        }
    }
}
