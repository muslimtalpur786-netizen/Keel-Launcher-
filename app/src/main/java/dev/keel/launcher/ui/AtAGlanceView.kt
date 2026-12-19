package dev.keel.launcher.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Flagship At a Glance header: crisp date typography + subtle translucent Shizuku status chip. */
class AtAGlanceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private val dateText = TextView(context)
    private val chipRow = LinearLayout(context)
    private val dot = View(context)
    private val statusText = TextView(context)
    private val d = context.resources.displayMetrics.density

    init {
        orientation = VERTICAL
        dateText.textSize = 18f
        dateText.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        dateText.setTextColor(0xFFFFFFFF.toInt())
        dateText.setShadowLayer(6f, 0f, 1.5f, 0x99000000.toInt())
        addView(dateText)

        chipRow.orientation = HORIZONTAL
        chipRow.gravity = Gravity.CENTER_VERTICAL
        chipRow.setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        chipRow.background = GradientDrawable().apply {
            cornerRadius = 14 * d
            setColor(0x52121828)
            setStroke((1 * d).toInt().coerceAtLeast(1), 0x26FFFFFF)
        }
        chipRow.isClickable = true
        chipRow.isFocusable = true
        chipRow.setOnClickListener {
            try { context.startActivity(Intent(context, HealthActivity::class.java)) } catch (_: Exception) { }
        }

        val dotSize = (6 * d).toInt()
        chipRow.addView(dot, LayoutParams(dotSize, dotSize).apply { marginEnd = (6 * d).toInt() })

        statusText.textSize = 11.5f
        statusText.setTextColor(0xE6E5EBF5.toInt())
        statusText.maxLines = 1
        chipRow.addView(statusText)

        addView(chipRow, LayoutParams(-2, -2).apply { topMargin = (6 * d).toInt() })
        refresh()
    }

    fun refresh() {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        dateText.text = fmt.format(Date())
        val (label, dotColor) = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> "Shizuku ready" to 0xFF34D399.toInt()
            ShizukuStatus.NEEDS_PERMISSION -> "Shizuku pending" to 0xFFFFB84D.toInt()
            ShizukuStatus.NOT_RUNNING -> "Standard mode" to 0xFF94A3B8.toInt()
        }
        statusText.text = label
        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(dotColor)
        }
    }
}
