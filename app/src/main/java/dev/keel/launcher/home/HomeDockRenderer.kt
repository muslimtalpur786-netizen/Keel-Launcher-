package dev.keel.launcher.home

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.ui.IconShapeMask

/**
 * Renders the unlocked Liquid Glass dock (drag any app in or out, pill vs. edge-to-edge, hide completely),
 * matching search pills, and spring-animated page indicators.
 */
object HomeDockRenderer {
    fun styleSearchBar(activity: Activity, view: View, config: KeelConfig) {
        val palette = ThemeEngine.resolve(activity, config)
        val radius = config.dockRadiusDp.coerceIn(0, 36).toFloat()
        view.background = ThemeEngine.glassPillBackground(activity, config, palette, radius)
        view.elevation = 6f * activity.resources.displayMetrics.density
    }

    fun renderDock(
        activity: Activity,
        dock: LinearLayout,
        allApps: List<AppEntry>,
        config: KeelConfig,
        currentPage: Int,
        onLaunch: (AppEntry) -> Unit,
        onPickIcon: (String) -> Unit,
        onCustomizeApp: (AppEntry, Int) -> Unit,
        onSave: (KeelConfig) -> Unit,
    ) {
        dock.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        dock.visibility = if (config.dockEnabled) View.VISIBLE else View.GONE
        val lp = dock.layoutParams as? ViewGroup.MarginLayoutParams
        if (lp != null) {
            lp.height = (config.dockHeightDp.coerceIn(58, 108) * d).toInt()
            val side = if (config.dockEdgeToEdge) 0 else 0
            lp.marginStart = side
            lp.marginEnd = side
            dock.layoutParams = lp
        }
        val p = (config.dockPaddingDp.coerceIn(2, 24) * d).toInt()
        dock.setPadding(p, p / 2, p, p / 2)
        dock.background = if (config.showDockBg) ThemeEngine.dockBackground(activity, config, palette) else null
        dock.elevation = if (config.showDockBg && config.dockStyle != "TRANSPARENT") 8f * d else 0f

        // Accept apps dragged straight into the dock from Home or App Drawer.
        dock.setOnDragListener { _, ev ->
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> {
                    HapticEngine.tabSwitch(dock, config.hapticEnabled)
                    dock.background = ThemeEngine.glassSurface(
                        ctx = activity,
                        palette = palette,
                        radiusDp = config.dockRadiusDp.coerceIn(0, 36).toFloat(),
                        tintRgb = palette.accent and 0xFFFFFF,
                        fillAlpha = 0x55,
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
                    HapticEngine.gridSnap(dock, config.hapticEnabled)
                    true
                }
                else -> false
            }
        }

        val byPkg = allApps.associateBy { it.pkg }
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val sz = (config.dockIconSizeDp.coerceIn(32, 62) * d).toInt()
        val pinned = config.dock.filter { it !in config.hiddenPkgs }.take(config.dockCols).mapNotNull { byPkg[it] }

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
                    SpringPhysics.tapPop(icon, config.reducedMotion) { onLaunch(app) }
                }
                setOnLongClickListener { v ->
                    HapticEngine.longPress(v, config.hapticEnabled)
                    if (config.workspaceLocked) {
                        QuickActionBubble.show(activity, v, app, config, currentPage, true, onPickIcon, onCustomizeApp, onSave)
                    } else {
                        HomeDragHelper.startAppDrag(v, icon, app.pkg, HomeDragHelper.SRC_DOCK) {
                            QuickActionBubble.show(activity, v, app, config, currentPage, true, onPickIcon, onCustomizeApp, onSave)
                        }
                    }
                    true
                }
            }
            col.addView(icon, LinearLayout.LayoutParams(sz, sz))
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
        pageDots.removeAllViews()
        if (config.pageIndicatorStyle == "HIDDEN") {
            pageDots.visibility = View.GONE
            return
        }
        pageDots.visibility = View.VISIBLE
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        for (i in 0 until maxOf(1, config.effectivePages().size)) {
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
            val w = if (config.pageIndicatorStyle == "LINE" && active) (22 * d).toInt() else ((if (active) 10 else 6) * d).toInt()
            val h = (6 * d).toInt()
            pageDots.addView(v, LinearLayout.LayoutParams(w, h).apply { setMargins((4 * d).toInt(), 0, (4 * d).toInt(), 0) })
        }
    }
}
