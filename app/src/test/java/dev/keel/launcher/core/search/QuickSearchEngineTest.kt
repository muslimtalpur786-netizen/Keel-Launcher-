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
}
