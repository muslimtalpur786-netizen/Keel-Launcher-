package dev.keel.launcher.home

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.core.theme.ThemeTokens

/**
 * Shared badge renderer so Home grid apps, Folders, Dock icons, and Drawer icons
 * stay 100% consistent in size, position, dot/count mode, and WCAG text contrast.
 */
object AppBadgeHelper {
    fun apply(
        ctx: Context,
        badge: TextView,
        unread: Int,
        config: KeelConfig,
        fallbackColor: Int,
    ) {
        if (!config.showBadges || unread <= 0) {
            badge.visibility = View.GONE
            return
        }
        val d = ctx.resources.displayMetrics.density
        val dot = config.badgeStyle == "DOT"
        val bSize = (config.badgeSizeDp.coerceIn(8, 24) * d).toInt()
        val dim = if (dot) (10 * d).toInt() else bSize
        val bgColor = ThemeEngine.parseColor(config.badgeColorHex, fallbackColor)

        badge.visibility = View.VISIBLE
        badge.text = if (dot) "" else if (unread > 99) "99+" else unread.toString()
        badge.textSize = if (dim <= (14 * d).toInt()) 8.5f else 9.5f
        badge.setTextColor(ThemeTokens.readableOn(bgColor))
        badge.gravity = Gravity.CENTER
        badge.minWidth = dim
        badge.setPadding(if (dot) 0 else (4 * d).toInt(), 0, if (dot) 0 else (4 * d).toInt(), 0)
        badge.background = GradientDrawable().apply {
            cornerRadius = dim.toFloat()
            setColor(bgColor)
        }
        (badge.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.height = dim
            lp.width = if (dot) dim else FrameLayout.LayoutParams.WRAP_CONTENT
            lp.gravity = gravityFor(config.badgePosition)
            badge.layoutParams = lp
        }
    }

    fun gravityFor(position: String): Int = when (position) {
        "TOP_LEFT" -> Gravity.TOP or Gravity.START
        "BOTTOM_RIGHT" -> Gravity.BOTTOM or Gravity.END
        else -> Gravity.TOP or Gravity.END
    }
}
