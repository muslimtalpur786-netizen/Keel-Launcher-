package dev.keel.launcher.core.healer

enum class IconShape { SQUIRCLE, CIRCLE, ROUNDED, TEARDROP, SQUARE }
enum class GridPreset(val cols: Int, val rows: Int) {
    GRID_4X5(4, 5), GRID_4X6(4, 6), GRID_5X5(5, 5), GRID_5X6(5, 6), GRID_6X6(6, 6)
}
enum class SearchBarPlacement { BELOW_DOCK, ABOVE_DOCK, HIDDEN }
enum class ThemeMode { ADAPTIVE, AMOLED, MATERIAL_YOU, FROSTED, LIQUID_GLASS, MONOCHROME, PIXEL, MINIMAL, TRANSPARENT }
enum class DockStyle { FROSTED, TRANSPARENT, AMOLED, SOLID }
enum class DrawerAnim { SLIDE, FADE, SCALE }
enum class PageIndicatorStyle { DOTS, LINE, HIDDEN }
enum class BadgeStyle { COUNT, DOT }
enum class BadgePosition { TOP_RIGHT, TOP_LEFT, BOTTOM_RIGHT }
enum class DrawerSort { ALPHA, RECENT_INSTALL, RECENT_USED, CUSTOM }

enum class GestureAction(val label: String) {
    APP_DRAWER("Open app drawer"),
    SEARCH("Open search"),
    SETTINGS("Open Keel settings"),
    NOTIFICATIONS("Open notifications"),
    QUICK_SETTINGS("Open quick settings"),
    LOCK_SCREEN("Lock screen"),
    LAUNCH_APP("Launch chosen app"),
    HEALTH("Open Health & help"),
    TROUBLESHOOT("Open OEM troubleshoot"),
    OVERVIEW("Workspace overview"),
    NONE("Do nothing"),
}

data class LayoutPreset(
    val id: String = "custom",
    val name: String = "Custom",
    val description: String = "",
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val gridPreset: GridPreset = GridPreset.GRID_4X5,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.BELOW_DOCK,
    val themeMode: ThemeMode = ThemeMode.ADAPTIVE,
    val dockStyle: DockStyle = DockStyle.FROSTED,
    val showAtAGlance: Boolean = true,
    val showSuggestions: Boolean = true,
    val showDockBackground: Boolean = true,
    val showBadges: Boolean = true,
    val showDrawerCategories: Boolean = true,
    val wallpaperScrimEnabled: Boolean = false,
    val highContrast: Boolean = false,
) {
    fun cornerRadiusRatio(): Float = when (iconShape) {
        IconShape.CIRCLE -> 0.50f
        IconShape.ROUNDED -> 0.22f
        IconShape.TEARDROP -> 0.44f
        IconShape.SQUARE -> 0.08f
        IconShape.SQUIRCLE -> 0.30f
    }

    companion object {
        val BUILT_INS: List<LayoutPreset> = listOf(
            LayoutPreset(
                id = "pixel_clean",
                name = "Pixel Clean",
                description = "4x5 grid, circle icons, At a Glance, search below dock",
                iconShape = IconShape.CIRCLE,
                gridPreset = GridPreset.GRID_4X5,
                themeMode = ThemeMode.PIXEL,
                dockStyle = DockStyle.TRANSPARENT,
            ),
            LayoutPreset(
                id = "minimal_amoled",
                name = "Minimal AMOLED",
                description = "True black OLED surfaces, squircle icons, compact dock",
                iconShape = IconShape.SQUIRCLE,
                gridPreset = GridPreset.GRID_4X6,
                themeMode = ThemeMode.AMOLED,
                dockStyle = DockStyle.AMOLED,
            ),
            LayoutPreset(
                id = "power_5x6",
                name = "Power Grid 5×6",
                description = "High-density 5x6 workspace with rounded icons",
                iconShape = IconShape.ROUNDED,
                gridPreset = GridPreset.GRID_5X6,
                themeMode = ThemeMode.ADAPTIVE,
                dockStyle = DockStyle.FROSTED,
            ),
            LayoutPreset(
                id = "liquid_glass",
                name = "Liquid Glass",
                description = "Translucent glass dock, soft corners, elevated drawer",
                iconShape = IconShape.SQUIRCLE,
                gridPreset = GridPreset.GRID_4X5,
                themeMode = ThemeMode.LIQUID_GLASS,
                dockStyle = DockStyle.FROSTED,
            ),
            LayoutPreset(
                id = "fossify_clean",
                name = "Fossify Clean",
                description = "Ultra-clean, feed-free, clear wallpaper, hidden search & tabs",
                iconShape = IconShape.ROUNDED,
                gridPreset = GridPreset.GRID_4X5,
                searchBarPlacement = SearchBarPlacement.HIDDEN,
                themeMode = ThemeMode.MINIMAL,
                dockStyle = DockStyle.TRANSPARENT,
                showAtAGlance = false,
                showSuggestions = false,
                showDockBackground = false,
                showBadges = false,
                showDrawerCategories = false,
                wallpaperScrimEnabled = false,
            ),
            LayoutPreset(
                id = "high_contrast",
                name = "High Contrast",
                description = "Accessible strong borders and high-legibility monochrome",
                iconShape = IconShape.ROUNDED,
                gridPreset = GridPreset.GRID_4X5,
                themeMode = ThemeMode.MONOCHROME,
                dockStyle = DockStyle.SOLID,
                highContrast = true,
            ),
        )
    }
}
