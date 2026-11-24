package com.roiguri.burstalarm.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BurstColors {
    val WarmCanvas = Color(0xFFFAF8F4)
    val SurfaceLowest = Color(0xFFFFFFFF)
    val SurfaceLow = Color(0xFFF3F0EA)
    val SurfaceContainer = Color(0xFFEFECE5)
    val SurfaceHigh = Color(0xFFE7E2D8)
    val Ink = Color(0xFF1C1B18)
    val InkMuted = Color(0xFF756E64)
    val InkSubtle = Color(0xFF9A9287)

    val Terracotta = Color(0xFFD84315)
    val TerracottaContainer = Color(0xFFFFE6D8)
    val OnTerracottaContainer = Color(0xFF9A3412)

    val PrecisionCyan = Color(0xFF0891B2)
    val PrecisionCyanContainer = Color(0xFFCFFAFE)

    val CascadeTeal = Color(0xFF0F766E)
    val DayArcTint = Color(0x2EF59E0B)
    val NightArcTint = Color(0x244F46E5)
    val TrackBase = Color(0xFFECE7DF)
}

private val BurstExpressiveLightColors = lightColorScheme(
    primary = BurstColors.Terracotta,
    onPrimary = Color.White,
    primaryContainer = BurstColors.TerracottaContainer,
    onPrimaryContainer = BurstColors.OnTerracottaContainer,
    secondary = BurstColors.PrecisionCyan,
    onSecondary = Color.White,
    secondaryContainer = BurstColors.TerracottaContainer,
    onSecondaryContainer = BurstColors.OnTerracottaContainer,
    tertiary = BurstColors.CascadeTeal,
    onTertiary = Color.White,
    background = BurstColors.WarmCanvas,
    onBackground = BurstColors.Ink,
    surface = BurstColors.WarmCanvas,
    onSurface = BurstColors.Ink,
    surfaceVariant = BurstColors.SurfaceContainer,
    onSurfaceVariant = BurstColors.InkMuted,
    surfaceContainerLowest = BurstColors.SurfaceLowest,
    surfaceContainerLow = BurstColors.SurfaceLow,
    surfaceContainer = BurstColors.SurfaceContainer,
    surfaceContainerHigh = BurstColors.SurfaceHigh,
    outlineVariant = Color(0xFFEAE5DC)
)

private val BurstTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = (-2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BurstAlarmTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = BurstExpressiveLightColors,
        motionScheme = MotionScheme.expressive(),
        typography = BurstTypography,
        content = content
    )
}
