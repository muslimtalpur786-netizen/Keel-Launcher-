package dev.keel.launcher.core.theme

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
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
    val isGlass: Boolean = false,
    val specularTop: Int = 0x33FFFFFF,
    val specularRim: Int = 0x44FFFFFF,
)

/**
 * Central offline Liquid Glass & Material 3 theming engine.
 * Styles dock, search bar, folders, popup bubbles, drawer tabs, and settings cards cohesively
 * with multi-stop translucent specular gradients and 1dp highlight rims.
 * Blur is applied strictly to backdrop layers and the system wallpaper — NEVER home app icons.
 */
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
        val alphaPct = config.drawerAlpha.coerceIn(35, 100) / 100f
        val drawerA = (alphaPct * 255).toInt()

        val base = when (mode) {
            ThemeMode.AMOLED -> KeelPalette(
                bg = withAlpha(0x000000, maxOf(drawerA, 210)),
                surface = 0xFF000000.toInt(),
                card = 0xEE0D0D12.toInt(),
                border = 0xFF282830.toInt(),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFF9CA3AF.toInt(),
                accent = customAccent,
                onAccent = 0xFF09090B.toInt(),
                isGlass = false,
                specularTop = 0x18FFFFFF,
                specularRim = 0x26FFFFFF,
            )
            ThemeMode.MATERIAL_YOU -> {
                val n1 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try { ctx.getColor(android.R.color.system_neutral1_900) } catch (_: Exception) { 0xFF111520.toInt() }
                } else 0xFF111520.toInt()
                KeelPalette(
                    bg = withAlpha(n1 and 0xFFFFFF, (drawerA * 0.88f).toInt().coerceIn(95, 224)),
                    surface = n1,
                    card = withAlpha(lighten(n1, 0.10f), 0xCC),
                    border = withAlpha(0xFFFFFF, 0x28),
                    text = 0xFFF8FAFC.toInt(),
                    textDim = 0xFFC2CBE0.toInt(),
                    accent = dynamicAccent,
                    onAccent = 0xFF0E1330.toInt(),
                    isGlass = true,
                    specularTop = 0x28FFFFFF,
                    specularRim = 0x3DFFFFFF,
                )
            }
            ThemeMode.LIQUID_GLASS -> KeelPalette(
                bg = withAlpha(0x101A32, (drawerA * 0.78f).toInt().coerceIn(85, 198)),
                surface = 0xD80D1528.toInt(),
                card = 0x7A243456.toInt(),
                border = withAlpha(0xFFFFFF, 0x4A),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFDCE6FA.toInt(),
                accent = customAccent,
                onAccent = 0xFF0A1020.toInt(),
                isGlass = true,
                specularTop = 0x48FFFFFF,
                specularRim = 0x6EFFFFFF,
            )
            ThemeMode.FROSTED -> KeelPalette(
                bg = withAlpha(0x141C30, (drawerA * 0.82f).toInt().coerceIn(92, 210)),
                surface = 0xE6111829.toInt(),
                card = 0x99202B44.toInt(),
                border = withAlpha(0xFFFFFF, 0x38),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFFC2CEE4.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x36FFFFFF,
                specularRim = 0x52FFFFFF,
            )
            ThemeMode.MONOCHROME -> KeelPalette(
                bg = withAlpha(0x0B0B0D, (drawerA * 0.90f).toInt().coerceIn(115, 226)),
                surface = 0xFF0B0B0D.toInt(),
                card = 0xC818181B.toInt(),
                border = 0x55FFFFFF,
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD4D4D8.toInt(),
                accent = 0xFFE5E7EB.toInt(),
                onAccent = 0xFF09090B.toInt(),
                isGlass = false,
                specularTop = 0x22FFFFFF,
                specularRim = 0x3DFFFFFF,
            )
            ThemeMode.PIXEL -> KeelPalette(
                bg = withAlpha(0x131824, (drawerA * 0.86f).toInt().coerceIn(102, 218)),
                surface = 0xFF13161F.toInt(),
                card = 0xB81E2536.toInt(),
                border = withAlpha(0xFFFFFF, 0x2A),
                text = 0xFFF3F4F6.toInt(),
                textDim = 0xFFBCC6D6.toInt(),
                accent = dynamicAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x2CFFFFFF,
                specularRim = 0x42FFFFFF,
            )
            ThemeMode.ADAPTIVE -> KeelPalette(
                bg = withAlpha(0x0F1524, (drawerA * 0.84f).toInt().coerceIn(96, 214)),
                surface = 0xFF0E121D.toInt(),
                card = 0xA81A2236.toInt(),
                border = withAlpha(0xFFFFFF, 0x30),
                text = 0xFFF3F6FB.toInt(),
                textDim = 0xFFB8C4DC.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x30FFFFFF,
                specularRim = 0x48FFFFFF,
            )
        }
        return if (config.highContrast) {
            base.copy(border = 0xFFE2E8F0.toInt(), text = 0xFFFFFFFF.toInt(), textDim = 0xFFE2E8F0.toInt(), specularRim = 0xAAFFFFFF.toInt())
        } else base
    }

    /** Multi-layer optical Liquid Glass surface with translucent tint, top sheen & 1dp specular light border. */
    fun glassSurface(
        ctx: Context,
        palette: KeelPalette,
        radiusDp: Float,
        tintRgb: Int = palette.card and 0xFFFFFF,
        fillAlpha: Int = if (palette.isGlass) 0x8F else 0xD8,
        strokeColor: Int = palette.specularRim,
        edgeToEdge: Boolean = false,
    ): Drawable {
        val d = ctx.resources.displayMetrics.density
        val r = radiusDp * d
        val radii = if (edgeToEdge) floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) else floatArrayOf(r, r, r, r, r, r, r, r)
        val topTint = blend(withAlpha(tintRgb, fillAlpha), palette.specularTop, if (palette.isGlass) 0.28f else 0.12f)
        val midTint = withAlpha(tintRgb, fillAlpha)
        val bottomTint = withAlpha(blend(tintRgb, 0x050912, 0.25f), (fillAlpha * 1.06f).toInt().coerceIn(0, 245))

        val body = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topTint, midTint, bottomTint)).apply {
            cornerRadii = radii
            setStroke((1 * d).toInt().coerceAtLeast(1), strokeColor)
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(withAlpha(0xFFFFFF, if (palette.isGlass) 0x38 else 0x16), Color.TRANSPARENT),
        ).apply {
            cornerRadii = radii
        }
        return LayerDrawable(arrayOf(body, sheen)).apply {
            val inset = (1 * d).toInt().coerceAtLeast(1)
            setLayerInset(1, inset, inset, inset, (radiusDp * 0.45f * d).toInt().coerceAtLeast(inset))
        }
    }

    /** Unified frosted glass aesthetic shared by dock, search bars, popup bubbles & pills. */
    fun glassPillBackground(ctx: Context, config: KeelConfig, palette: KeelPalette, radiusDp: Float = 28f, edgeToEdge: Boolean = false): Drawable {
        val (fillAlpha, stroke) = when (config.dockStyle) {
            "TRANSPARENT" -> 0x30 to withAlpha(0xFFFFFF, 0x26)
            "AMOLED" -> 0xD4 to withAlpha(0xFFFFFF, 0x32)
            "SOLID" -> 0xEB to withAlpha(0xFFFFFF, 0x28)
            else -> (if (palette.isGlass) 0x82 else 0xB8) to palette.specularRim
        }
        return glassSurface(ctx, palette, radiusDp, palette.card and 0xFFFFFF, fillAlpha, stroke, edgeToEdge)
    }

    fun dockBackground(ctx: Context, config: KeelConfig, palette: KeelPalette): Drawable {
        if (config.dockStyle == "TRANSPARENT" && !config.showDockBg) {
            return GradientDrawable().apply { setColor(Color.TRANSPARENT) }
        }
        return glassPillBackground(ctx, config, palette, config.dockRadiusDp.coerceIn(0, 36).toFloat(), edgeToEdge = config.dockEdgeToEdge)
    }

    /** Translucent frosted gradient for app drawer backdrop so live blurred wallpaper stays visible. */
    fun drawerBackdropDrawable(palette: KeelPalette): Drawable {
        val top = withAlpha(palette.bg and 0xFFFFFF, (Color.alpha(palette.bg) * 0.88f).toInt().coerceIn(60, 232))
        val bottom = withAlpha(blend(palette.bg and 0xFFFFFF, 0x060A14, 0.35f), Color.alpha(palette.bg).coerceIn(85, 240))
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
    }

    /** Cohesive card surface for settings groups, modals & quick-action bubbles. */
    fun cardSurface(ctx: Context, palette: KeelPalette, radiusDp: Float = 24f): Drawable =
        glassSurface(ctx, palette, radiusDp, palette.card and 0xFFFFFF, if (palette.isGlass) 0xB8 else 0xEA, palette.border)

    /** Configures wallpaper-backed window blur properly on Android 12–16 / HyperOS 3. Never blurs icons. */
    fun applyWallpaperBlur(window: Window, radiusPx: Int, reducedMotion: Boolean) {
        try {
            window.setFormat(PixelFormat.TRANSLUCENT)
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        } catch (_: Exception) { }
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) target.setRenderEffect(null)
    }

    /** Safe Android 12+ RenderEffect blur strictly for dedicated backdrop views (NEVER icon/widget trees). */
    fun applyBackdropBlur(backdropOnly: View, radiusPx: Int, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            backdropOnly.setRenderEffect(
                if (radiusPx > 0 && !reducedMotion) {
                    val r = radiusPx.coerceIn(1, 32).toFloat()
                    RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
                } else null,
            )
        }
    }

    fun withAlpha(colorOrRgb: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (colorOrRgb and 0xFFFFFF)

    fun parseColor(hex: String, fallback: Int): Int = try {
        Color.parseColor(hex)
    } catch (_: Exception) { fallback }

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
