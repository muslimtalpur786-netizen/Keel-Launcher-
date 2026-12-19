package dev.keel.launcher.core.healer

/** Pure logic (unit-tested): when do repeated crashes mean "enter safe mode"? */
object CrashPolicy {
    const val LIMIT = 3
    const val WINDOW_MS = 5 * 60 * 1000L

    fun shouldEnterSafeMode(crashTimes: List<Long>, now: Long): Boolean =
        crashTimes.count { now >= it && now - it <= WINDOW_MS } >= LIMIT
}
