package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaThemeId
import com.example.ui.theme.AlexaHoloColors
import com.example.ui.theme.LocalAlexaHoloColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarNode(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val driftSpeed: Float
)

@Composable
fun ThemeAnimatedBackground(
    modifier: Modifier = Modifier,
    overrideHolo: AlexaHoloColors? = null,
    content: @Composable () -> Unit
) {
    val holo = overrideHolo ?: LocalAlexaHoloColors.current
    val transition = rememberInfiniteTransition(label = "bg_ambient_${holo.id.name}")

    val sweepProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing)
        ),
        label = "bg_sweep"
    )

    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_pulse"
    )

    val stars = remember {
        List(48) { idx ->
            val fx = ((idx * 37 + 13) % 97) / 97f
            val fy = ((idx * 53 + 29) % 89) / 89f
            val r = if (idx % 7 == 0) 2.2f else if (idx % 3 == 0) 1.4f else 0.9f
            val ph = (idx * 0.43f)
            val sp = if (idx % 2 == 0) 0.03f else 0.015f
            StarNode(fx, fy, r, ph, sp)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(holo.bgDeep)
            .drawBehind {
                when (holo.id) {
                    AlexaThemeId.JARVIS_BLUE -> drawJarvisHudBackground(holo, sweepProgress, pulse)
                    AlexaThemeId.CYBERPUNK_NEON -> drawCyberpunkBackground(holo, sweepProgress, pulse)
                    AlexaThemeId.LUXURY_GOLD -> drawLuxuryGoldBackground(holo, sweepProgress, pulse, stars)
                    AlexaThemeId.FUTURE_SILVER -> drawFutureSilverBackground(holo, pulse)
                    AlexaThemeId.GALAXY_AI -> drawGalaxySpaceBackground(holo, sweepProgress, pulse, stars)
                }
            }
    ) {
        content()
    }
}

private fun DrawScope.drawJarvisHudBackground(
    holo: AlexaHoloColors,
    sweep: Float,
    pulse: Float
) {
    // Deep holographic top aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.secondaryGlow.copy(alpha = 0.22f),
                holo.primaryGlow.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.24f),
            radius = size.maxDimension * 0.65f
        )
    )
    // Technical HUD coordinate grid
    val step = 42.dp.toPx()
    val gridColor = holo.primaryGlow.copy(alpha = 0.055f)
    var x = 0f
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
    // Rotating subtle HUD radar arc behind top core
    val radarCenter = Offset(size.width * 0.5f, size.height * 0.28f)
    val radarR = size.minDimension * 0.44f
    drawCircle(
        color = holo.primaryGlow.copy(alpha = 0.08f),
        radius = radarR,
        center = radarCenter,
        style = Stroke(width = 1.dp.toPx())
    )
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color.Transparent,
                holo.primaryGlow.copy(alpha = 0.14f + 0.04f * sin(pulse)),
                Color.Transparent
            ),
            center = radarCenter
        ),
        startAngle = sweep * 360f,
        sweepAngle = 70f,
        useCenter = true,
        topLeft = Offset(radarCenter.x - radarR, radarCenter.y - radarR),
        size = Size(radarR * 2f, radarR * 2f)
    )
}

