package dev.keel.launcher.designsystem

import androidx.compose.ui.graphics.Color

/**
 * AMOLED-first color palette for KEEL NEXUS.
 * Deep blacks for true AMOLED blacks, vibrant accents for premium look.
 */
object KeelColors {
    // Surfaces - AMOLED first (true black)
    val Surface = Color(0xFF000000)
    val SurfaceDim = Color(0xFF0A0A0A)
    val SurfaceContainer = Color(0xFF121212)
    val SurfaceContainerHigh = Color(0xFF1C1C1C)
    val SurfaceContainerHighest = Color(0xFF242424)

    // Glass / frosted surfaces
    val GlassSurface = Color(0xFF1A1A1A)
    val GlassSurfaceLight = Color(0x33FFFFFF)
    val GlassSurfaceMedium = Color(0x66FFFFFF)
    val GlassSurfaceDark = Color(0x1A000000)

    // Borders
    val Border = Color(0xFF2A2A2A)
    val BorderLight = Color(0x1FFFFFFF)
    val BorderBright = Color(0x3FFFFFFF)

    // Text
    val OnSurface = Color(0xFFFFFFFF)
    val OnSurfaceVariant = Color(0xFFE0E0E0)
    val OnSurfaceDim = Color(0xFF9E9E9E)

    // Accents
    val Primary = Color(0xFFFFB84D) // Keel Amber
    val PrimaryContainer = Color(0xFF4A3200)
    val OnPrimary = Color(0xFF000000)
    val Secondary = Color(0xFF60A5FA) // Sky Blue
    val Tertiary = Color(0xFF34D399) // Emerald

    // States
    val Success = Color(0xFF34D399)
    val Warning = Color(0xFFFFB84D)
    val Error = Color(0xFFF87171)
    val Info = Color(0xFF60A5FA)

    // Scrim
    val Scrim = Color(0x80000000)
    val ScrimLight = Color(0x40000000)
}
