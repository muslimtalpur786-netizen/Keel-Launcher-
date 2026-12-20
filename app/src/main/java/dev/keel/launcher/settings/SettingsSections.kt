package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import dev.keel.launcher.R
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.device.DeviceAdaptationEngine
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
    fun slider(iconRes: Int, title: String, value: Int, min: Int, max: Int, unit: String, onChange: (Int) -> Unit)
}

/** Grouped Material 3 Liquid Glass settings with live real-time sliders, unlocked dock controls & offline engines. */
object SettingsSections {
    fun build(
        a: Activity,
        ui: SettingsRenderer,
        c: KeelConfig,
        profile: DeviceProfile,
        version: String,
        save: ((KeelConfig) -> KeelConfig) -> Unit,
        saveLive: ((KeelConfig) -> KeelConfig) -> Unit,
        onSaveBackupFile: () -> Unit,
        onOpenBackupFile: () -> Unit,
        show: (String, String) -> Boolean,
    ) {
        val diag = NavigationDiagnostics.inspect(a, profile)
        val t = SettingsFormat::title
        val applyExact: (KeelConfig) -> Unit = { next -> save { next } }

        // 1. Appearance & Liquid Glass
        ui.section("Appearance & Liquid Glass")
        if (show("Theme mode", t(c.themeMode))) ui.action(R.drawable.ic_palette, "Theme", t(c.themeMode)) {
            val vals = ThemeMode.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Choose theme", vals.map(t).toTypedArray()) { i -> save { it.copy(themeMode = vals[i]) } }
        }
        if (show("Accent color", c.accentHex)) ui.action(R.drawable.ic_sparkle, "Accent color", SettingsDialogs.accentLabel(c.accentHex)) {
            SettingsDialogs.pickAccent(a, c.accentHex) { hex -> save { it.copy(accentHex = hex) } }
        }
        if (show("Surface opacity transparency", "${c.themeSurfaceOpacity}")) ui.slider(R.drawable.ic_palette, "Surface opacity", c.themeSurfaceOpacity, 35, 100, "%") { v -> saveLive { it.copy(themeSurfaceOpacity = v) } }
        if (show("Wallpaper blur", "strength liquid glass")) ui.slider(R.drawable.ic_sparkle, "Wallpaper blur strength", c.blurAmount, 0, 32, "px") { v -> saveLive { it.copy(blurAmount = v) } }
        if (show("Wallpaper scrim tint", "overlay clear dark")) ui.toggle(R.drawable.ic_palette, "Wallpaper scrim", "Keep off for a completely clear wallpaper", c.wallpaperScrimEnabled) { on -> save { it.copy(wallpaperScrimEnabled = on) } }
        if (c.wallpaperScrimEnabled && show("Wallpaper scrim opacity", "${c.wallpaperScrimOpacity}")) ui.slider(R.drawable.ic_palette, "Scrim opacity", c.wallpaperScrimOpacity, 0, 85, "%") { v -> saveLive { it.copy(wallpaperScrimOpacity = v) } }
        if (c.wallpaperScrimEnabled && show("Wallpaper scrim color", c.wallpaperScrimColorHex)) ui.action(R.drawable.ic_palette, "Scrim color", c.wallpaperScrimColorHex) {
            val colors = arrayOf("#000000", "#111116", "#1A1A22", "#0F172A")
            val labels = arrayOf("Neutral black", "Charcoal", "Graphite", "Deep slate")
            SettingsDialogs.pickOne(a, "Scrim color", labels) { i -> save { it.copy(wallpaperScrimColorHex = colors[i]) } }
        }
        if (show("High contrast accessibility", "borders")) ui.toggle(R.drawable.ic_tune, "High contrast", "Stronger specular borders and brighter text", c.highContrast) { on -> save { it.copy(highContrast = on) } }
        if (show("Text size scale", "${c.textScale}")) ui.slider(R.drawable.ic_tune, "Text scale", c.textScale, 85, 125, "%") { v -> saveLive { it.copy(textScale = v) } }

        // 2. Home Screen
        ui.section("Home screen")
        if (show("Layout presets", "pixel amoled glass fossify clean")) ui.action(R.drawable.ic_sparkle, "Layout preset", "Fossify Clean, Pixel Clean, Minimal AMOLED, Glass") { SettingsDialogs.pickPreset(a, c, applyExact) }
        if (show("Grid columns", "${c.gridCols}")) ui.action(R.drawable.ic_grid, "Home grid", "${c.gridCols} × ${c.gridRows}") {
            val opts = arrayOf("4 × 5", "4 × 6", "5 × 5", "5 × 6", "6 × 6")
            val pairs = arrayOf(4 to 5, 4 to 6, 5 to 5, 5 to 6, 6 to 6)
            SettingsDialogs.pickOne(a, "Home grid", opts) { i -> save { it.copy(gridCols = pairs[i].first, gridRows = pairs[i].second) } }
        }
        if (show("Icon size", "${c.iconSizeDp}")) ui.slider(R.drawable.ic_home, "Home icon size", c.iconSizeDp, 24, 96, "dp") { v -> saveLive { it.copy(iconSizeDp = v) } }
        if (show("Icon padding spacing", "${c.homeIconPaddingDp}")) ui.slider(R.drawable.ic_tune, "Icon padding", c.homeIconPaddingDp, 0, 32, "dp") { v -> saveLive { it.copy(homeIconPaddingDp = v) } }
        if (show("Workspace margins", "${c.homeMarginDp}")) ui.slider(R.drawable.ic_tune, "Side margin", c.homeMarginDp, 0, 48, "dp") { v -> saveLive { it.copy(homeMarginDp = v) } }
        if (show("Page indicator", t(c.pageIndicatorStyle))) ui.action(R.drawable.ic_tune, "Page indicator", t(c.pageIndicatorStyle)) {
            val vals = PageIndicatorStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Indicator style", vals.map(t).toTypedArray()) { i -> save { it.copy(pageIndicatorStyle = vals[i]) } }
        }
        if (show("At a Glance header", "date")) ui.toggle(R.drawable.ic_home, "At a Glance header", "Date display at top of home screen", c.showAtAGlance) { on -> save { it.copy(showAtAGlance = on) } }
        if (show("Shizuku status chip", "badge pill")) ui.toggle(R.drawable.ic_shield, "Shizuku status chip", "Show status pill under the date (off keeps home clean)", c.showGlanceStatusChip) { on -> save { it.copy(showGlanceStatusChip = on) } }
        if (show("Quick health button", "shield header shortcut")) ui.toggle(R.drawable.ic_shield, "Quick Health button", "Always accessible via edit mode or long-press", c.showQuickHealthButton) { on -> save { it.copy(showQuickHealthButton = on) } }
        if (show("Quick settings button", "gear header shortcut")) ui.toggle(R.drawable.ic_settings, "Quick Settings button", "Always accessible via edit mode or long-press", c.showQuickSettingsButton) { on -> save { it.copy(showQuickSettingsButton = on) } }
        if (show("Home clock", "time")) ui.toggle(R.drawable.ic_home, "Large home clock", null, c.showClock) { on -> save { it.copy(showClock = on) } }
        if (show("Clock size", "${c.clockSizeSp}")) ui.slider(R.drawable.ic_home, "Clock size", c.clockSizeSp, 36, 80, "sp") { v -> saveLive { it.copy(clockSizeSp = v) } }
        if (show("Clock alignment", c.clockAlign)) ui.action(R.drawable.ic_tune, "Clock alignment", t(c.clockAlign)) {
            val vals = arrayOf("START", "CENTER", "END")
            SettingsDialogs.pickOne(a, "Clock alignment", arrayOf("Left", "Center", "Right")) { i -> save { it.copy(clockAlign = vals[i]) } }
        }
        if (show("Show app labels", "names")) ui.toggle(R.drawable.ic_home, "App labels", null, c.showLabels) { on -> save { it.copy(showLabels = on) } }
        if (c.showLabels && show("Label size", "${c.labelSizeSp}")) ui.slider(R.drawable.ic_tune, "Label size", c.labelSizeSp, 9, 16, "sp") { v -> saveLive { it.copy(labelSizeSp = v) } }
        if (show("Infinite scroll wrap pages", "loop")) ui.toggle(R.drawable.ic_home, "Infinite page scroll", "Wrap from last home page back to first", c.infiniteScroll) { on -> save { it.copy(infiniteScroll = on) } }
        if (show("Lock workspace", "prevent edits")) ui.toggle(R.drawable.ic_shield, "Lock workspace", "Prevent accidental moves (quick-action bubble stays active)", c.workspaceLocked) { on -> save { it.copy(workspaceLocked = on) } }

        // 3. App Drawer
        ui.section("App drawer")
        if (show("Drawer columns", "${c.drawerCols}")) ui.action(R.drawable.ic_grid, "Drawer columns", "${c.drawerCols} apps per row") {
            val opts = arrayOf("4 columns", "5 columns", "6 columns"); val vs = intArrayOf(4, 5, 6)
            SettingsDialogs.pickOne(a, "Drawer columns", opts) { i -> save { it.copy(drawerCols = vs[i]) } }
        }
        if (show("Drawer sorting", t(c.drawerSort))) ui.action(R.drawable.ic_tune, "Sort order", t(c.drawerSort)) {
            val vals = arrayOf(DrawerSort.ALPHA.name, DrawerSort.RECENT_INSTALL.name, DrawerSort.RECENT_USED.name)
            SettingsDialogs.pickOne(a, "Sort apps", vals.map(t).toTypedArray()) { i -> save { it.copy(drawerSort = vals[i]) } }
        }
        if (show("Drawer transparency opacity", "${c.drawerAlpha}")) ui.slider(R.drawable.ic_palette, "Drawer opacity", c.drawerAlpha, 35, 100, "%") { v -> saveLive { it.copy(drawerAlpha = v) } }
        if (show("Drawer animation", t(c.drawerAnim))) ui.action(R.drawable.ic_tune, "Opening animation", t(c.drawerAnim)) {
            val vals = DrawerAnim.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Drawer animation", vals.map(t).toTypedArray()) { i -> save { it.copy(drawerAnim = vals[i]) } }
        }
        if (show("Drawer categories", "tabs")) ui.toggle(R.drawable.ic_grid, "Category tabs", "Single scrollable Liquid Glass tab bar", c.showDrawerCategories) { on -> save { it.copy(showDrawerCategories = on) } }
        if (c.showDrawerCategories && show("Recent tab drawer", "history")) ui.toggle(R.drawable.ic_grid, "Recent tab", null, c.showDrawerRecent) { on -> save { it.copy(showDrawerRecent = on) } }
        if (c.showDrawerCategories && show("Favorites tab drawer", "starred")) ui.toggle(R.drawable.ic_sparkle, "Favorites tab", null, c.showDrawerFavorites) { on -> save { it.copy(showDrawerFavorites = on) } }
        if (show("Drawer app labels", "names clean icon only")) ui.toggle(R.drawable.ic_grid, "Drawer app labels", "Turn off for a clean icon-only drawer", c.showDrawerLabels) { on -> save { it.copy(showDrawerLabels = on) } }
        if (show("Auto-open keyboard drawer", "search focus")) ui.toggle(R.drawable.ic_search, "Auto-open keyboard", "Focus search immediately when opening drawer", c.autoOpenKeyboardOnDrawer) { on -> save { it.copy(autoOpenKeyboardOnDrawer = on) } }
        if (show("Drawer scrollbar", "scroll indicator")) ui.toggle(R.drawable.ic_tune, "Scroll indicator", null, c.drawerScrollBar) { on -> save { it.copy(drawerScrollBar = on) } }

        // 4. Unlocked Dock
        ui.section("Dock")
        if (show("Enable dock", "hide bottom bar")) ui.toggle(R.drawable.ic_home, "Show dock", "Drag any app in or out freely", c.dockEnabled) { on -> save { it.copy(dockEnabled = on) } }
        if (show("Edge to edge dock pill", "seamless")) ui.toggle(R.drawable.ic_sparkle, "Edge-to-edge dock", "Seamless glass bar instead of floating pill", c.dockEdgeToEdge) { on -> save { it.copy(dockEdgeToEdge = on) } }
        if (show("Dock style", t(c.dockStyle))) ui.action(R.drawable.ic_palette, "Dock style", t(c.dockStyle)) {
            val vals = DockStyle.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Dock style", vals.map(t).toTypedArray()) { i -> save { it.copy(dockStyle = vals[i]) } }
        }
        if (show("Dock height", "${c.dockHeightDp}")) ui.slider(R.drawable.ic_tune, "Dock height", c.dockHeightDp, 44, 140, "dp") { v -> saveLive { it.copy(dockHeightDp = v) } }
        if (show("Dock width margin", "${c.dockMarginDp}")) ui.slider(R.drawable.ic_tune, "Dock side margin (width)", c.dockMarginDp, 0, 64, "dp") { v -> saveLive { it.copy(dockMarginDp = v) } }
        if (show("Dock padding", "${c.dockPaddingDp}")) ui.slider(R.drawable.ic_tune, "Dock padding", c.dockPaddingDp, 0, 40, "dp") { v -> saveLive { it.copy(dockPaddingDp = v) } }
        if (show("Dock corner radius", "${c.dockRadiusDp}")) ui.slider(R.drawable.ic_tune, "Dock corner radius", c.dockRadiusDp, 0, 64, "dp") { v -> saveLive { it.copy(dockRadiusDp = v) } }
        if (show("Dock slots columns", "${c.dockCols}")) ui.slider(R.drawable.ic_grid, "Dock slots", c.dockCols, 2, KeelConfig.MAX_DOCK, " apps") { v -> saveLive { it.copy(dockCols = v) } }
        if (show("Dock icon size", "${c.dockIconSizeDp}")) ui.slider(R.drawable.ic_home, "Dock icon size", c.dockIconSizeDp, 24, 96, "dp") { v -> saveLive { it.copy(dockIconSizeDp = v) } }
        if (show("Dock labels", "names")) ui.toggle(R.drawable.ic_home, "Dock labels", "Show app names below dock icons", c.dockShowLabels) { on -> save { it.copy(dockShowLabels = on) } }

        // 5. Icons
        ui.section("Icons & packs")
        if (show("Icon shape", t(c.iconShape))) ui.action(R.drawable.ic_sparkle, "Icon shape", t(c.iconShape)) {
            val vals = IconShape.entries.map { it.name }.toTypedArray()
            SettingsDialogs.pickOne(a, "Icon shape", vals.map(t).toTypedArray()) { i -> save { it.copy(iconShape = vals[i]) } }
        }
        if (show("Icon pack", c.iconPackPkg)) ui.action(R.drawable.ic_palette, "Icon pack", c.iconPackPkg.ifEmpty { "System default" }) {
            SettingsDialogs.pickIconPack(a) { pkg -> IconPackEngine.clearCache(); save { it.copy(iconPackPkg = pkg) } }
        }
        if (show("Monochrome icons", "grayscale")) ui.toggle(R.drawable.ic_palette, "Monochrome icons", null, c.monochromeIcons) { on -> save { it.copy(monochromeIcons = on, themedIcons = if (on) false else it.themedIcons) } }
        if (show("Themed icons", "tint accent")) ui.toggle(R.drawable.ic_sparkle, "Accent-themed icons", null, c.themedIcons) { on -> save { it.copy(themedIcons = on, monochromeIcons = if (on) false else it.monochromeIcons) } }
        if (show("Clear icon cache", "refresh")) ui.action(R.drawable.ic_tune, "Clear icon cache", "Reloads custom images and pack drawables", showChevron = false) {
            IconPackEngine.clearCache(); Toast.makeText(a, "Icon cache cleared", Toast.LENGTH_SHORT).show()
        }

        // 6. Search
        ui.section("Search")
        if (show("Search bar placement", t(c.searchPlacement))) ui.action(R.drawable.ic_search, "Search bar placement", t(c.searchPlacement)) {
            val vals = arrayOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN")
            SettingsDialogs.pickOne(a, "Search placement", vals.map(t).toTypedArray()) { i -> save { it.copy(searchPlacement = vals[i]) } }
        }
        if (show("Search provider", c.searchProvider)) ui.action(R.drawable.ic_search, "Web search provider", SearchProviders.label(c.searchProvider)) {
            val vals = SearchProviders.PROVIDERS.toTypedArray()
            SettingsDialogs.pickOne(a, "Search provider", vals.map { SearchProviders.label(it) }.toTypedArray()) { i -> save { it.copy(searchProvider = vals[i]) } }
        }
        if (show("Search suggestions history", "recent")) ui.toggle(R.drawable.ic_search, "Suggestions & history", null, c.searchSuggestions) { on -> save { it.copy(searchSuggestions = on) } }
        if (show("Clear search history", "privacy")) ui.action(R.drawable.ic_close, "Clear search history", "${c.searchHistory.size} saved queries", showChevron = false) {
            save { it.copy(searchHistory = emptyList()) }; Toast.makeText(a, "History cleared", Toast.LENGTH_SHORT).show()
        }

        // 7. Gestures & Motion
        ui.section("Gestures, motion & haptics")
        if (show("Navigation status", diag.statusLabel)) ui.action(R.drawable.ic_shield, "Navigation status", t(diag.statusLabel)) {
            Toast.makeText(a, diag.recommendation, Toast.LENGTH_LONG).show()
        }
        if (show("Swipe up gesture", t(c.swipeUpAction))) ui.action(R.drawable.ic_gesture, "Swipe up", t(c.swipeUpAction)) { SettingsDialogs.pickGesture(a, "Swipe up action") { act -> save { it.copy(swipeUpAction = act) } } }
        if (show("Dock swipe up", t(c.dockSwipeUpAction))) ui.action(R.drawable.ic_gesture, "Dock swipe up", t(c.dockSwipeUpAction)) { SettingsDialogs.pickGesture(a, "Dock swipe up action") { act -> save { it.copy(dockSwipeUpAction = act) } } }
        if (show("Swipe down gesture", t(c.swipeDownAction))) ui.action(R.drawable.ic_gesture, "Swipe down", t(c.swipeDownAction)) { SettingsDialogs.pickGesture(a, "Swipe down action") { act -> save { it.copy(swipeDownAction = act) } } }
        if (show("Swipe down notifications toggle", "shade")) ui.toggle(R.drawable.ic_bell, "Swipe down opens notifications", "Quick toggle for shade pull-down", c.swipeDownNotifications) { on -> save { it.copy(swipeDownNotifications = on) } }
        if (show("Double tap gesture", t(c.doubleTapAction))) ui.action(R.drawable.ic_gesture, "Double tap", t(c.doubleTapAction)) { SettingsDialogs.pickGesture(a, "Double tap action") { act -> save { it.copy(doubleTapAction = act) } } }
        if (show("Double tap lock toggle", "screen off")) ui.toggle(R.drawable.ic_shield, "Double tap locks screen", "Uses Accessibility (no Shizuku required)", c.doubleTapLock) { on -> save { it.copy(doubleTapLock = on) } }
        if (show("Two-finger swipe", t(c.twoFingerSwipeAction))) ui.action(R.drawable.ic_gesture, "Two-finger swipe", t(c.twoFingerSwipeAction)) { SettingsDialogs.pickGesture(a, "Two-finger swipe action") { act -> save { it.copy(twoFingerSwipeAction = act) } } }
        if (show("Pinch in gesture", t(c.pinchInAction))) ui.action(R.drawable.ic_gesture, "Pinch inward", t(c.pinchInAction)) { SettingsDialogs.pickGesture(a, "Pinch in action") { act -> save { it.copy(pinchInAction = act) } } }
        if (show("Pinch out gesture", t(c.pinchOutAction))) ui.action(R.drawable.ic_gesture, "Pinch outward", t(c.pinchOutAction)) { SettingsDialogs.pickGesture(a, "Pinch out action") { act -> save { it.copy(pinchOutAction = act) } } }
        if (show("Animation duration speed", "${c.animDurationMs}")) ui.slider(R.drawable.ic_tune, "Spring animation speed", c.animDurationMs, 0, 400, "ms") { v -> saveLive { it.copy(animDurationMs = v) } }
        if (show("Spring intensity bounce", "${c.motionIntensity}")) ui.slider(R.drawable.ic_sparkle, "Spring intensity", c.motionIntensity, 50, 150, "%") { v -> saveLive { it.copy(motionIntensity = v) } }
        if (show("Spring damping smooth", "${c.springDamping}")) ui.slider(R.drawable.ic_tune, "Spring damping", c.springDamping, 40, 100, "%") { v -> saveLive { it.copy(springDamping = v) } }
        if (show("Reduced motion accessibility", "disable")) ui.toggle(R.drawable.ic_tune, "Reduced motion", "Disable springs and blur transitions", c.reducedMotion) { on -> save { it.copy(reducedMotion = on) } }
        if (show("Haptic feedback", "vibration")) ui.toggle(R.drawable.ic_gesture, "Haptic feedback", "Tactile cues for snaps, tabs, folders, and gestures", c.hapticEnabled) { on -> save { it.copy(hapticEnabled = on) } }
        if (show("Accessibility screen lock", "double tap no shizuku")) ui.action(R.drawable.ic_shield, "Screen lock without Shizuku", if (dev.keel.launcher.core.system.KeelAccessibilityService.isConnected()) "Enabled (biometric safe)" else "Tap to enable in Accessibility") {
            try { a.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (_: Exception) { }
        }

        // 8. Notifications
        ui.section("Notifications")
        if (show("Show badges", "dots")) ui.toggle(R.drawable.ic_bell, "Unread badges", null, c.showBadges) { on -> save { it.copy(showBadges = on) } }
        if (show("Badge style", t(c.badgeStyle))) ui.action(R.drawable.ic_bell, "Badge style", t(c.badgeStyle)) {
            val vals = arrayOf("COUNT", "DOT")
            SettingsDialogs.pickOne(a, "Badge style", vals.map(t).toTypedArray()) { i -> save { it.copy(badgeStyle = vals[i]) } }
        }
        if (show("Badge position", t(c.badgePosition))) ui.action(R.drawable.ic_bell, "Badge position", t(c.badgePosition)) {
            val vals = arrayOf("TOP_RIGHT", "TOP_LEFT", "BOTTOM_RIGHT")
            SettingsDialogs.pickOne(a, "Position", vals.map(t).toTypedArray()) { i -> save { it.copy(badgePosition = vals[i]) } }
        }
        if (c.showBadges && show("Badge size", "${c.badgeSizeDp}")) ui.slider(R.drawable.ic_bell, "Badge size", c.badgeSizeDp, 10, 24, "dp") { v -> saveLive { it.copy(badgeSizeDp = v) } }
        if (c.showBadges && show("Badge color", c.badgeColorHex)) ui.action(R.drawable.ic_palette, "Badge color", SettingsDialogs.accentLabel(c.badgeColorHex)) {
            SettingsDialogs.pickAccent(a, c.badgeColorHex) { hex -> save { it.copy(badgeColorHex = hex) } }
        }
        if (show("Notification access permission", "listener")) ui.action(R.drawable.ic_shield, "Notification access", "Required by Android for real unread counts") {
            try { a.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) { }
        }

        // 9. Backup & Updates
        ui.section("Backup & updates")
        if (show("Save backup file", "export json")) ui.action(R.drawable.ic_backup, "Save backup file", "Export v3 layout JSON locally") { onSaveBackupFile() }
        if (show("Import backup file", "restore preview")) ui.action(R.drawable.ic_backup, "Restore backup file", "Validate and preview before restoring") { onOpenBackupFile() }
        if (show("Clipboard backup", "copy paste")) ui.action(R.drawable.ic_tune, "Copy backup JSON", "Quick clipboard export", showChevron = false) { SettingsDialogs.copyBackup(a, c, version) }
        if (show("Paste backup", "import clipboard")) ui.action(R.drawable.ic_tune, "Paste backup JSON", "Validate schema with preview") { SettingsDialogs.showImportWithPreview(a, null, applyExact) }
        if (show("Update checks enabled", "privacy")) ui.toggle(R.drawable.ic_shield, "Allow update checks", "Manual only — Keel never checks automatically", c.checkUpdatesEnabled) { on -> save { it.copy(checkUpdatesEnabled = on) } }
        val repo = UpdateChecker.getSavedRepo(a)
        if (show("GitHub repo updates", repo)) ui.action(R.drawable.ic_backup, "GitHub repo", repo.ifEmpty { "Tap to configure" }) { SettingsDialogs.showRepoDialog(a) { save { it } } }
        if (show("Check for updates", "apk release")) ui.action(R.drawable.ic_sparkle, "Check for updates", if (c.checkUpdatesEnabled) "Offline until you tap this row" else "Enable update checks above first") {
            if (c.checkUpdatesEnabled) SettingsDialogs.runUpdateCheck(a, version) { SettingsDialogs.showRepoDialog(a) { save { it } } }
            else Toast.makeText(a, "Enable \"Allow update checks\" first", Toast.LENGTH_SHORT).show()
        }

        // 10. System & Device Adaptation
        ui.section("System & device adaptation")
        val shizukuText = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> "Shizuku ready"
            ShizukuStatus.NEEDS_PERMISSION -> "Shizuku pending"
            ShizukuStatus.NOT_RUNNING -> "Standard mode"
        }
        val adaptText = DeviceAdaptationEngine.current()?.summary() ?: "${profile.manufacturer} ${profile.model} · Android ${profile.release} (API ${profile.sdk})"
        if (show("Health setup", "wizard")) ui.action(R.drawable.ic_shield, "Keel health & help", "$shizukuText · Home role & battery") { a.startActivity(Intent(a, HealthActivity::class.java)) }
        if (show("OEM troubleshoot", "hyperos")) ui.action(R.drawable.ic_tune, "OEM troubleshooting", "Restrictions and reversible Shizuku fixes") { a.startActivity(Intent(a, TroubleshootActivity::class.java)) }
        if (show("Developer overlay", "debug")) ui.toggle(R.drawable.ic_info, "Developer overlay", null, c.devOverlay) { on -> save { it.copy(devOverlay = on) } }
        if (show("Restore previous config", "rollback last good")) ui.action(R.drawable.ic_backup, "Restore last valid config", "Roll back to your previous saved layout", showChevron = false) {
            val restored = dev.keel.launcher.core.healer.ConfigStore(a).restoreLastGood()
            if (restored != null) { applyExact(restored); Toast.makeText(a, "Restored previous valid config", Toast.LENGTH_SHORT).show() }
            else Toast.makeText(a, "No previous config snapshot found", Toast.LENGTH_SHORT).show()
        }
        if (show("Reset defaults", "wipe")) ui.action(R.drawable.ic_close, "Reset to defaults", "Restores clean Keel configuration", showChevron = false) {
            try { val h = android.appwidget.AppWidgetHost(a, 1024); c.widgets.forEach { h.deleteAppWidgetId(it.appWidgetId) } } catch (_: Exception) { }
            applyExact(KeelConfig()); Toast.makeText(a, "Reset complete", Toast.LENGTH_SHORT).show()
        }
        ui.action(R.drawable.ic_info, "Keel Launcher $version", adaptText, showChevron = false) {}
    }
}
