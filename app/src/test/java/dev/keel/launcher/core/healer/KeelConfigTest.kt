
package dev.keel.launcher.core.healer

import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.widgets.WidgetPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeelConfigTest {

    @Test
    fun roundTripV3() {
        val config = KeelConfig(
            dock = listOf("a.b", "c.d"),
            hiddenPkgs = listOf("x.y"),
            pages = listOf(
                listOf("p.1", "p.2"),
                listOf("p.3")
            ),
            folders = listOf(
                LauncherFolder(
                    "f1", "Media", listOf("m.1"),
                    "#2C1E3F", "GLASS", 0, 3
                )
            ),
            widgets = listOf(
                WidgetPlacement(42, 0, 160, "Clock")
            ),
            themeMode = "AMOLED",
            accentHex = "#60A5FA",
            swipeDownAction = "SEARCH",
            badgeStyle = "DOT"
        )

        assertEquals(config, KeelConfig.fromJson(config.toJson()))
    }

    @Test
    fun migratesV1AndV2() {
        val v1 = """{"v":1,"dock":["a.b","c.d"]}"""

        assertEquals(
            listOf("a.b", "c.d"),
            KeelConfig.fromJson(v1)?.dock
        )

        val v2 = """{"v":2,"dock":["a","b"],"drawerSort":"RECENT","themeMode":"FROSTED"}"""
        val parsed = KeelConfig.fromJson(v2)

        assertEquals("RECENT_INSTALL", parsed?.drawerSort)
        assertEquals("FROSTED", parsed?.themeMode)
    }

    @Test
    fun garbageReturnsNull() {
        assertNull(KeelConfig.fromJson("{not json"))
        assertNull(KeelConfig.fromJson(""))
        assertNull(KeelConfig.fromJson(null))
    }

    @Test
    fun wrongVersionReturnsNull() {
        assertNull(
            KeelConfig.fromJson("""{"v":99,"dock":[]}""")
        )
    }

    @Test
    fun v2DockCapsAtFiveAndV3CapsAtEight() {
        val rawV2 =
            """{"v":2,"dock":["a","a","","b","c","d","e","f"]}"""

        assertEquals(
            listOf("a", "b", "c", "d", "e"),
            KeelConfig.fromJson(rawV2)?.dock
        )

        val rawV3 =
            """{"v":3,"dock":["a","b","c","d","e","f","g","h","i"]}"""

        assertEquals(
            listOf("a", "b", "c", "d", "e", "f", "g", "h"),
            KeelConfig.fromJson(rawV3)?.dock
        )
    }
}
