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

// 贴吧Peace 统一视觉色板：Quiet Ink & Sage（静墨青岚），兼顾长时间沉浸阅读与高对比清晰度
private val LightColors = lightColorScheme(
    primary = Color(0xFF1F6E66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4EFEA),
    onPrimaryContainer = Color(0xFF072D29),
    inversePrimary = Color(0xFF6BD3C6),
    secondary = Color(0xFF4C6360),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCEBE8),
    onSecondaryContainer = Color(0xFF102522),
    tertiary = Color(0xFF3E6373),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD6EAF3),
    onTertiaryContainer = Color(0xFF0E2530),
    background = Color(0xFFF4F6F4),
    onBackground = Color(0xFF181C1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C1B),
    surfaceTint = Color(0xFF1F6E66),
    surfaceVariant = Color(0xFFEBEEEC),
    onSurfaceVariant = Color(0xFF5A6461),
    inverseSurface = Color(0xFF282E2D),
    inverseOnSurface = Color(0xFFF0F3F1),
    surfaceDim = Color(0xFFD8DDD9),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAF8),
    surfaceContainer = Color(0xFFEEF1EE),
    surfaceContainerHigh = Color(0xFFE6EAE6),
    surfaceContainerHighest = Color(0xFFDDE3DF),
    outline = Color(0xFFB7C0BC),
    outlineVariant = Color(0xFFE2E7E4),
    error = Color(0xFFC53929),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE8E6),
    onErrorContainer = Color(0xFF5D130B),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6BD3C6),
    onPrimary = Color(0xFF042D28),
    primaryContainer = Color(0xFF144B45),
    onPrimaryContainer = Color(0xFFC9F2EC),
    inversePrimary = Color(0xFF1F6E66),
    secondary = Color(0xFFB1C7C3),
    onSecondary = Color(0xFF1E322F),
    secondaryContainer = Color(0xFF324744),
    onSecondaryContainer = Color(0xFFD3E7E3),
    tertiary = Color(0xFFA7CBE0),
    onTertiary = Color(0xFF143140),
    tertiaryContainer = Color(0xFF284858),
    onTertiaryContainer = Color(0xFFD6EAF3),
    background = Color(0xFF0E1212),
    onBackground = Color(0xFFE6EBE9),
    surface = Color(0xFF161B1A),
    onSurface = Color(0xFFE6EBE9),
    surfaceTint = Color(0xFF6BD3C6),
    surfaceVariant = Color(0xFF242B2A),
    onSurfaceVariant = Color(0xFF98A39F),
    inverseSurface = Color(0xFFE1E6E4),
    inverseOnSurface = Color(0xFF181C1B),
    surfaceDim = Color(0xFF0E1212),
    surfaceBright = Color(0xFF2B3331),
    surfaceContainerLowest = Color(0xFF0A0E0E),
    surfaceContainerLow = Color(0xFF121716),
    surfaceContainer = Color(0xFF181E1D),
    surfaceContainerHigh = Color(0xFF202726),
    surfaceContainerHighest = Color(0xFF293130),
    outline = Color(0xFF434E4B),
    outlineVariant = Color(0xFF262E2C),
    error = Color(0xFFFF7A6B),
    onError = Color(0xFF4C0D07),
    errorContainer = Color(0xFF6D1910),
    onErrorContainer = Color(0xFFFFDAD5),
    scrim = Color(0xFF000000),
)

private val TiebaPureTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 16.5.sp,
        lineHeight = 25.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.5.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
)

private val TiebaPureShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Immutable
data class TiebaPureDimensions(
    val spacingXxs: Dp = 4.dp,
    val spacingXs: Dp = 8.dp,
    val spacingSm: Dp = 12.dp,
    val spacingMd: Dp = 16.dp,
    val spacingLg: Dp = 24.dp,
    val chipRadius: Dp = 10.dp,
    val mediaRadius: Dp = 12.dp,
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
    val VideoAccent = Color(0xFFD98A2B)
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