private fun DrawScope.drawCyberpunkBackground(
    holo: AlexaHoloColors,
    sweep: Float,
    pulse: Float
) {
    // Dual neon corner plasma blooms
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(holo.primaryGlow.copy(alpha = 0.24f), Color.Transparent),
            center = Offset(size.width * 0.15f, size.height * 0.18f),
            radius = size.maxDimension * 0.55f
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(holo.secondaryGlow.copy(alpha = 0.20f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.78f),
            radius = size.maxDimension * 0.52f
        )
    )
    // Cyber diagonal neon beams
    val diagColor = holo.tertiaryAccent.copy(alpha = 0.06f)
    val gap = 64.dp.toPx()
    var d = -size.height
    while (d < size.width + size.height) {
        drawLine(
            color = diagColor,
            start = Offset(d, 0f),
            end = Offset(d - size.height * 0.45f, size.height),
            strokeWidth = 1.2f
        )
        d += gap
    }
    // Animated horizontal cyber laser scanline
    val scanY = (sweep * size.height)
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, holo.secondaryGlow.copy(alpha = 0.35f), holo.primaryGlow.copy(alpha = 0.35f), Color.Transparent)
        ),
        start = Offset(0f, scanY),
        end = Offset(size.width, scanY),
        strokeWidth = 2.dp.toPx()
    )
    // Lower perspective cyber floor lines
    val horizonY = size.height * 0.82f
    for (i in 0..4) {
        val lineY = horizonY + i * (size.height * 0.045f)
        drawLine(
            color = holo.primaryGlow.copy(alpha = 0.08f + 0.03f * sin(pulse + i)),
            start = Offset(0f, lineY),
            end = Offset(size.width, lineY),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawLuxuryGoldBackground(
    holo: AlexaHoloColors,
    sweep: Float,
    pulse: Float,
    motes: List<StarNode>
) {
    // Rich matte obsidian-to-warm-champagne top highlight
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF141009),
                holo.bgDeep,
                Color(0xFF0E0B07)
            )
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.primaryGlow.copy(alpha = 0.14f),
                holo.secondaryGlow.copy(alpha = 0.05f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.25f),
            radius = size.maxDimension * 0.55f
        )
    )
    // Subtle luxury atelier hairline frame
    val inset = 10.dp.toPx()
    drawRect(
        color = holo.primaryGlow.copy(alpha = 0.14f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2f, size.height - inset * 2f),
        style = Stroke(width = 0.8.dp.toPx())
    )
    // Slow shimmering champagne dust motes
    motes.take(22).forEach { m ->
        val twinkle = (0.2f + 0.35f * (0.5f + 0.5f * sin(pulse + m.phase)))
        val yPos = ((m.yFrac + sweep * m.driftSpeed) % 1f) * size.height
        drawCircle(
            color = holo.secondaryGlow.copy(alpha = twinkle),
            radius = (m.radiusDp * 0.85f).dp.toPx(),
            center = Offset(m.xFrac * size.width, yPos)
        )
    }
}

private fun DrawScope.drawFutureSilverBackground(
    holo: AlexaHoloColors,
    pulse: Float
) {
    // Clean alabaster-to-ice-silver atmospheric gradient
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFF8FBFF),
                holo.bgDeep,
                Color(0xFFE7F0FA)
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    // Soft ice-blue atmospheric light blooms
    val drift = sin(pulse) * 14.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.secondaryGlow.copy(alpha = 0.20f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.78f + drift, size.height * 0.16f),
            radius = size.maxDimension * 0.45f
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.primaryGlow.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.18f - drift, size.height * 0.75f),
            radius = size.maxDimension * 0.40f
        )
    )
    // Minimal architectural silver concentric rings
    val center = Offset(size.width * 0.5f, size.height * 0.28f)
    drawCircle(
        color = Color(0xFFCBD8E8).copy(alpha = 0.55f),
        radius = size.minDimension * 0.42f,
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    drawCircle(
        color = Color(0xFFCBD8E8).copy(alpha = 0.35f),
        radius = size.minDimension * 0.58f,
        center = center,
        style = Stroke(width = 0.8.dp.toPx())
    )
}

private fun DrawScope.drawGalaxySpaceBackground(
    holo: AlexaHoloColors,
    sweep: Float,
    pulse: Float,
    stars: List<StarNode>
) {
    // Multi-layered cosmic nebula clouds
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.primaryGlow.copy(alpha = 0.26f),
                holo.secondaryGlow.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.32f, size.height * 0.24f),
            radius = size.maxDimension * 0.58f
        )
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.tertiaryAccent.copy(alpha = 0.16f),
                holo.secondaryGlow.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.78f, size.height * 0.68f),
            radius = size.maxDimension * 0.50f
        )
    )
    // Floating twinkling starfield
    stars.forEach { star ->
        val twinkle = 0.32f + 0.68f * (0.5f + 0.5f * sin(pulse * 1.4f + star.phase))
        val cx = ((star.xFrac + sweep * star.driftSpeed) % 1f) * size.width
        val cy = star.yFrac * size.height
        val rPx = star.radiusDp.dp.toPx()
        drawCircle(
            color = Color.White.copy(alpha = twinkle),
            radius = rPx,
            center = Offset(cx, cy)
        )
        if (star.radiusDp > 1.8f) {
            drawCircle(
                color = holo.secondaryGlow.copy(alpha = twinkle * 0.35f),
                radius = rPx * 2.8f,
                center = Offset(cx, cy)
            )
        }
    }
}
