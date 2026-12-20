package dev.keel.launcher.core.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Pure ARGB theme math and WCAG contrast helpers (JVM unit-testable, zero Android dependencies).
 */
object ThemeTokens {
    fun withAlpha(colorOrRgb: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (colorOrRgb and 0xFFFFFF)

    fun scaleAlpha(baseAlpha: Int, surfaceOpacityPct: Int): Int =
        ((baseAlpha.coerceIn(0, 255) * surfaceOpacityPct.coerceIn(35, 100)) / 100).coerceIn(0, 255)

    fun blendArgb(a: Int, b: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        val aa = (a ushr 24) and 0xFF
        val ar = (a ushr 16) and 0xFF
        val ag = (a ushr 8) and 0xFF
        val ab = a and 0xFF
        val ba = (b ushr 24) and 0xFF
        val br = (b ushr 16) and 0xFF
        val bg = (b ushr 8) and 0xFF
        val bb = b and 0xFF
        return (((aa * inv + ba * t).toInt().coerceIn(0, 255)) shl 24) or
            (((ar * inv + br * t).toInt().coerceIn(0, 255)) shl 16) or
            (((ag * inv + bg * t).toInt().coerceIn(0, 255)) shl 8) or
            ((ab * inv + bb * t).toInt().coerceIn(0, 255))
    }

    /** Relative luminance per WCAG 2.1 (sRGB linearized). */
    fun luminance(argb: Int): Double {
        fun ch(v: Int): Double {
            val s = (v and 0xFF) / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(argb ushr 16) + 0.7152 * ch(argb ushr 8) + 0.0722 * ch(argb)
    }

    /** WCAG contrast ratio in [1.0 .. 21.0]. */
    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = luminance(fgArgb)
        val l2 = luminance(bgArgb)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Ensures foreground text stays readable against dark or light surfaces. */
    fun readableOn(surfaceArgb: Int): Int {
        val white = 0xFFF8FAFC.toInt()
        val dark = 0xFF0B0E14.toInt()
        return if (contrastRatio(white, surfaceArgb) >= contrastRatio(dark, surfaceArgb)) white else dark
    }
}
