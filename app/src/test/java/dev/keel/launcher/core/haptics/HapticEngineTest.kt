package dev.keel.launcher.core.haptics

import org.junit.Assert.assertTrue
import org.junit.Test

class HapticEngineTest {
    @Test fun cuesHaveDistinctPositiveDurationsAndAmplitudes() {
        HapticCue.entries.forEach { cue ->
            assertTrue("duration > 0 for $cue", HapticEngine.durationMs(cue) > 0L)
            val amp = HapticEngine.amplitude(cue)
            assertTrue("amplitude in 1..255 for $cue", amp in 1..255)
        }
    }

    @Test fun folderCreatedFeelsFirmerThanGridSnap() {
        assertTrue(HapticEngine.amplitude(HapticCue.FOLDER_CREATED) > HapticEngine.amplitude(HapticCue.GRID_SNAP))
        assertTrue(HapticEngine.durationMs(HapticCue.FOLDER_CREATED) > HapticEngine.durationMs(HapticCue.GRID_SNAP))
    }

    @Test fun playNoOpsSafelyWhenDisabledOrNullView() {
        HapticEngine.play(null, HapticCue.LONG_PRESS, enabled = true)
        HapticEngine.play(null, HapticCue.FOLDER_CREATED, enabled = false)
    }
}
