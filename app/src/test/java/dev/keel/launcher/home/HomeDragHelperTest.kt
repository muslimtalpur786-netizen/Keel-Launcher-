package dev.keel.launcher.home

import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.KeelConfig
import org.junit.Assert.assertSame
import org.junit.Test

class HomeDragHelperTest {
    @Test fun droppingAppOnFullFolderLeavesAppOnSourcePage() {
        val draggedPkg = "com.example.dragged"
        val folder = LauncherFolder(
            id = "full",
            name = "Full",
            packages = (1..FolderStore.MAX_FOLDER_ITEMS).map { "com.example.$it" },
        )
        val config = KeelConfig(
            pages = listOf(listOf(draggedPkg)),
            homePkgs = listOf(draggedPkg),
            folders = listOf(folder),
        )

        assertSame(config, HomeDragHelper.addDroppedAppToFolder(config, draggedPkg, 0, folder))
    }
}
