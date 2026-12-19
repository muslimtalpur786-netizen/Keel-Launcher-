package dev.keel.launcher.core.device

import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAdaptationEngineTest {
    @Test fun hyperOs120HzTunesBlurAndSafeNav() {
        val profile = DeviceProfile("Xiaomi", "23117RA68G", 36, "16", OemFamily.HYPEROS, "OS3.0")
        val plan = DeviceAdaptationEngine.computePlan(profile, density = 2.75f, screenWidthDp = 392, refreshRateHz = 120f)
        assertTrue(plan.isHighRefresh)
        assertTrue(plan.safeNavRecommended)
        assertEquals(16, plan.optimalBlurPx)
        assertEquals(7, plan.recommendedIconPaddingDp)
        assertEquals(10, plan.recommendedDockSpacingDp)
        assertTrue(plan.summary().contains("120Hz"))
    }

    @Test fun preAndroid12DisablesBlur() {
        val profile = DeviceProfile("Google", "Pixel 4", 30, "11", OemFamily.AOSP, null)
        val plan = DeviceAdaptationEngine.computePlan(profile, density = 2.75f, screenWidthDp = 392, refreshRateHz = 60f)
        assertFalse(plan.isHighRefresh)
        assertFalse(plan.safeNavRecommended)
        assertEquals(0, plan.optimalBlurPx)
    }

    @Test fun narrowScreenUsesCompactIconPadding() {
        val profile = DeviceProfile("Google", "Pixel 4a", 36, "16", OemFamily.AOSP, null)
        val plan = DeviceAdaptationEngine.computePlan(profile, density = 2.75f, screenWidthDp = 350, refreshRateHz = 90f)
        assertEquals(5, plan.recommendedIconPaddingDp)
    }
}
