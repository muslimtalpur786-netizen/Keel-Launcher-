package dev.keel.launcher.core.workspace

import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.healer.KeelConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FreeformGridTest {
    @Test
    fun placeAppAtBottomRightKeepsUpperRowsEmpty() {
        val cfg = KeelConfig(gridRows = 6, gridCols = 4, pages = listOf(listOf("a.app")))
        val moved = FreeformGrid.placeAppAt(cfg, "a.app", srcTag = 0, dstPage = 0, dstRow = 5, dstCol = 3)
        val resolved = FreeformGrid.resolvePage(moved, 0)
        assertNull(resolved[0 to 0])
        assertNull(resolved[4 to 2])
        assertEquals(CellOccupant.AppItem("a.app"), resolved[5 to 3])
    }

    @Test
    fun dragFromDockRemovesFromDockAndPlacesInExactSlot() {
        val cfg = KeelConfig(gridRows = 6, gridCols = 4, dock = listOf("d.one", "d.two"), pages = listOf(emptyList()))
        val moved = FreeformGrid.placeAppAt(cfg, "d.one", srcTag = -1, dstPage = 0, dstRow = 3, dstCol = 1)
        assertEquals(listOf("d.two"), moved.dock)
        assertEquals(CellOccupant.AppItem("d.one"), FreeformGrid.resolvePage(moved, 0)[3 to 1])
    }

    @Test
    fun moveFolderToExactSlotOnPage() {
        val folder = FolderStore.create("Tools", listOf("t.one", "t.two"), pageIndex = 0)
        val cfg = KeelConfig(gridRows = 6, gridCols = 4, folders = listOf(folder), pages = listOf(emptyList()))
        val moved = FreeformGrid.placeFolderAt(cfg, folder.id, dstPage = 0, dstRow = 4, dstCol = 2)
        val occ = FreeformGrid.resolvePage(moved, 0)[4 to 2]
        assertTrue(occ is CellOccupant.FolderItem && occ.folder.id == folder.id)
    }

    @Test
    fun mergeTwoAppsCreatesFolderAtTargetCell() {
        val cfg = KeelConfig(
            gridRows = 6,
            gridCols = 4,
            pages = listOf(listOf("app.a", "app.b")),
            homePositions = mapOf("app.a" to "0:0:0", "app.b" to "0:4:3"),
        )
        val merged = FreeformGrid.mergeIntoFolderAt(cfg, "app.a", srcTag = 0, targetPkg = "app.b", dstPage = 0, dstRow = 4, dstCol = 3)
        assertEquals(1, merged.folders.size)
        val occ = FreeformGrid.resolvePage(merged, 0)[4 to 3]
        assertTrue(occ is CellOccupant.FolderItem)
        val f = (occ as CellOccupant.FolderItem).folder
        assertEquals(listOf("app.b", "app.a"), f.packages)
        assertNull(FreeformGrid.resolvePage(merged, 0)[0 to 0])
    }

    @Test
    fun decodeRejectsMalformedOrNegativeCoords() {
        assertNull(FreeformGrid.decodePos(null))
        assertNull(FreeformGrid.decodePos("0:1"))
        assertNull(FreeformGrid.decodePos("-1:0:0"))
        assertEquals(GridCell(1, 5, 2), FreeformGrid.decodePos("1:5:2"))
    }

    @Test
    fun dropOntoOccupiedCellSwapsBothItemsCleanly() {
        val cfg = KeelConfig(
            gridRows = 6,
            gridCols = 4,
            pages = listOf(listOf("app.a", "app.b")),
            homePositions = mapOf("app.a" to "0:0:0", "app.b" to "0:2:1"),
        )
        val swapped = FreeformGrid.placeAppAt(cfg, "app.a", srcTag = 0, dstPage = 0, dstRow = 2, dstCol = 1)
        val resolved = FreeformGrid.resolvePage(swapped, 0)
        assertEquals(CellOccupant.AppItem("app.a"), resolved[2 to 1])
        assertEquals(CellOccupant.AppItem("app.b"), resolved[0 to 0])
    }

    @Test
    fun selfMergeIsRejectedWithoutDeletingApp() {
        val cfg = KeelConfig(gridRows = 6, gridCols = 4, pages = listOf(listOf("app.a")), homePositions = mapOf("app.a" to "0:0:0"))
        val unchanged = FreeformGrid.mergeIntoFolderAt(cfg, "app.a", srcTag = 0, targetPkg = "app.a", dstPage = 0, dstRow = 0, dstCol = 0)
        assertEquals(cfg, unchanged)
        assertEquals(0, unchanged.folders.size)
        assertEquals(listOf("app.a"), unchanged.pages.first())
    }

    @Test
    fun crossPageSwapBetweenFolderAndAppPreservesBoth() {
        val folder = FolderStore.create("Media", listOf("m.one"), pageIndex = 1)
        val cfg = KeelConfig(
            gridRows = 6,
            gridCols = 4,
            pages = listOf(listOf("app.a"), emptyList()),
            folders = listOf(folder),
            homePositions = mapOf("app.a" to "0:1:1", FreeformGrid.folderKey(folder.id) to "1:2:2"),
        )
        val swapped = FreeformGrid.placeFolderAt(cfg, folder.id, dstPage = 0, dstRow = 1, dstCol = 1)
        assertTrue(FreeformGrid.resolvePage(swapped, 0)[1 to 1] is CellOccupant.FolderItem)
        assertEquals(CellOccupant.AppItem("app.a"), FreeformGrid.resolvePage(swapped, 1)[2 to 2])
    }
}
