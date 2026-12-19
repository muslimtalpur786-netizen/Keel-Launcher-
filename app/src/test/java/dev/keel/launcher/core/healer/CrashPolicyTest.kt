package dev.keel.launcher.core.healer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashPolicyTest {
    private val now = 1_000_000_000L

    @Test fun twoCrashesIsNotSafeMode() {
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(now - 1000, now - 500), now))
    }

    @Test fun threeRecentCrashesIsSafeMode() {
        assertTrue(CrashPolicy.shouldEnterSafeMode(listOf(now - 3000, now - 2000, now - 1000), now))
    }

    @Test fun oldCrashesAreIgnored() {
        val old = now - CrashPolicy.WINDOW_MS - 1
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(old, old, old), now))
    }

    @Test fun futureCrashesAreIgnored() {
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(now + 1000, now + 2000, now + 3000), now))
    }
}
