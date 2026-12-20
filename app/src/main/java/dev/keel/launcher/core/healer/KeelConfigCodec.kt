package dev.keel.launcher.core.healer

import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.widgets.WidgetPlacement
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Strict JSON serializer/parser for KeelConfig v1, v2, and v3. Never throws. */
object KeelConfigCodec {
    private val HEX_COLOR = Regex("^#[0-9A-Fa-f]{6}$")

    fun encode(c: KeelConfig): String {
        val pagesArr = JSONArray().apply {
            c.pages.forEach { page -> put(JSONArray(page)) }
        }
        return JSONObject()
            .put("v", KeelConfig.VERSION)
            .put("dock", JSONArray(c.dock))
            .put("hidden", JSONArray(c.hiddenPkgs))
            .put("homePkgs", JSONArray(c.homePkgs))
            .put("pages", pagesArr)
            .put("homePositions", encodeStringMap(c.homePositions))
            .put("defaultPage", c.defaultPage.coerceAtLeast(0))
            .put("infiniteScroll", c.infiniteScroll)
            .put("workspaceLocked", c.workspaceLocked)
            .put("pageIndicatorStyle", c.pageIndicatorStyle)
            .put("gridCols", c.gridCols.coerceIn(3, 7))
            .put("gridRows", c.gridRows.coerceIn(4, 7))
            .put("homeMarginDp", c.homeMarginDp.coerceIn(0, 48))
            .put("homeIconPaddingDp", c.homeIconPaddingDp.coerceIn(0, 32))
            .put("iconSizeDp", c.iconSizeDp.coerceIn(24, 96))
            .put("labelSizeSp", c.labelSizeSp.coerceIn(9, 16))
            .put("showLabels", c.showLabels)
            .put("showAtAGlance", c.showAtAGlance)
            .put("showGlanceStatusChip", c.showGlanceStatusChip)
            .put("showQuickHealthButton", c.showQuickHealthButton)
            .put("showQuickSettingsButton", c.showQuickSettingsButton)
            .put("showClock", c.showClock)
            .put("showDate", c.showDate)
            .put("clockSizeSp", c.clockSizeSp.coerceIn(36, 80))
            .put("clockAlign", c.clockAlign)
            .put("wallpaperScrimEnabled", c.wallpaperScrimEnabled)
            .put("wallpaperScrimOpacity", c.wallpaperScrimOpacity.coerceIn(0, 85))
            .put("wallpaperScrimColorHex", hexOr(c.wallpaperScrimColorHex, "#000000"))
            .put("customLabels", encodeStringMap(c.customLabels))
            .put("hiddenLabelPkgs", JSONArray(c.hiddenLabelPkgs))
            .put("customIconSizes", JSONObject().apply { c.customIconSizes.forEach { (k, v) -> put(k, v) } })
            .put("perAppCategories", encodeStringMap(c.perAppCategories))
            .put("favoritePkgs", JSONArray(c.favoritePkgs))
            .put("folders", FolderStore.toJsonArray(c.folders))
            .put("widgets", WidgetPlacement.toJsonArray(c.widgets))
            .put("dockEnabled", c.dockEnabled)
            .put("dockCols", c.dockCols.coerceIn(2, KeelConfig.MAX_DOCK))
            .put("dockHeightDp", c.dockHeightDp.coerceIn(44, 140))
            .put("dockMarginDp", c.dockMarginDp.coerceIn(0, 64))
            .put("dockRadiusDp", c.dockRadiusDp.coerceIn(0, 64))
            .put("dockPaddingDp", c.dockPaddingDp.coerceIn(0, 40))
            .put("dockIconSizeDp", c.dockIconSizeDp.coerceIn(24, 96))
            .put("dockStyle", c.dockStyle)
            .put("dockEdgeToEdge", c.dockEdgeToEdge)
            .put("showDockBg", c.showDockBg)
            .put("dockShowLabels", c.dockShowLabels)
            .put("drawerCols", c.drawerCols.coerceIn(4, 6))
            .put("drawerSort", c.drawerSort)
            .put("drawerAnim", c.drawerAnim)
            .put("drawerAlpha", c.drawerAlpha.coerceIn(35, 100))
            .put("blurAmount", c.blurAmount.coerceIn(0, 32))
            .put("showDrawerCategories", c.showDrawerCategories)
            .put("showDrawerRecent", c.showDrawerRecent)
            .put("showDrawerFavorites", c.showDrawerFavorites)
            .put("showDrawerLabels", c.showDrawerLabels)
            .put("autoOpenKeyboardOnDrawer", c.autoOpenKeyboardOnDrawer)
            .put("drawerScrollBar", c.drawerScrollBar)
            .put("searchPlacement", c.searchPlacement)
            .put("searchProvider", c.searchProvider)
            .put("customSearchUrl", c.customSearchUrl)
            .put("searchSuggestions", c.searchSuggestions)
            .put("searchHistory", JSONArray(c.searchHistory.take(15)))
            .put("themeMode", c.themeMode)
            .put("themeSurfaceOpacity", c.themeSurfaceOpacity.coerceIn(35, 100))
            .put("accentHex", c.accentHex)
            .put("iconShape", c.iconShape)
            .put("iconPackPkg", c.iconPackPkg)
            .put("monochromeIcons", c.monochromeIcons)
            .put("themedIcons", c.themedIcons)
            .put("textScale", c.textScale.coerceIn(85, 125))
            .put("highContrast", c.highContrast)
            .put("animDurationMs", c.animDurationMs.coerceIn(0, 450))
            .put("motionIntensity", c.motionIntensity.coerceIn(50, 150))
            .put("springDamping", c.springDamping.coerceIn(40, 100))
            .put("reducedMotion", c.reducedMotion)
            .put("hapticEnabled", c.hapticEnabled)
            .put("swipeDownNotifications", c.swipeDownNotifications)
            .put("doubleTapLock", c.doubleTapLock)
            .put("swipeUpAction", c.swipeUpAction)
            .put("swipeDownAction", c.swipeDownAction)
            .put("doubleTapAction", c.doubleTapAction)
            .put("twoFingerSwipeAction", c.twoFingerSwipeAction)
            .put("pinchInAction", c.pinchInAction)
            .put("pinchOutAction", c.pinchOutAction)
            .put("dockSwipeUpAction", c.dockSwipeUpAction)
            .put("quickLaunchAppPkg", c.quickLaunchAppPkg)
            .put("longPressAction", c.longPressAction)
            .put("showBadges", c.showBadges)
            .put("badgeStyle", c.badgeStyle)
            .put("badgeColorHex", c.badgeColorHex)
            .put("badgeSizeDp", c.badgeSizeDp.coerceIn(8, 24))
            .put("badgePosition", c.badgePosition)
            .put("checkUpdatesEnabled", c.checkUpdatesEnabled)
            .put("devOverlay", c.devOverlay)
            .toString()
    }

