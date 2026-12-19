package dev.keel.launcher.core.health

import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import org.junit.Assert.assertTrue
import org.junit.Test

class TroubleshootDetectorTest {
    @Test fun detectsHyperOsGesturesBadgesAndAnimations() {
        val profile = DeviceProfile("Xiaomi", "Redmi Note 13 Pro 4G", 35, "15", OemFamily.HYPEROS, "OS3.0")
        val ids = TroubleshootDetector.detect(profile, animationsZeroed = true, badgesDisabled = true, batteryRestricted = true).map { it.id }
        assertTrue("hyperos_gestures" in ids)
        assertTrue("anim_zero" in ids)
        assertTrue("badges" in ids)
        assertTrue("battery" in ids)
    }
}
