package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LensBlur
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaThemeId
import com.example.domain.model.AssistantStatus
import com.example.ui.theme.AlexaHoloColors
import com.example.ui.theme.LocalAlexaHoloColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedAiCoreOrb(
    status: AssistantStatus,
    audioLevel: Float,
    size: Dp = 216.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    overrideHolo: AlexaHoloColors? = null,
    showLabel: Boolean = true
) {
    val holo = overrideHolo ?: LocalAlexaHoloColors.current
    val transition = rememberInfiniteTransition(label = "core_orb_${holo.id.name}")

    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2800
                    AssistantStatus.LISTENING -> 4500
                    AssistantStatus.SPEAKING -> 5200
                    AssistantStatus.IDLE -> 13000
                },
                easing = LinearEasing
            )
        ),
        label = "outer_angle"
    )

    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (status) {
                    AssistantStatus.THINKING -> 2000
                    AssistantStatus.LISTENING -> 3400
                    AssistantStatus.SPEAKING -> 4000
                    AssistantStatus.IDLE -> 9000
                },
                easing = LinearEasing
            )
        ),
        label = "inner_angle"
    )

    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val reactiveScale = (breathe + audioLevel * 0.16f).coerceIn(0.88f, 1.24f)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("ai_core_orb_button")
            .semantics {
                contentDescription = "Alexa AI Core, status ${status.label}. Tap to speak or stop."
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxR = this.size.minDimension / 2f

            when (holo.id) {
                AlexaThemeId.JARVIS_BLUE -> drawJarvisCore(holo, status, audioLevel, outerAngle, innerAngle, reactiveScale, center, maxR)
                AlexaThemeId.CYBERPUNK_NEON -> drawCyberpunkCore(holo, status, audioLevel, outerAngle, innerAngle, reactiveScale, center, maxR)
                AlexaThemeId.LUXURY_GOLD -> drawLuxuryGoldCore(holo, status, audioLevel, outerAngle, innerAngle, reactiveScale, center, maxR)
                AlexaThemeId.FUTURE_SILVER -> drawFutureSilverCore(holo, status, audioLevel, outerAngle, reactiveScale, center, maxR)
                AlexaThemeId.GALAXY_AI -> drawGalaxyCore(holo, status, audioLevel, outerAngle, innerAngle, reactiveScale, center, maxR)
            }
        }

        val idleIcon = when (holo.id) {
            AlexaThemeId.JARVIS_BLUE -> Icons.Default.AutoAwesome
            AlexaThemeId.CYBERPUNK_NEON -> Icons.Default.AutoAwesome
            AlexaThemeId.LUXURY_GOLD -> Icons.Default.Diamond
            AlexaThemeId.FUTURE_SILVER -> Icons.Default.LensBlur
            AlexaThemeId.GALAXY_AI -> Icons.Default.NightsStay
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when (status) {
                    AssistantStatus.LISTENING -> Icons.Default.Mic
                    AssistantStatus.THINKING -> Icons.Default.Psychology
                    AssistantStatus.SPEAKING -> Icons.Default.GraphicEq
                    AssistantStatus.IDLE -> idleIcon
                },
                contentDescription = null,
                tint = holo.onAccent,
                modifier = Modifier.size(if (size < 130.dp) 20.dp else 30.dp)
            )
            if (showLabel) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when (status) {
                        AssistantStatus.IDLE -> "TAP"
                        AssistantStatus.LISTENING -> "LISTEN"
                        AssistantStatus.THINKING -> "THINK"
                        AssistantStatus.SPEAKING -> "SPEAK"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = holo.onAccent
                )
            }
        }
    }
}

