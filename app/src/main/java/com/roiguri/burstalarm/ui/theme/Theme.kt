package com.roiguri.burstalarm.ui.theme

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.isSystemInDarkTheme
import com.roiguri.burstalarm.model.TimeFormatMode
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromStored(value: String?): AppThemeMode =
            entries.find { it.name == value } ?: SYSTEM
    }
}

@Immutable
data class BurstPalette(
    val surface: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val surfaceDim: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val subtleHairline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val primaryFixed: Color,
    val primaryFixedDim: Color,
    val onPrimaryFixed: Color,
    val onPrimaryFixedVariant: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val secondaryFixed: Color,
    val onSecondaryFixed: Color,
    val onSecondaryFixedVariant: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val tertiaryFixed: Color,
    val onTertiaryFixed: Color,
    val onTertiaryFixedVariant: Color,
    val emeraldTint: Color,
    val emeraldBorder: Color,
    val emeraldInk: Color,
    val emeraldIcon: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val dialNightTrack: Color,
    val dialDayTrack: Color
)

private val LightBurstPalette = BurstPalette(
    surface = Color(0xFFFAF9F7),
    surfaceLowest = Color(0xFFFFFFFF),
    surfaceLow = Color(0xFFF4F3F1),
    surfaceContainer = Color(0xFFEFEEEC),
    surfaceHigh = Color(0xFFE9E8E6),
    surfaceHighest = Color(0xFFE3E2E0),
    surfaceDim = Color(0xFFDADAD8),
    onSurface = Color(0xFF1A1C1B),
    onSurfaceVariant = Color(0xFF5B4139),
    outline = Color(0xFF8F7068),
    outlineVariant = Color(0xFFE4BEB4),
    subtleHairline = Color(0xFFECE9E2),
    primary = Color(0xFFAC2D00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD53E0B),
    primaryFixed = Color(0xFFFFDBD1),
    primaryFixedDim = Color(0xFFFFB5A0),
    onPrimaryFixed = Color(0xFF3B0900),
    onPrimaryFixedVariant = Color(0xFF872100),
    secondary = Color(0xFF805600),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFDBA49),
    onSecondaryContainer = Color(0xFF704B00),
    secondaryFixed = Color(0xFFFFDDAF),
    onSecondaryFixed = Color(0xFF281800),
    onSecondaryFixedVariant = Color(0xFF614000),
    tertiary = Color(0xFF336273),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF4C7B8D),
    tertiaryFixed = Color(0xFFBAEAFE),
    onTertiaryFixed = Color(0xFF001F29),
    onTertiaryFixedVariant = Color(0xFF1A4C5D),
    emeraldTint = Color(0xFFECFDF5),
    emeraldBorder = Color(0xFFA7F3D0),
    emeraldInk = Color(0xFF065F46),
    emeraldIcon = Color(0xFF059669),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    dialNightTrack = Color(0xFFE3E2E0),
    dialDayTrack = Color(0xFFFFDDAF)
)

