package dev.keel.launcher.core.healer

import dev.keel.launcher.core.folders.LauncherFolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigSelfHealerTest {
    @Test fun noOpsWhenInstalledSetIsEmpty() {
        val cfg = KeelConfig(dock = listOf("a"), pages = listOf(listOf("b")))
        assertEquals(cfg, ConfigSelfHealer.heal(cfg, emptySet()))
    }

    @Test fun prunesUninstalledAppsAndEmptiedFolders() {
        val cfg = KeelConfig(
            dock = listOf("com.keep", "com.gone"),
            pages = listOf(listOf("com.keep", "com.gone"), listOf("com.gone")),
            homePkgs = listOf("com.keep", "com.gone"),
            favoritePkgs = listOf("com.keep", "com.gone"),
            folders = listOf(
                LauncherFolder("f1", "EmptyAfterUninstall", listOf("com.gone"), pageIndex = 0),
                LauncherFolder("f2", "Mixed", listOf("com.keep", "com.gone"), pageIndex = 0),
                LauncherFolder("f3", "NewEmpty", emptyList(), pageIndex = 0),
            ),
            homePositions = mapOf(
                "com.keep" to "0:0:0",
                "com.gone" to "0:0:1",
                "folder:f1" to "0:1:0",
                "folder:f2" to "0:1:1",
                "folder:f3" to "0:1:2",
            ),
            defaultPage = 5,
        )
        val healed = ConfigSelfHealer.heal(cfg, setOf("com.keep"))
        assertEquals(listOf("com.keep"), healed.dock)
        assertEquals(listOf(listOf("com.keep"), emptyList()), healed.pages)
        assertEquals(listOf("com.keep"), healed.homePkgs)
        assertEquals(listOf("com.keep"), healed.favoritePkgs)
        assertEquals(listOf("f2", "f3"), healed.folders.map { it.id })
        assertEquals(listOf("com.keep"), healed.folders.first { it.id == "f2" }.packages)
        assertTrue(healed.homePositions.containsKey("com.keep"))
        assertFalse(healed.homePositions.containsKey("com.gone"))
        assertFalse(healed.homePositions.containsKey("folder:f1"))
        assertTrue(healed.homePositions.containsKey("folder:f2"))
        assertEquals(1, healed.defaultPage)
    }
}
