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
                bg = withAlpha(0x000000, maxOf(drawerA, 224)),
                surface = 0xFF000000.toInt(),
                card = 0xF2121216.toInt(),
                border = withAlpha(0xFFFFFF, 0x1A),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFF9CA3B4.toInt(),
                accent = customAccent,
                onAccent = 0xFF09090B.toInt(),
                isGlass = false,
                specularTop = 0x10FFFFFF,
                specularRim = 0x1EFFFFFF,
            )
            ThemeMode.MATERIAL_YOU -> {
                val n1 = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try { ctx.getColor(android.R.color.system_neutral1_900) } catch (_: Exception) { 0xFF111520.toInt() }
                } else 0xFF111520.toInt()
                KeelPalette(
                    bg = withAlpha(n1 and 0xFFFFFF, (drawerA * 0.88f).toInt().coerceIn(95, 224)),
                    surface = n1,
                    card = withAlpha(lighten(n1, 0.11f), 0xCE),
                    border = withAlpha(0xFFFFFF, 0x22),
                    text = 0xFFF8FAFC.toInt(),
                    textDim = 0xFFC2CBE0.toInt(),
                    accent = dynamicAccent,
                    onAccent = 0xFF0E1330.toInt(),
                    isGlass = true,
                    specularTop = 0x26FFFFFF,
                    specularRim = 0x36FFFFFF,
                )
            }
            ThemeMode.LIQUID_GLASS -> KeelPalette(
                bg = withAlpha(0x0E162B, (drawerA * 0.72f).toInt().coerceIn(78, 188)),
                surface = 0xCC0B1222.toInt(),
                card = 0x6E263A60.toInt(),
                border = withAlpha(0xFFFFFF, 0x42),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFDCE8FF.toInt(),
                accent = customAccent,
                onAccent = 0xFF0A1020.toInt(),
                isGlass = true,
                specularTop = 0x52FFFFFF,
                specularRim = 0x68FFFFFF,
            )
            ThemeMode.FROSTED -> KeelPalette(
                bg = withAlpha(0x131B2E, (drawerA * 0.80f).toInt().coerceIn(88, 206)),
                surface = 0xE2101727.toInt(),
                card = 0x8F202D48.toInt(),
                border = withAlpha(0xFFFFFF, 0x30),
                text = 0xFFF8FAFC.toInt(),
                textDim = 0xFFC4D1E6.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x38FFFFFF,
                specularRim = 0x4CFFFFFF,
            )
            ThemeMode.MONOCHROME -> KeelPalette(
                bg = withAlpha(0x09090C, (drawerA * 0.90f).toInt().coerceIn(115, 226)),
                surface = 0xFF09090C.toInt(),
                card = 0xD817171B.toInt(),
                border = withAlpha(0xFFFFFF, 0x26),
                text = 0xFFFFFFFF.toInt(),
                textDim = 0xFFD4D4D8.toInt(),
                accent = 0xFFF1F5F9.toInt(),
                onAccent = 0xFF09090B.toInt(),
                isGlass = false,
                specularTop = 0x1AFFFFFF,
                specularRim = 0x30FFFFFF,
            )
            ThemeMode.PIXEL -> KeelPalette(
                bg = withAlpha(0x121722, (drawerA * 0.85f).toInt().coerceIn(100, 214)),
                surface = 0xFF12151E.toInt(),
                card = 0xC41D2434.toInt(),
                border = withAlpha(0xFFFFFF, 0x22),
                text = 0xFFF4F6FA.toInt(),
                textDim = 0xFFBCC7D8.toInt(),
                accent = dynamicAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x2AFFFFFF,
                specularRim = 0x3CFFFFFF,
            )
            ThemeMode.ADAPTIVE -> KeelPalette(
                bg = withAlpha(0x101014, (drawerA * 0.80f).toInt().coerceIn(88, 206)),
                surface = 0xFF0E0E12.toInt(),
                card = 0xB21C1C22.toInt(),
                border = withAlpha(0xFFFFFF, 0x28),
                text = 0xFFF4F7FC.toInt(),
                textDim = 0xFFB8C5DD.toInt(),
                accent = customAccent,
                onAccent = 0xFF0E1330.toInt(),
                isGlass = true,
                specularTop = 0x32FFFFFF,
                specularRim = 0x44FFFFFF,
            )
        }
        return if (config.highContrast) {
            base.copy(border = 0xFFE2E8F0.toInt(), text = 0xFFFFFFFF.toInt(), textDim = 0xFFE2E8F0.toInt(), specularRim = 0xAAFFFFFF.toInt())
        } else base
    }

    /** Multi-layer optical Liquid Glass surface with translucent tint, top sheen & whisper-thin specular rim. */
    fun glassSurface(
        ctx: Context,
        palette: KeelPalette,
        radiusDp: Float,
        tintRgb: Int = palette.card and 0xFFFFFF,
        fillAlpha: Int = if (palette.isGlass) 0x86 else 0xDE,
        strokeColor: Int = palette.specularRim,
        edgeToEdge: Boolean = false,
    ): Drawable {
        val d = ctx.resources.displayMetrics.density
        val r = radiusDp * d
        val radii = if (edgeToEdge) floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f) else floatArrayOf(r, r, r, r, r, r, r, r)
        val topTint = blend(withAlpha(tintRgb, fillAlpha), palette.specularTop, if (palette.isGlass) 0.30f else 0.08f)
        val midTint = withAlpha(tintRgb, fillAlpha)
        val bottomTint = withAlpha(blend(tintRgb, 0x050912, 0.22f), (fillAlpha * 1.05f).toInt().coerceIn(0, 246))

        val body = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topTint, midTint, bottomTint)).apply {
            cornerRadii = radii
            setStroke((0.8f * d).toInt().coerceAtLeast(1), strokeColor)
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(withAlpha(0xFFFFFF, if (palette.isGlass) 0x3A else 0x0C), Color.TRANSPARENT),
        ).apply {
            cornerRadii = radii
        }
        return LayerDrawable(arrayOf(body, sheen)).apply {
            val inset = (1 * d).toInt().coerceAtLeast(1)
            setLayerInset(1, inset, inset, inset, (radiusDp * 0.48f * d).toInt().coerceAtLeast(inset))
        }
    }

    /** Unified frosted glass aesthetic shared by dock, search bars, popup bubbles & pills. */
    fun glassPillBackground(ctx: Context, config: KeelConfig, palette: KeelPalette, radiusDp: Float = 28f, edgeToEdge: Boolean = false): Drawable {
        val (fillAlpha, stroke) = when (config.dockStyle) {
            "TRANSPARENT" -> 0x30 to withAlpha(0xFFFFFF, 0x24)
            "AMOLED" -> 0xDC to withAlpha(0xFFFFFF, 0x22)
            "SOLID" -> 0xEC to withAlpha(0xFFFFFF, 0x22)
            else -> (if (palette.isGlass) 0x7A else 0xC8) to palette.specularRim
        }
        return glassSurface(ctx, palette, radiusDp, palette.card and 0xFFFFFF, fillAlpha, stroke, edgeToEdge)
    }

    /** Circular optical surface for Home header buttons matching the dock & At a Glance pill. */
    fun iconBtnSurface(ctx: Context, palette: KeelPalette): Drawable =
        glassSurface(ctx, palette, 24f, palette.card and 0xFFFFFF, if (palette.isGlass) 0x7E else 0xC8, palette.specularRim)

    fun dockBackground(ctx: Context, config: KeelConfig, palette: KeelPalette): Drawable {
        if (config.dockStyle == "TRANSPARENT" && !config.showDockBg) {
            return GradientDrawable().apply { setColor(Color.TRANSPARENT) }
        }
        return glassPillBackground(ctx, config, palette, config.dockRadiusDp.coerceIn(0, 64).toFloat(), edgeToEdge = config.dockEdgeToEdge)
    }

    /** Optional home wallpaper scrim; returns null when disabled so the real wallpaper renders untouched. */
    fun homeScrimDrawable(config: KeelConfig): Drawable? {
        if (!config.wallpaperScrimEnabled) return null
        val pct = config.wallpaperScrimOpacity.coerceIn(0, 85)
        if (pct <= 0) return null
        val rgb = parseColor(config.wallpaperScrimColorHex, Color.BLACK) and 0xFFFFFF
        val baseAlpha = (pct / 100f) * 255f
        val topA = (baseAlpha * 0.85f).toInt().coerceIn(0, 220)
        val midA = (baseAlpha * 0.45f).toInt().coerceIn(0, 180)
        val botA = baseAlpha.toInt().coerceIn(0, 220)
        return GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(withAlpha(rgb, topA), withAlpha(rgb, midA), withAlpha(rgb, botA)),
        )
    }

    /** Translucent frosted gradient for app drawer backdrop so live blurred wallpaper stays visible without blue wash. */
    fun drawerBackdropDrawable(palette: KeelPalette): Drawable {
        val top = withAlpha(palette.bg and 0xFFFFFF, (Color.alpha(palette.bg) * 0.85f).toInt().coerceIn(58, 232))
        val bottom = withAlpha(blend(palette.bg and 0xFFFFFF, 0x08080A, 0.30f), Color.alpha(palette.bg).coerceIn(85, 242))
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom))
    }

    /** Cohesive card surface for settings groups, modals & quick-action bubbles. */
    fun cardSurface(ctx: Context, palette: KeelPalette, radiusDp: Float = 24f): Drawable =
        glassSurface(ctx, palette, radiusDp, palette.card and 0xFFFFFF, if (palette.isGlass) 0xB2 else 0xF0, palette.border)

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
