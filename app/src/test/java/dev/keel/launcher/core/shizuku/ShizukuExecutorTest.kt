package dev.keel.launcher.core.shizuku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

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

    @Test fun runProcessSafelyHandlesTimeoutAndDestroysProcess() {
        var destroyed = false
        val hanging = object : Process() {
            override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
            override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
            override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
            override fun waitFor(): Int = 0
            override fun waitFor(timeout: Long, unit: TimeUnit): Boolean = false
            override fun exitValue(): Int = throw IllegalThreadStateException("process hasn't exited")
            override fun isAlive(): Boolean = !destroyed
            override fun destroy() { destroyed = true }
            override fun destroyForcibly(): Process { destroyed = true; return this }
        }
        val res = ShizukuBridge.runProcessSafely(hanging, timeoutSec = 1L)
        assertFalse(res.ok)
        assertEquals("Command timed out", res.output)
        assertTrue(destroyed)
    }

    @Test fun runProcessSafelyCapturesOutputWhenExitedCleanly() {
        val proc = object : Process() {
            override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
            override fun getInputStream(): InputStream = ByteArrayInputStream("applied ok\n".toByteArray())
            override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
            override fun waitFor(): Int = 0
            override fun waitFor(timeout: Long, unit: TimeUnit): Boolean = true
            override fun exitValue(): Int = 0
            override fun isAlive(): Boolean = false
            override fun destroy() = Unit
        }
        val res = ShizukuBridge.runProcessSafely(proc, timeoutSec = 1L)
        assertTrue(res.ok)
        assertEquals("applied ok", res.output)
    }

    @Test fun runProcessSafelyCatchesIllegalThreadStateException() {
        var destroyed = false
        val flaky = object : Process() {
            override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
            override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
            override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
            override fun waitFor(): Int = 0
            override fun waitFor(timeout: Long, unit: TimeUnit): Boolean = true
            override fun exitValue(): Int = throw IllegalThreadStateException("process hasn't exited")
            override fun isAlive(): Boolean = !destroyed
            override fun destroy() { destroyed = true }
            override fun destroyForcibly(): Process { destroyed = true; return this }
        }
        val res = ShizukuBridge.runProcessSafely(flaky, timeoutSec = 1L)
        assertFalse(res.ok)
        assertEquals("Command timed out", res.output)
        assertTrue(destroyed)
    }
}
