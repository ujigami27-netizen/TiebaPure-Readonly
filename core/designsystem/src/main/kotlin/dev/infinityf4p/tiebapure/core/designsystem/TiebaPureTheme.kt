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

// 贴吧Peace 统一静态色板：经典贴吧蓝（禁用系统动态取色，与桌面图标、启动画面与全应用界面保持一致）
private val LightColors = lightColorScheme(
    primary = Color(0xFF1C62DB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEAFF),
    onPrimaryContainer = Color(0xFF0A2552),
    inversePrimary = Color(0xFF5B9EFF),
    secondary = Color(0xFF4F6078),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE7F5),
    onSecondaryContainer = Color(0xFF14243B),
    tertiary = Color(0xFF2E7D6B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5EFE8),
    onTertiaryContainer = Color(0xFF0A2E26),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF161A22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161A22),
    surfaceTint = Color(0xFF1C62DB),
    surfaceVariant = Color(0xFFEBEEF5),
    onSurfaceVariant = Color(0xFF5A6373),
    inverseSurface = Color(0xFF262C36),
    inverseOnSurface = Color(0xFFF0F3F8),
    surfaceDim = Color(0xFFD8DEE8),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FC),
    surfaceContainer = Color(0xFFEEF1F6),
    surfaceContainerHigh = Color(0xFFE6EBF2),
    surfaceContainerHighest = Color(0xFFDEE4EE),
    outline = Color(0xFFB8C0CE),
    outlineVariant = Color(0xFFE2E6EE),
    error = Color(0xFFC9382B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE8E6),
    onErrorContainer = Color(0xFF5E130B),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5B9EFF),
    onPrimary = Color(0xFF06234D),
    primaryContainer = Color(0xFF183D73),
    onPrimaryContainer = Color(0xFFD8E8FF),
    inversePrimary = Color(0xFF1C62DB),
    secondary = Color(0xFFB3C3DA),
    onSecondary = Color(0xFF1E2D42),
    secondaryContainer = Color(0xFF31425A),
    onSecondaryContainer = Color(0xFFD8E4F5),
    tertiary = Color(0xFF7FD1BE),
    onTertiary = Color(0xFF0A332A),
    tertiaryContainer = Color(0xFF1B4D42),
    onTertiaryContainer = Color(0xFFD5EFE8),
    background = Color(0xFF0E1117),
    onBackground = Color(0xFFE6EAF2),
    surface = Color(0xFF161B24),
    onSurface = Color(0xFFE6EAF2),
    surfaceTint = Color(0xFF5B9EFF),
    surfaceVariant = Color(0xFF232A36),
    onSurfaceVariant = Color(0xFF98A3B5),
    inverseSurface = Color(0xFFE2E6EE),
    inverseOnSurface = Color(0xFF161A22),
    surfaceDim = Color(0xFF0E1117),
    surfaceBright = Color(0xFF2A3240),
    surfaceContainerLowest = Color(0xFF0A0D12),
    surfaceContainerLow = Color(0xFF12161E),
    surfaceContainer = Color(0xFF181E28),
    surfaceContainerHigh = Color(0xFF202734),
    surfaceContainerHighest = Color(0xFF293242),
    outline = Color(0xFF434D5E),
    outlineVariant = Color(0xFF262E3B),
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
    val LevelBadgeLightBackground = Color(0x2EFF9500)
    val LevelBadgeDarkBackground = Color(0x38FFB340)
    val BrandIconLightBackground = Color(0xFF3385FF)
    val BrandIconLightForeground = Color(0xFFFFFFFF)
    val BrandIconDarkBackground = Color(0xFF1C2330)
    val BrandIconDarkForeground = Color(0xFF5B9EFF)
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
