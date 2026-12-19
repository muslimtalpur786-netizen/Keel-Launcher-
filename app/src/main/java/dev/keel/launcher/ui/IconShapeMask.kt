package dev.keel.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import dev.keel.launcher.core.healer.IconShape
import kotlin.math.min

object IconShapeMask {
    fun apply(view: View, shape: IconShape) {
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                val size = min(v.width, v.height)
                if (size <= 0) return
                val ratio = when (shape) {
                    IconShape.CIRCLE -> 0.50f
                    IconShape.ROUNDED -> 0.22f
                    IconShape.TEARDROP -> 0.42f
                    IconShape.SQUARE -> 0.08f
                    IconShape.SQUIRCLE -> 0.30f
                }
                outline.setRoundRect(0, 0, v.width, v.height, size * ratio)
            }
        }
        view.clipToOutline = true
    }
}
