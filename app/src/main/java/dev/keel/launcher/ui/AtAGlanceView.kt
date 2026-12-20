package dev.keel.launcher.ui

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.provider.AlarmClock
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Clean At a Glance header: crisp date typography with an optional opt-in Shizuku status chip. */
class AtAGlanceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private val dateText = TextView(context)
    private val alarmText = TextView(context)
    private val chipRow = LinearLayout(context)
    private val dot = View(context)
    private val statusText = TextView(context)
    private val d = context.resources.displayMetrics.density
    private var showStatusChip = false

    init {
        orientation = VERTICAL
        val topRow = LinearLayout(context).apply { orientation = HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        dateText.textSize = 18f
        dateText.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        dateText.setTextColor(0xFFFFFFFF.toInt())
        dateText.setShadowLayer(6f, 0f, 1.5f, 0x99000000.toInt())
        dateText.setOnClickListener {
            try { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        }
        topRow.addView(dateText)
        alarmText.textSize = 12f
        alarmText.setTextColor(0xE6F1F5F9.toInt())
        alarmText.setShadowLayer(5f, 0f, 1f, 0x99000000.toInt())
        alarmText.setPadding((10 * d).toInt(), 0, 0, 0)
        alarmText.visibility = View.GONE
        alarmText.setOnClickListener {
            try { context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        }
        topRow.addView(alarmText)
        addView(topRow)

        chipRow.orientation = HORIZONTAL
        chipRow.gravity = Gravity.CENTER_VERTICAL
        chipRow.setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        chipRow.background = GradientDrawable().apply {
            cornerRadius = 14 * d
            setColor(0x52121216)
            setStroke((1 * d).toInt().coerceAtLeast(1), 0x26FFFFFF)
        }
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
        setStatusChipVisible(false)
    }

    fun setStatusChipVisible(visible: Boolean) {
        showStatusChip = visible
        chipRow.visibility = if (visible) View.VISIBLE else View.GONE
        chipRow.isClickable = visible
        chipRow.isFocusable = visible
        refresh()
    }

    fun applyHeaderState(config: KeelConfig, btnBg: Drawable, healthBtn: View, settingsBtn: View) {
        val showHeaderDate = config.showAtAGlance && config.showDate
        visibility = if (showHeaderDate) View.VISIBLE else View.GONE
        setStatusChipVisible(showHeaderDate && config.showGlanceStatusChip)
        healthBtn.background = btnBg
        healthBtn.visibility = if (config.showQuickHealthButton) View.VISIBLE else View.GONE
        healthBtn.isClickable = config.showQuickHealthButton
        healthBtn.isFocusable = config.showQuickHealthButton
        settingsBtn.background = btnBg
        settingsBtn.visibility = if (config.showQuickSettingsButton) View.VISIBLE else View.GONE
        settingsBtn.isClickable = config.showQuickSettingsButton
        settingsBtn.isFocusable = config.showQuickSettingsButton
        (parent as? View)?.visibility =
            if (showHeaderDate || config.showQuickHealthButton || config.showQuickSettingsButton) View.VISIBLE else View.GONE
    }

    fun refresh() {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        dateText.text = fmt.format(Date())
        val nextAlarm = try { context.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime } catch (_: Exception) { null }
        if (nextAlarm != null && nextAlarm > System.currentTimeMillis()) {
            val af = SimpleDateFormat("EEE h:mm a", Locale.getDefault())
            alarmText.text = "⏰ ${af.format(Date(nextAlarm))}"
            alarmText.visibility = View.VISIBLE
        } else alarmText.visibility = View.GONE
        if (!showStatusChip) return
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
