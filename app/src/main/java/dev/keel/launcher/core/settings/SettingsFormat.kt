package dev.keel.launcher.core.settings

/** Converts raw enum/config identifiers into clean human-readable Title Case strings for UI display. */
object SettingsFormat {
    private val SPECIAL = mapOf(
        "AMOLED" to "AMOLED",
        "MATERIAL_YOU" to "Material You",
        "LIQUID_GLASS" to "Liquid Glass",
        "PIXEL" to "Pixel",
        "ALPHA" to "A–Z (Alphabetical)",
        "RECENT_INSTALL" to "Recently installed",
        "RECENT_USED" to "Recently used",
        "CUSTOM" to "Custom order",
        "TOP_RIGHT" to "Top right",
        "TOP_LEFT" to "Top left",
        "BOTTOM_RIGHT" to "Bottom right",
        "BELOW_DOCK" to "Below dock",
        "ABOVE_DOCK" to "Above dock",
        "APP_DRAWER" to "App drawer",
        "LOCK_SCREEN" to "Lock screen",
        "TWO_FINGER_SWIPE" to "Two-finger swipe",
        "FROSTED" to "Frosted glass",
        "TRANSPARENT" to "Transparent",
        "SOLID" to "Solid",
        "SQUIRCLE" to "Squircle",
        "CIRCLE" to "Circle",
        "ROUNDED" to "Rounded",
        "TEARDROP" to "Teardrop",
        "SQUARE" to "Square",
        "DOTS" to "Dots",
        "LINE" to "Line",
        "HIDDEN" to "Hidden",
        "COUNT" to "Count",
        "DOT" to "Dot",
        "SLIDE" to "Slide",
        "FADE" to "Fade",
        "SCALE" to "Scale",
        "NONE" to "Do nothing",
        "SETTINGS" to "Open Keel settings",
        "SEARCH" to "Open search",
        "NOTIFICATIONS" to "Open notifications",
        "HEALTH" to "Open Health & help",
        "TROUBLESHOOT" to "Open OEM troubleshoot",
        "OVERVIEW" to "Workspace overview",
        "GOOGLE" to "Google",
        "DUCKDUCKGO" to "DuckDuckGo",
        "BRAVE" to "Brave",
        "STARTPAGE" to "Startpage",
        "HYPEROS" to "HyperOS",
        "MIUI" to "MIUI",
        "ONEUI" to "One UI",
        "COLOROS" to "ColorOS",
        "ORIGINOS" to "OriginOS",
        "OXYGENOS" to "OxygenOS",
        "AOSP" to "Pixel / AOSP",
    )

    fun title(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val key = raw.trim().uppercase()
        SPECIAL[key]?.let { return it }
        return raw.trim()
            .replace('-', ' ')
            .replace('_', ' ')
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { it.uppercaseChar() }
            }
    }

    fun sentence(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val key = raw.trim().uppercase()
        SPECIAL[key]?.let { return it }
        val clean = raw.trim().replace('_', ' ').lowercase()
        return clean.replaceFirstChar { it.uppercaseChar() }
    }

    fun compactRomLabel(rawRom: String): String =
        rawRom.replace("HYPEROS", "HyperOS")
            .replace("MIUI", "MIUI")
            .replace("ONEUI", "One UI")
            .replace("COLOROS", "ColorOS")
            .replace("ORIGINOS", "OriginOS")
            .replace("OXYGENOS", "OxygenOS")
            .replace("(", "")
            .replace(")", "")
            .replace("OS", "OS ")
            .replace("  ", " ")
            .trim()
}
