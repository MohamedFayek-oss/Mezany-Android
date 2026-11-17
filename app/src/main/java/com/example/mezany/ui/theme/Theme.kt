package com.example.mezany.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MezanyLightColors = lightColorScheme(
    primary = BrandGreen,
    onPrimary = Color.White,
    primaryContainer = BrandGreenContainer,
    onPrimaryContainer = BrandInk,
    secondary = Color(0xFF4E7063),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDEBE1),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = BrandBackground,
    onBackground = BrandInk,
    surface = BrandSurface,
    onSurface = BrandInk,
    surfaceVariant = BrandSurfaceTint,
    onSurfaceVariant = Color(0xFF485E54),
    outline = Color(0xFF82998E),
    outlineVariant = Color(0xFFC9D9CF),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val MezanyDarkColors = darkColorScheme(
    primary = BrandGreenDark,
    onPrimary = Color(0xFF073E2E),
    primaryContainer = BrandGreenContainerDark,
    onPrimaryContainer = Color(0xFFCEF6E1),
    secondary = Color(0xFFB4D9C7),
    onSecondary = Color(0xFF173A2A),
    secondaryContainer = Color(0xFF2D5344),
    tertiary = BrandAmberNight,
    onTertiary = Color(0xFF412C0A),
    background = BrandBackgroundNight,
    onBackground = BrandInkNight,
    surface = BrandSurfaceNight,
    onSurface = BrandInkNight,
    surfaceVariant = BrandSurfaceTintNight,
    onSurfaceVariant = Color(0xFFC4D8CC),
    outline = Color(0xFF8AA79A),
    outlineVariant = Color(0xFF3F5D4B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

/** System light/dark mode is honored, but Android wallpaper dynamic colors are deliberately
 * not used: Mezany branding should not change unpredictably between devices.
 */
@Composable
fun MezanyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MezanyDarkColors else MezanyLightColors,
        typography = Typography,
        content = content
    )
}
