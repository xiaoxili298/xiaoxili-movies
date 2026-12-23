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

val CinemaInk = Color(0xFF0E1015)
val CinemaIndigo = Color(0xFF4B55C6)
val CinemaViolet = Color(0xFF6C5CE7)
val CinemaGold = Color(0xFFE8B66B)
val CinemaGlow = Color(0xFFA8A8FF)
val CinemaSurfaceDark = Color(0xFF28292D)
val CinemaSurfaceLight = Color(0xFFF7F7FA)

private val LightColors = lightColorScheme(
    primary = CinemaIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E9FF),
    onPrimaryContainer = Color(0xFF1A1E52),
    secondary = CinemaViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FF),
    onSecondaryContainer = Color(0xFF241B5E),
    tertiary = Color(0xFFB07A1E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0D2),
    onTertiaryContainer = Color(0xFF2E1F00),
    background = CinemaSurfaceLight,
    onBackground = Color(0xFF14151A),
    surface = Color.White,
    onSurface = Color(0xFF14151A),
    surfaceVariant = Color(0xFFEDEBF4),
    onSurfaceVariant = Color(0xFF666875),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF1F1F6),
    surfaceContainerHigh = Color(0xFFE9E9F0),
    surfaceContainerHighest = Color(0xFFE0E0E9),
    outline = Color(0xFFB8B9C4),
    outlineVariant = Color(0xFFE6E6ED),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFDECEA),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = CinemaInk,
    inverseOnSurface = Color(0xFFF3F1F9),
    inversePrimary = CinemaGlow,
    scrim = Color.Black
)

private val DarkColors = darkColorScheme(
    primary = CinemaGlow,
    onPrimary = Color(0xFF12143A),
    primaryContainer = Color(0xFF3F4478),
    onPrimaryContainer = Color(0xFFEEF0FF),
    secondary = Color(0xFFC9BFFF),
    onSecondary = Color(0xFF241B5E),
    secondaryContainer = Color(0xFF3A2F7A),
    onSecondaryContainer = Color(0xFFEDE9FF),
    tertiary = CinemaGold,
    onTertiary = Color(0xFF2E1F00),
    tertiaryContainer = Color(0xFF5C4415),
    onTertiaryContainer = Color(0xFFFFEBC7),
    background = Color(0xFF202124),
    onBackground = Color(0xFFEDEDEF),
    surface = CinemaSurfaceDark,
    onSurface = Color(0xFFEDEDEF),
    surfaceVariant = Color(0xFF35363B),
    onSurfaceVariant = Color(0xFFB7B8BE),
    surfaceContainerLowest = Color(0xFF1A1B1E),
    surfaceContainerLow = Color(0xFF2C2D32),
    surfaceContainer = Color(0xFF33353A),
    surfaceContainerHigh = Color(0xFF3C3E44),
    surfaceContainerHighest = Color(0xFF464850),
    outline = Color(0xFF8C8E95),
    outlineVariant = Color(0xFF404248),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF4C2C2C),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFEDEDEF),
    inverseOnSurface = Color(0xFF1F2024),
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
    val warning: Color,
    val cardBorder: Color,
    val cardSurface: Color,
    val skeleton: Color
)

private val LightExtraColors = CinemaExtraColors(
    rating = Color(0xFFC9922E),
    ratingBackground = Color(0xFFFFEBC7),
    posterPlaceholder = Color(0xFFECECF2),
    playerScrim = Color(0xCC000000),
    success = Color(0xFF2E7D32),
    warning = Color(0xFFB26A00),
    cardBorder = Color(0xFFE9E9F0),
    cardSurface = Color.White,
    skeleton = Color(0xFFECECF2)
)

private val DarkExtraColors = CinemaExtraColors(
    rating = CinemaGold,
    ratingBackground = Color(0xFF3F3318),
    posterPlaceholder = Color(0xFF34363C),
    playerScrim = Color(0xD9000000),
    success = Color(0xFF81C784),
    warning = Color(0xFFFFB74D),
    cardBorder = Color.White.copy(alpha = 0.12f),
    cardSurface = Color(0xFF2C2D32),
    skeleton = Color(0xFF34363C)
)

val LocalCinemaColors = staticCompositionLocalOf { LightExtraColors }

/* --------------------------- 圆角 / 间距 token --------------------------- */

object CinemaRadius {
    val Card = 16.dp
    val Item = 14.dp
    val Input = 14.dp
    val Pill = 18.dp
    val Chip = 12.dp
    val Poster = 14.dp
    val Thumb = 10.dp
}

object CinemaSpacing {
    val ScreenH = 16.dp
    val GridH = 12.dp
    val GridV = 16.dp
    val CardPadding = 16.dp
    val SectionGap = 16.dp
    val ItemGap = 10.dp
}

/* --------------------------- 圆角与排版 --------------------------- */

private val CinemaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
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
        fontWeight = FontWeight.SemiBold,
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
