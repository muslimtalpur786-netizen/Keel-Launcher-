package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import dev.keel.launcher.R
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
import dev.keel.launcher.core.settings.SettingsFormat
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.core.update.UpdateChecker
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity

interface SettingsRenderer {
    fun section(title: String)
    fun toggle(iconRes: Int, title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit)
    fun action(iconRes: Int, title: String, subtitle: String, showChevron: Boolean = true, onClick: () -> Unit)
}

/** Populates all grouped Material 3 Keel settings sections with human-readable Title Case values & vector icons. */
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
        val t = SettingsFormat::title

        // 1. Appearance & Themes
        ui.section("Appearance & themes")
        if (show("Theme mode", t(c.themeMode))) ui.action(R.drawable.ic_palette, "Theme", t(c.themeMode)) {
            val vals = ThemeMode.entries.map { it.name }.toTypedArray()
            val labels = vals.map(t).toTypedArray()
            SettingsDialogs.pickOne(a, "Choose theme", labels) { i -> save(c.copy(themeMode = vals[i])) }
        }
        if (show("Accent color", c.accentHex)) ui.action(R.drawable.ic_sparkle, "Accent color", SettingsDialogs.accentLabel(c.accentHex)) {
            SettingsDialogs.pickAccent(a, c.accentHex) { save(c.copy(accentHex = it)) }
        }
        if (show("High contrast accessibility", "borders")) ui.toggle(R.drawable.ic_tune, "High contrast", "Stronger borders and brighter secondary text", c.highContrast) { save(c.copy(highContrast = it)) }
        if (show("Text size scale", "${c.textScale}")) ui.action(R.drawable.ic_tune, "Text scale", "${c.textScale}%") {
            val opts = arrayOf("90%", "100%", "112%", "125%"); val vs = intArrayOf(90, 100, 112, 125)
            SettingsDialogs.pickOne(a, "Text size", opts) { i -> save(c.copy(textScale = vs[i])) }
        }

        // 2. Home Screen
        ui.section("Home screen")
        if (show("Layout presets", "pixel amoled glass")) ui.action(R.drawable.ic_sparkle, "Layout preset", "Pixel Clean, Minimal AMOLED, Power 5×6, Glass") { SettingsDialogs.pickPreset(a, c, save) }
        if (show("Grid columns", "${c.gridCols}")) ui.action(R.drawable.ic_grid, "Home grid", "${c.gridCols} × ${c.gridRows}") {
            val opts = arrayOf("4 × 5", "4 × 6", "5 × 5", "5 × 6", "6 × 6")
            val pairs = arrayOf(4 to 5, 4 to 6, 5 to 5, 5 to 6, 6 to 6)
            SettingsDialogs.pickOne(a, "Home grid", opts) { i -> save(c.copy(gridCols = pairs[i].first, gridRows = pairs[i].second)) }
        }
        if (show("Icon size", "${c.iconSizeDp}")) ui.action(R.drawable.ic_home, "Icon size", "${c.iconSizeDp}dp") {
            val opts = arrayOf("42dp", "48dp", "52dp", "58dp", "64dp"); val vs = intArrayOf(42, 48, 52, 58, 64)
            SettingsDialogs.pickOne(a, "Icon size", opts) { i -> save(c.copy(iconSizeDp = vs[i])) }
        }
        if (show("Workspace margins", "${c.homeMarginDp}")) ui.action(R.drawable.ic_tune, "Side margin", "${c.homeMarginDp}dp") {
            val opts = arrayOf("Tight (6dp)", "Balanced (12dp)", "Relaxed (18dp)", "Wide (24dp)"); val vs = intArrayOf(6, 12, 18, 24)
            SettingsDialogs.pickOne(a, "Workspace margins", opts) { i -> save(c.copy(homeMarginDp = vs[i])) }
        }
        if (show("Page indicator", t(c.pageIndicatorStyle))) ui.action(R.drawable.ic_tune, "Page indicator", t(c.pageIndicatorStyle)) {
            val vals = PageIndicatorStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Indicator style", vals.map(t).toTypedArray()) { i -> save(c.copy(pageIndicatorStyle = vals[i])) }
        }
        if (show("At a Glance header", "date")) ui.toggle(R.drawable.ic_home, "At a Glance header", "Date and subtle Shizuku status chip", c.showAtAGlance) { save(c.copy(showAtAGlance = it)) }
        if (show("Home clock", "time")) ui.toggle(R.drawable.ic_home, "Large home clock", null, c.showClock) { save(c.copy(showClock = it)) }
        if (show("Show app labels", "names")) ui.toggle(R.drawable.ic_home, "App labels", null, c.showLabels) { save(c.copy(showLabels = it)) }
        if (show("Lock workspace", "prevent edits")) ui.toggle(R.drawable.ic_shield, "Lock workspace", "Prevent accidental moves and edits", c.workspaceLocked) { save(c.copy(workspaceLocked = it)) }

        // 3. App Drawer
        ui.section("App drawer")
        if (show("Drawer columns", "${c.drawerCols}")) ui.action(R.drawable.ic_grid, "Drawer columns", "${c.drawerCols} apps per row") {
            val opts = arrayOf("4 columns", "5 columns", "6 columns"); val vs = intArrayOf(4, 5, 6)
            SettingsDialogs.pickOne(a, "Drawer columns", opts) { i -> save(c.copy(drawerCols = vs[i])) }
        }
        if (show("Drawer sorting", t(c.drawerSort))) ui.action(R.drawable.ic_tune, "Sort order", t(c.drawerSort)) {
            val vals = arrayOf(DrawerSort.ALPHA.name, DrawerSort.RECENT_INSTALL.name, DrawerSort.RECENT_USED.name)
            SettingsDialogs.pickOne(a, "Sort apps", vals.map(t).toTypedArray()) { i -> save(c.copy(drawerSort = vals[i])) }
        }
        if (show("Drawer transparency", "${c.drawerAlpha}")) ui.action(R.drawable.ic_palette, "Background opacity", "${c.drawerAlpha}%") {
            val opts = arrayOf("Translucent (75%)", "Frosted (88%)", "Solid (96%)", "Opaque (100%)"); val vs = intArrayOf(75, 88, 96, 100)
            SettingsDialogs.pickOne(a, "Drawer opacity", opts) { i -> save(c.copy(drawerAlpha = vs[i])) }
        }
        if (show("Blur effect", "${c.blurAmount}")) ui.action(R.drawable.ic_sparkle, "Wallpaper blur", "${c.blurAmount}px behind drawer only (keeps icons crisp)") {
            val opts = arrayOf("Off (0px)", "Subtle (10px)", "Medium (18px)", "Strong (28px)"); val vs = intArrayOf(0, 10, 18, 28)
            SettingsDialogs.pickOne(a, "Wallpaper blur radius", opts) { i -> save(c.copy(blurAmount = vs[i])) }
        }
        if (show("Drawer animation", t(c.drawerAnim))) ui.action(R.drawable.ic_tune, "Opening animation", t(c.drawerAnim)) {
            val vals = DrawerAnim.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Drawer animation", vals.map(t).toTypedArray()) { i -> save(c.copy(drawerAnim = vals[i])) }
        }
        if (show("Drawer categories", "tabs")) ui.toggle(R.drawable.ic_grid, "Category tabs", "Single scrollable tab bar", c.showDrawerCategories) { save(c.copy(showDrawerCategories = it)) }
        if (show("Drawer scrollbar", "scroll indicator")) ui.toggle(R.drawable.ic_tune, "Scroll indicator", null, c.drawerScrollBar) { save(c.copy(drawerScrollBar = it)) }

        // 4. Icons
        ui.section("Icons & packs")
        if (show("Icon shape", t(c.iconShape))) ui.action(R.drawable.ic_sparkle, "Icon shape", t(c.iconShape)) {
            val vals = IconShape.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Icon shape", vals.map(t).toTypedArray()) { i -> save(c.copy(iconShape = vals[i])) }
        }
        if (show("Icon pack", c.iconPackPkg)) ui.action(R.drawable.ic_palette, "Icon pack", c.iconPackPkg.ifEmpty { "System default" }) {
            SettingsDialogs.pickIconPack(a) { save(c.copy(iconPackPkg = it)) }
        }
        if (show("Monochrome icons", "grayscale")) ui.toggle(R.drawable.ic_palette, "Monochrome icons", null, c.monochromeIcons) { save(c.copy(monochromeIcons = it, themedIcons = if (it) false else c.themedIcons)) }
        if (show("Themed icons", "tint accent")) ui.toggle(R.drawable.ic_sparkle, "Accent-themed icons", null, c.themedIcons) { save(c.copy(themedIcons = it, monochromeIcons = if (it) false else c.monochromeIcons)) }
        if (show("Clear icon cache", "refresh")) ui.action(R.drawable.ic_tune, "Clear icon cache", "Reloads custom images and pack drawables", showChevron = false) {
            IconPackEngine.clearCache(); Toast.makeText(a, "Icon cache cleared", Toast.LENGTH_SHORT).show()
        }

        // 5. Dock
        ui.section("Dock")
        if (show("Enable dock", "bottom bar")) ui.toggle(R.drawable.ic_home, "Show dock", null, c.dockEnabled) { save(c.copy(dockEnabled = it)) }
        if (show("Dock style", t(c.dockStyle))) ui.action(R.drawable.ic_palette, "Dock style", t(c.dockStyle)) {
            val vals = DockStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Dock style", vals.map(t).toTypedArray()) { i -> save(c.copy(dockStyle = vals[i])) }
        }
        if (show("Dock height", "${c.dockHeightDp}")) ui.action(R.drawable.ic_tune, "Dock height", "${c.dockHeightDp}dp") {
            val opts = arrayOf("Compact (62dp)", "Balanced (76dp)", "Roomy (88dp)"); val vs = intArrayOf(62, 76, 88)
            SettingsDialogs.pickOne(a, "Dock height", opts) { i -> save(c.copy(dockHeightDp = vs[i])) }
        }
        if (show("Dock corner radius", "${c.dockRadiusDp}")) ui.action(R.drawable.ic_tune, "Corner radius", "${c.dockRadiusDp}dp (shared with search bar)") {
            val opts = arrayOf("Sharp (0dp)", "Soft (16dp)", "Modern pill (28dp)", "Full pill (36dp)"); val vs = intArrayOf(0, 16, 28, 36)
            SettingsDialogs.pickOne(a, "Corner radius", opts) { i -> save(c.copy(dockRadiusDp = vs[i])) }
        }
        if (show("Dock columns", "${c.dockCols}")) ui.action(R.drawable.ic_grid, "Dock slots", "${c.dockCols} pinned apps") {
            val opts = arrayOf("4 apps", "5 apps", "6 apps"); val vs = intArrayOf(4, 5, 6)
            SettingsDialogs.pickOne(a, "Dock columns", opts) { i -> save(c.copy(dockCols = vs[i])) }
        }

        // 6. Search
        ui.section("Search")
        if (show("Search bar placement", t(c.searchPlacement))) ui.action(R.drawable.ic_search, "Search bar placement", t(c.searchPlacement)) {
            val vals = arrayOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN")
            SettingsDialogs.pickOne(a, "Search placement", vals.map(t).toTypedArray()) { i -> save(c.copy(searchPlacement = vals[i])) }
        }
        if (show("Search provider", c.searchProvider)) ui.action(R.drawable.ic_search, "Web search provider", SearchProviders.label(c.searchProvider)) {
            val vals = SearchProviders.PROVIDERS.toTypedArray()
            SettingsDialogs.pickOne(a, "Search provider", vals.map { SearchProviders.label(it) }.toTypedArray()) { i -> save(c.copy(searchProvider = vals[i])) }
        }
        if (show("Search suggestions history", "recent")) ui.toggle(R.drawable.ic_search, "Suggestions & history", null, c.searchSuggestions) { save(c.copy(searchSuggestions = it)) }
        if (show("Clear search history", "privacy")) ui.action(R.drawable.ic_close, "Clear search history", "${c.searchHistory.size} saved queries", showChevron = false) {
            save(c.copy(searchHistory = emptyList())); Toast.makeText(a, "History cleared", Toast.LENGTH_SHORT).show()
        }

        // 7. Gestures & Navigation
        ui.section("Gestures & navigation")
        if (show("Navigation status", diag.statusLabel)) ui.action(R.drawable.ic_shield, "Navigation status", t(diag.statusLabel)) {
            Toast.makeText(a, diag.recommendation, Toast.LENGTH_LONG).show()
        }
        if (show("Swipe up gesture", t(c.swipeUpAction))) ui.action(R.drawable.ic_gesture, "Swipe up", t(c.swipeUpAction)) { SettingsDialogs.pickGesture(a, "Swipe up action") { save(c.copy(swipeUpAction = it)) } }
        if (show("Swipe down gesture", t(c.swipeDownAction))) ui.action(R.drawable.ic_gesture, "Swipe down", t(c.swipeDownAction)) { SettingsDialogs.pickGesture(a, "Swipe down action") { save(c.copy(swipeDownAction = it)) } }
        if (show("Double tap gesture", t(c.doubleTapAction))) ui.action(R.drawable.ic_gesture, "Double tap", t(c.doubleTapAction)) { SettingsDialogs.pickGesture(a, "Double tap action") { save(c.copy(doubleTapAction = it)) } }
        if (show("Two-finger swipe", t(c.twoFingerSwipeAction))) ui.action(R.drawable.ic_gesture, "Two-finger swipe", t(c.twoFingerSwipeAction)) { SettingsDialogs.pickGesture(a, "Two-finger swipe action") { save(c.copy(twoFingerSwipeAction = it)) } }
        if (show("Pinch in gesture", t(c.pinchInAction))) ui.action(R.drawable.ic_gesture, "Pinch inward", t(c.pinchInAction)) { SettingsDialogs.pickGesture(a, "Pinch in action") { save(c.copy(pinchInAction = it)) } }

        // 8. Motion & Haptics
        ui.section("Motion & haptics")
        if (show("Animation duration", "${c.animDurationMs}")) ui.action(R.drawable.ic_tune, "Spring animation speed", "${c.animDurationMs}ms") {
            val opts = arrayOf("Instant (0ms)", "Snappy (140ms)", "Balanced (200ms)", "Smooth (280ms)"); val vs = intArrayOf(0, 140, 200, 280)
            SettingsDialogs.pickOne(a, "Duration", opts) { i -> save(c.copy(animDurationMs = vs[i])) }
        }
        if (show("Reduced motion accessibility", "disable")) ui.toggle(R.drawable.ic_tune, "Reduced motion", "Disable springs and blur transitions", c.reducedMotion) { save(c.copy(reducedMotion = it)) }
        if (show("Haptic feedback", "vibration")) ui.toggle(R.drawable.ic_gesture, "Haptic feedback", "Subtle ticks on snaps, folders, and gestures", c.hapticEnabled) { save(c.copy(hapticEnabled = it)) }

        // 9. Notifications
        ui.section("Notifications")
        if (show("Show badges", "dots")) ui.toggle(R.drawable.ic_bell, "Unread badges", null, c.showBadges) { save(c.copy(showBadges = it)) }
        if (show("Badge style", t(c.badgeStyle))) ui.action(R.drawable.ic_bell, "Badge style", t(c.badgeStyle)) {
            val vals = arrayOf("COUNT", "DOT")
            SettingsDialogs.pickOne(a, "Badge style", vals.map(t).toTypedArray()) { i -> save(c.copy(badgeStyle = vals[i])) }
        }
        if (show("Badge position", t(c.badgePosition))) ui.action(R.drawable.ic_bell, "Badge position", t(c.badgePosition)) {
            val vals = arrayOf("TOP_RIGHT", "TOP_LEFT", "BOTTOM_RIGHT")
            SettingsDialogs.pickOne(a, "Position", vals.map(t).toTypedArray()) { i -> save(c.copy(badgePosition = vals[i])) }
        }
        if (show("Notification access permission", "listener")) ui.action(R.drawable.ic_shield, "Notification access", "Required by Android for real unread counts") {
            try { a.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) { }
        }

        // 10. Backup & Updates
        ui.section("Backup & updates")
        if (show("Save backup file", "export json")) ui.action(R.drawable.ic_backup, "Save backup file", "Export v3 layout JSON locally") { onSaveBackupFile() }
        if (show("Import backup file", "restore preview")) ui.action(R.drawable.ic_backup, "Restore backup file", "Validate and preview before restoring") { onOpenBackupFile() }
        if (show("Clipboard backup", "copy paste")) ui.action(R.drawable.ic_tune, "Copy backup JSON", "Quick clipboard export", showChevron = false) { SettingsDialogs.copyBackup(a, c, version) }
        if (show("Paste backup", "import clipboard")) ui.action(R.drawable.ic_tune, "Paste backup JSON", "Validate schema with preview") { SettingsDialogs.showImportWithPreview(a, null, save) }
        val repo = UpdateChecker.getSavedRepo(a)
        if (show("GitHub repo updates", repo)) ui.action(R.drawable.ic_backup, "GitHub repo", repo.ifEmpty { "Tap to configure" }) {
            SettingsDialogs.showRepoDialog(a) { save(c) }
        }
        if (show("Check for updates", "apk release")) ui.action(R.drawable.ic_sparkle, "Check for updates", "Offline until you tap this row") {
            SettingsDialogs.runUpdateCheck(a, version) { SettingsDialogs.showRepoDialog(a) { save(c) } }
        }

        // 11. System & About
        ui.section("System & about")
        val shizukuText = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> "Shizuku ready"
            ShizukuStatus.NEEDS_PERMISSION -> "Shizuku pending"
            ShizukuStatus.NOT_RUNNING -> "Standard mode"
        }
        if (show("Health setup", "wizard")) ui.action(R.drawable.ic_shield, "Keel health & help", "$shizukuText · Home role & battery") { a.startActivity(Intent(a, HealthActivity::class.java)) }
        if (show("OEM troubleshoot", "hyperos")) ui.action(R.drawable.ic_tune, "OEM troubleshooting", "Restrictions and reversible Shizuku fixes") { a.startActivity(Intent(a, TroubleshootActivity::class.java)) }
        if (show("Developer overlay", "debug")) ui.toggle(R.drawable.ic_info, "Developer overlay", null, c.devOverlay) { save(c.copy(devOverlay = it)) }
        if (show("Reset defaults", "wipe")) ui.action(R.drawable.ic_close, "Reset to defaults", "Restores clean Keel configuration", showChevron = false) { save(KeelConfig()); Toast.makeText(a, "Reset complete", Toast.LENGTH_SHORT).show() }
        ui.action(R.drawable.ic_info, "Keel Launcher $version", "${profile.manufacturer} ${profile.model} · Android ${profile.release} (API ${profile.sdk})", showChevron = false) {}
    }
}
