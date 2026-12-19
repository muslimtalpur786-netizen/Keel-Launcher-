package dev.keel.launcher.core.healer

import android.content.Context

/**
 * Records crashes and flips Keel into safe mode after a crash loop.
 * Safe mode = default config, no saving. User exits it manually.
 */
class CrashGuard(context: Context) {
    private val prefs = context.getSharedPreferences("keel_crash", Context.MODE_PRIVATE)

    val isSafeMode: Boolean get() = prefs.getBoolean(KEY_SAFE, false)
    val lastCrash: String? get() = prefs.getString(KEY_LAST, null)

    fun install() {
        if (CrashPolicy.shouldEnterSafeMode(times(), System.currentTimeMillis())) {
            prefs.edit().putBoolean(KEY_SAFE, true).apply()
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                record(error)
            } catch (_: Throwable) {
                // never let the recorder itself crash
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Called once the home screen has stayed alive for a few seconds. */
    fun markStable() {
        if (!isSafeMode) prefs.edit().remove(KEY_TIMES).apply()
    }

    fun exitSafeMode() {
        prefs.edit().remove(KEY_TIMES).putBoolean(KEY_SAFE, false).apply()
    }

    private fun times(): List<Long> =
        (prefs.getString(KEY_TIMES, "") ?: "").split(",").mapNotNull { it.toLongOrNull() }

    private fun record(error: Throwable) {
        val all = (times() + System.currentTimeMillis()).takeLast(10)
        val frames = error.stackTrace.take(5).joinToString("\n") { "  at $it" }
        prefs.edit()
            .putString(KEY_TIMES, all.joinToString(","))
            .putString(KEY_LAST, "${error.javaClass.name}: ${error.message}\n$frames")
            .commit() // synchronous: the process is about to die
    }

    private companion object {
        const val KEY_SAFE = "safe"
        const val KEY_TIMES = "times"
        const val KEY_LAST = "last"
    }
}
