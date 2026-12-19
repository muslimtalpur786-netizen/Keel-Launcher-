package dev.keel.launcher.core.workspace

import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.KeelConfig

data class GridCell(val page: Int, val row: Int, val col: Int)

sealed class CellOccupant {
    data class AppItem(val pkg: String) : CellOccupant()
    data class FolderItem(val folder: LauncherFolder) : CellOccupant()
}

/**
 * Pure full-screen freeform (page, row, col) workspace engine.
 * Lets users drop any app or folder into ANY cell across the full height of the screen —
 * leaving empty gaps anywhere — without auto-compacting items to the top rows.
 */
object FreeformGrid {
    const val FOLDER_KEY_PREFIX = "folder:"

    fun encodePos(page: Int, row: Int, col: Int): String = "$page:$row:$col"
    fun folderKey(folderId: String): String = "$FOLDER_KEY_PREFIX$folderId"

    fun decodePos(raw: String?): GridCell? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split(":")
        if (parts.size != 3) return null
        val p = parts[0].toIntOrNull() ?: return null
        val r = parts[1].toIntOrNull() ?: return null
        val c = parts[2].toIntOrNull() ?: return null
        if (p < 0 || r < 0 || c < 0) return null
        return GridCell(p, r, c)
    }

    /** Computes the exact (row, col) -> occupant map for a single home page. */
    fun resolvePage(config: KeelConfig, pageIndex: Int): Map<Pair<Int, Int>, CellOccupant> {
        val rows = config.gridRows.coerceIn(4, 7)
        val cols = config.gridCols.coerceIn(4, 6)
        val out = linkedMapOf<Pair<Int, Int>, CellOccupant>()
        val used = mutableSetOf<Pair<Int, Int>>()

        fun firstFree(): Pair<Int, Int>? {
            for (r in 0 until rows) for (c in 0 until cols) {
                val k = r to c
                if (k !in used) return k
            }
            return null
        }

        // 1. Place explicitly positioned folders first.
        val pageFolders = config.folders.filter { it.pageIndex == pageIndex }
        val unplacedFolders = mutableListOf<LauncherFolder>()
        pageFolders.forEach { folder ->
            val pos = decodePos(config.homePositions[folderKey(folder.id)])
            if (pos != null && pos.page == pageIndex && pos.row in 0 until rows && pos.col in 0 until cols && (pos.row to pos.col) !in used) {
                val slot = pos.row to pos.col
                used.add(slot); out[slot] = CellOccupant.FolderItem(folder)
            } else unplacedFolders.add(folder)
        }

        // 2. Place explicitly positioned apps.
        val pageApps = config.effectivePages().getOrElse(pageIndex) { emptyList() }.filter { it !in config.hiddenPkgs }.distinct()
        val unplacedApps = mutableListOf<String>()
        pageApps.forEach { pkg ->
            val pos = decodePos(config.homePositions[pkg])
            if (pos != null && pos.page == pageIndex && pos.row in 0 until rows && pos.col in 0 until cols && (pos.row to pos.col) !in used) {
                val slot = pos.row to pos.col
                used.add(slot); out[slot] = CellOccupant.AppItem(pkg)
            } else unplacedApps.add(pkg)
        }

        // 3. Auto-place any remaining unpositioned folders & apps into the next free slot.
        unplacedFolders.forEach { folder ->
            val slot = firstFree() ?: return@forEach
            used.add(slot); out[slot] = CellOccupant.FolderItem(folder)
        }
        unplacedApps.forEach { pkg ->
            val slot = firstFree() ?: return@forEach
            used.add(slot); out[slot] = CellOccupant.AppItem(pkg)
        }
        return out
    }

    /** Moves any app (from Home, Dock, or Drawer) directly to an exact (page, row, col) slot. */
    fun placeAppAt(config: KeelConfig, pkg: String, srcTag: Int, dstPage: Int, dstRow: Int, dstCol: Int): KeelConfig {
        val rows = config.gridRows.coerceIn(4, 7)
        val cols = config.gridCols.coerceIn(4, 6)
        val safeRow = dstRow.coerceIn(0, rows - 1)
        val safeCol = dstCol.coerceIn(0, cols - 1)

        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pages.size <= dstPage) pages.add(mutableListOf())
        if (srcTag >= 0 && srcTag in pages.indices) pages[srcTag].remove(pkg)
        // Ensure package exists on dstPage only once.
        pages.forEachIndexed { i, list -> if (i != dstPage) list.remove(pkg) }
        if (pkg !in pages[dstPage]) pages[dstPage].add(pkg)

        val nextDock = if (srcTag == -1) config.dock - pkg else config.dock
        val nextPos = config.homePositions.toMutableMap()
        // Free the target coordinate if another app currently points to it (auto-assigns it safely).
        val targetEncoded = encodePos(dstPage, safeRow, safeCol)
        nextPos.entries.filter { it.key != pkg && it.value == targetEncoded }.forEach { nextPos.remove(it.key) }
        nextPos[pkg] = targetEncoded

        return config.copy(
            dock = nextDock,
            pages = pages,
            homePkgs = pages.flatten().distinct(),
            homePositions = nextPos,
        )
    }

    /** Moves an existing folder directly to an exact (page, row, col) slot. */
    fun placeFolderAt(config: KeelConfig, folderId: String, dstPage: Int, dstRow: Int, dstCol: Int): KeelConfig {
        val rows = config.gridRows.coerceIn(4, 7)
        val cols = config.gridCols.coerceIn(4, 6)
        val targetEncoded = encodePos(dstPage, dstRow.coerceIn(0, rows - 1), dstCol.coerceIn(0, cols - 1))
        val key = folderKey(folderId)
        val nextPos = config.homePositions.toMutableMap()
        nextPos.entries.filter { it.key != key && it.value == targetEncoded }.forEach { nextPos.remove(it.key) }
        nextPos[key] = targetEncoded
        val nextFolders = config.folders.map { if (it.id == folderId) it.copy(pageIndex = dstPage) else it }
        return config.copy(folders = nextFolders, homePositions = nextPos)
    }

    /** Merges two apps into a Liquid Glass folder positioned right at the target cell. */
    fun mergeIntoFolderAt(
        config: KeelConfig,
        dragPkg: String,
        srcTag: Int,
        targetPkg: String,
        dstPage: Int,
        dstRow: Int,
        dstCol: Int,
    ): KeelConfig {
        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
        if (srcTag >= 0 && srcTag in pages.indices) pages[srcTag].remove(dragPkg)
        pages.forEach { it.remove(targetPkg) }
        val nextDock = if (srcTag == -1) config.dock - dragPkg else config.dock
        val folder = FolderStore.create("Folder", listOf(targetPkg, dragPkg), dstPage)
        val nextPos = config.homePositions.toMutableMap().apply {
            remove(dragPkg)
            remove(targetPkg)
            put(folderKey(folder.id), encodePos(dstPage, dstRow, dstCol))
        }
        return config.copy(
            dock = nextDock,
            pages = pages,
            homePkgs = pages.flatten().distinct(),
            folders = config.folders + folder,
            homePositions = nextPos,
        )
    }

    /** Removes a package from its home position map cleanly when moved to dock or deleted. */
    fun clearPosition(config: KeelConfig, key: String): Map<String, String> =
        if (key in config.homePositions) config.homePositions - key else config.homePositions
}
