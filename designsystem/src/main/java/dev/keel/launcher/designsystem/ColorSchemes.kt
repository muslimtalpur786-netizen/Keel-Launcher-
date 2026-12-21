package dev.keel.launcher.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Material 3 color schemes for KEEL NEXUS themes.
 * AMOLED-first dark scheme as default.
 */
object KeelColorSchemes {

    /** AMOLED-first dark scheme - pure black surfaces for true AMOLED blacks. */
    val amoledDark = darkColorScheme(
        surface = KeelColors.Surface,
        surfaceDim = KeelColors.SurfaceDim,
        surfaceContainer = KeelColors.SurfaceContainer,
        surfaceContainerHigh = KeelColors.SurfaceContainerHigh,
        surfaceContainerHighest = KeelColors.SurfaceContainerHighest,
        onSurface = KeelColors.OnSurface,
        onSurfaceVariant = KeelColors.OnSurfaceVariant,
        outline = KeelColors.Border,
        primary = KeelColors.Primary,
        primaryContainer = KeelColors.PrimaryContainer,
        onPrimary = KeelColors.OnPrimary,
        secondary = KeelColors.Secondary,
        tertiary = KeelColors.Tertiary,
        error = KeelColors.Error,
    )

    /** AMOLED dark with custom primary accent. */
    fun amoledDark(primary: Color): ColorScheme = darkColorScheme(
        surface = KeelColors.Surface,
        surfaceDim = KeelColors.SurfaceDim,
        surfaceContainer = KeelColors.SurfaceContainer,
        surfaceContainerHigh = KeelColors.SurfaceContainerHigh,
        surfaceContainerHighest = KeelColors.SurfaceContainerHighest,
        onSurface = KeelColors.OnSurface,
        onSurfaceVariant = KeelColors.OnSurfaceVariant,
        outline = KeelColors.Border,
        primary = primary,
        primaryContainer = primary.copy(alpha = 0.15f),
        onPrimary = Color(0xFF000000),
        secondary = KeelColors.Secondary,
        tertiary = KeelColors.Tertiary,
        error = KeelColors.Error,
    )

    /** Liquid glass variant - more translucent surfaces. */
    val liquidGlassDark = darkColorScheme(
        surface = Color(0xFF0A0A0A),
        surfaceDim = Color(0xFF050505),
        surfaceContainer = Color(0xFF121212),
        surfaceContainerHigh = Color(0xFF1C1C1C),
        surfaceContainerHighest = Color(0xFF242424),
        onSurface = KeelColors.OnSurface,
        onSurfaceVariant = KeelColors.OnSurfaceVariant,
        outline = KeelColors.BorderLight,
        primary = KeelColors.Primary,
        primaryContainer = KeelColors.PrimaryContainer,
        onPrimary = Color(0xFF000000),
        secondary = KeelColors.Secondary,
        tertiary = KeelColors.Tertiary,
        error = KeelColors.Error,
        background = KeelColors.Surface,
        onBackground = KeelColors.OnSurface,
        surfaceTint = KeelColors.Primary,
    )
}
