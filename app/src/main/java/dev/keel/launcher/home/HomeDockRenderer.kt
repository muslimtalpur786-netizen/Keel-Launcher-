package dev.keel.launcher.home

import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.ui.IconShapeMask

/**
 * Renders the unlocked Liquid Glass dock (drag any app in or out, pill vs. edge-to-edge, hide completely),
 * matching search pills, and smoothly morphing spring-animated page indicators.
 */
object HomeDockRenderer {
    fun styleSearchBar(activity: Activity, view: View, config: KeelConfig, applyDockMargin: Boolean = false) {
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val radius = config.dockRadiusDp.coerceIn(0, 64).toFloat()
        view.background = ThemeEngine.glassPillBackground(activity, config, palette, radius)
        view.elevation = 6f * d
        if (applyDockMargin) (view.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val side = if (config.dockEdgeToEdge) (14 * d).toInt() else (config.dockMarginDp.coerceIn(0, 64) * d).toInt().coerceAtLeast((8 * d).toInt())
            lp.marginStart = side; lp.marginEnd = side
            view.layoutParams = lp
        }
    }

    fun renderDock(
        activity: Activity,
        dock: LinearLayout,
        allApps: List<AppEntry>,
        config: KeelConfig,
        currentPage: Int,
        onLaunch: (AppEntry, View?) -> Unit,
        onPickIcon: (String) -> Unit,
        onCustomizeApp: (AppEntry, Int) -> Unit,
        onSave: (KeelConfig) -> Unit,
    ) {
        dock.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        dock.visibility = if (config.dockEnabled) View.VISIBLE else View.GONE
        val p = (config.dockPaddingDp.coerceIn(0, 40) * d).toInt()
        val sz = (config.dockIconSizeDp.coerceIn(24, 96) * d).toInt()
        val requestedH = (config.dockHeightDp.coerceIn(44, 140) * d).toInt()
        val labelExtra = if (config.dockShowLabels) (16 * d).toInt() else 0
        val lp = dock.layoutParams as? ViewGroup.MarginLayoutParams
        if (lp != null) {
            lp.height = maxOf(requestedH, sz + p + labelExtra)
            val side = if (config.dockEdgeToEdge) 0 else (config.dockMarginDp.coerceIn(0, 64) * d).toInt()
            lp.marginStart = side
            lp.marginEnd = side
            dock.layoutParams = lp
        }
        dock.setPadding(p, p / 2, p, p / 2)
        dock.background = if (config.showDockBg) ThemeEngine.dockBackground(activity, config, palette) else null
        dock.elevation = if (config.showDockBg && config.dockStyle != "TRANSPARENT") 8f * d else 0f

        dock.setOnDragListener { _, ev ->
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> {
                    HapticEngine.tabSwitch(dock, config.hapticEnabled)
                    dock.background = ThemeEngine.glassSurface(
                        ctx = activity,
                        palette = palette,
                        radiusDp = config.dockRadiusDp.coerceIn(0, 64).toFloat(),
                        tintRgb = palette.accent and 0xFFFFFF,
                        fillAlpha = 0x50,
                        strokeColor = palette.accent,
                        edgeToEdge = config.dockEdgeToEdge,
                    )
                    true
                }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> {
                    dock.background = if (config.showDockBg) ThemeEngine.dockBackground(activity, config, palette) else null
                    true
                }
                DragEvent.ACTION_DROP -> {
                    HomeDragHelper.markMoved()
                    dock.background = if (config.showDockBg) ThemeEngine.dockBackground(activity, config, palette) else null
                    val (pkg, srcTag) = HomeDragHelper.parseDrag(ev) ?: return@setOnDragListener false
                    onSave(HomeDragHelper.pinToDock(config, pkg, srcTag))
                    KeelAnimator.snapPop(dock, config.reducedMotion)
                    HapticEngine.gridSnap(dock, config.hapticEnabled)
                    true
                }
                else -> false
            }
        }

        val byPkg = allApps.associateBy { it.pkg }
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val slots = config.dockCols.coerceIn(2, KeelConfig.MAX_DOCK)
        val pinned = config.dock.filter { it !in config.hiddenPkgs }.take(slots).mapNotNull { byPkg[it] }

        if (pinned.isEmpty()) {
            dock.addView(TextView(activity).apply {
                text = "Drag apps here to pin to dock"
                textSize = 12f
                setTextColor(ThemeEngine.withAlpha(Color.WHITE, 0x88))
                gravity = Gravity.CENTER
            })
            return
        }