private val DarkBurstPalette = BurstPalette(
    surface = Color(0xFF11100F),
    surfaceLowest = Color(0xFF1D1B19),
    surfaceLow = Color(0xFF262321),
    surfaceContainer = Color(0xFF2D2A27),
    surfaceHigh = Color(0xFF36322E),
    surfaceHighest = Color(0xFF403B37),
    surfaceDim = Color(0xFF524B46),
    onSurface = Color(0xFFF3EFEA),
    onSurfaceVariant = Color(0xFFCBBDB6),
    outline = Color(0xFFA99A92),
    outlineVariant = Color(0xFF53443E),
    subtleHairline = Color(0xFF403A36),
    primary = Color(0xFFE04819),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFF6E40),
    primaryFixed = Color(0xFF4A1B0D),
    primaryFixedDim = Color(0xFF6B2611),
    onPrimaryFixed = Color(0xFFFFDBD1),
    onPrimaryFixedVariant = Color(0xFFFFB5A0),
    secondary = Color(0xFFFFB948),
    onSecondary = Color(0xFF281800),
    secondaryContainer = Color(0xFFC4841D),
    onSecondaryContainer = Color(0xFFFFE5B8),
    secondaryFixed = Color(0xFF3F2D0E),
    onSecondaryFixed = Color(0xFFFFDDAF),
    onSecondaryFixedVariant = Color(0xFFE6BE7E),
    tertiary = Color(0xFF6BC2DF),
    onTertiary = Color(0xFF001F29),
    tertiaryContainer = Color(0xFF265061),
    tertiaryFixed = Color(0xFF1B3A47),
    onTertiaryFixed = Color(0xFFBAEAFE),
    onTertiaryFixedVariant = Color(0xFF8CD4ED),
    emeraldTint = Color(0xFF0F2E22),
    emeraldBorder = Color(0xFF1F5C44),
    emeraldInk = Color(0xFF6EE7B7),
    emeraldIcon = Color(0xFF34D399),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF4E1615),
    dialNightTrack = Color(0xFF3D3835),
    dialDayTrack = Color(0xFF3F2D0E)
)

private val LocalBurstPalette = staticCompositionLocalOf { LightBurstPalette }
val LocalIs24Hour = staticCompositionLocalOf { true }

fun resolveIs24Hour(mode: TimeFormatMode, context: Context): Boolean = when (mode) {
    TimeFormatMode.SYSTEM -> DateFormat.is24HourFormat(context)
    TimeFormatMode.H12 -> false
    TimeFormatMode.H24 -> true
}

/**
 * Stitch "Horological Expressive" Design System Tokens.
 * Resolves dynamically against the active Light or Dark [BurstPalette].
 */
object BurstColors {
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surface
    val SurfaceLowest: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceLowest
    val SurfaceLow: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceLow
    val SurfaceContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceContainer
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceHigh
    val SurfaceHighest: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceHighest
    val SurfaceDim: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.surfaceDim

    val OnSurface: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSurface
    val OnSurfaceVariant: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSurfaceVariant
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.outline
    val OutlineVariant: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.outlineVariant
    val SubtleHairline: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.subtleHairline

    val Primary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.primary
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onPrimary
    val PrimaryContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.primaryContainer
    val PrimaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.primaryFixed
    val PrimaryFixedDim: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.primaryFixedDim
    val OnPrimaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onPrimaryFixed
    val OnPrimaryFixedVariant: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onPrimaryFixedVariant

    val Secondary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.secondary
    val OnSecondary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSecondary
    val SecondaryContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.secondaryContainer
    val OnSecondaryContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSecondaryContainer
    val SecondaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.secondaryFixed
    val OnSecondaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSecondaryFixed
    val OnSecondaryFixedVariant: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onSecondaryFixedVariant

    val Tertiary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.tertiary
    val OnTertiary: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onTertiary
    val TertiaryContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.tertiaryContainer
    val TertiaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.tertiaryFixed
    val OnTertiaryFixed: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onTertiaryFixed
    val OnTertiaryFixedVariant: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onTertiaryFixedVariant

    val EmeraldTint: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.emeraldTint
    val EmeraldBorder: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.emeraldBorder
    val EmeraldInk: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.emeraldInk
    val EmeraldIcon: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.emeraldIcon

    val Error: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.error
    val OnError: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.onError
    val ErrorContainer: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.errorContainer

    val DialNightTrack: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.dialNightTrack
    val DialDayTrack: Color @Composable @ReadOnlyComposable get() = LocalBurstPalette.current.dialDayTrack
}

