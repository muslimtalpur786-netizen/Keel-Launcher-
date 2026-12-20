package dev.keel.launcher.core.healer

import android.content.Context
import dev.keel.launcher.core.mind.OneMind

/** Saves config through ONE MIND with rollback and optional synchronous commit for critical drops/widgets. */
class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("keel_config", Context.MODE_PRIVATE)

    fun load(): KeelConfig {
        val loaded = KeelConfig.fromJson(prefs.getString(CURRENT, null))
            ?: KeelConfig.fromJson(prefs.getString(LAST_GOOD, null))
            ?: KeelConfig()
        return OneMind.publish(loaded, recordRollback = false)
    }

    fun save(config: KeelConfig, sync: Boolean = false) {
        val safe = OneMind.publish(config)
        val encoded = safe.toJson()
        if (KeelConfig.fromJson(encoded) == null) return
        val old = prefs.getString(CURRENT, null)
        val editor = prefs.edit().apply {
            if (old != null && old != encoded && KeelConfig.fromJson(old) != null) putString(LAST_GOOD, old)
            putString(CURRENT, encoded)
        }
        if (sync) editor.commit() else editor.apply()
    }

    fun hasLastGood(): Boolean = KeelConfig.fromJson(prefs.getString(LAST_GOOD, null)) != null

    fun restoreLastGood(): KeelConfig? {
        val prev = KeelConfig.fromJson(prefs.getString(LAST_GOOD, null)) ?: return null
        val safe = OneMind.publish(prev, recordRollback = false)
        prefs.edit().putString(CURRENT, safe.toJson()).commit()
        return safe
    }

    private companion object {
        const val CURRENT = "current"
        const val LAST_GOOD = "last_good"
    }
}
