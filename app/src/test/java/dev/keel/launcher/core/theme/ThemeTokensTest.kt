package dev.keel.launcher.core.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTokensTest {
    @Test fun scaleAlphaAndWithAlphaStayClamped() {
        assertEquals(0x80000000.toInt(), ThemeTokens.withAlpha(0x000000, 0x80))
        assertEquals(0xFF112233.toInt(), ThemeTokens.withAlpha(0x112233, 999))
        assertEquals(0x00112233, ThemeTokens.withAlpha(0x112233, -10))
        assertEquals(100, ThemeTokens.scaleAlpha(200, 50))
        assertEquals(70, ThemeTokens.scaleAlpha(200, 10)) // opacity clamped to 35%
    }

    @Test fun contrastRatioAndReadableOnEnsureAccessibleText() {
        val bw = ThemeTokens.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        assertTrue(bw > 20.5)
        assertEquals(0xFFF8FAFC.toInt(), ThemeTokens.readableOn(0xFF101014.toInt()))
        assertEquals(0xFF0B0E14.toInt(), ThemeTokens.readableOn(0xFFF8FAFC.toInt()))
    }
}
