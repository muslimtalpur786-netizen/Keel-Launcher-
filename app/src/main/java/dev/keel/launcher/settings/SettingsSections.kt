package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.healer.DockStyle
import dev.keel.launcher.core.healer.DrawerAnim
import dev.keel.launcher.core.healer.DrawerSort
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.healer.PageIndicatorStyle
import dev.keel.launcher.core.healer.ThemeMode
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.search.SearchProviders
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.update.UpdateChecker
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity

interface SettingsRenderer {
    fun section(title: String)
    fun toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit)
    fun action(title: String, subtitle: String, onClick: () -> Unit)
}

/** Populates all 16 searchable Keel settings sections backed by real persistent KeelConfig & Android APIs. */
object SettingsSections {
    fun build(
        a: Activity,
        ui: SettingsRenderer,
        c: KeelConfig,
        profile: DeviceProfile,
        version: String,
        save: (KeelConfig) -> Unit,
        onSaveBackupFile: () -> Unit,
        onOpenBackupFile: () -> Unit,
        show: (String, String) -> Boolean,
    ) {
        val diag = NavigationDiagnostics.inspect(a, profile)

        // 1. Appearance & Theme Engine
        ui.section("Appearance & Themes")
        if (show("Theme mode", c.themeMode)) ui.action("Theme: ${c.themeMode}", "AMOLED, Material You, Glass, Monochrome, Pixel") {
            val vals = ThemeMode.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Choose theme", vals) { i -> save(c.copy(themeMode = vals[i])) }
        }
        if (show("Accent color", c.accentHex)) ui.action("Accent color: ${c.accentHex}", "Highlight color for badges, tabs & dots") {
            SettingsDialogs.pickAccent(a, c.accentHex) { save(c.copy(accentHex = it)) }
        }
        if (show("High contrast accessibility", "borders")) ui.toggle("High contrast borders & text", c.highContrast) { save(c.copy(highContrast = it)) }
        if (show("Text size scale", "${c.textScale}")) ui.action("Text scale: ${c.textScale}%", "Accessibility scaling for app labels") {
            val opts = arrayOf("90%", "100%", "112%", "125%"); val vs = intArrayOf(90, 100, 112, 125)
            SettingsDialogs.pickOne(a, "Text size", opts) { i -> save(c.copy(textScale = vs[i])) }
        }

        // 2. Home Screen
        ui.section("Home Screen & Presets")
        if (show("Layout presets", "pixel amoled glass")) ui.action("Apply layout preset", "Pixel Clean, Minimal AMOLED, Power 5×6, Glass") { SettingsDialogs.pickPreset(a, c, save) }
        if (show("Grid columns", "${c.gridCols}")) ui.action("Home grid: ${c.gridCols} × ${c.gridRows}", "Customize columns (4–6) & rows (4–6)") {
            val opts = arrayOf("4 × 5", "4 × 6", "5 × 5", "5 × 6", "6 × 6")
            val pairs = arrayOf(4 to 5, 4 to 6, 5 to 5, 5 to 6, 6 to 6)
            SettingsDialogs.pickOne(a, "Home grid", opts) { i -> save(c.copy(gridCols = pairs[i].first, gridRows = pairs[i].second)) }
        }
        if (show("Icon size", "${c.iconSizeDp}")) ui.action("Icon size: ${c.iconSizeDp}dp", "Global workspace & drawer icon size") {
            val opts = arrayOf("42dp", "48dp", "52dp", "58dp", "64dp"); val vs = intArrayOf(42, 48, 52, 58, 64)
            SettingsDialogs.pickOne(a, "Icon size", opts) { i -> save(c.copy(iconSizeDp = vs[i])) }
        }
        if (show("Workspace margins", "${c.homeMarginDp}")) ui.action("Side margin: ${c.homeMarginDp}dp", "Horizontal spacing on home pages") {
            val opts = arrayOf("6dp (tight)", "12dp (balanced)", "18dp (relaxed)", "24dp (wide)"); val vs = intArrayOf(6, 12, 18, 24)
            SettingsDialogs.pickOne(a, "Workspace margins", opts) { i -> save(c.copy(homeMarginDp = vs[i])) }
        }
        if (show("Page indicator", c.pageIndicatorStyle)) ui.action("Page indicator: ${c.pageIndicatorStyle}", "DOTS, LINE or HIDDEN") {
            val vals = PageIndicatorStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Indicator style", vals) { i -> save(c.copy(pageIndicatorStyle = vals[i])) }
        }
        if (show("At a Glance header", "date")) ui.toggle("Show At a Glance header", c.showAtAGlance) { save(c.copy(showAtAGlance = it)) }
        if (show("Home clock", "time")) ui.toggle("Show large home clock", c.showClock) { save(c.copy(showClock = it)) }
        if (show("Show app labels", "names")) ui.toggle("Show app labels", c.showLabels) { save(c.copy(showLabels = it)) }
        if (show("Lock workspace", "prevent edits")) ui.toggle("Lock workspace layout", c.workspaceLocked) { save(c.copy(workspaceLocked = it)) }

        // 3. App Drawer
        ui.section("App Drawer")
        if (show("Drawer columns", "${c.drawerCols}")) ui.action("Drawer columns: ${c.drawerCols}", "4, 5 or 6 apps per row") {
            val opts = arrayOf("4 columns", "5 columns", "6 columns"); val vs = intArrayOf(4, 5, 6)
            SettingsDialogs.pickOne(a, "Drawer columns", opts) { i -> save(c.copy(drawerCols = vs[i])) }
        }
        if (show("Drawer sorting", c.drawerSort)) ui.action("Sort order: ${c.drawerSort}", "Alphabetical, Recently Installed, or Recently Used") {
            val vals = DrawerSort.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Sort apps", vals) { i -> save(c.copy(drawerSort = vals[i])) }
        }
        if (show("Drawer transparency", "${c.drawerAlpha}")) ui.action("Background opacity: ${c.drawerAlpha}%", "Adjust drawer backdrop opacity") {
            val opts = arrayOf("75% (translucent)", "88% (frosted)", "96% (solid)", "100% (opaque)"); val vs = intArrayOf(75, 88, 96, 100)
            SettingsDialogs.pickOne(a, "Drawer opacity", opts) { i -> save(c.copy(drawerAlpha = vs[i])) }
        }
        if (show("Blur effect", "${c.blurAmount}")) ui.action("Background blur: ${c.blurAmount}px", "Real RenderEffect blur on Android 12+") {
            val opts = arrayOf("Off (0px)", "Subtle (10px)", "Medium (18px)", "Strong (28px)"); val vs = intArrayOf(0, 10, 18, 28)
            SettingsDialogs.pickOne(a, "Blur radius", opts) { i -> save(c.copy(blurAmount = vs[i])) }
        }
        if (show("Drawer animation", c.drawerAnim)) ui.action("Drawer animation: ${c.drawerAnim}", "SLIDE, FADE or SCALE") {
            val vals = DrawerAnim.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Animation", vals) { i -> save(c.copy(drawerAnim = vals[i])) }
        }
        if (show("Drawer categories", "tabs")) ui.toggle("Show category tabs", c.showDrawerCategories) { save(c.copy(showDrawerCategories = it)) }
        if (show("Drawer scrollbar", "scroll indicator")) ui.toggle("Show scroll indicator", c.drawerScrollBar) { save(c.copy(drawerScrollBar = it)) }

        // 4. Icons & Icon Packs
        ui.section("Icons & Icon Packs")
        if (show("Icon shape", c.iconShape)) ui.action("Icon shape: ${c.iconShape}", "SQUIRCLE, CIRCLE, ROUNDED, TEARDROP, SQUARE") {
            val vals = IconShape.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Icon shape", vals) { i -> save(c.copy(iconShape = vals[i])) }
        }
        if (show("Icon pack", c.iconPackPkg)) ui.action("Icon pack: ${c.iconPackPkg.ifEmpty { "System default" }}", "Load ADW / Nova / Go icon packs") {
            SettingsDialogs.pickIconPack(a) { save(c.copy(iconPackPkg = it)) }
        }
        if (show("Monochrome icons", "grayscale")) ui.toggle("Monochrome icons", c.monochromeIcons) { save(c.copy(monochromeIcons = it, themedIcons = if (it) false else c.themedIcons)) }
        if (show("Themed icons", "tint accent")) ui.toggle("Accent-themed icons", c.themedIcons) { save(c.copy(themedIcons = it, monochromeIcons = if (it) false else c.monochromeIcons)) }
        if (show("Clear icon cache", "refresh")) ui.action("Clear icon cache", "Reloads custom images & icon pack drawables") {
            IconPackEngine.clearCache(); Toast.makeText(a, "Icon cache cleared", Toast.LENGTH_SHORT).show()
        }

        // 5. Dock
        ui.section("Dock")
        if (show("Enable dock", "bottom bar")) ui.toggle("Show dock bar", c.dockEnabled) { save(c.copy(dockEnabled = it)) }
        if (show("Dock style", c.dockStyle)) ui.action("Dock style: ${c.dockStyle}", "FROSTED, TRANSPARENT, AMOLED, SOLID") {
            val vals = DockStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Dock style", vals) { i -> save(c.copy(dockStyle = vals[i])) }
        }
        if (show("Dock height", "${c.dockHeightDp}")) ui.action("Dock height: ${c.dockHeightDp}dp", "Corner radius ${c.dockRadiusDp}dp · ${c.dockCols} cols") {
            val opts = arrayOf("Compact (62dp)", "Default (74dp)", "Roomy (88dp)"); val vs = intArrayOf(62, 74, 88)
            SettingsDialogs.pickOne(a, "Dock height", opts) { i -> save(c.copy(dockHeightDp = vs[i])) }
        }
        if (show("Dock corner radius", "${c.dockRadiusDp}")) ui.action("Dock corner radius: ${c.dockRadiusDp}dp", "0dp sharp to 36dp pill") {
            val opts = arrayOf("Sharp (0dp)", "Soft (14dp)", "Pill (26dp)", "Full (36dp)"); val vs = intArrayOf(0, 14, 26, 36)
            SettingsDialogs.pickOne(a, "Dock radius", opts) { i -> save(c.copy(dockRadiusDp = vs[i])) }
        }
        if (show("Dock columns", "${c.dockCols}")) ui.action("Dock icon slots: ${c.dockCols}", "Up to 6 pinned apps") {
            val opts = arrayOf("4 apps", "5 apps", "6 apps"); val vs = intArrayOf(4, 5, 6)
            SettingsDialogs.pickOne(a, "Dock columns", opts) { i -> save(c.copy(dockCols = vs[i])) }
        }

        // 6. Search Engine
        ui.section("Search")
        if (show("Search bar placement", c.searchPlacement)) ui.action("Search bar: ${c.searchPlacement}", "BELOW_DOCK, ABOVE_DOCK, HIDDEN") {
            val vals = arrayOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN")
            SettingsDialogs.pickOne(a, "Search placement", vals) { i -> save(c.copy(searchPlacement = vals[i])) }
        }
        if (show("Search provider", c.searchProvider)) ui.action("Web search: ${SearchProviders.label(c.searchProvider)}", "Google, DuckDuckGo, Brave, Startpage") {
            val vals = SearchProviders.PROVIDERS.toTypedArray()
            SettingsDialogs.pickOne(a, "Search provider", vals) { i -> save(c.copy(searchProvider = vals[i])) }
        }
        if (show("Search suggestions history", "recent")) ui.toggle("Show suggestions & history", c.searchSuggestions) { save(c.copy(searchSuggestions = it)) }
        if (show("Clear search history", "privacy")) ui.action("Clear search history (${c.searchHistory.size})", "Wipes saved local queries") {
            save(c.copy(searchHistory = emptyList())); Toast.makeText(a, "History cleared", Toast.LENGTH_SHORT).show()
        }

        // 7. Gestures & Navigation
        ui.section("Gestures & Navigation")
        if (show("Navigation status", diag.statusLabel)) ui.action("Nav compatibility: ${diag.statusLabel}", diag.detail) {
            Toast.makeText(a, diag.recommendation, Toast.LENGTH_LONG).show()
        }
        if (show("Swipe up gesture", c.swipeUpAction)) ui.action("Swipe up: ${c.swipeUpAction}", "Tap to remap action") { SettingsDialogs.pickGesture(a, "Swipe up action") { save(c.copy(swipeUpAction = it)) } }
        if (show("Swipe down gesture", c.swipeDownAction)) ui.action("Swipe down: ${c.swipeDownAction}", "Tap to remap action") { SettingsDialogs.pickGesture(a, "Swipe down action") { save(c.copy(swipeDownAction = it)) } }
        if (show("Double tap gesture", c.doubleTapAction)) ui.action("Double tap: ${c.doubleTapAction}", "Tap to remap action") { SettingsDialogs.pickGesture(a, "Double tap action") { save(c.copy(doubleTapAction = it)) } }
        if (show("Two-finger swipe", c.twoFingerSwipeAction)) ui.action("Two-finger swipe: ${c.twoFingerSwipeAction}", "Tap to remap action") { SettingsDialogs.pickGesture(a, "Two-finger swipe action") { save(c.copy(twoFingerSwipeAction = it)) } }
        if (show("Pinch in gesture", c.pinchInAction)) ui.action("Pinch inward: ${c.pinchInAction}", "Tap to remap action") { SettingsDialogs.pickGesture(a, "Pinch in action") { save(c.copy(pinchInAction = it)) } }

        // 8. Animations & Haptics
        ui.section("Animations & Haptics")
        if (show("Animation duration", "${c.animDurationMs}")) ui.action("Animation speed: ${c.animDurationMs}ms", "0ms instant to 320ms smooth") {
            val opts = arrayOf("Instant (0ms)", "Snappy (120ms)", "Balanced (180ms)", "Smooth (280ms)"); val vs = intArrayOf(0, 120, 180, 280)
            SettingsDialogs.pickOne(a, "Duration", opts) { i -> save(c.copy(animDurationMs = vs[i])) }
        }
        if (show("Reduced motion accessibility", "disable")) ui.toggle("Reduced motion", c.reducedMotion) { save(c.copy(reducedMotion = it)) }
        if (show("Haptic feedback", "vibration")) ui.toggle("Haptic feedback on gestures", c.hapticEnabled) { save(c.copy(hapticEnabled = it)) }

        // 9. Notification Badges
        ui.section("Notification Badges")
        if (show("Show badges", "dots")) ui.toggle("Show unread badges", c.showBadges) { save(c.copy(showBadges = it)) }
        if (show("Badge style", c.badgeStyle)) ui.action("Badge style: ${c.badgeStyle}", "COUNT numbers or simple DOT") {
            val vals = arrayOf("COUNT", "DOT")
            SettingsDialogs.pickOne(a, "Badge style", vals) { i -> save(c.copy(badgeStyle = vals[i])) }
        }
        if (show("Badge position", c.badgePosition)) ui.action("Badge position: ${c.badgePosition}", "TOP_RIGHT, TOP_LEFT, BOTTOM_RIGHT") {
            val vals = arrayOf("TOP_RIGHT", "TOP_LEFT", "BOTTOM_RIGHT")
            SettingsDialogs.pickOne(a, "Position", vals) { i -> save(c.copy(badgePosition = vals[i])) }
        }
        if (show("Notification access permission", "listener")) ui.action("Manage notification access", "Required by Android for real unread counts") {
            try { a.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) { }
        }

        // 10. Backup, Privacy, Updates & Diagnostics
        ui.section("Backup, Privacy & Updates")
        if (show("Save backup file", "export json")) ui.action("Save backup JSON file", "Exports complete v3 launcher config locally") { onSaveBackupFile() }
        if (show("Import backup file", "restore preview")) ui.action("Restore backup JSON file", "Validates & previews before restoring") { onOpenBackupFile() }
        if (show("Clipboard backup", "copy paste")) ui.action("Copy / paste backup JSON", "Quick clipboard export") { SettingsDialogs.copyBackup(a, c, version) }
        if (show("Paste backup", "import clipboard")) ui.action("Import from pasted JSON", "Validates schema & shows preview") { SettingsDialogs.showImportWithPreview(a, null, save) }
        val repo = UpdateChecker.getSavedRepo(a)
        if (show("GitHub repo updates", repo)) ui.action("GitHub repo: ${repo.ifEmpty { "Tap to set" }}", "Opt-in single-repo Latest APK checker") {
            SettingsDialogs.showRepoDialog(a) { save(c) }
        }
        if (show("Check for updates", "apk release")) ui.action("Check for updates now", "Offline unless you tap this button") {
            SettingsDialogs.runUpdateCheck(a, version) { SettingsDialogs.showRepoDialog(a) { save(c) } }
        }
        ui.section("Diagnostics, Developer & About")
        if (show("Health setup", "wizard")) ui.action("Open Keel health & help", "Shizuku: ${ShizukuBridge.status()} · Default home & battery") { a.startActivity(Intent(a, HealthActivity::class.java)) }
        if (show("OEM troubleshoot", "hyperos")) ui.action("Open OEM troubleshooting", "Honest restrictions & reversible fixes") { a.startActivity(Intent(a, TroubleshootActivity::class.java)) }
        if (show("Developer overlay", "debug")) ui.toggle("Show developer status overlay", c.devOverlay) { save(c.copy(devOverlay = it)) }
        if (show("Reset defaults", "wipe")) ui.action("Reset layout to defaults", "Restores clean default Keel configuration") { save(KeelConfig()); Toast.makeText(a, "Reset complete", Toast.LENGTH_SHORT).show() }
        ui.action("Keel Launcher $version", "${profile.manufacturer} ${profile.model} · Android ${profile.release} (API ${profile.sdk}) · Offline-first, zero ads") {}
    }
}
