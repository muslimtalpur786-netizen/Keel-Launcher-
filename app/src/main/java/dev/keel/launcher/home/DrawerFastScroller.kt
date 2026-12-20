package dev.keel.launcher.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.theme.KeelPalette
import dev.keel.launcher.core.theme.ThemeEngine

/**
 * Lightweight A-Z fast scroller rail inspired by AOSP Launcher3 & Lawnchair.
 * Touch or drag along the right edge to jump straight to any letter with a floating bubble.
 */
object DrawerFastScroller {
    private const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#"

    fun indexForLetter(labels: List<String>, letter: Char): Int {
        if (labels.isEmpty()) return -1
        if (letter == '#') {
            return labels.indexOfFirst { lbl ->
                val c = lbl.trim().firstOrNull()?.uppercaseChar() ?: return@indexOfFirst false
                c !in 'A'..'Z'
            }
        }
        val target = letter.uppercaseChar()
        return labels.indexOfFirst { it.trim().firstOrNull()?.uppercaseChar() == target }
    }

    fun attach(
        ctx: Context,
        container: FrameLayout,
        grid: RecyclerView,
        getLabels: () -> List<String>,
        haptic: () -> Boolean,
    ): (visible: Boolean, palette: KeelPalette) -> Unit {
        val d = ctx.resources.displayMetrics.density
        val bubble = TextView(ctx).apply {
            textSize = 24f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            visibility = View.GONE
            elevation = 10f * d
        }
        val rail = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding((2 * d).toInt(), (8 * d).toInt(), (2 * d).toInt(), (8 * d).toInt())
            visibility = View.GONE
        }
        val letterViews = LETTERS.map { ch ->
            TextView(ctx).apply {
                text = ch.toString()
                textSize = 9f
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextColor(ThemeEngine.withAlpha(Color.WHITE, 0xA6))
            }.also { rail.addView(it, LinearLayout.LayoutParams((18 * d).toInt(), 0, 1f)) }
        }
        var lastLetter = '\u0000'
        rail.setOnTouchListener { v, ev ->
            val h = v.height.coerceAtLeast(1)
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    val idx = ((ev.y / h) * LETTERS.length).toInt().coerceIn(0, LETTERS.lastIndex)
                    val ch = LETTERS[idx]
                    bubble.text = ch.toString()
                    bubble.visibility = View.VISIBLE
                    if (ch != lastLetter) {
                        lastLetter = ch
                        HapticEngine.gridSnap(v, haptic())
                        val targetPos = indexForLetter(getLabels(), ch)
                        if (targetPos >= 0) {
                            (grid.layoutManager as? GridLayoutManager)?.scrollToPositionWithOffset(targetPos, 0)
                                ?: grid.scrollToPosition(targetPos)
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    lastLetter = '\u0000'
                    bubble.visibility = View.GONE
                    true
                }
                else -> false
            }
        }
        container.addView(
            rail,
            FrameLayout.LayoutParams((22 * d).toInt(), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.END).apply {
                topMargin = (10 * d).toInt()
                bottomMargin = (22 * d).toInt()
            },
        )
        container.addView(
            bubble,
            FrameLayout.LayoutParams((56 * d).toInt(), (56 * d).toInt(), Gravity.END or Gravity.CENTER_VERTICAL).apply {
                marginEnd = (34 * d).toInt()
            },
        )
        return { visible, palette ->
            rail.visibility = if (visible) View.VISIBLE else View.GONE
            if (!visible) bubble.visibility = View.GONE
            bubble.setTextColor(palette.onAccent)
            bubble.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.accent)
            }
            letterViews.forEach { it.setTextColor(ThemeEngine.withAlpha(palette.textDim, 0xCC)) }
        }
    }
}
