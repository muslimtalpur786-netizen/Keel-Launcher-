package dev.keel.launcher.core.apps

import android.content.Context

/** Real automatic & manual app categorizer plus launch-count tracker for Recently Used sorting. */
object AppCategories {
    val ALL_TABS = listOf("All", "Favorites", "Recent", "Social", "Media", "Tools", "Games", "Finance", "Work")
    val MANUAL_CATEGORIES = listOf("Social", "Media", "Tools", "Games", "Finance", "Work", "System")
    private const val PREFS_USAGE = "keel_launch_history"

    fun classify(pkg: String, label: String, overrides: Map<String, String> = emptyMap()): String {
        overrides[pkg]?.takeIf { it.isNotBlank() }?.let { return it }
        val s = "${pkg.lowercase()} ${label.lowercase()}"
        return when {
            listOf("whatsapp", "telegram", "discord", "instagram", "facebook", "snap", "twitter", "reddit", "signal", "messenger", "chat", "sms", "mms", "dialer", "phone", "contacts").any { s.contains(it) } -> "Social"
            listOf("music", "spotify", "youtube", "video", "camera", "gallery", "photo", "netflix", "podcast", "vlc", "audio", "media", "plex", "capcut").any { s.contains(it) } -> "Media"
            listOf("game", "playgames", "clash", "pubg", "roblox", "minecraft", "steam", "epic", "chess").any { s.contains(it) } -> "Games"
            listOf("bank", "pay", "wallet", "binance", "crypto", "easypaisa", "jazzcash", "finance", "cash", "wise", "revolut").any { s.contains(it) } -> "Finance"
            listOf("mail", "gmail", "docs", "sheets", "drive", "notion", "slack", "teams", "zoom", "calendar", "notes", "office", "pdf", "obsidian").any { s.contains(it) } -> "Work"
            else -> "Tools"
        }
    }

    fun recordLaunch(ctx: Context, pkg: String) {
        val prefs = ctx.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE)
        val count = prefs.getInt("c:$pkg", 0) + 1
        prefs.edit().putLong("t:$pkg", System.currentTimeMillis()).putInt("c:$pkg", count).apply()
    }

    fun lastLaunchedAt(ctx: Context, pkg: String): Long =
        ctx.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE).getLong("t:$pkg", 0L)

    fun launchCount(ctx: Context, pkg: String): Int =
        ctx.getSharedPreferences(PREFS_USAGE, Context.MODE_PRIVATE).getInt("c:$pkg", 0)
}