private fun DrawScope.drawJarvisCore(
    holo: AlexaHoloColors,
    status: AssistantStatus,
    audioLevel: Float,
    outerAngle: Float,
    innerAngle: Float,
    reactiveScale: Float,
    center: Offset,
    maxR: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.primaryGlow.copy(alpha = 0.36f + audioLevel * 0.25f),
                holo.secondaryGlow.copy(alpha = 0.16f),
                Color.Transparent
            ),
            center = center,
            radius = maxR
        ),
        radius = maxR * reactiveScale.coerceAtMost(1f),
        center = center
    )

    // Segmented 3D HUD outer arcs
    val outerRingR = maxR * 0.89f
    for (i in 0 until 4) {
        drawArc(
            color = holo.primaryGlow.copy(alpha = if (status == AssistantStatus.IDLE) 0.58f else 0.95f),
            startAngle = outerAngle + i * 90f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = Offset(center.x - outerRingR, center.y - outerRingR),
            size = Size(outerRingR * 2f, outerRingR * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Precision tick ring
    val tickR = maxR * 0.77f
    for (i in 0 until 24) {
        val rad = ((outerAngle * 0.25f + i * 15f) * PI / 180.0)
        val innerTick = tickR - if (i % 3 == 0) 6.dp.toPx() else 3.dp.toPx()
        drawLine(
            color = holo.primaryGlow.copy(alpha = if (i % 3 == 0) 0.75f else 0.30f),
            start = Offset(center.x + (innerTick * cos(rad)).toFloat(), center.y + (innerTick * sin(rad)).toFloat()),
            end = Offset(center.x + (tickR * cos(rad)).toFloat(), center.y + (tickR * sin(rad)).toFloat()),
            strokeWidth = 1.4.dp.toPx()
        )
    }

    // Counter-rotating inner reactor arc
    val innerRingR = maxR * 0.60f
    for (i in 0 until 3) {
        drawArc(
            color = if (status == AssistantStatus.THINKING) holo.tertiaryAccent else holo.secondaryGlow,
            startAngle = innerAngle + i * 120f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = Offset(center.x - innerRingR, center.y - innerRingR),
            size = Size(innerRingR * 2f, innerRingR * 2f),
            style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Glowing 3D Arc-Reactor sphere
    val coreR = maxR * 0.42f * (0.94f + audioLevel * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, holo.primaryGlow, holo.secondaryGlow.copy(alpha = 0.85f), holo.bgElevated),
            center = Offset(center.x - coreR * 0.18f, center.y - coreR * 0.18f),
            radius = coreR * 1.15f
        ),
        radius = coreR,
        center = center
    )
}

private fun DrawScope.drawCyberpunkCore(
    holo: AlexaHoloColors,
    status: AssistantStatus,
    audioLevel: Float,
    outerAngle: Float,
    innerAngle: Float,
    reactiveScale: Float,
    center: Offset,
    maxR: Float
) {
    // Dual neon chromatic aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(holo.primaryGlow.copy(alpha = 0.35f + audioLevel * 0.2f), holo.tertiaryAccent.copy(alpha = 0.16f), Color.Transparent),
            center = center,
            radius = maxR
        ),
        radius = maxR * reactiveScale.coerceAtMost(1f),
        center = center
    )

    // Rotating polygonal neon octagon frame
    val octR = maxR * 0.86f
    rotate(degrees = outerAngle, pivot = center) {
        val path = Path()
        for (i in 0 until 8) {
            val a = i * (2.0 * PI / 8.0)
            val px = center.x + (octR * cos(a)).toFloat()
            val py = center.y + (octR * sin(a)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        drawPath(path, color = holo.secondaryGlow.copy(alpha = 0.82f), style = Stroke(width = 2.4.dp.toPx()))
    }

    // Counter-rotating pink glitch arcs
    val midR = maxR * 0.70f
    for (i in 0 until 2) {
        drawArc(
            color = holo.primaryGlow,
            startAngle = innerAngle + i * 180f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(center.x - midR, center.y - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Butt)
        )
    }

    // Inner cyber plasma ring + 3D neon orb
    val coreR = maxR * 0.43f * (0.94f + audioLevel * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD6EC), holo.primaryGlow, holo.tertiaryAccent, holo.bgElevated),
            center = Offset(center.x - coreR * 0.2f, center.y - coreR * 0.2f),
            radius = coreR * 1.1f
        ),
        radius = coreR,
        center = center
    )
    if (status != AssistantStatus.IDLE) {
        drawCircle(
            color = holo.secondaryGlow.copy(alpha = 0.75f),
            radius = coreR * 1.15f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}

private fun DrawScope.drawLuxuryGoldCore(
    holo: AlexaHoloColors,
    status: AssistantStatus,
    audioLevel: Float,
    outerAngle: Float,
    innerAngle: Float,
    reactiveScale: Float,
    center: Offset,
    maxR: Float
) {
    // Warm golden ambient glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(holo.primaryGlow.copy(alpha = 0.28f + audioLevel * 0.2f), Color.Transparent),
            center = center,
            radius = maxR
        ),
        radius = maxR * reactiveScale.coerceAtMost(1f),
        center = center
    )

    // Sleek watchmaker brushed-gold bezel
    val bezelR = maxR * 0.85f
    drawCircle(
        brush = Brush.sweepGradient(
            listOf(holo.primaryGlow, holo.secondaryGlow, Color(0xFF6B531B), holo.primaryGlow),
            center = center
        ),
        radius = bezelR,
        center = center,
        style = Stroke(width = 2.2.dp.toPx())
    )

    // Astrolabe tilted golden orbital rings
    val orbitW = maxR * 1.48f
    val orbitH = maxR * 0.62f
    rotate(degrees = outerAngle * 0.5f, pivot = center) {
        drawOval(
            color = holo.secondaryGlow.copy(alpha = if (status == AssistantStatus.IDLE) 0.42f else 0.78f),
            topLeft = Offset(center.x - orbitW / 2f, center.y - orbitH / 2f),
            size = Size(orbitW, orbitH),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
    rotate(degrees = innerAngle * 0.4f + 60f, pivot = center) {
        drawOval(
            color = holo.primaryGlow.copy(alpha = 0.48f),
            topLeft = Offset(center.x - orbitW / 2f, center.y - orbitH / 2f),
            size = Size(orbitW, orbitH),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }

    // Molten gold-champagne luxury sphere
    val coreR = maxR * 0.43f * (0.95f + audioLevel * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFF8E1), holo.secondaryGlow, holo.primaryGlow, Color(0xFF5A4212)),
            center = Offset(center.x - coreR * 0.24f, center.y - coreR * 0.24f),
            radius = coreR * 1.2f
        ),
        radius = coreR,
        center = center
    )
}

