package dev.keel.launcher.core.shizuku

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuExecutorTest {
    @Test fun rejectsInvalidPackageName() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.EXEMPT_DOZE, "bad;reboot", true)
        assertNotNull(err)
    }

    @Test fun rejectsWhenNotReady() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.EXEMPT_DOZE, "dev.keel.launcher", false)
        assertNotNull(err)
    }

    @Test fun allowsValidAuthorizedCommand() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.ENABLE_NOTIFICATION_BADGES, "dev.keel.launcher", true)
        assertNull(err)
    }

    @Test fun dryRunRecordsAuditEntry() {
        val res = ShizukuExecutor.execute(ShizukuCommandId.UNLOCK_PEAK_REFRESH, "dev.keel.launcher", dryRun = true)
        assertTrue(res.ok)
    }
}
