package dev.keel.launcher.core.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoriesTest {
    @Test fun classifiesAppsAutomaticallyAndRespectsOverrides() {
        assertEquals("Social", AppCategories.classify("com.whatsapp", "WhatsApp"))
        assertEquals("Media", AppCategories.classify("com.spotify.music", "Spotify"))
        assertEquals("Finance", AppCategories.classify("com.binance.dev", "Binance"))
        assertEquals("Work", AppCategories.classify("com.google.android.gm", "Gmail"))
        assertEquals("Games", AppCategories.classify("com.chess", "Chess"))
        assertEquals("Tools", AppCategories.classify("com.android.calculator2", "Calculator"))
        assertEquals("Work", AppCategories.classify("com.spotify.music", "Spotify", mapOf("com.spotify.music" to "Work")))
    }
}
