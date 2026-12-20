package dev.keel.launcher.core.healer

import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.widgets.WidgetPlacement

/** Complete v3 launcher configuration. Supports seamless v1 -> v2 -> v3 migration. */
data class KeelConfig(
    // Home & Pages
    val dock: List<String> = emptyList(),
    val hiddenPkgs: List<String> = emptyList(),
    val homePkgs: List<String> = emptyList(),
    val pages: List<List<String>> = emptyList(),
    val homePositions: Map<String, String> = emptyMap(),
    val defaultPage: Int = 0,
    val infiniteScroll: Boolean = false,
    val workspaceLocked: Boolean = false,
    val pageIndicatorStyle: String = "DOTS",
    val gridCols: Int = 4,
    val gridRows: Int = 5,
    val homeMarginDp: Int = 14,
    val homeIconPaddingDp: Int = 8,
    val iconSizeDp: Int = 52,
    val labelSizeSp: Int = 12,
    val showLabels: Boolean = true,
    val showAtAGlance: Boolean = true,
    val showGlanceStatusChip: Boolean = false,
    val showQuickHealthButton: Boolean = false,
    val showQuickSettingsButton: Boolean = false,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val clockSizeSp: Int = 56,
    val clockAlign: String = "START",
    val wallpaperScrimEnabled: Boolean = false,
    val wallpaperScrimOpacity: Int = 35,
    val wallpaperScrimColorHex: String = "#000000",
    // Per-app overrides
    val customLabels: Map<String, String> = emptyMap(),
    val hiddenLabelPkgs: List<String> = emptyList(),
    val customIconSizes: Map<String, Int> = emptyMap(),
    val perAppCategories: Map<String, String> = emptyMap(),
    val favoritePkgs: List<String> = emptyList(),
    // Folders & Widgets
    val folders: List<LauncherFolder> = emptyList(),
    val widgets: List<WidgetPlacement> = emptyList(),
    // Dock
    val dockEnabled: Boolean = true,
    val dockCols: Int = 5,
    val dockHeightDp: Int = 76,
    val dockMarginDp: Int = 12,
    val dockRadiusDp: Int = 28,
    val dockPaddingDp: Int = 8,
    val dockIconSizeDp: Int = 46,
    val dockStyle: String = "FROSTED",
    val dockEdgeToEdge: Boolean = false,
    val showDockBg: Boolean = true,
    val dockShowLabels: Boolean = false,
    // Drawer & Search
    val drawerCols: Int = 4,
    val drawerSort: String = "ALPHA",
    val drawerAnim: String = "SLIDE",
    val drawerAlpha: Int = 68,
    val blurAmount: Int = 18,
    val showDrawerCategories: Boolean = true,
    val showDrawerRecent: Boolean = true,
    val showDrawerFavorites: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val autoOpenKeyboardOnDrawer: Boolean = false,
    val drawerScrollBar: Boolean = true,
    val searchPlacement: String = "BELOW_DOCK",
    val searchProvider: String = "GOOGLE",
    val customSearchUrl: String = "",
    val searchSuggestions: Boolean = true,
    val searchHistory: List<String> = emptyList(),
    // Theme, Icons & Accessibility
    val themeMode: String = "ADAPTIVE",
    val themeSurfaceOpacity: Int = 85,
    val accentHex: String = "#FFB84D",
    val iconShape: String = "SQUIRCLE",
    val iconPackPkg: String = "",
    val monochromeIcons: Boolean = false,
    val themedIcons: Boolean = false,
    val textScale: Int = 100,
    val highContrast: Boolean = false,
    // Animations & Haptics
    val animDurationMs: Int = 180,
    val motionIntensity: Int = 100,
    val springDamping: Int = 78,
    val reducedMotion: Boolean = false,
    val hapticEnabled: Boolean = true,
    // Gestures
    val swipeDownNotifications: Boolean = true,
    val doubleTapLock: Boolean = true,
    val swipeUpAction: String = "APP_DRAWER",
    val swipeDownAction: String = "NOTIFICATIONS",
    val doubleTapAction: String = "LOCK_SCREEN",
    val twoFingerSwipeAction: String = "SEARCH",
    val pinchInAction: String = "OVERVIEW",
    val pinchOutAction: String = "SETTINGS",
    val dockSwipeUpAction: String = "APP_DRAWER",
    val quickLaunchAppPkg: String = "",
    val longPressAction: String = "STUDIO",
    // Notification Badges
    val showBadges: Boolean = true,
    val badgeStyle: String = "COUNT",
    val badgeColorHex: String = "#FFB84D",
    val badgeSizeDp: Int = 18,
    val badgePosition: String = "TOP_RIGHT",
    // Privacy & Dev
    val checkUpdatesEnabled: Boolean = true,
    val devOverlay: Boolean = false,
) {
    fun effectivePages(): List<List<String>> =
        if (pages.isNotEmpty()) pages else listOf(homePkgs)

    fun toJson(): String = KeelConfigCodec.encode(this)

    companion object {
        const val VERSION = 3
        const val MAX_DOCK = 8
        const val MAX_HOME = 36

        fun fromJson(raw: String?): KeelConfig? = KeelConfigCodec.decode(raw)
    }
}
