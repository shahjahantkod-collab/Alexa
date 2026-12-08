package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlexaThemeId

@Immutable
data class AlexaHoloColors(
    val id: AlexaThemeId,
    val isLight: Boolean,
    val bgDeep: Color,
    val bgElevated: Color,
    val cardGlass: Color,
    val chipSurface: Color,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryAccent: Color,
    val borderGlow: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val onAccent: Color,
    val swatchPreviewStart: Color,
    val swatchPreviewEnd: Color,
    val cardShape: Shape,
    val buttonShape: Shape,
    val borderWidth: Dp,
    val styleLabel: String
)

val LocalAlexaHoloColors = staticCompositionLocalOf {
    holoColorsFor(AlexaThemeId.JARVIS_BLUE)
}

fun holoColorsFor(themeId: AlexaThemeId): AlexaHoloColors = when (themeId) {
    // THEME 1: JARVIS BLUE HOLOGRAPHIC (Black & Electric Blue, Cyan borders, HUD glass)
    AlexaThemeId.JARVIS_BLUE -> AlexaHoloColors(
        id = AlexaThemeId.JARVIS_BLUE,
        isLight = false,
        bgDeep = Color(0xFF02060F),
        bgElevated = Color(0xFF071326),
        cardGlass = Color(0xC90A1A33),
        chipSurface = Color(0xCC061124),
        primaryGlow = Color(0xFF00E5FF),
        secondaryGlow = Color(0xFF1D7AFC),
        tertiaryAccent = Color(0xFF64FFDA),
        borderGlow = Color(0x6600E5FF),
        textPrimary = Color(0xFFEAF7FF),
        textMuted = Color(0xFF8AA8C7),
        onAccent = Color(0xFF02060F),
        swatchPreviewStart = Color(0xFF00E5FF),
        swatchPreviewEnd = Color(0xFF1D7AFC),
        cardShape = RoundedCornerShape(16.dp),
        buttonShape = RoundedCornerShape(14.dp),
        borderWidth = 1.2.dp,
        styleLabel = "ARC-HUD 3D"
    )

    // THEME 2: CYBERPUNK NEON (Deep Black, Purple, Pink & Neon Blue, chamfered cyber panels)
    AlexaThemeId.CYBERPUNK_NEON -> AlexaHoloColors(
        id = AlexaThemeId.CYBERPUNK_NEON,
        isLight = false,
        bgDeep = Color(0xFF06020E),
        bgElevated = Color(0xFF140724),
        cardGlass = Color(0xCC1C0B33),
        chipSurface = Color(0xCC110621),
        primaryGlow = Color(0xFFFF2A85),
        secondaryGlow = Color(0xFF00F0FF),
        tertiaryAccent = Color(0xFFC04CFD),
        borderGlow = Color(0x88FF2A85),
        textPrimary = Color(0xFFFFF0FA),
        textMuted = Color(0xFFC99FE0),
        onAccent = Color(0xFF0B0214),
        swatchPreviewStart = Color(0xFFFF2A85),
        swatchPreviewEnd = Color(0xFF00F0FF),
        cardShape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp),
        buttonShape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
        borderWidth = 1.4.dp,
        styleLabel = "NEON MATRIX"
    )

    // THEME 3: LUXURY BLACK & GOLD (Matte Black, Gold & Champagne, refined elegance)
    AlexaThemeId.LUXURY_GOLD -> AlexaHoloColors(
        id = AlexaThemeId.LUXURY_GOLD,
        isLight = false,
        bgDeep = Color(0xFF080706),
        bgElevated = Color(0xFF14110D),
        cardGlass = Color(0xD41B1711),
        chipSurface = Color(0xCC110E0A),
        primaryGlow = Color(0xFFE5B84B),
        secondaryGlow = Color(0xFFF3DFA2),
        tertiaryAccent = Color(0xFFD4AF37),
        borderGlow = Color(0x66D4AF37),
        textPrimary = Color(0xFFFBF5E8),
        textMuted = Color(0xFFB8A98A),
        onAccent = Color(0xFF120E06),
        swatchPreviewStart = Color(0xFFE5B84B),
        swatchPreviewEnd = Color(0xFFF3DFA2),
        cardShape = RoundedCornerShape(22.dp),
        buttonShape = RoundedCornerShape(50),
        borderWidth = 1.dp,
        styleLabel = "ATELIER GOLD"
    )

    // THEME 4: FUTURE SILVER (Premium Light Mode: White, Silver & Ice Blue)
    AlexaThemeId.FUTURE_SILVER -> AlexaHoloColors(
        id = AlexaThemeId.FUTURE_SILVER,
        isLight = true,
        bgDeep = Color(0xFFF2F6FB),
        bgElevated = Color(0xFFFFFFFF),
        cardGlass = Color(0xE8FFFFFF),
        chipSurface = Color(0xFFE5EEF8),
        primaryGlow = Color(0xFF0077CC),
        secondaryGlow = Color(0xFF38BDF8),
        tertiaryAccent = Color(0xFF64748B),
        borderGlow = Color(0xFFBACCE0),
        textPrimary = Color(0xFF0F172A),
        textMuted = Color(0xFF51637A),
        onAccent = Color(0xFFFFFFFF),
        swatchPreviewStart = Color(0xFFE2E8F0),
        swatchPreviewEnd = Color(0xFF38BDF8),
        cardShape = RoundedCornerShape(20.dp),
        buttonShape = RoundedCornerShape(16.dp),
        borderWidth = 1.dp,
        styleLabel = "SILVER AERO"
    )

    // THEME 5: GALAXY AI (Deep Space Black, Blue & Violet, cosmic stardust)
    AlexaThemeId.GALAXY_AI -> AlexaHoloColors(
        id = AlexaThemeId.GALAXY_AI,
        isLight = false,
        bgDeep = Color(0xFF03020A),
        bgElevated = Color(0xFF0E0B24),
        cardGlass = Color(0xCC161138),
        chipSurface = Color(0xCC0D0A24),
        primaryGlow = Color(0xFFA855F7),
        secondaryGlow = Color(0xFF38BDF8),
        tertiaryAccent = Color(0xFFF472B6),
        borderGlow = Color(0x66A855F7),
        textPrimary = Color(0xFFF5F3FF),
        textMuted = Color(0xFFB4A9DC),
        onAccent = Color(0xFF090418),
        swatchPreviewStart = Color(0xFF7C3AED),
        swatchPreviewEnd = Color(0xFF38BDF8),
        cardShape = RoundedCornerShape(24.dp),
        buttonShape = RoundedCornerShape(20.dp),
        borderWidth = 1.2.dp,
        styleLabel = "COSMIC ORBIT"
    )
}

