package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaThemeId
import com.example.ui.theme.AlexaHoloColors
import com.example.ui.theme.LocalAlexaHoloColors

@Composable
fun HolographicBackground(
    modifier: Modifier = Modifier,
    overrideHolo: AlexaHoloColors? = null,
    content: @Composable () -> Unit
) {
    ThemeAnimatedBackground(
        modifier = modifier,
        overrideHolo = overrideHolo,
        content = content
    )
}

@Composable
fun HoloGlassCard(
    modifier: Modifier = Modifier,
    glowBorder: Boolean = false,
    overrideHolo: AlexaHoloColors? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val holo = overrideHolo ?: LocalAlexaHoloColors.current
    val borderColor = if (glowBorder) {
        holo.primaryGlow.copy(alpha = if (holo.isLight) 0.85f else 0.78f)
    } else {
        holo.borderGlow
    }

    val cornerReticleModifier = when (holo.id) {
        AlexaThemeId.JARVIS_BLUE -> Modifier.drawWithContent {
            drawContent()
            val len = 10.dp.toPx()
            val stroke = 1.8.dp.toPx()
            val c = holo.primaryGlow.copy(alpha = 0.85f)
            // Top-left & bottom-right HUD corner reticles
            drawLine(c, Offset(0f, len), Offset.Zero, strokeWidth = stroke)
            drawLine(c, Offset.Zero, Offset(len, 0f), strokeWidth = stroke)
            drawLine(c, Offset(size.width - len, size.height), Offset(size.width, size.height), strokeWidth = stroke)
            drawLine(c, Offset(size.width, size.height - len), Offset(size.width, size.height), strokeWidth = stroke)
        }
        AlexaThemeId.CYBERPUNK_NEON -> Modifier.drawWithContent {
            drawContent()
            val c = holo.secondaryGlow.copy(alpha = 0.75f)
            drawLine(c, Offset(size.width * 0.65f, 0f), Offset(size.width * 0.92f, 0f), strokeWidth = 2.dp.toPx())
        }
        else -> Modifier
    }

    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(cornerReticleModifier),
        shape = holo.cardShape,
        color = holo.cardGlass,
        border = BorderStroke(
            width = if (glowBorder) holo.borderWidth + 0.5.dp else holo.borderWidth,
            color = borderColor
        ),
        tonalElevation = if (holo.isLight) 3.dp else 4.dp,
        shadowElevation = if (holo.isLight) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}
