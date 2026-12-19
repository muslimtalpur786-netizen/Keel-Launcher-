package dev.keel.launcher.core.compat

import org.junit.Assert.assertTrue
import org.junit.Test

class OemFixCatalogTest {
    @Test fun hyperOsIncludesNavigationBridge() {
        val ids = OemFixCatalog.forFamily(OemFamily.HYPEROS).map { it.id }
        assertTrue("hyperos_nav" in ids)
        assertTrue("hyperos_appops" in ids)
    }

    @Test fun aospExcludesXiaomiSpecificRules() {
        val ids = OemFixCatalog.forFamily(OemFamily.AOSP).map { it.id }
        assertTrue("hyperos_nav" !in ids)
        assertTrue("doze_exempt" in ids)
    }
}
