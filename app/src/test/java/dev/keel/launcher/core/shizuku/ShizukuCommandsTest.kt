package dev.keel.launcher.core.shizuku

import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuCommandsTest {
    @Test fun everyCommandHasNonEmptyApplyAndRollback() {
        ShizukuCommandId.entries.forEach { id ->
            val pair = ShizukuCommands.build(id, "dev.keel.launcher")
            assertTrue(pair.apply.isNotBlank())
            assertTrue(pair.rollback.isNotBlank())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShellInjectionPackage() {
        ShizukuCommands.build(ShizukuCommandId.EXEMPT_DOZE, "dev.keel; rm -rf /")
    }
}
