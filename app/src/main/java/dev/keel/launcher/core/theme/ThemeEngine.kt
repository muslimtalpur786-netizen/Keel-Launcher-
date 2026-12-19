package dev.keel.launcher.core.theme

import android.content.Context
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.healer.ThemeMode

data class KeelPalette(
    val bg: Int,
    val surface: Int,
    val card: Int,
    val border: Int,
    val text: Int,
    val textDim: Int,
    val accent: Int,
    val onAccent: Int,
)

/** Real theming engine: 7 themes including Android 12+ Material You dynamic colors, glass, AMOLED & high contrast. */
object ThemeEngine {
    val ACCENT_PRESETS = listOf(
        "#FFB84D" to "Keel Amber",
        "#60A5FA" to "Sky Blue",
        "#34D399" to "Emerald",
        "#F472B6" to "Coral Rose",
        "#A78BFA" to "Lavender",
        "#F8FAFC" to "Mono White",
    )

    fun resolve(ctx: Context, config: KeelConfig): KeelPalette {
        val mode = ThemeMode.entries.firstOrNull { it.name == config.themeMode } ?: ThemeMode.ADAPTIVE
        val customAccent = parseColor(config.accentHex, 0xFFFFB84D.toInt())
        val dynamicAccent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try { ctx.getColor(android.R.color.system_accent1_400) } catch (_: Exception) { customAccent }
        } else customAccent
        val alpha = ((config.drawerAlpha.coerceIn(55, 100) / 100f) * 255).toInt()

        val base = when (mode) {
            ThemeMode.AMOLED -> KeelPalette(
                bg = withAlpha(0x000000, alpha),
                surface = 0xFF000000.toInt(),
                card = 0xFF0D0D0F.toInt(),
                border = 0xFF26262C.toInt(),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFF9CA3AF.toInt(),
                accent = customAccent,
                onAccent = 0xFF09090B.toInt(),
            )
            ThemeMode.MATERIAL_YOU -> {
                val n1 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try { ctx.getColor(android.R.color.system_neutral1_900) } catch (_: Exception) { 0xFF101521.toInt() }
                } else 0xFF101521.toInt()
                KeelPalette(
                    bg = withAlpha(n1 and 0xFFFFFF, alpha),
                    surface = n1,
                    card = lighten(n1, 0.08f),
                    border = lighten(n1, 0.18f),
                    text = 0xFFF8FAFC.toInt(),
                    textDim = 0xFFB5C0D4.toInt(),
                    accent = dynamicAccent,
                    onAccent = 0xFF0E1330.toInt(),
                )
            }
            ThemeMode.LIQUID_GLASS -> KeelPalette(
                bg = withAlpha(0x0E1528, (alpha * 0.88f).toInt().coerceIn(130, 240)),
                surface = 0xCC111931.toInt(),
                card = 0xAA192440.toInt(),
                border = 0x558FA8D8,
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD0DAF0.toInt(),
                accent = customAccent,
                onAccent = 0xFF0B1020.toInt(),
            )
            ThemeMode.FROSTED -> KeelPalette(
                bg = withAlpha(0x111728, alpha),
                surface = 0xEB111728.toInt(),
                card = 0xFF18223A.toInt(),
                border = 0xFF334466.toInt(),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFFB0BDD4.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
            ThemeMode.MONOCHROME -> KeelPalette(
                bg = withAlpha(0x0A0A0A, alpha),
                surface = 0xFF0A0A0A.toInt(),
                card = 0xFF171717.toInt(),
                border = 0xFF404040.toInt(),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD4D4D8.toInt(),
                accent = 0xFFFFFFFF.toInt(),
                onAccent = 0xFF09090B.toInt(),
            )
            ThemeMode.PIXEL -> KeelPalette(
                bg = withAlpha(0x13161F, alpha),
                surface = 0xFF13161F.toInt(),
                card = 0xFF1D2230.toInt(),
                border = 0xFF2D3548.toInt(),
                text = 0xFFF3F4F6.toInt(),
                textDim = 0xFFB4BDCB.toInt(),
                accent = dynamicAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
            ThemeMode.ADAPTIVE -> KeelPalette(
                bg = withAlpha(0x0B0F1A, alpha),
                surface = 0xFF0B0F1A.toInt(),
                card = 0xFF111728.toInt(),
                border = 0xFF26324B.toInt(),
                text = 0xFFF1F5F9.toInt(),
                textDim = 0xFF9FB0CC.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
        }
        return if (config.highContrast) {
            base.copy(border = 0xFFE2E8F0.toInt(), text = 0xFFFFFFFF.toInt(), textDim = 0xFFE2E8F0.toInt())
        } else base
    }

    fun dockBackground(ctx: Context, config: KeelConfig, palette: KeelPalette): GradientDrawable {
        val density = ctx.resources.displayMetrics.density
        val radius = config.dockRadiusDp * density
        val (fill, stroke) = when (config.dockStyle) {
            "TRANSPARENT" -> Color.TRANSPARENT to Color.TRANSPARENT
            "AMOLED" -> 0xE6000000.toInt() to 0x55FFFFFF
            "SOLID" -> palette.card to palette.border
            else -> withAlpha(palette.card and 0xFFFFFF, 0xCC) to withAlpha(0xFFFFFF, 0x26)
        }
        return GradientDrawable().apply {
            cornerRadius = radius
            setColor(fill)
            if (stroke != Color.TRANSPARENT) setStroke((1 * density).toInt().coerceAtLeast(1), stroke)
        }
    }

    fun applyBlurIfSupported(target: View, radiusPx: Int, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            target.setRenderEffect(
                if (radiusPx > 0 && !reducedMotion) {
                    val r = radiusPx.coerceIn(1, 32).toFloat()
                    RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                } else null
            )
        }
    }

    fun parseColor(hex: String, fallback: Int): Int = try {
        Color.parseColor(hex)
    } catch (_: Exception) {
        fallback
    }

    private fun withAlpha(rgb: Int, alpha: Int): Int = (alpha.coerceIn(0, 255) shl 24) or (rgb and 0xFFFFFF)

    private fun lighten(color: Int, amount: Float): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * amount).toInt().coerceIn(0, 255)
        val g = (Color.green(color) + (255 - Color.green(color)) * amount).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) + (255 - Color.blue(color)) * amount).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}
