package com.arshfaris.xflox.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val CosmicBgTop = Color(0xFF070510)
val CosmicBgMid = Color(0xFF130B24)
val CosmicBgBottom = Color(0xFF0A0716)

val GlassSurface = Color(0xFF161326)
val GlassSurfaceElevated = Color(0xFF201A36)
val GlassBorderLight = Color(0x28FFFFFF)
val GlassBorderAccent = Color(0x40A855F7)

val NeonOrange = Color(0xFFFF9654)
val NeonMagenta = Color(0xFFFF3D9A)
val NeonViolet = Color(0xFF8B5CF6)
val NeonCyan = Color(0xFF38BDF8)
val NeonMint = Color(0xFF34D399)
val NeonGold = Color(0xFFFCD34D)
val NeonRose = Color(0xFFF472B6)
val NeonDanger = Color(0xFFFB7185)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val XfloxHeroGradient = Brush.horizontalGradient(
    colors = listOf(NeonOrange, NeonMagenta, NeonViolet)
)

val XfloxPrimaryButtonGradient = Brush.horizontalGradient(
    colors = listOf(NeonOrange, NeonMagenta, NeonViolet)
)

val XfloxNeonRingGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFFDE68A), NeonOrange, NeonMagenta, NeonViolet)
)
