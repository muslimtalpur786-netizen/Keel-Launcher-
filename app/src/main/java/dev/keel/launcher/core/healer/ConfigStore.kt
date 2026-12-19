package dev.keel.launcher.core.healer

import android.content.Context

/** Saves config and keeps the previous valid copy so a corrupt file rolls back cleanly. */
class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("keel_config", Context.MODE_PRIVATE)

    fun load(): KeelConfig =
        KeelConfig.fromJson(prefs.getString(CURRENT, null))
            ?: KeelConfig.fromJson(prefs.getString(LAST_GOOD, null))
            ?: KeelConfig()

    fun save(config: KeelConfig) {
        val old = prefs.getString(CURRENT, null)
        prefs.edit().apply {
            if (KeelConfig.fromJson(old) != null) putString(LAST_GOOD, old)
            putString(CURRENT, config.toJson())
        }.apply()
    }

    private companion object {
        const val CURRENT = "current"
        const val LAST_GOOD = "last_good"
    }
}
