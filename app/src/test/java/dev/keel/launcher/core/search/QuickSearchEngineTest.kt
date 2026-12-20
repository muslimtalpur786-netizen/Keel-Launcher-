package dev.keel.launcher.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickSearchEngineTest {
    @Test fun evaluatesBasicArithmetic() {
        assertEquals("360", QuickSearchEngine.evaluateMath("24*15"))
        assertEquals("41", QuickSearchEngine.evaluateMath("(100-18)/2"))
        assertEquals("7.5", QuickSearchEngine.evaluateMath("15/2"))
    }

    @Test fun rejectsUnsafeOrNonMathStrings() {
        assertNull(QuickSearchEngine.evaluateMath("10/0"))
        assertNull(QuickSearchEngine.evaluateMath("12345"))
        assertNull(QuickSearchEngine.evaluateMath("rm -rf /"))
    }

    @Test fun scoresSearchMatchesByRelevance() {
        assertEquals(100, QuickSearchEngine.scoreMatch("Maps", "com.google.maps", "maps"))
        assertEquals(80, QuickSearchEngine.scoreMatch("Maps Go", "com.google.mapsgo", "maps"))
        assertEquals(60, QuickSearchEngine.scoreMatch("Google Maps", "com.google.android.apps.maps", "maps"))
        assertEquals(50, QuickSearchEngine.scoreMatch("Google Maps", "com.google.android.apps.maps", "gm"))
        assertEquals(50, QuickSearchEngine.scoreMatch("Play Store", "com.android.vending", "ps"))
        assertEquals(50, QuickSearchEngine.scoreMatch("WhatsApp Business", "com.whatsapp.w4b", "wb"))
        assertEquals(40, QuickSearchEngine.scoreMatch("OpenMaps", "com.example.openmaps", "maps"))
        assertEquals(20, QuickSearchEngine.scoreMatch("Navigation", "com.example.maps", "maps"))
        assertEquals(0, QuickSearchEngine.scoreMatch("Clock", "com.android.deskclock", "maps"))
        assertEquals(1, QuickSearchEngine.scoreMatch("Any", "com.example", ""))
    }
}