        pinned.forEach { app ->
            val icon = ImageView(activity).apply {
                setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                IconShapeMask.apply(this, shape)
                IconPackEngine.applyTreatment(this, config.monochromeIcons, config.themedIcons, palette.accent)
            }
            val col = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnTouchListener { _, ev ->
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> SpringPhysics.pressScale(icon, config.reducedMotion)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> SpringPhysics.releaseScale(icon, config.reducedMotion)
                    }
                    false
                }
                setOnClickListener {
                    HapticEngine.tap(this, config.hapticEnabled)
                    SpringPhysics.dockBounce(icon, dock, config.reducedMotion) { onLaunch(app, icon) }
                }
                setOnLongClickListener { v ->
                    HapticEngine.longPress(v, config.hapticEnabled)
                    if (config.workspaceLocked) {
                        QuickActionBubble.show(activity, v, app, config, currentPage, true, onPickIcon, onCustomizeApp, onSave)
                    } else {
                        HomeDragHelper.startAppDrag(v, icon, app.pkg, HomeDragHelper.SRC_DOCK, config.reducedMotion) {
                            QuickActionBubble.show(activity, v, app, config, currentPage, true, onPickIcon, onCustomizeApp, onSave)
                        }
                    }
                    true
                }
            }
            val frame = FrameLayout(activity).apply {
                addView(icon, FrameLayout.LayoutParams(sz, sz, Gravity.CENTER))
                val unread = if (config.showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
                if (unread > 0) {
                    val dot = config.badgeStyle == "DOT"
                    val bSize = (config.badgeSizeDp.coerceIn(8, 24) * d).toInt()
                    val dim = if (dot) (10 * d).toInt() else bSize
                    addView(TextView(activity).apply {
                        text = if (dot) "" else if (unread > 99) "99+" else unread.toString()
                        textSize = 9.5f
                        setTextColor(Color.WHITE)
                        gravity = Gravity.CENTER
                        minWidth = dim
                        setPadding(if (dot) 0 else (4 * d).toInt(), 0, if (dot) 0 else (4 * d).toInt(), 0)
                        background = GradientDrawable().apply {
                            cornerRadius = dim.toFloat()
                            setColor(ThemeEngine.parseColor(config.badgeColorHex, palette.accent))
                        }
                    }, FrameLayout.LayoutParams(if (dot) dim else -2, dim, when (config.badgePosition) {
                        "TOP_LEFT" -> Gravity.TOP or Gravity.START
                        "BOTTOM_RIGHT" -> Gravity.BOTTOM or Gravity.END
                        else -> Gravity.TOP or Gravity.END
                    }))
                }
            }
            col.addView(frame, LinearLayout.LayoutParams(sz + (6 * d).toInt(), sz + (6 * d).toInt()))
            if (config.dockShowLabels) {
                col.addView(TextView(activity).apply {
                    text = config.customLabels[app.pkg] ?: app.label
                    textSize = 10f
                    maxLines = 1
                    setTextColor(palette.text)
                    setPadding(0, (2 * d).toInt(), 0, 0)
                })
            }
            dock.addView(col, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    fun renderPageDots(
        activity: Activity,
        pageDots: LinearLayout,
        config: KeelConfig,
        currentPage: Int,
        onSelectPage: (Int) -> Unit,
    ) {
        if (config.pageIndicatorStyle == "HIDDEN") {
            pageDots.visibility = View.GONE
            return
        }
        pageDots.visibility = View.VISIBLE
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val count = maxOf(1, config.effectivePages().size)
        val activeW = ((if (config.pageIndicatorStyle == "LINE") 24 else 16) * d).toInt()
        val inactiveW = (6 * d).toInt()
        val h = (6 * d).toInt()

        if (pageDots.childCount != count) {
            pageDots.removeAllViews()
            for (i in 0 until count) {
                val active = i == currentPage
                val v = View(activity).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = 6 * d
                        setColor(if (active) palette.accent else 0x55FFFFFF)
                    }
                    setOnClickListener {
                        HapticEngine.tabSwitch(this, config.hapticEnabled)
                        onSelectPage(i)
                    }
                }
                pageDots.addView(v, LinearLayout.LayoutParams(if (active) activeW else inactiveW, h).apply {
                    setMargins((4 * d).toInt(), 0, (4 * d).toInt(), 0)
                })
            }
            return
        }

        // Smoothly morph existing pills without rebuilding the strip.
        for (i in 0 until count) {
            val v = pageDots.getChildAt(i) ?: continue
            val active = i == currentPage
            (v.background as? GradientDrawable)?.setColor(if (active) palette.accent else 0x55FFFFFF)
            val lp = v.layoutParams as LinearLayout.LayoutParams
            val targetW = if (active) activeW else inactiveW
            if (lp.width != targetW) {
                if (config.reducedMotion) {
                    lp.width = targetW
                    v.layoutParams = lp
                } else {
                    ValueAnimator.ofInt(lp.width, targetW).apply {
                        duration = 220L
                        interpolator = SpringPhysics.SNAPPY
                        addUpdateListener { anim ->
                            lp.width = anim.animatedValue as Int
                            v.layoutParams = lp
                        }
                        start()
                    }
                }
            }
            v.animate().alpha(if (active) 1f else 0.72f).setDuration(if (config.reducedMotion) 0L else 180L).start()
        }
    }
}
