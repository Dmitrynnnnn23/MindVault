package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val NodeMindDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = ObsidianBg,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanAccent,
    secondary = IndigoAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = IndigoContainer,
    onSecondaryContainer = IndigoAccent,
    tertiary = EmeraldAccent,
    onTertiary = ObsidianBg,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceLow,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = BorderActive,
    outlineVariant = BorderSubtle,
    error = CoralRedAccent,
    onError = TextPrimary,
    errorContainer = CoralRedContainer,
    onErrorContainer = CoralRedAccent
)

private val NodeMindShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NodeMindTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NodeMindDarkColorScheme,
        typography = Typography,
        shapes = NodeMindShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    NodeMindTheme(content = content)
}
