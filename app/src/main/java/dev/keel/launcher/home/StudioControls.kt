package dev.keel.launcher.home

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.theme.KeelPalette
import dev.keel.launcher.core.theme.ThemeEngine

/** Lightweight themed control builders for HomeCustomizationStudio (keeps Studio file under 300 lines). */
internal object StudioControls {
    fun dp(a: Activity, v: Int): Int = (v * a.resources.displayMetrics.density).toInt()

    fun pillButton(a: Activity, label: String, bg: Int, fg: Int, stroke: Int = Color.TRANSPARENT, onClick: () -> Unit): TextView =
        TextView(a).apply {
            text = label
            setTextColor(fg)
            textSize = 12.5f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8))
            background = GradientDrawable().apply {
                cornerRadius = dp(a, 18).toFloat()
                setColor(bg)
                if (stroke != Color.TRANSPARENT) setStroke(maxOf(1, dp(a, 1)), stroke)
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    fun sectionLabel(a: Activity, p: KeelPalette, text: String): TextView = TextView(a).apply {
        this.text = text
        setTextColor(ThemeEngine.blend(p.textDim, p.accent, 0.5f))
        textSize = 11.5f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setPadding(dp(a, 4), dp(a, 10), dp(a, 4), dp(a, 4))
    }

    fun toggleRow(
        a: Activity,
        p: KeelPalette,
        title: String,
        subtitle: String?,
        checked: Boolean,
        haptic: Boolean,
        onToggle: (Boolean) -> Unit,
    ): View {
        val row = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10))
            background = GradientDrawable().apply {
                cornerRadius = dp(a, 14).toFloat()
                setColor(ThemeEngine.withAlpha(p.surface, 0x66))
            }
            isClickable = true
            isFocusable = true
        }
        val labels = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(a).apply { text = title; setTextColor(p.text); textSize = 13.5f })
        if (!subtitle.isNullOrBlank()) {
            labels.addView(TextView(a).apply { text = subtitle; setTextColor(p.textDim); textSize = 11f })
        }
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(a, 8) })
        val chip = TextView(a).apply {
            text = if (checked) "ON" else "OFF"
            textSize = 11f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(if (checked) p.onAccent else p.textDim)
            setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4))
            background = GradientDrawable().apply {
                cornerRadius = dp(a, 12).toFloat()
                setColor(if (checked) p.accent else ThemeEngine.withAlpha(Color.WHITE, 0x1A))
            }
        }
        row.addView(chip)
        row.setOnClickListener {
            HapticEngine.tabSwitch(row, haptic)
            onToggle(!checked)
        }
        return row
    }

    fun actionRow(a: Activity, p: KeelPalette, title: String, value: String, haptic: Boolean, onClick: () -> Unit): View {
        val row = LinearLayout(a).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10))
            background = GradientDrawable().apply {
                cornerRadius = dp(a, 14).toFloat()
                setColor(ThemeEngine.withAlpha(p.surface, 0x66))
            }
            isClickable = true
            isFocusable = true
            setOnClickListener {
                HapticEngine.tap(this, haptic)
                onClick()
            }
        }
        row.addView(TextView(a).apply { text = title; setTextColor(p.text); textSize = 13.5f }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(TextView(a).apply {
            text = value
            setTextColor(p.accent)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        return row
    }

    fun sliderRow(
        a: Activity,
        p: KeelPalette,
        title: String,
        value: Int,
        min: Int,
        max: Int,
        unit: String,
        haptic: Boolean,
        onLive: (Int) -> Unit,
    ): View {
        val box = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 6))
            background = GradientDrawable().apply {
                cornerRadius = dp(a, 14).toFloat()
                setColor(ThemeEngine.withAlpha(p.surface, 0x66))
            }
        }
        val top = LinearLayout(a).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(a).apply { text = title; setTextColor(p.text); textSize = 13f }, LinearLayout.LayoutParams(0, -2, 1f))
        val readout = TextView(a).apply {
            text = "${value.coerceIn(min, max)}$unit"
            setTextColor(p.accent)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        top.addView(readout)
        box.addView(top)
        box.addView(SeekBar(a).apply {
            this.max = (max - min).coerceAtLeast(1)
            progress = value.coerceIn(min, max) - min
            progressTintList = ColorStateList.valueOf(p.accent)
            thumbTintList = ColorStateList.valueOf(p.accent)
            progressBackgroundTintList = ColorStateList.valueOf(ThemeEngine.withAlpha(Color.WHITE, 0x2E))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, prog: Int, fromUser: Boolean) {
                    val v = min + prog
                    readout.text = "$v$unit"
                    if (fromUser) {
                        HapticEngine.gridSnap(sb, haptic)
                        onLive(v)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        })
        return box
    }

    fun addRow(parent: LinearLayout, view: View, a: Activity) {
        parent.addView(view, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(a, 6) })
    }
}
