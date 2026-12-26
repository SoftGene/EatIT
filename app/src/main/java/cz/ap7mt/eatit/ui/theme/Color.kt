package cz.ap7mt.eatit.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Background and text of the expiry labels (spec, section 8). Material has no orange and yellow
 * of its own; an expired batch uses errorContainer of the current scheme.
 */
data class StatusColors(val today: Color, val onToday: Color, val soon: Color, val onSoon: Color)

val LightStatusColors = StatusColors(
    today = Color(0xFFFFDCC2),
    onToday = Color(0xFF6A2C00),
    soon = Color(0xFFFFEFA6),
    onSoon = Color(0xFF4F3B00),
)

val DarkStatusColors = StatusColors(
    today = Color(0xFF743500),
    onToday = Color(0xFFFFDCC2),
    soon = Color(0xFF574500),
    onSoon = Color(0xFFFFEFA6),
)

/** Set by EatITTheme for the light or the dark theme. */
val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

// The green and amber of the app icon, for Android 8 to 11; newer versions take colours from the wallpaper.

val LightColorScheme = lightColorScheme(
    primary = Color(0xFF3A693B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBBF0B6),
    onPrimaryContainer = Color(0xFF002204),
    inversePrimary = Color(0xFFA0D49C),
    secondary = Color(0xFF52634F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD5E8CF),
    onSecondaryContainer = Color(0xFF101F10),
    tertiary = Color(0xFF8B5000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFF7FBF1),
    onBackground = Color(0xFF191D17),
    surface = Color(0xFFF7FBF1),
    onSurface = Color(0xFF191D17),
    surfaceVariant = Color(0xFFDEE5D8),
    onSurfaceVariant = Color(0xFF424940),
    surfaceTint = Color(0xFF3A693B),
    inverseSurface = Color(0xFF2D322B),
    inverseOnSurface = Color(0xFFEFF2E9),
    outline = Color(0xFF72796F),
    outlineVariant = Color(0xFFC2C9BD),
    surfaceBright = Color(0xFFF7FBF1),
    surfaceDim = Color(0xFFD8DBD2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5EB),
    surfaceContainer = Color(0xFFECEFE6),
    surfaceContainerHigh = Color(0xFFE6E9E0),
    surfaceContainerHighest = Color(0xFFE0E4DA),
)

val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA0D49C),
    onPrimary = Color(0xFF09390F),
    primaryContainer = Color(0xFF235024),
    onPrimaryContainer = Color(0xFFBBF0B6),
    inversePrimary = Color(0xFF3A693B),
    secondary = Color(0xFFB9CCB4),
    onSecondary = Color(0xFF253423),
    secondaryContainer = Color(0xFF3B4B38),
    onSecondaryContainer = Color(0xFFD5E8CF),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF10140F),
    onBackground = Color(0xFFE0E4DA),
    surface = Color(0xFF10140F),
    onSurface = Color(0xFFE0E4DA),
    surfaceVariant = Color(0xFF424940),
    onSurfaceVariant = Color(0xFFC2C9BD),
    surfaceTint = Color(0xFFA0D49C),
    inverseSurface = Color(0xFFE0E4DA),
    inverseOnSurface = Color(0xFF2D322B),
    outline = Color(0xFF8C9388),
    outlineVariant = Color(0xFF424940),
    surfaceBright = Color(0xFF363A34),
    surfaceDim = Color(0xFF10140F),
    surfaceContainerLowest = Color(0xFF0B0F0A),
    surfaceContainerLow = Color(0xFF191D17),
    surfaceContainer = Color(0xFF1D211B),
    surfaceContainerHigh = Color(0xFF272B25),
    surfaceContainerHighest = Color(0xFF323630),
)
