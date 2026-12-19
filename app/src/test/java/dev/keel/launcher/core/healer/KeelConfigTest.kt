package dev.keel.launcher.core.healer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeelConfigTest {
    @Test fun roundTripV2() {
        val c = KeelConfig(dock = listOf("a.b", "c.d"), hiddenPkgs = listOf("x.y"))
        assertEquals(c, KeelConfig.fromJson(c.toJson()))
    }

    @Test fun migratesV1() {
        val v1 = """{"v":1,"dock":["a.b","c.d"]}"""
        assertEquals(listOf("a.b", "c.d"), KeelConfig.fromJson(v1)?.dock)
    }

    @Test fun garbageReturnsNull() {
        assertNull(KeelConfig.fromJson("{not json"))
        assertNull(KeelConfig.fromJson(""))
        assertNull(KeelConfig.fromJson(null))
    }

    @Test fun wrongVersionReturnsNull() {
        assertNull(KeelConfig.fromJson("""{"v":99,"dock":[]}"""))
    }

    @Test fun dockIsCleaned() {
        val raw = """{"v":2,"dock":["a","a","","b","c","d","e","f"]}"""
        assertEquals(listOf("a", "b", "c", "d", "e"), KeelConfig.fromJson(raw)?.dock)
    }
}