private fun AlexaHoloColors.toMaterialColorScheme(): ColorScheme = if (isLight) {
    lightColorScheme(
        primary = primaryGlow,
        onPrimary = onAccent,
        primaryContainer = secondaryGlow.copy(alpha = 0.20f),
        onPrimaryContainer = textPrimary,
        secondary = secondaryGlow,
        onSecondary = onAccent,
        secondaryContainer = chipSurface,
        onSecondaryContainer = textPrimary,
        tertiary = tertiaryAccent,
        onTertiary = Color.White,
        background = bgDeep,
        onBackground = textPrimary,
        surface = bgElevated,
        onSurface = textPrimary,
        surfaceVariant = chipSurface,
        onSurfaceVariant = textMuted,
        outline = borderGlow,
        error = Color(0xFFD92D53),
        onError = Color.White
    )
} else {
    darkColorScheme(
        primary = primaryGlow,
        onPrimary = onAccent,
        primaryContainer = secondaryGlow.copy(alpha = 0.24f),
        onPrimaryContainer = textPrimary,
        secondary = secondaryGlow,
        onSecondary = onAccent,
        secondaryContainer = cardGlass,
        onSecondaryContainer = textPrimary,
        tertiary = tertiaryAccent,
        onTertiary = onAccent,
        background = bgDeep,
        onBackground = textPrimary,
        surface = bgElevated,
        onSurface = textPrimary,
        surfaceVariant = cardGlass,
        onSurfaceVariant = textMuted,
        outline = borderGlow,
        error = Color(0xFFFF5E7E),
        onError = Color(0xFF28000A)
    )
}

fun shapesFor(themeId: AlexaThemeId): Shapes = when (themeId) {
    AlexaThemeId.CYBERPUNK_NEON -> Shapes(
        small = CutCornerShape(8.dp),
        medium = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp),
        large = CutCornerShape(topStart = 24.dp, bottomEnd = 24.dp, topEnd = 8.dp, bottomStart = 8.dp),
        extraLarge = CutCornerShape(24.dp)
    )
    AlexaThemeId.LUXURY_GOLD -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    AlexaThemeId.FUTURE_SILVER -> Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(30.dp)
    )
    AlexaThemeId.GALAXY_AI -> Shapes(
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    AlexaThemeId.JARVIS_BLUE -> Shapes(
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(26.dp)
    )
}

@Composable
fun AlexaTheme(
    themeId: AlexaThemeId = AlexaThemeId.JARVIS_BLUE,
    content: @Composable () -> Unit
) {
    val holo = holoColorsFor(themeId)
    CompositionLocalProvider(LocalAlexaHoloColors provides holo) {
        MaterialTheme(
            colorScheme = holo.toMaterialColorScheme(),
            typography = typographyFor(themeId),
            shapes = shapesFor(themeId),
            content = content
        )
    }
}
