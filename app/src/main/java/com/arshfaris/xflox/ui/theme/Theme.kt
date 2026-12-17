package com.arshfaris.xflox.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val XfloxDarkColorScheme = darkColorScheme(
    primary = NeonMagenta,
    onPrimary = Color.White,
    primaryContainer = GlassSurfaceElevated,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCyan,
    onSecondary = CosmicBgTop,
    secondaryContainer = Color(0xFF17253B),
    onSecondaryContainer = NeonCyan,
    tertiary = NeonOrange,
    onTertiary = CosmicBgTop,
    background = CosmicBgTop,
    onBackground = TextPrimary,
    surface = GlassSurface,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderAccent,
    error = NeonDanger,
    onError = Color.White
)

private val XfloxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun XfloxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = XfloxDarkColorScheme,
        typography = XfloxTypography,
        shapes = XfloxShapes,
        content = content
    )
}
