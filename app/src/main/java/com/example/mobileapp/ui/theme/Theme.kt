package com.example.mobileapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = LeafGreen,
    onPrimary = InkDark,
    primaryContainer = LeafGreen,
    onPrimaryContainer = InkDark,
    secondary = ForestGreen,
    onSecondary = White,
    secondaryContainer = Beige,
    onSecondaryContainer = InkDark,
    tertiary = Amber,
    onTertiary = AmberDark,
    background = Cream,
    onBackground = InkDark,
    surface = Cream,
    onSurface = InkDark,
    surfaceVariant = Beige,
    onSurfaceVariant = InkMedium,
    outline = Outline,
    outlineVariant = OutlineSoft,
)

/**
 * The design only defines a light theme, so it is used regardless of the system dark-mode setting.
 */
@Composable
fun GardenPlannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content,
    )
}
