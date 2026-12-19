package dev.keel.launcher.core.theme

import android.content.Context
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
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

/** Real theming engine: 7 Material 3 / Glass / AMOLED themes + unified frosted pills + safe wallpaper-only blur. */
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
            try { ctx.getColor(android.R.color.system_accent1_200) } catch (_: Exception) { customAccent }
        } else customAccent
        val alpha = ((config.drawerAlpha.coerceIn(55, 100) / 100f) * 255).toInt()

        val base = when (mode) {
            ThemeMode.AMOLED -> KeelPalette(
                bg = withAlpha(0x000000, alpha),
                surface = 0xFF000000.toInt(),
                card = 0xFF101014.toInt(),
                border = 0xFF282830.toInt(),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFF9CA3AF.toInt(),
                accent = customAccent,
                onAccent = 0xFF09090B.toInt(),
            )
            ThemeMode.MATERIAL_YOU -> {
                val n1 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try { ctx.getColor(android.R.color.system_neutral1_900) } catch (_: Exception) { 0xFF111520.toInt() }
                } else 0xFF111520.toInt()
                KeelPalette(
                    bg = withAlpha(n1 and 0xFFFFFF, alpha),
                    surface = n1,
                    card = lighten(n1, 0.08f),
                    border = withAlpha(0xFFFFFF, 0x1F),
                    text = 0xFFF8FAFC.toInt(),
                    textDim = 0xFFB8C2D4.toInt(),
                    accent = dynamicAccent,
                    onAccent = 0xFF0E1330.toInt(),
                )
            }
            ThemeMode.LIQUID_GLASS -> KeelPalette(
                bg = withAlpha(0x0E1528, (alpha * 0.84f).toInt().coerceIn(135, 232)),
                surface = 0xFF0E1526.toInt(),
                card = 0xCC18223A.toInt(),
                border = withAlpha(0xFFFFFF, 0x2E),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD0DAF0.toInt(),
                accent = customAccent,
                onAccent = 0xFF0B1020.toInt(),
            )
            ThemeMode.FROSTED -> KeelPalette(
                bg = withAlpha(0x111728, alpha),
                surface = 0xFF111728.toInt(),
                card = 0xFF192237.toInt(),
                border = withAlpha(0xFFFFFF, 0x26),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFFB2BFD6.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
            ThemeMode.MONOCHROME -> KeelPalette(
                bg = withAlpha(0x0A0A0A, alpha),
                surface = 0xFF0A0A0A.toInt(),
                card = 0xFF171717.toInt(),
                border = 0xFF3A3A3E.toInt(),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD4D4D8.toInt(),
                accent = 0xFFE5E7EB.toInt(),
                onAccent = 0xFF09090B.toInt(),
            )
            ThemeMode.PIXEL -> KeelPalette(
                bg = withAlpha(0x13161F, alpha),
                surface = 0xFF13161F.toInt(),
                card = 0xFF1D2230.toInt(),
                border = withAlpha(0xFFFFFF, 0x1F),
                text = 0xFFF3F4F6.toInt(),
                textDim = 0xFFB4BDCB.toInt(),
                accent = dynamicAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
            ThemeMode.ADAPTIVE -> KeelPalette(
                bg = withAlpha(0x0E121D, alpha),
                surface = 0xFF0E121D.toInt(),
                card = 0xFF171D2D.toInt(),
                border = withAlpha(0xFFFFFF, 0x22),
                text = 0xFFF3F6FB.toInt(),
                textDim = 0xFFA7B3C9.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
            )
        }
        return if (config.highContrast) {
            base.copy(border = 0xFFE2E8F0.toInt(), text = 0xFFFFFFFF.toInt(), textDim = 0xFFE2E8F0.toInt())
        } else base
    }

    /** Unified frosted glass aesthetic shared by dock, search bars & top pills (default 28dp radius). */
    fun glassPillBackground(ctx: Context, config: KeelConfig, palette: KeelPalette, radiusDp: Float = 28f): GradientDrawable {
        val density = ctx.resources.displayMetrics.density
        val (fill, stroke) = when (config.dockStyle) {
            "TRANSPARENT" -> withAlpha(palette.card and 0xFFFFFF, 0x4D) to withAlpha(0xFFFFFF, 0x20)
            "AMOLED" -> 0xD9000000.toInt() to withAlpha(0xFFFFFF, 0x2A)
            "SOLID" -> withAlpha(palette.card and 0xFFFFFF, 0xF2) to withAlpha(0xFFFFFF, 0x1F)
            else -> withAlpha(palette.card and 0xFFFFFF, 0xBD) to withAlpha(0xFFFFFF, 0x2E)
        }
        return GradientDrawable().apply {
            cornerRadius = radiusDp * density
            setColor(fill)
            setStroke((1 * density).toInt().coerceAtLeast(1), stroke)
        }
    }

    fun dockBackground(ctx: Context, config: KeelConfig, palette: KeelPalette): GradientDrawable {
        if (config.dockStyle == "TRANSPARENT" && !config.showDockBg) {
            return GradientDrawable().apply { setColor(Color.TRANSPARENT) }
        }
        return glassPillBackground(ctx, config, palette, config.dockRadiusDp.coerceIn(0, 36).toFloat())
    }

    /** Always blurs ONLY the system wallpaper behind the window — NEVER icons, dock, or widgets. */
    fun applyWallpaperBlur(window: Window, radiusPx: Int, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val safeRadius = if (reducedMotion) 0 else radiusPx.coerceIn(0, 48)
            try {
                window.setBackgroundBlurRadius(safeRadius)
                if (safeRadius > 0) window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val attrs = window.attributes
                attrs.blurBehindRadius = safeRadius
                window.attributes = attrs
            } catch (_: Exception) { }
        }
    }

    /** Defensively clears any RenderEffect so home icons and widgets stay crisp at all times. */
    fun clearBlur(target: View) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            target.setRenderEffect(null)
        }
    }

    /** Safe backdrop-only blur helper (do not pass icon/widget containers). */
    fun applyBackdropBlur(backdropOnly: View, radiusPx: Int, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            backdropOnly.setRenderEffect(
                if (radiusPx > 0 && !reducedMotion) {
                    val r = radiusPx.coerceIn(1, 32).toFloat()
                    RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                } else null
            )
        }
    }

    fun withAlpha(colorOrRgb: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (colorOrRgb and 0xFFFFFF)

    fun parseColor(hex: String, fallback: Int): Int = try {
        Color.parseColor(hex)
    } catch (_: Exception) {
        fallback
    }

    fun blend(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        return Color.argb(
            (Color.alpha(a) * inv + Color.alpha(b) * t).toInt(),
            (Color.red(a) * inv + Color.red(b) * t).toInt(),
            (Color.green(a) * inv + Color.green(b) * t).toInt(),
            (Color.blue(a) * inv + Color.blue(b) * t).toInt(),
        )
    }

    private fun lighten(color: Int, amount: Float): Int = blend(color, Color.WHITE, amount)
}
