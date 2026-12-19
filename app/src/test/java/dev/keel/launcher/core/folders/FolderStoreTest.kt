package dev.keel.launcher.core.folders

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderStoreTest {
    @Test fun selfHealsUninstalledPackagesAndDropsEmptyFolders() {
        val folders = listOf(
            LauncherFolder("a", "Tools", listOf("com.one", "com.gone")),
            LauncherFolder("b", "Empty", listOf("com.gone")),
        )
        val healed = FolderStore.selfHeal(folders, setOf("com.one"))
        assertEquals(1, healed.size)
        assertEquals(listOf("com.one"), healed[0].packages)
    }

    @Test fun renamesAndTrimsFolderSafely() {
        val list = listOf(LauncherFolder("a", "Old", listOf("com.one")))
        assertEquals("Media", FolderStore.rename(list, "a", "  Media  ")[0].name)
        assertEquals("Folder", FolderStore.rename(list, "a", "   ")[0].name)
    }
}
