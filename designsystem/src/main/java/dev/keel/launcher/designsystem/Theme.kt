package dev.keel.launcher.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.keel.launcher.designsystem.KeelColorSchemes.amoledDark
import dev.keel.launcher.designsystem.KeelColorSchemes.liquidGlassDark

/**
 * Theme mode for KEEL NEXUS.
 */
enum class KeelThemeMode {
    AMOLED, LIQUID_GLASS, FROSTED, MINIMAL, TRANSPARENT, PIXEL, MONOCHROME, MATERIAL_YOU, ADAPTIVE
}

/**
 * Keel NEXUS Material 3 theme.
 * AMOLED-first with liquid glass surfaces.
 */
@Composable
fun KeelTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    mode: KeelThemeMode = KeelThemeMode.AMOLED,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (mode == KeelThemeMode.LIQUID_GLASS) liquidGlassDark else amoledDark,
        shapes = KeelShapes.material3(),
        content = content
    )
}

/** Preview-friendly theme wrapper. */
@Composable
fun PreviewKeelTheme(content: @Composable () -> Unit) {
    KeelTheme(darkTheme = true, dynamicColor = false, mode = KeelThemeMode.AMOLED) {
        content()
    }
}

/** Glass surface modifier - frosted translucent effect. */
@Composable
fun Modifier.glassSurface(
    borderColor: Color = KeelColors.BorderLight,
    borderWidth: Dp = 1.dp
): Modifier = this
    .background(
        color = KeelColors.GlassSurface,
        shape = KeelShapes.medium
    )
    .border(
        width = borderWidth,
        color = borderColor,
        shape = KeelShapes.medium
    )

/** Glass card - elevated frosted surface. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = KeelColors.GlassSurface,
    borderColor: Color = KeelColors.BorderLight,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.padding(contentPadding),
        shape = KeelShapes.large,
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        content()
    }
}

/** AMOLED background - true black. */
@Composable
fun AmoledBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = KeelColors.Surface,
        content = content
    )
}

/** Premium scrim for modal overlays. */
@Composable
fun ModalScrim(
    color: Color = KeelColors.Scrim,
    alpha: Float = 1f,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = color.copy(alpha = alpha),
        content = content
    )
}
