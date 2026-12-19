package dev.keel.launcher.core.healer

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** User layout & self-heal settings. Supports seamless v1 -> v2 migration. Never throws. */
data class KeelConfig(
    val dock: List<String> = emptyList(),
    val hiddenPkgs: List<String> = emptyList(),
    val homePkgs: List<String> = emptyList(),
    val customLabels: Map<String, String> = emptyMap(),
    val swipeDownNotifications: Boolean = true,
    val doubleTapLock: Boolean = true,
    val showLabels: Boolean = true,
    val showAtAGlance: Boolean = true,
    val showDockBg: Boolean = true,
    val showBadges: Boolean = true,
    val iconShape: String = "SQUIRCLE",
    val gridCols: Int = 4,
    val searchPlacement: String = "BELOW_DOCK",
    val themeMode: String = "ADAPTIVE",
    val drawerSort: String = "ALPHA",
) {
    fun toJson(): String {
        val labelsObj = JSONObject()
        customLabels.forEach { (k, v) -> labelsObj.put(k, v) }
        return JSONObject()
            .put("v", VERSION)
            .put("dock", JSONArray(dock))
            .put("hidden", JSONArray(hiddenPkgs))
            .put("homePkgs", JSONArray(homePkgs))
            .put("customLabels", labelsObj)
            .put("swipeDownNotifications", swipeDownNotifications)
            .put("doubleTapLock", doubleTapLock)
            .put("showLabels", showLabels)
            .put("showAtAGlance", showAtAGlance)
            .put("showDockBg", showDockBg)
            .put("showBadges", showBadges)
            .put("iconShape", iconShape)
            .put("gridCols", gridCols.coerceIn(4, 5))
            .put("searchPlacement", searchPlacement)
            .put("themeMode", themeMode)
            .put("drawerSort", drawerSort)
            .toString()
    }

    companion object {
        const val VERSION = 2
        const val MAX_DOCK = 5
        const val MAX_HOME = 16

        fun fromJson(raw: String?): KeelConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                val v = obj.optInt("v", -1)
                if (v != 1 && v != VERSION) return null
                val dockArr = obj.optJSONArray("dock") ?: return null
                val dock = cleanList(dockArr, MAX_DOCK)
                if (v == 1) return KeelConfig(dock = dock)
                val hidden = obj.optJSONArray("hidden")?.let { cleanList(it, 200) } ?: emptyList()
                val home = obj.optJSONArray("homePkgs")?.let { cleanList(it, MAX_HOME) } ?: emptyList()
                val labelsMap = mutableMapOf<String, String>()
                obj.optJSONObject("customLabels")?.let { lo ->
                    val keys = lo.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val valStr = lo.optString(k).trim().take(20)
                        if (valStr.isNotEmpty()) labelsMap[k] = valStr
                    }
                }
                val shape = obj.optString("iconShape", "SQUIRCLE").uppercase()
                    .takeIf { it in setOf("SQUIRCLE", "CIRCLE", "ROUNDED", "TEARDROP") } ?: "SQUIRCLE"
                val placement = obj.optString("searchPlacement", "BELOW_DOCK").uppercase()
                    .takeIf { it in setOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN") } ?: "BELOW_DOCK"
                val theme = obj.optString("themeMode", "ADAPTIVE").uppercase()
                    .takeIf { it in setOf("ADAPTIVE", "AMOLED", "FROSTED") } ?: "ADAPTIVE"
                val sort = obj.optString("drawerSort", "ALPHA").uppercase()
                    .takeIf { it in setOf("ALPHA", "RECENT") } ?: "ALPHA"
                KeelConfig(
                    dock = dock,
                    hiddenPkgs = hidden,
                    homePkgs = home,
                    customLabels = labelsMap,
                    swipeDownNotifications = obj.optBoolean("swipeDownNotifications", true),
                    doubleTapLock = obj.optBoolean("doubleTapLock", true),
                    showLabels = obj.optBoolean("showLabels", true),
                    showAtAGlance = obj.optBoolean("showAtAGlance", true),
                    showDockBg = obj.optBoolean("showDockBg", true),
                    showBadges = obj.optBoolean("showBadges", true),
                    iconShape = shape,
                    gridCols = obj.optInt("gridCols", 4).coerceIn(4, 5),
                    searchPlacement = placement,
                    themeMode = theme,
                    drawerSort = sort,
                )
            } catch (_: JSONException) {
                null
            }
        }

        private fun cleanList(arr: JSONArray, max: Int): List<String> =
            (0 until arr.length())
                .map { arr.optString(it).trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(max)
    }
}
