package dev.infinityf4p.tiebapure.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Static Material 3 theme harmonized with the new Baidu Tieba indigo-blue emblem.
 * Dynamic Material You / Monet color schemes are intentionally disabled for visual consistency.
 */
private val LightColors = lightColorScheme(
    primary = Color(0xFF2B5AED),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF0A1D5C),
    inversePrimary = Color(0xFF739BFF),
    secondary = Color(0xFF4F5D78),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E9F5),
    onSecondaryContainer = Color(0xFF141E30),
    tertiary = Color(0xFF1F8A5B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F5E6),
    onTertiaryContainer = Color(0xFF07331F),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF181B24),
    surface = Color.White,
    onSurface = Color(0xFF181B24),
    surfaceTint = Color(0xFF2B5AED),
    surfaceVariant = Color(0xFFECEFF6),
    onSurfaceVariant = Color(0xFF5E6472),
    inverseSurface = Color(0xFF252936),
    inverseOnSurface = Color(0xFFF4F6FA),
    surfaceDim = Color(0xFFDDE1EC),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F9FC),
    surfaceContainer = Color(0xFFF1F3F8),
    surfaceContainerHigh = Color(0xFFE9ECF4),
    surfaceContainerHighest = Color(0xFFE2E6F0),
    outline = Color(0xFFC2C8D6),
    outlineVariant = Color(0xFFE4E7EF),
    error = Color(0xFFD32F3F),
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E8),
    onErrorContainer = Color(0xFF640A15),
    scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF739BFF),
    onPrimary = Color(0xFF0B1C4A),
    primaryContainer = Color(0xFF1E3266),
    onPrimaryContainer = Color(0xFFDCE5FF),
    inversePrimary = Color(0xFF2B5AED),
    secondary = Color(0xFFB3C0D9),
    onSecondary = Color(0xFF1F2A3E),
    secondaryContainer = Color(0xFF2E384D),
    onSecondaryContainer = Color(0xFFE3E9F5),
    tertiary = Color(0xFF4CD997),
    onTertiary = Color(0xFF06301D),
    tertiaryContainer = Color(0xFF134730),
    onTertiaryContainer = Color(0xFFD6F5E6),
    background = Color(0xFF101218),
    onBackground = Color(0xFFEEF1F7),
    surface = Color(0xFF181B24),
    onSurface = Color(0xFFEEF1F7),
    surfaceTint = Color(0xFF739BFF),
    surfaceVariant = Color(0xFF232735),
    onSurfaceVariant = Color(0xFF9DA4B4),
    inverseSurface = Color(0xFFE5E8F0),
    inverseOnSurface = Color(0xFF181B24),
    surfaceDim = Color(0xFF0C0E13),
    surfaceBright = Color(0xFF262B38),
    surfaceContainerLowest = Color(0xFF0E1016),
    surfaceContainerLow = Color(0xFF141720),
    surfaceContainer = Color(0xFF181B24),
    surfaceContainerHigh = Color(0xFF1F232F),
    surfaceContainerHighest = Color(0xFF272C3A),
    outline = Color(0xFF454C5E),
    outlineVariant = Color(0xFF2A2F3D),
    error = Color(0xFFFF6B78),
    onError = Color(0xFF4D0610),
    errorContainer = Color(0xFF6B101C),
    onErrorContainer = Color(0xFFFFDADE),
    scrim = Color.Black,
)

private val TiebaPureTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 41.sp,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.5.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
)

private val TiebaPureShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Immutable
data class TiebaPureDimensions(
    val spacingXxs: Dp = 4.dp,
    val spacingXs: Dp = 8.dp,
    val spacingSm: Dp = 12.dp,
    val spacingMd: Dp = 16.dp,
    val spacingLg: Dp = 24.dp,
    val chipRadius: Dp = 8.dp,
    val mediaRadius: Dp = 10.dp,
    val cardRadius: Dp = 12.dp,
    val avatarSmall: Dp = 32.dp,
    val avatarMedium: Dp = 40.dp,
    val avatarLarge: Dp = 48.dp,
    val avatarProfile: Dp = 56.dp,
    val iconInline: Dp = 17.dp,
    val iconToolbar: Dp = 22.dp,
    val iconPlay: Dp = 48.dp,
    val minimumTouchTarget: Dp = 48.dp,
    val readableContentMaxWidth: Dp = 680.dp,
)

val LocalTiebaPureDimensions = staticCompositionLocalOf { TiebaPureDimensions() }

object TiebaPureColors {
    val VideoAccent = Color(0xFFF59E0B)
    val BrandCyan = Color(0xFF1FB6FF)
    val BrandPink = Color(0xFFFF5478)
    val BrandIndigo = Color(0xFF352F9E)
    val BrandIconBackgroundLight = Color(0xFF2A87FF)
    val BrandIconBackgroundDark = Color(0xFF1A2D4D)
}

object PeaceMotionTokens {
    const val NAVIGATION_ENTER_MS = 240
    const val NAVIGATION_EXIT_MS = 180
    const val NAVIGATION_FADE_OUT_MS = 90
    const val NAVIGATION_FADE_IN_DELAY_MS = 60
    const val FADE_THROUGH_EXIT_MS = 70
    const val FADE_THROUGH_ENTER_MS = 140
    const val STATE_TRANSITION_MS = 200
}

@Composable
fun TiebaPureTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = TiebaPureTypography,
        shapes = TiebaPureShapes,
        content = content,
    )
}