private fun DrawScope.drawFutureSilverCore(
    holo: AlexaHoloColors,
    status: AssistantStatus,
    audioLevel: Float,
    outerAngle: Float,
    reactiveScale: Float,
    center: Offset,
    maxR: Float
) {
    // Soft ice-blue atmospheric halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.secondaryGlow.copy(alpha = 0.26f + audioLevel * 0.2f),
                holo.primaryGlow.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = center,
            radius = maxR
        ),
        radius = maxR * reactiveScale.coerceAtMost(1f),
        center = center
    )

    // Minimal frosted silver precision ring
    val ringR = maxR * 0.80f
    drawCircle(
        color = Color(0xFFCBD5E1),
        radius = ringR,
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )
    drawArc(
        color = holo.primaryGlow.copy(alpha = if (status == AssistantStatus.IDLE) 0.55f else 0.92f),
        startAngle = outerAngle,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - ringR, center.y - ringR),
        size = Size(ringR * 2f, ringR * 2f),
        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
    )

    // Pearlescent liquid-silver & ice-blue minimal 3D orb
    val coreR = maxR * 0.46f * (0.95f + audioLevel * 0.14f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFE0F2FE), holo.secondaryGlow, holo.primaryGlow),
            center = Offset(center.x - coreR * 0.26f, center.y - coreR * 0.26f),
            radius = coreR * 1.25f
        ),
        radius = coreR,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = coreR,
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )
}

private fun DrawScope.drawGalaxyCore(
    holo: AlexaHoloColors,
    status: AssistantStatus,
    audioLevel: Float,
    outerAngle: Float,
    innerAngle: Float,
    reactiveScale: Float,
    center: Offset,
    maxR: Float
) {
    // Deep nebula aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                holo.primaryGlow.copy(alpha = 0.36f + audioLevel * 0.22f),
                holo.secondaryGlow.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = center,
            radius = maxR
        ),
        radius = maxR * reactiveScale.coerceAtMost(1f),
        center = center
    )

    // Dual cosmic accretion rings + orbiting star satellites
    val rx = maxR * 0.88f
    val ry = maxR * 0.34f
    rotate(degrees = outerAngle * 0.35f - 24f, pivot = center) {
        drawOval(
            brush = Brush.linearGradient(listOf(holo.secondaryGlow, holo.primaryGlow, holo.tertiaryAccent)),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 2.4.dp.toPx())
        )
        // Orbiting satellite star
        val satRad = (outerAngle * PI / 180.0)
        val sx = center.x + (rx * cos(satRad)).toFloat()
        val sy = center.y + (ry * sin(satRad)).toFloat()
        drawCircle(Color.White, radius = 3.8.dp.toPx(), center = Offset(sx, sy))
    }
    rotate(degrees = innerAngle * 0.25f + 36f, pivot = center) {
        drawOval(
            color = holo.secondaryGlow.copy(alpha = if (status == AssistantStatus.IDLE) 0.45f else 0.82f),
            topLeft = Offset(center.x - rx * 0.84f, center.y - ry * 0.84f),
            size = Size(rx * 1.68f, ry * 1.68f),
            style = Stroke(width = 1.6.dp.toPx())
        )
    }

    // Cosmic singularity core sphere
    val coreR = maxR * 0.41f * (0.94f + audioLevel * 0.16f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, holo.secondaryGlow, holo.primaryGlow, Color(0xFF2E1065)),
            center = Offset(center.x - coreR * 0.2f, center.y - coreR * 0.2f),
            radius = coreR * 1.2f
        ),
        radius = coreR,
        center = center
    )
}

