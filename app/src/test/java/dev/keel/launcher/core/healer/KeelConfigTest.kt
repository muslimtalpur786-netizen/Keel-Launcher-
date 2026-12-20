package dev.keel.launcher.core.healer

import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.widgets.WidgetPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeelConfigTest {
    @Test fun roundTripV3() {
        val c = KeelConfig(
            dock = listOf("a.b", "c.d"),
            hiddenPkgs = listOf("x.y"),
            pages = listOf(listOf("p.1", "p.2"), listOf("p.3")),
            folders = listOf(LauncherFolder("f1", "Media", listOf("m.1"), "#2C1E3F", "GLASS", 0, 3)),
            widgets = listOf(WidgetPlacement(42, 0, 160, "Clock")),
            iconSizeDp = 84,
            dockCols = 7,
            dockHeightDp = 112,
            dockMarginDp = 24,
            dockRadiusDp = 52,
            dockPaddingDp = 28,
            dockIconSizeDp = 72,
            themeMode = "AMOLED",
            accentHex = "#60A5FA",
            swipeDownAction = "SEARCH",
            badgeStyle = "DOT",
        )
        assertEquals(c, KeelConfig.fromJson(c.toJson()))
    }

    @Test fun migratesV1AndV2() {
        val v1 = """{"v":1,"dock":["a.b","c.d"]}"""
        assertEquals(listOf("a.b", "c.d"), KeelConfig.fromJson(v1)?.dock)
        val v2 = """{"v":2,"dock":["a","b"],"drawerSort":"RECENT","themeMode":"FROSTED"}"""
        val parsed = KeelConfig.fromJson(v2)
        assertEquals("RECENT_INSTALL", parsed?.drawerSort)
        assertEquals("FROSTED", parsed?.themeMode)
    }

    @Test fun garbageReturnsNull() {
        assertNull(KeelConfig.fromJson("{not json"))
        assertNull(KeelConfig.fromJson(""))
        assertNull(KeelConfig.fromJson(null))
    }

    @Test fun wrongVersionReturnsNull() {
        assertNull(KeelConfig.fromJson("""{"v":99,"dock":[]}"""))
    }

    @Test fun v2DockCapsAtFiveAndV3CapsAtEight() {
        val rawV2 = """{"v":2,"dock":["a","a","","b","c","d","e","f"]}"""
        assertEquals(listOf("a", "b", "c", "d", "e"), KeelConfig.fromJson(rawV2)?.dock)
        val rawV3 = """{"v":3,"dock":["a","b","c","d","e","f","g","h","i"]}"""
        assertEquals(listOf("a", "b", "c", "d", "e", "f", "g", "h"), KeelConfig.fromJson(rawV3)?.dock)
    }

    @Test fun phase02DefaultsDisableScrimAndHideHeaderShortcuts() {
        val d = KeelConfig()
        assertEquals(false, d.wallpaperScrimEnabled)
        assertEquals(35, d.wallpaperScrimOpacity)
        assertEquals("#000000", d.wallpaperScrimColorHex)
        assertEquals(false, d.showGlanceStatusChip)
        assertEquals(false, d.showQuickHealthButton)
        assertEquals(false, d.showQuickSettingsButton)
    }

    @Test fun scrimOpacityAndColorValidateAndPersist() {
        val custom = KeelConfig(
            wallpaperScrimEnabled = true,
            wallpaperScrimOpacity = 55,
            wallpaperScrimColorHex = "#1A1A22",
            showGlanceStatusChip = true,
            showQuickHealthButton = true,
            showQuickSettingsButton = true,
        )
        val parsed = KeelConfig.fromJson(custom.toJson())
        assertEquals(custom, parsed)

        val rawBad = """{"v":3,"dock":[],"wallpaperScrimEnabled":true,"wallpaperScrimOpacity":140,"wallpaperScrimColorHex":"blue"}"""
        val safe = KeelConfig.fromJson(rawBad)
        assertEquals(true, safe?.wallpaperScrimEnabled)
        assertEquals(85, safe?.wallpaperScrimOpacity)
        assertEquals("#000000", safe?.wallpaperScrimColorHex)

        val rawNeg = """{"v":3,"dock":[],"wallpaperScrimOpacity":-12}"""
        assertEquals(0, KeelConfig.fromJson(rawNeg)?.wallpaperScrimOpacity)
    }

    @Test fun legacyV1V2V3WithoutPhase02FieldsLoadSafeDefaults() {
        val v1 = KeelConfig.fromJson("""{"v":1,"dock":["a"]}""")
        val v2 = KeelConfig.fromJson("""{"v":2,"dock":["a"]}""")
        val legacyV3 = KeelConfig.fromJson("""{"v":3,"dock":["a"],"themeMode":"AMOLED"}""")
        listOf(v1, v2, legacyV3).forEach { cfg ->
            assertEquals(false, cfg?.wallpaperScrimEnabled)
            assertEquals(false, cfg?.showQuickHealthButton)
            assertEquals(false, cfg?.showQuickSettingsButton)
            assertEquals(false, cfg?.showGlanceStatusChip)
        }
        assertEquals("AMOLED", legacyV3?.themeMode)
    }

    @Test fun nexus40FieldsRoundTripAndClamp() {
        val custom = KeelConfig(
            showDate = false,
            clockSizeSp = 68,
            clockAlign = "CENTER",
            themeMode = "TRANSPARENT",
            themeSurfaceOpacity = 62,
            motionIntensity = 125,
            springDamping = 64,
            dockSwipeUpAction = "SEARCH",
            quickLaunchAppPkg = "com.example.cam",
            longPressAction = "STUDIO",
        )
        assertEquals(custom, KeelConfig.fromJson(custom.toJson()))

        val clamped = KeelConfig.fromJson(
            """{"v":3,"dock":[],"clockSizeSp":120,"clockAlign":"INVALID","themeMode":"MINIMAL","themeSurfaceOpacity":10,"motionIntensity":500,"springDamping":5}""",
        )
        assertEquals(80, clamped?.clockSizeSp)
        assertEquals("START", clamped?.clockAlign)
        assertEquals("MINIMAL", clamped?.themeMode)
        assertEquals(35, clamped?.themeSurfaceOpacity)
        assertEquals(150, clamped?.motionIntensity)
        assertEquals(40, clamped?.springDamping)
    }
}