    fun decode(raw: String?): KeelConfig? {
        if (raw.isNullOrBlank()) return null
        return try {
            val o = JSONObject(raw)
            val v = o.optInt("v", -1)
            if (v !in 1..KeelConfig.VERSION) return null
            val dockArr = o.optJSONArray("dock") ?: return null
            val maxDock = if (v == 2) 5 else KeelConfig.MAX_DOCK
            val dock = cleanList(dockArr, maxDock)
            if (v == 1) return KeelConfig(dock = dock)

            val pages = mutableListOf<List<String>>()
            o.optJSONArray("pages")?.let { pa ->
                for (i in 0 until minOf(pa.length(), 10)) {
                    pa.optJSONArray(i)?.let { pages.add(cleanList(it, KeelConfig.MAX_HOME)) }
                }
            }
            val sizesMap = mutableMapOf<String, Int>()
            o.optJSONObject("customIconSizes")?.let { so ->
                val it = so.keys()
                while (it.hasNext()) {
                    val k = it.next()
                    sizesMap[k] = so.optInt(k, 52).coerceIn(24, 96)
                }
            }
            val sortRaw = o.optString("drawerSort", "ALPHA").uppercase().let {
                if (it == "RECENT") "RECENT_INSTALL" else it
            }
            KeelConfig(
                dock = dock,
                hiddenPkgs = cleanList(o.optJSONArray("hidden"), 250),
                homePkgs = cleanList(o.optJSONArray("homePkgs"), KeelConfig.MAX_HOME),
                pages = pages,
                homePositions = decodeStringMap(o.optJSONObject("homePositions"), 16),
                defaultPage = o.optInt("defaultPage", 0).coerceAtLeast(0),
                infiniteScroll = o.optBoolean("infiniteScroll", false),
                workspaceLocked = o.optBoolean("workspaceLocked", false),
                pageIndicatorStyle = enumOr(o, "pageIndicatorStyle", "DOTS", PageIndicatorStyle.entries.map { it.name }),
                gridCols = o.optInt("gridCols", 4).coerceIn(3, 7),
                gridRows = o.optInt("gridRows", 5).coerceIn(4, 7),
                homeMarginDp = o.optInt("homeMarginDp", 14).coerceIn(0, 48),
                homeIconPaddingDp = o.optInt("homeIconPaddingDp", 8).coerceIn(0, 32),
                iconSizeDp = o.optInt("iconSizeDp", 52).coerceIn(24, 96),
                labelSizeSp = o.optInt("labelSizeSp", 12).coerceIn(9, 16),
                showLabels = o.optBoolean("showLabels", true),
                showAtAGlance = o.optBoolean("showAtAGlance", true),
                showGlanceStatusChip = o.optBoolean("showGlanceStatusChip", false),
                showQuickHealthButton = o.optBoolean("showQuickHealthButton", false),
                showQuickSettingsButton = o.optBoolean("showQuickSettingsButton", false),
                showClock = o.optBoolean("showClock", true),
                showDate = o.optBoolean("showDate", true),
                clockSizeSp = o.optInt("clockSizeSp", 56).coerceIn(36, 80),
                clockAlign = enumOr(o, "clockAlign", "START", listOf("START", "CENTER", "END")),
                wallpaperScrimEnabled = o.optBoolean("wallpaperScrimEnabled", false),
                wallpaperScrimOpacity = o.optInt("wallpaperScrimOpacity", 35).coerceIn(0, 85),
                wallpaperScrimColorHex = hexOr(o.optString("wallpaperScrimColorHex", "#000000"), "#000000"),
                customLabels = decodeStringMap(o.optJSONObject("customLabels"), 24),
                hiddenLabelPkgs = cleanList(o.optJSONArray("hiddenLabelPkgs"), 250),
                customIconSizes = sizesMap,
                perAppCategories = decodeStringMap(o.optJSONObject("perAppCategories"), 20),
                favoritePkgs = cleanList(o.optJSONArray("favoritePkgs"), 60),
                folders = FolderStore.fromJsonArray(o.optJSONArray("folders")),
                widgets = WidgetPlacement.fromJsonArray(o.optJSONArray("widgets")),
                dockEnabled = o.optBoolean("dockEnabled", true),
                dockCols = o.optInt("dockCols", 5).coerceIn(2, KeelConfig.MAX_DOCK),
                dockHeightDp = o.optInt("dockHeightDp", 76).coerceIn(44, 140),
                dockMarginDp = o.optInt("dockMarginDp", 12).coerceIn(0, 64),
                dockRadiusDp = o.optInt("dockRadiusDp", 28).coerceIn(0, 64),
                dockPaddingDp = o.optInt("dockPaddingDp", 8).coerceIn(0, 40),
                dockIconSizeDp = o.optInt("dockIconSizeDp", 46).coerceIn(24, 96),
                dockStyle = enumOr(o, "dockStyle", "FROSTED", DockStyle.entries.map { it.name }),
                dockEdgeToEdge = o.optBoolean("dockEdgeToEdge", false),
                showDockBg = o.optBoolean("showDockBg", true),
                dockShowLabels = o.optBoolean("dockShowLabels", false),
                drawerCols = o.optInt("drawerCols", 4).coerceIn(4, 6),
                drawerSort = sortRaw.takeIf { s -> s in DrawerSort.entries.map { it.name } } ?: "ALPHA",
                drawerAnim = enumOr(o, "drawerAnim", "SLIDE", DrawerAnim.entries.map { it.name }),
                drawerAlpha = o.optInt("drawerAlpha", 68).coerceIn(35, 100),
                blurAmount = o.optInt("blurAmount", 18).coerceIn(0, 32),
                showDrawerCategories = o.optBoolean("showDrawerCategories", true),
                showDrawerRecent = o.optBoolean("showDrawerRecent", true),
                showDrawerFavorites = o.optBoolean("showDrawerFavorites", true),
                showDrawerLabels = o.optBoolean("showDrawerLabels", true),
                autoOpenKeyboardOnDrawer = o.optBoolean("autoOpenKeyboardOnDrawer", false),
                drawerScrollBar = o.optBoolean("drawerScrollBar", true),
                searchPlacement = enumOr(o, "searchPlacement", "BELOW_DOCK", SearchBarPlacement.entries.map { it.name }),
                searchProvider = enumOr(o, "searchProvider", "GOOGLE", listOf("GOOGLE", "DUCKDUCKGO", "BRAVE", "STARTPAGE", "CUSTOM")),
                customSearchUrl = o.optString("customSearchUrl", "").trim().take(200),
                searchSuggestions = o.optBoolean("searchSuggestions", true),
                searchHistory = cleanList(o.optJSONArray("searchHistory"), 15),
                themeMode = enumOr(o, "themeMode", "ADAPTIVE", ThemeMode.entries.map { it.name }),
                themeSurfaceOpacity = o.optInt("themeSurfaceOpacity", 85).coerceIn(35, 100),
                accentHex = hexOr(o.optString("accentHex", "#FFB84D"), "#FFB84D"),
                iconShape = enumOr(o, "iconShape", "SQUIRCLE", IconShape.entries.map { it.name }),
                iconPackPkg = o.optString("iconPackPkg", "").trim().take(120),
                monochromeIcons = o.optBoolean("monochromeIcons", false),
                themedIcons = o.optBoolean("themedIcons", false),
                textScale = o.optInt("textScale", 100).coerceIn(85, 125),
                highContrast = o.optBoolean("highContrast", false),
                animDurationMs = o.optInt("animDurationMs", 180).coerceIn(0, 450),
                motionIntensity = o.optInt("motionIntensity", 100).coerceIn(50, 150),
                springDamping = o.optInt("springDamping", 78).coerceIn(40, 100),
                reducedMotion = o.optBoolean("reducedMotion", false),
                hapticEnabled = o.optBoolean("hapticEnabled", true),
                swipeDownNotifications = o.optBoolean("swipeDownNotifications", true),
                doubleTapLock = o.optBoolean("doubleTapLock", true),
                swipeUpAction = enumOr(o, "swipeUpAction", "APP_DRAWER", GestureAction.entries.map { it.name }),
                swipeDownAction = enumOr(o, "swipeDownAction", "NOTIFICATIONS", GestureAction.entries.map { it.name }),
                doubleTapAction = enumOr(o, "doubleTapAction", "LOCK_SCREEN", GestureAction.entries.map { it.name }),
                twoFingerSwipeAction = enumOr(o, "twoFingerSwipeAction", "SEARCH", GestureAction.entries.map { it.name }),
                pinchInAction = enumOr(o, "pinchInAction", "OVERVIEW", GestureAction.entries.map { it.name }),
                pinchOutAction = enumOr(o, "pinchOutAction", "SETTINGS", GestureAction.entries.map { it.name }),
                dockSwipeUpAction = enumOr(o, "dockSwipeUpAction", "APP_DRAWER", GestureAction.entries.map { it.name }),
                quickLaunchAppPkg = o.optString("quickLaunchAppPkg", "").trim().take(160),
                longPressAction = o.optString("longPressAction", "STUDIO").uppercase().takeIf { it in listOf("STUDIO", "SETTINGS", "OVERVIEW", "NONE") } ?: "STUDIO",
                showBadges = o.optBoolean("showBadges", true),
                badgeStyle = enumOr(o, "badgeStyle", "COUNT", BadgeStyle.entries.map { it.name }),
                badgeColorHex = hexOr(o.optString("badgeColorHex", "#FFB84D"), "#FFB84D"),
                badgeSizeDp = o.optInt("badgeSizeDp", 18).coerceIn(8, 24),
                badgePosition = enumOr(o, "badgePosition", "TOP_RIGHT", BadgePosition.entries.map { it.name }),
                checkUpdatesEnabled = o.optBoolean("checkUpdatesEnabled", true),
                devOverlay = o.optBoolean("devOverlay", false),
            )
        } catch (_: JSONException) {
            null
        }
    }

    private fun enumOr(o: JSONObject, key: String, fallback: String, allowed: List<String>): String =
        o.optString(key, fallback).uppercase().takeIf { it in allowed } ?: fallback

    private fun hexOr(raw: String, fallback: String): String =
        raw.trim().takeIf { HEX_COLOR.matches(it) } ?: fallback

    private fun cleanList(arr: JSONArray?, max: Int): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotBlank() }.distinct().take(max)
    }

    private fun encodeStringMap(map: Map<String, String>): JSONObject =
        JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }

    private fun decodeStringMap(obj: JSONObject?, maxLen: Int): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k).trim().take(maxLen)
            if (v.isNotEmpty()) out[k] = v
        }
        return out
    }
}
