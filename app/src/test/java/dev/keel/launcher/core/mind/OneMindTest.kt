package dev.keel.launcher.core.mind

import dev.keel.launcher.core.healer.KeelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class OneMindTest {
    @Before fun setUp() = OneMind.resetForTest()

    @Test fun publishSanitizesBoundsAndNotifiesSubscribers() {
        var seen: KeelConfig? = null
        val listener = OneMind.Listener { seen = it }
        OneMind.subscribe(listener)

        val published = OneMind.publish(
            KeelConfig(
                gridCols = 99,
                iconSizeDp = 2,
                clockSizeSp = 200,
                themeSurfaceOpacity = 10,
                motionIntensity = 300,
                springDamping = 5,
            ),
        )
        assertEquals(7, published.gridCols)
        assertEquals(24, published.iconSizeDp)
        assertEquals(80, published.clockSizeSp)
        assertEquals(35, published.themeSurfaceOpacity)
        assertEquals(150, published.motionIntensity)
        assertEquals(40, published.springDamping)
        assertEquals(published, seen)
        assertEquals(published, OneMind.config())

        OneMind.unsubscribe(listener)
        OneMind.publish(KeelConfig(themeMode = "AMOLED"))
        assertEquals(published, seen)
    }

    @Test fun rollbackRestoresPreviousValidConfigSafely() {
        assertNull(OneMind.rollback())
        OneMind.publish(KeelConfig(themeMode = "PIXEL", clockSizeSp = 52))
        OneMind.update { it.copy(themeMode = "TRANSPARENT", clockSizeSp = 70) }
        val restored = OneMind.rollback()
        assertNotNull(restored)
        assertEquals("PIXEL", restored?.themeMode)
        assertEquals(52, restored?.clockSizeSp)
    }
}
