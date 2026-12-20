package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.healer.DockStyle
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.healer.PageIndicatorStyle
import dev.keel.launcher.core.healer.ThemeMode
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.settings.SettingsFormat
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import dev.keel.launcher.settings.SettingsDialogs

/**
 * KEEL NEXUS 4.0 Universal Long-Press Customization Studio.
 * Opens directly over the live home screen so every slider, theme, clock, dock,
 * and motion change previews in real time with safe Apply / Reset / Cancel rollback.
 */
class HomeCustomizationStudio(
    private val activity: Activity,
    private val host: FrameLayout,
    private val onPreview: (KeelConfig) -> Unit,
    private val onCommit: (KeelConfig) -> Unit,
    private val onEditMode: () -> Unit,
    private val onAddApp: () -> Unit,
    private val onAddFolder: () -> Unit,
    private val onAddWidget: () -> Unit,
    private val onOverview: () -> Unit,
) {
    private val tabs = listOf("Workspace", "Icons", "Dock", "Theme", "Clock", "Motion", "More")
    private var selectedTab = 0
    private var snapshot: KeelConfig? = null
    private var working: KeelConfig = KeelConfig()
    private var overlay: FrameLayout? = null
    private var sheet: LinearLayout? = null
    private var tabStrip: LinearLayout? = null
    private var body: LinearLayout? = null

    val isOpen: Boolean get() = overlay != null

    fun open(current: KeelConfig) {
        if (overlay != null) return
        snapshot = current
        working = current
        val d = activity.resources.displayMetrics.density
        val scrim = FrameLayout(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            setOnClickListener { cancel() }
        }
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            setPadding((14 * d).toInt(), (10 * d).toInt(), (14 * d).toInt(), (14 * d).toInt())
            elevation = 16f * d
        }
        val maxH = (activity.resources.displayMetrics.heightPixels * 0.56f).toInt().coerceAtLeast((320 * d).toInt())
        scrim.addView(card, FrameLayout.LayoutParams(-1, maxH, Gravity.BOTTOM).apply {
            leftMargin = (10 * d).toInt(); rightMargin = (10 * d).toInt(); bottomMargin = (14 * d).toInt()
        })
        host.addView(scrim, ViewGroup.LayoutParams(-1, -1))
        overlay = scrim
        sheet = card
        rebuild()

        if (!current.reducedMotion) {
            card.translationY = maxH.toFloat()
            card.alpha = 0f
            card.animate().translationY(0f).alpha(1f)
                .setDuration(SpringPhysics.scaledDuration(1.2f).coerceAtLeast(140L))
                .setInterpolator(SpringPhysics.SNAPPY).start()
        }
    }

    fun cancel() {
        val original = snapshot ?: return dismiss()
        onPreview(original)
        dismiss()
    }

    private fun applyAndClose() {
        onCommit(working)
        dismiss()
    }

    private fun resetToDefaults() {
        val prev = working
        update(KeelConfig(dock = prev.dock, pages = prev.pages, homePkgs = prev.homePkgs, homePositions = prev.homePositions, folders = prev.folders, widgets = prev.widgets, customLabels = prev.customLabels, hiddenPkgs = prev.hiddenPkgs, favoritePkgs = prev.favoritePkgs), true)
        Toast.makeText(activity, "Style reset (layout preserved)", Toast.LENGTH_SHORT).show()
    }

    private fun dismiss() {
        val scrim = overlay ?: return
        val card = sheet
        overlay = null; sheet = null; tabStrip = null; body = null; snapshot = null
        if (card != null && !working.reducedMotion) {
            card.animate().translationY(card.height.toFloat().coerceAtLeast(300f)).alpha(0f)
                .setDuration(SpringPhysics.scaledDuration(0.85f).coerceAtLeast(90L))
                .setInterpolator(SpringPhysics.DISMISS)
                .withEndAction { host.removeView(scrim) }.start()
        } else {
            host.removeView(scrim)
        }
    }

    private fun update(next: KeelConfig, refreshUi: Boolean = false) {
        working = next
        onPreview(next)
        if (refreshUi) rebuild()
    }

    private fun rebuild() {
        val card = sheet ?: return
        val p = ThemeEngine.resolve(activity, working)
        card.background = ThemeEngine.cardSurface(activity, p, 26f)
        card.removeAllViews()

        val header = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(TextView(activity).apply {
            text = "Customization Studio"
            setTextColor(p.text)
            textSize = 15.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(StudioControls.pillButton(activity, "Reset", ThemeEngine.withAlpha(Color.WHITE, 0x16), p.textDim) { resetToDefaults() },
            LinearLayout.LayoutParams(-2, -2).apply { marginEnd = StudioControls.dp(activity, 6) })
        header.addView(StudioControls.pillButton(activity, "Cancel", ThemeEngine.withAlpha(Color.WHITE, 0x16), p.text) { cancel() },
            LinearLayout.LayoutParams(-2, -2).apply { marginEnd = StudioControls.dp(activity, 6) })
        header.addView(StudioControls.pillButton(activity, "Apply", p.accent, p.onAccent) { applyAndClose() })
        card.addView(header, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = StudioControls.dp(activity, 10) })

        val strip = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
        tabs.forEachIndexed { idx, label ->
            val active = idx == selectedTab
            val chip = StudioControls.pillButton(
                activity, label,
                if (active) p.accent else ThemeEngine.withAlpha(Color.WHITE, 0x14),
                if (active) p.onAccent else p.textDim,
            ) { selectedTab = idx; rebuild() }
            strip.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = StudioControls.dp(activity, 6) })
        }
        tabStrip = strip
        card.addView(HorizontalScrollView(activity).apply { isHorizontalScrollBarEnabled = false; addView(strip) },
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = StudioControls.dp(activity, 10) })

        val content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        body = content
        when (selectedTab) {
            0 -> buildWorkspace(content, p)
            1 -> buildIcons(content, p)
            2 -> buildDock(content, p)
            3 -> buildTheme(content, p)
            4 -> buildClock(content, p)
            5 -> buildMotion(content, p)
            else -> buildMore(content, p)
        }
        card.addView(ScrollView(activity).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    private fun buildWorkspace(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Add app to page", "+", h) { dismiss(); onAddApp() }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "New folder", "+", h) { dismiss(); onAddFolder() }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Add widget", "+", h) { dismiss(); onAddWidget() }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Manage pages", "${working.effectivePages().size} pages", h) { dismiss(); onOverview() }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Columns", working.gridCols, 3, 7, "", h) { v -> update(working.copy(gridCols = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Rows", working.gridRows, 4, 7, "", h) { v -> update(working.copy(gridRows = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Home icon size", working.iconSizeDp, 24, 96, "dp", h) { v -> update(working.copy(iconSizeDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Icon spacing", working.homeIconPaddingDp, 0, 32, "dp", h) { v -> update(working.copy(homeIconPaddingDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Side margins", working.homeMarginDp, 0, 48, "dp", h) { v -> update(working.copy(homeMarginDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "App labels", null, working.showLabels, h) { on -> update(working.copy(showLabels = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Label size", working.labelSizeSp, 9, 16, "sp", h) { v -> update(working.copy(labelSizeSp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Page indicator", SettingsFormat.title(working.pageIndicatorStyle), h) {
            val vals = PageIndicatorStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(activity, "Indicator style", vals.map(SettingsFormat::title).toTypedArray()) { i -> update(working.copy(pageIndicatorStyle = vals[i]), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Infinite page scroll", "Wrap last page to first", working.infiniteScroll, h) { on -> update(working.copy(infiniteScroll = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Lock workspace", "Prevent accidental drags", working.workspaceLocked, h) { on -> update(working.copy(workspaceLocked = on), true) }, activity)
    }

    private fun buildIcons(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Icon shape", SettingsFormat.title(working.iconShape), h) {
            val vals = IconShape.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(activity, "Icon shape", vals.map(SettingsFormat::title).toTypedArray()) { i -> update(working.copy(iconShape = vals[i]), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Icon pack", working.iconPackPkg.ifEmpty { "Default" }, h) {
            SettingsDialogs.pickIconPack(activity) { pkg -> IconPackEngine.clearCache(); update(working.copy(iconPackPkg = pkg), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Monochrome icons", "Grayscale tint", working.monochromeIcons, h) { on ->
            update(working.copy(monochromeIcons = on, themedIcons = if (on) false else working.themedIcons), true)
        }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Themed icons", "Accent color tint", working.themedIcons, h) { on ->
            update(working.copy(themedIcons = on, monochromeIcons = if (on) false else working.monochromeIcons), true)
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Refresh icon cache", "Reload all icons", h) {
            IconPackEngine.clearCache(); onPreview(working); Toast.makeText(activity, "Icon cache refreshed", Toast.LENGTH_SHORT).show()
        }, activity)
    }

    private fun buildDock(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Show dock", null, working.dockEnabled, h) { on -> update(working.copy(dockEnabled = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Edge-to-edge dock", null, working.dockEdgeToEdge, h) { on -> update(working.copy(dockEdgeToEdge = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Dock background", null, working.showDockBg, h) { on -> update(working.copy(showDockBg = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Dock style", SettingsFormat.title(working.dockStyle), h) {
            val vals = DockStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(activity, "Dock style", vals.map(SettingsFormat::title).toTypedArray()) { i -> update(working.copy(dockStyle = vals[i]), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Dock height", working.dockHeightDp, 44, 140, "dp", h) { v -> update(working.copy(dockHeightDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Dock side margin", working.dockMarginDp, 0, 64, "dp", h) { v -> update(working.copy(dockMarginDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Dock padding", working.dockPaddingDp, 0, 40, "dp", h) { v -> update(working.copy(dockPaddingDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Corner radius", working.dockRadiusDp, 0, 64, "dp", h) { v -> update(working.copy(dockRadiusDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Dock slots", working.dockCols, 2, KeelConfig.MAX_DOCK, "", h) { v -> update(working.copy(dockCols = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Dock icon size", working.dockIconSizeDp, 24, 96, "dp", h) { v -> update(working.copy(dockIconSizeDp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Dock labels", null, working.dockShowLabels, h) { on -> update(working.copy(dockShowLabels = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Dock swipe up", SettingsFormat.title(working.dockSwipeUpAction), h) {
            SettingsDialogs.pickGesture(activity, "Dock swipe up action") { act -> update(working.copy(dockSwipeUpAction = act), true) }
        }, activity)
    }

    private fun buildTheme(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Theme mode", SettingsFormat.title(working.themeMode), h) {
            val vals = ThemeMode.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(activity, "Choose theme", vals.map(SettingsFormat::title).toTypedArray()) { i -> update(working.copy(themeMode = vals[i]), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Accent color", SettingsDialogs.accentLabel(working.accentHex), h) {
            SettingsDialogs.pickAccent(activity, working.accentHex) { hex -> update(working.copy(accentHex = hex), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Surface opacity", working.themeSurfaceOpacity, 35, 100, "%", h) { v -> update(working.copy(themeSurfaceOpacity = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Wallpaper blur (drawer)", working.blurAmount, 0, 32, "px", h) { v -> update(working.copy(blurAmount = v)) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Wallpaper scrim", "Off keeps wallpaper clear", working.wallpaperScrimEnabled, h) { on -> update(working.copy(wallpaperScrimEnabled = on), true) }, activity)
        if (working.wallpaperScrimEnabled) {
            StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Scrim opacity", working.wallpaperScrimOpacity, 0, 85, "%", h) { v -> update(working.copy(wallpaperScrimOpacity = v)) }, activity)
        }
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "High contrast", "Stronger borders & text", working.highContrast, h) { on -> update(working.copy(highContrast = on), true) }, activity)
    }

    private fun buildClock(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Show clock", null, working.showClock, h) { on -> update(working.copy(showClock = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Show date (At a Glance)", null, working.showAtAGlance && working.showDate, h) { on -> update(working.copy(showAtAGlance = on, showDate = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Clock size", working.clockSizeSp, 36, 80, "sp", h) { v -> update(working.copy(clockSizeSp = v)) }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Clock alignment", SettingsFormat.title(working.clockAlign), h) {
            val vals = arrayOf("START", "CENTER", "END")
            SettingsDialogs.pickOne(activity, "Alignment", arrayOf("Left", "Center", "Right")) { i -> update(working.copy(clockAlign = vals[i]), true) }
        }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Status chip under date", "Optional Shizuku pill", working.showGlanceStatusChip, h) { on -> update(working.copy(showGlanceStatusChip = on), true) }, activity)
    }

    private fun buildMotion(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Animation duration", working.animDurationMs, 0, 400, "ms", h) { v -> update(working.copy(animDurationMs = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Spring intensity", working.motionIntensity, 50, 150, "%", h) { v -> update(working.copy(motionIntensity = v)) }, activity)
        StudioControls.addRow(out, StudioControls.sliderRow(activity, p, "Spring damping", working.springDamping, 40, 100, "%", h) { v -> update(working.copy(springDamping = v)) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Reduced motion", "Disable springs & blur", working.reducedMotion, h) { on -> update(working.copy(reducedMotion = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.toggleRow(activity, p, "Haptic feedback", null, working.hapticEnabled, h) { on -> update(working.copy(hapticEnabled = on), true) }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Preview spring bounce", "Tap", h) {
            sheet?.let { SpringPhysics.tapPop(it, working.reducedMotion) {} }
        }, activity)
    }

    private fun buildMore(out: LinearLayout, p: dev.keel.launcher.core.theme.KeelPalette) {
        val h = working.hapticEnabled
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Enter edit toolbar", "Quick add/lock bar", h) { dismiss(); onEditMode() }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "All Keel settings", "Gestures, backup & more", h) {
            onCommit(working); dismiss(); activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Health & diagnostics", "Permissions & recovery", h) {
            onCommit(working); dismiss(); activity.startActivity(Intent(activity, HealthActivity::class.java))
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "OEM troubleshooting", "HyperOS & Shizuku", h) {
            onCommit(working); dismiss(); activity.startActivity(Intent(activity, TroubleshootActivity::class.java))
        }, activity)
        StudioControls.addRow(out, StudioControls.actionRow(activity, p, "Change wallpaper", "System picker", h) {
            try { activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper")) } catch (_: Exception) { }
        }, activity)
    }
}