private val HorologicalExpressiveLightColors = lightColorScheme(
    primary = LightBurstPalette.primary,
    onPrimary = LightBurstPalette.onPrimary,
    primaryContainer = LightBurstPalette.primaryContainer,
    onPrimaryContainer = Color(0xFFFFFBFF),
    secondary = LightBurstPalette.secondary,
    onSecondary = LightBurstPalette.onSecondary,
    secondaryContainer = LightBurstPalette.secondaryContainer,
    onSecondaryContainer = LightBurstPalette.onSecondaryContainer,
    tertiary = LightBurstPalette.tertiary,
    onTertiary = LightBurstPalette.onTertiary,
    tertiaryContainer = LightBurstPalette.tertiaryContainer,
    onTertiaryContainer = Color(0xFFFAFDFF),
    background = LightBurstPalette.surface,
    onBackground = LightBurstPalette.onSurface,
    surface = LightBurstPalette.surface,
    onSurface = LightBurstPalette.onSurface,
    surfaceVariant = LightBurstPalette.surfaceHighest,
    onSurfaceVariant = LightBurstPalette.onSurfaceVariant,
    surfaceContainerLowest = LightBurstPalette.surfaceLowest,
    surfaceContainerLow = LightBurstPalette.surfaceLow,
    surfaceContainer = LightBurstPalette.surfaceContainer,
    surfaceContainerHigh = LightBurstPalette.surfaceHigh,
    surfaceContainerHighest = LightBurstPalette.surfaceHighest,
    outline = LightBurstPalette.outline,
    outlineVariant = LightBurstPalette.outlineVariant,
    error = LightBurstPalette.error,
    onError = LightBurstPalette.onError,
    errorContainer = LightBurstPalette.errorContainer
)

private val HorologicalExpressiveDarkColors = darkColorScheme(
    primary = DarkBurstPalette.primary,
    onPrimary = DarkBurstPalette.onPrimary,
    primaryContainer = DarkBurstPalette.primaryContainer,
    onPrimaryContainer = Color(0xFF1A0600),
    secondary = DarkBurstPalette.secondary,
    onSecondary = DarkBurstPalette.onSecondary,
    secondaryContainer = DarkBurstPalette.secondaryContainer,
    onSecondaryContainer = DarkBurstPalette.onSecondaryContainer,
    tertiary = DarkBurstPalette.tertiary,
    onTertiary = DarkBurstPalette.onTertiary,
    tertiaryContainer = DarkBurstPalette.tertiaryContainer,
    onTertiaryContainer = DarkBurstPalette.onTertiaryFixed,
    background = DarkBurstPalette.surface,
    onBackground = DarkBurstPalette.onSurface,
    surface = DarkBurstPalette.surface,
    onSurface = DarkBurstPalette.onSurface,
    surfaceVariant = DarkBurstPalette.surfaceHighest,
    onSurfaceVariant = DarkBurstPalette.onSurfaceVariant,
    surfaceContainerLowest = DarkBurstPalette.surfaceLowest,
    surfaceContainerLow = DarkBurstPalette.surfaceLow,
    surfaceContainer = DarkBurstPalette.surfaceContainer,
    surfaceContainerHigh = DarkBurstPalette.surfaceHigh,
    surfaceContainerHighest = DarkBurstPalette.surfaceHighest,
    outline = DarkBurstPalette.outline,
    outlineVariant = DarkBurstPalette.outlineVariant,
    error = DarkBurstPalette.error,
    onError = DarkBurstPalette.onError,
    errorContainer = DarkBurstPalette.errorContainer
)

private val HorologicalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 64.sp,
        lineHeight = 72.sp,
        letterSpacing = (-2.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun resolveDarkTheme(mode: AppThemeMode): Boolean = when (mode) {
    AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
}

@Composable
fun BurstAlarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    is24Hour: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkBurstPalette else LightBurstPalette
    val colorScheme = if (darkTheme) HorologicalExpressiveDarkColors else HorologicalExpressiveLightColors

    CompositionLocalProvider(
        LocalBurstPalette provides palette,
        LocalIs24Hour provides is24Hour
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HorologicalTypography,
            content = content
        )
    }
}
