package dev.keel.launcher.core.anim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpringPhysicsTest {
    @Test fun dampedSpringStartsAtZeroEndsAtOneAndOvershootsSmoothlyWhenBouncy() {
        assertEquals(0f, SpringPhysics.sample(0f), 0.0001f)
        assertEquals(1f, SpringPhysics.sample(1f), 0.0001f)
        val mid = SpringPhysics.sample(0.4f, dampingRatio = 0.62, frequency = 1.65)
        assertTrue("Expected spring progress > 0.7, got $mid", mid > 0.7f)
        val settled = SpringPhysics.sample(0.95f, dampingRatio = 1.0, frequency = 1.8)
        assertTrue("Critically damped spring should stay <= 1.0, got $settled", settled <= 1.0001f)
    }
}
