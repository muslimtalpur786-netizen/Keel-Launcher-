package dev.keel.launcher.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * ThemeRepository manages theme settings.
 * Uses SharedPreferences as the backing store with Flow API.
 * Migrates from the existing SharedPreferences-based KeelConfig theme fields.
 */
class ThemeRepository(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("keel_theme_store", Context.MODE_PRIVATE)

    private val THEME_MODE_KEY = "theme_mode"
    private val ACCENT_HEX_KEY = "accent_hex"
    private val ICON_SHAPE_KEY = "icon_shape"
    private val GRID_COLS_KEY = "grid_cols"
    private val GRID_ROWS_KEY = "grid_rows"

    data class ThemeSettings(
        val themeMode: String = "AMOLED",
        val accentHex: String = "#FFFFB84D",
        val iconShape: String = "SQUIRCLE",
        val gridCols: Int = 4,
        val gridRows: Int = 5
    )

    /** Observe theme settings as a Flow. */
    fun observeThemeSettings(): Flow<ThemeSettings> = flow {
        emit(loadSettings())
    }

    /** Load current theme settings. */
    fun loadSettings(): ThemeSettings =
        ThemeSettings(
            themeMode = prefs.getString(THEME_MODE_KEY, "AMOLED") ?: "AMOLED",
            accentHex = prefs.getString(ACCENT_HEX_KEY, "#FFFFB84D") ?: "#FFFFB84D",
            iconShape = prefs.getString(ICON_SHAPE_KEY, "SQUIRCLE") ?: "SQUIRCLE",
            gridCols = prefs.getInt(GRID_COLS_KEY, 4),
            gridRows = prefs.getInt(GRID_ROWS_KEY, 5)
        )

    /** Save theme settings. */
    fun saveThemeSettings(settings: ThemeSettings) {
        val editor = prefs.edit()
        editor.putString(THEME_MODE_KEY, settings.themeMode)
        editor.putString(ACCENT_HEX_KEY, settings.accentHex)
        editor.putString(ICON_SHAPE_KEY, settings.iconShape)
        editor.putInt(GRID_COLS_KEY, settings.gridCols)
        editor.putInt(GRID_ROWS_KEY, settings.gridRows)
        editor.apply()
    }
}
