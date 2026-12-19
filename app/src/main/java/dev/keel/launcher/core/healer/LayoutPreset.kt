package dev.keel.launcher.core.healer

enum class IconShape { SQUIRCLE, CIRCLE, ROUNDED, TEARDROP }
enum class GridPreset(val cols: Int, val rows: Int) { GRID_4X5(4, 5), GRID_5X5(5, 5), GRID_5X6(5, 6) }
enum class SearchBarPlacement { BELOW_DOCK, ABOVE_DOCK, HIDDEN }
enum class ThemeMode { ADAPTIVE, AMOLED, FROSTED }

data class LayoutPreset(
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val gridPreset: GridPreset = GridPreset.GRID_4X5,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.BELOW_DOCK,
    val themeMode: ThemeMode = ThemeMode.ADAPTIVE,
    val showAtAGlance: Boolean = true,
    val showSuggestions: Boolean = true,
    val showDockBackground: Boolean = true,
    val showBadges: Boolean = true,
) {
    fun cornerRadiusRatio(): Float = when (iconShape) {
        IconShape.CIRCLE -> 0.50f
        IconShape.ROUNDED -> 0.22f
        IconShape.TEARDROP -> 0.44f
        IconShape.SQUIRCLE -> 0.30f
    }
}
