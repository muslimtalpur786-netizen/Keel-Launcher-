package dev.keel.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AtAGlanceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private val dateText = TextView(context)
    private val statusText = TextView(context)

    init {
        orientation = VERTICAL
        dateText.textSize = 15f
        dateText.setTextColor(0xFFFFFFFF.toInt())
        dateText.setShadowLayer(4f, 0f, 1f, 0x99000000.toInt())
        statusText.textSize = 12f
        statusText.setTextColor(0xCCB8C4DC.toInt())
        statusText.setShadowLayer(4f, 0f, 1f, 0x99000000.toInt())
        addView(dateText)
        addView(statusText)
        refresh()
    }

    fun refresh() {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        dateText.text = fmt.format(Date())
        val profile = DeviceProfile.detect()
        val badge = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> "Shizuku ready"
            ShizukuStatus.NEEDS_PERMISSION -> "Shizuku pending"
            ShizukuStatus.NOT_RUNNING -> "Standard mode"
        }
        statusText.text = "${profile.romLabel()} · $badge"
    }
}
