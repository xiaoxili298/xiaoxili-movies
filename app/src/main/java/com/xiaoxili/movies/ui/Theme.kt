package com.xiaoxili.movies.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* --------------------------- 品牌基础色 --------------------------- */

val CinemaInk = Color(0xFF12141C)
val CinemaIndigo = Color(0xFF3D4A8C)
val CinemaViolet = Color(0xFF6C5CE7)
val CinemaGold = Color(0xFFE8B66B)
val CinemaGlow = Color(0xFF9C8CFF)
val CinemaSurfaceDark = Color(0xFF1B1E2A)
val CinemaSurfaceLight = Color(0xFFF7F6FB)

private val LightColors = lightColorScheme(
    primary = CinemaIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E4FF),
    onPrimaryContainer = Color(0xFF171B4A),
    secondary = CinemaViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FF),
    onSecondaryContainer = Color(0xFF241B5E),
    tertiary = Color(0xFF8C6A2F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBC7),
    onTertiaryContainer = Color(0xFF2E1F00),
    background = CinemaSurfaceLight,
    onBackground = Color(0xFF191A20),
    surface = Color.White,
    onSurface = Color(0xFF191A20),
    surfaceVariant = Color(0xFFEDEBF4),
    onSurfaceVariant = Color(0xFF5C5A68),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAFE),
    surfaceContainer = Color(0xFFF3F1F9),
    surfaceContainerHigh = Color(0xFFECEAF4),
    surfaceContainerHighest = Color(0xFFE4E2EE),
    outline = Color(0xFFB9B6C6),
    outlineVariant = Color(0xFFDDDAE7),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = CinemaInk,
    inverseOnSurface = Color(0xFFF3F1F9),
    inversePrimary = CinemaGlow,
    scrim = Color.Black
)

private val DarkColors = darkColorScheme(
    primary = CinemaGlow,
    onPrimary = Color(0xFF171B4A),
    primaryContainer = Color(0xFF2B3468),
    onPrimaryContainer = Color(0xFFE2E4FF),
    secondary = Color(0xFFC9BFFF),
    onSecondary = Color(0xFF241B5E),
    secondaryContainer = Color(0xFF3A2F7A),
    onSecondaryContainer = Color(0xFFEDE9FF),
    tertiary = CinemaGold,
    onTertiary = Color(0xFF2E1F00),
    tertiaryContainer = Color(0xFF5C4415),
    onTertiaryContainer = Color(0xFFFFEBC7),
    background = CinemaInk,
    onBackground = Color(0xFFE8E6F0),
    surface = CinemaSurfaceDark,
    onSurface = Color(0xFFE8E6F0),
    surfaceVariant = Color(0xFF2A2D3C),
    onSurfaceVariant = Color(0xFFB6B3C4),
    surfaceContainerLowest = Color(0xFF0D0F15),
    surfaceContainerLow = Color(0xFF161823),
    surfaceContainer = Color(0xFF1F2230),
    surfaceContainerHigh = Color(0xFF292C3B),
    surfaceContainerHighest = Color(0xFF343748),
    outline = Color(0xFF6F6C80),
    outlineVariant = Color(0xFF3E4152),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    inverseSurface = Color(0xFFE8E6F0),
    inverseOnSurface = Color(0xFF1B1E2A),
    inversePrimary = CinemaIndigo,
    scrim = Color.Black
)

/* --------------------------- 附加语义色 --------------------------- */

data class CinemaExtraColors(
    val rating: Color,
    val ratingBackground: Color,
    val posterPlaceholder: Color,
    val playerScrim: Color,
    val success: Color,
    val warning: Color
)

private val LightExtraColors = CinemaExtraColors(
    rating = Color(0xFF8C6A2F),
    ratingBackground = Color(0xFFFFEBC7),
    posterPlaceholder = Color(0xFFE4E2EE),
    playerScrim = Color(0xCC000000),
    success = Color(0xFF2E7D32),
    warning = Color(0xFFB26A00)
)

private val DarkExtraColors = CinemaExtraColors(
    rating = CinemaGold,
    ratingBackground = Color(0xFF3A2F17),
    posterPlaceholder = Color(0xFF2A2D3C),
    playerScrim = Color(0xD9000000),
    success = Color(0xFF81C784),
    warning = Color(0xFFFFB74D)
)

val LocalCinemaColors = staticCompositionLocalOf { LightExtraColors }

/* --------------------------- 圆角与排版 --------------------------- */

private val CinemaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val CinemaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.15.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp
    )
)

/* --------------------------- 主题入口 --------------------------- */

@Composable
fun XiaoxiliTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalCinemaColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = CinemaShapes,
            typography = CinemaTypography,
            content = content
        )
    }
}
