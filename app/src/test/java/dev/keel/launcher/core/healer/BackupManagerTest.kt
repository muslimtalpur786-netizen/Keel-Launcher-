package dev.keel.launcher.core.healer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {
    @Test fun exportsAndRestoresVersionedBackup() {
        val original = KeelConfig(dock = listOf("a.b", "c.d"), themeMode = "AMOLED", iconShape = "CIRCLE")
        val exported = BackupManager.export(original, "2.0.0-keel")
        val restored = BackupManager.validateAndParse(exported)
        assertTrue(restored.ok)
        assertEquals(original, restored.config)
    }

    @Test fun rejectsCorruptJsonWithoutCrashing() {
        val res = BackupManager.validateAndParse("{broken-json")
        assertFalse(res.ok)
    }

    @Test fun rejectsUnknownBackupSchemaVersion() {
        val res = BackupManager.validateAndParse("""{"keelBackupVersion":99,"config":{"v":2,"dock":[]}}""")
        assertFalse(res.ok)
    }
}
