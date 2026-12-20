package dev.keel.launcher.home

import dev.keel.launcher.core.shizuku.ShellResult
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureEngineTest {
    @Test fun formatsSuccessTimeoutUnavailableAndFailureMessages() {
        assertEquals("", GestureEngine.formatShizukuFailure("Lock screen", ShellResult(true, "ok")))
        assertEquals(
            "Lock screen timed out safely",
            GestureEngine.formatShizukuFailure("Lock screen", ShellResult(false, "Command timed out")),
        )
        assertEquals(
            "Shizuku is not ready",
            GestureEngine.formatShizukuFailure("Lock screen", ShellResult(false, "Shizuku is not connected or authorized")),
        )
        assertEquals(
            "Lock screen failed",
            GestureEngine.formatShizukuFailure("Lock screen", ShellResult(false, "")),
        )
        assertEquals(
            "Lock screen failed: exit 1",
            GestureEngine.formatShizukuFailure("Lock screen", ShellResult(false, "exit 1")),
        )
    }
}