@Composable
fun SoundWaveVisualizer(
    status: AssistantStatus,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    overrideHolo: AlexaHoloColors? = null
) {
    val holo = overrideHolo ?: LocalAlexaHoloColors.current
    val transition = rememberInfiniteTransition(label = "wave_${holo.id.name}")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing)
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val baseAmp = when (status) {
            AssistantStatus.IDLE -> 0.18f
            AssistantStatus.THINKING -> 0.46f
            AssistantStatus.LISTENING -> (0.38f + audioLevel * 0.62f).coerceIn(0.28f, 1f)
            AssistantStatus.SPEAKING -> (0.42f + audioLevel * 0.58f).coerceIn(0.32f, 1f)
        }

        when (holo.id) {
            AlexaThemeId.LUXURY_GOLD -> {
                // Sleek gold sine ribbon + fine champagne vertical filaments
                val bars = 32
                val spacing = size.width / (bars * 1.3f)
                val startX = (size.width - (bars - 1) * spacing) / 2f
                val centerY = size.height / 2f
                val path = Path()
                for (i in 0 until bars) {
                    val norm = abs(i - (bars - 1) / 2f) / (bars / 2f)
                    val env = (1f - norm * 0.6f).coerceAtLeast(0.18f)
                    val yOff = sin(phase + i * 0.45f) * (size.height * 0.42f * baseAmp * env)
                    val x = startX + i * spacing
                    if (i == 0) path.moveTo(x, centerY + yOff) else path.lineTo(x, centerY + yOff)
                    drawLine(
                        color = holo.primaryGlow.copy(alpha = 0.42f),
                        start = Offset(x, centerY - abs(yOff) * 0.7f),
                        end = Offset(x, centerY + abs(yOff) * 0.7f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, holo.primaryGlow, holo.secondaryGlow, Color.Transparent)),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            AlexaThemeId.GALAXY_AI -> {
                // Cosmic wave bars with glowing star tips
                val bars = 24
                val spacing = size.width / (bars * 1.5f)
                val barWidth = spacing * 0.48f
                val startX = (size.width - bars * spacing) / 2f + spacing * 0.25f
                val centerY = size.height / 2f
                for (i in 0 until bars) {
                    val norm = abs(i - (bars - 1) / 2f) / (bars / 2f)
                    val env = (1f - norm * 0.6f).coerceAtLeast(0.2f)
                    val wave = 0.5f + 0.5f * sin(phase + i * 0.55f)
                    val barH = (size.height * baseAmp * env * (0.3f + 0.7f * wave)).coerceAtLeast(4.dp.toPx())
                    val x = startX + i * spacing
                    val col = when (i % 3) {
                        0 -> holo.primaryGlow
                        1 -> holo.secondaryGlow
                        else -> holo.tertiaryAccent
                    }
                    drawRoundRect(
                        color = col.copy(alpha = if (status == AssistantStatus.IDLE) 0.45f else 0.9f),
                        topLeft = Offset(x, centerY - barH / 2f),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                    if (status != AssistantStatus.IDLE && i % 2 == 0) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(x + barWidth / 2f, centerY - barH / 2f - 2.dp.toPx())
                        )
                    }
                }
            }

            else -> {
                // JARVIS HUD / Cyberpunk / Future Silver styled equalizer bars
                val bars = 28
                val spacing = size.width / (bars * 1.45f)
                val barWidth = spacing * 0.62f
                val totalWidth = bars * barWidth + (bars - 1) * (spacing - barWidth)
                val startX = (size.width - totalWidth) / 2f
                val centerY = size.height / 2f

                if (holo.id == AlexaThemeId.CYBERPUNK_NEON) {
                    drawLine(
                        color = holo.secondaryGlow.copy(alpha = 0.35f),
                        start = Offset(startX, centerY),
                        end = Offset(startX + totalWidth, centerY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                for (i in 0 until bars) {
                    val normDistFromCenter = abs(i - (bars - 1) / 2f) / (bars / 2f)
                    val envelope = (1f - normDistFromCenter * 0.65f).coerceAtLeast(0.2f)
                    val wave = 0.5f + 0.5f * sin(phase + i * 0.52f)
                    val barH = (size.height * baseAmp * envelope * (0.35f + 0.65f * wave))
                        .coerceAtLeast(4.dp.toPx())
                    val x = startX + i * spacing
                    val color = if (i % 2 == 0) holo.primaryGlow else holo.secondaryGlow
                    drawRoundRect(
                        color = color.copy(alpha = if (status == AssistantStatus.IDLE) 0.48f else 0.94f),
                        topLeft = Offset(x, centerY - barH / 2f),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(
                            if (holo.id == AlexaThemeId.CYBERPUNK_NEON) 2f else barWidth / 2f,
                            if (holo.id == AlexaThemeId.CYBERPUNK_NEON) 2f else barWidth / 2f
                        )
                    )
                }
            }
        }
    }
}
