package dev.keel.launcher.core.healer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeelConfigTest {
    @Test fun roundTrip() {
        val c = KeelConfig(listOf("a.b", "c.d"))
        assertEquals(c, KeelConfig.fromJson(c.toJson()))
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
        val raw = """{"v":1,"dock":["a","a","","b","c","d","e","f"]}"""
        assertEquals(listOf("a", "b", "c", "d", "e"), KeelConfig.fromJson(raw)?.dock)
    }
}
