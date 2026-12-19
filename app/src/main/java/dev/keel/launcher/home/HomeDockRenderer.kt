package dev.keel.launcher.home

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.ui.IconShapeMask

/** Renders unified frosted glass dock, matching search pills, and smooth page indicators. */
object HomeDockRenderer {
    fun styleSearchBar(activity: Activity, view: View, config: KeelConfig) {
        val palette = ThemeEngine.resolve(activity, config)
        val radius = config.dockRadiusDp.coerceIn(14, 32).toFloat()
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
        onSave: (KeelConfig) -> Unit,
    ) {
        dock.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        dock.visibility = if (config.dockEnabled) View.VISIBLE else View.GONE
        dock.layoutParams = dock.layoutParams.apply { height = (config.dockHeightDp.coerceIn(58, 108) * d).toInt() }
        val p = (config.dockPaddingDp.coerceIn(4, 20) * d).toInt()
        dock.setPadding(p, p / 2, p, p / 2)
        dock.background = if (config.showDockBg) ThemeEngine.dockBackground(activity, config, palette) else null
        dock.elevation = if (config.showDockBg && config.dockStyle != "TRANSPARENT") 6f * d else 0f

        val byPkg = allApps.associateBy { it.pkg }
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val sz = (config.dockIconSizeDp.coerceIn(34, 60) * d).toInt()
        config.dock.filter { it !in config.hiddenPkgs }.take(config.dockCols).mapNotNull { byPkg[it] }.forEach { app ->
            val icon = ImageView(activity).apply {
                setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                IconShapeMask.apply(this, shape)
                IconPackEngine.applyTreatment(this, config.monochromeIcons, config.themedIcons, palette.accent)
            }
            val col = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setOnClickListener {
                    SpringPhysics.hapticClick(this, config.hapticEnabled)
                    SpringPhysics.tapPop(icon, config.reducedMotion) { onLaunch(app) }
                }
                setOnLongClickListener {
                    SpringPhysics.hapticLong(this, config.hapticEnabled)
                    AppCustomizeDialog.show(activity, app, config, currentPage, onPickIcon, onSave)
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
                    SpringPhysics.hapticClick(this, config.hapticEnabled)
                    onSelectPage(i)
                }
            }
            val w = if (config.pageIndicatorStyle == "LINE" && active) (22 * d).toInt() else ((if (active) 10 else 6) * d).toInt()
            val h = (6 * d).toInt()
            pageDots.addView(v, LinearLayout.LayoutParams(w, h).apply { setMargins((4 * d).toInt(), 0, (4 * d).toInt(), 0) })
        }
    }
}
