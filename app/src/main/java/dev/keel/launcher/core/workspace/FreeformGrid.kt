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
 * Supports gaps anywhere, clean occupied-cell swapping (no teleporting displaced items),
 * safe bounds clamping, cross-page deduplication, and self-merge rejection.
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
        val cols = config.gridCols.coerceIn(3, 7)
        val out = linkedMapOf<Pair<Int, Int>, CellOccupant>()
        val used = mutableSetOf<Pair<Int, Int>>()

        fun firstFree(): Pair<Int, Int>? {
            for (r in 0 until rows) for (c in 0 until cols) {
                val k = r to c
                if (k !in used) return k
            }
            return null
        }

        val pageFolders = config.folders.filter { it.pageIndex == pageIndex }
        val unplacedFolders = mutableListOf<LauncherFolder>()
        pageFolders.forEach { folder ->
            val pos = decodePos(config.homePositions[folderKey(folder.id)])
            if (pos != null && pos.page == pageIndex && pos.row in 0 until rows && pos.col in 0 until cols && (pos.row to pos.col) !in used) {
                val slot = pos.row to pos.col
                used.add(slot); out[slot] = CellOccupant.FolderItem(folder)
            } else unplacedFolders.add(folder)
        }

        val pageApps = config.effectivePages().getOrElse(pageIndex) { emptyList() }.filter { it !in config.hiddenPkgs }.distinct()
        val unplacedApps = mutableListOf<String>()
        pageApps.forEach { pkg ->
            val pos = decodePos(config.homePositions[pkg])
            if (pos != null && pos.page == pageIndex && pos.row in 0 until rows && pos.col in 0 until cols && (pos.row to pos.col) !in used) {
                val slot = pos.row to pos.col
                used.add(slot); out[slot] = CellOccupant.AppItem(pkg)
            } else unplacedApps.add(pkg)
        }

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

    /** Moves an app (from Home, Dock, or Drawer) to (dstPage, dstRow, dstCol), swapping cleanly if occupied. */
    fun placeAppAt(config: KeelConfig, pkg: String, srcTag: Int, dstPage: Int, dstRow: Int, dstCol: Int): KeelConfig {
        if (pkg.isBlank()) return config
        val safePage = dstPage.coerceAtLeast(0)
        val safeRow = dstRow.coerceIn(0, config.gridRows.coerceIn(4, 7) - 1)
        val safeCol = dstCol.coerceIn(0, config.gridCols.coerceIn(3, 7) - 1)

        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pages.size <= safePage) pages.add(mutableListOf())
        pages.forEachIndexed { i, list -> if (i != safePage) list.remove(pkg) }
        if (pkg !in pages[safePage]) pages[safePage].add(pkg)

        val nextDock = if (srcTag == -1) config.dock - pkg else config.dock
        val nextPos = config.homePositions.toMutableMap()
        val nextFolders = config.folders.toMutableList()
        val prevEncoded = nextPos[pkg]
        val targetEncoded = encodePos(safePage, safeRow, safeCol)

        if (prevEncoded != targetEncoded) {
            swapDisplacedOccupant(nextPos, nextPages = pages, nextFolders = nextFolders, moverKey = pkg, prevEncoded = prevEncoded, targetEncoded = targetEncoded)
        }
        nextPos[pkg] = targetEncoded

        return config.copy(
            dock = nextDock,
            pages = pages,
            homePkgs = pages.flatten().distinct(),
            folders = nextFolders,
            homePositions = nextPos,
        )
    }

    /** Moves an existing folder to (dstPage, dstRow, dstCol), swapping cleanly if occupied. */
    fun placeFolderAt(config: KeelConfig, folderId: String, dstPage: Int, dstRow: Int, dstCol: Int): KeelConfig {
        if (config.folders.none { it.id == folderId }) return config
        val safePage = dstPage.coerceAtLeast(0)
        val safeRow = dstRow.coerceIn(0, config.gridRows.coerceIn(4, 7) - 1)
        val safeCol = dstCol.coerceIn(0, config.gridCols.coerceIn(3, 7) - 1)

        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pages.size <= safePage) pages.add(mutableListOf())
        val key = folderKey(folderId)
        val nextPos = config.homePositions.toMutableMap()
        val nextFolders = config.folders.map { if (it.id == folderId) it.copy(pageIndex = safePage) else it }.toMutableList()
        val prevEncoded = nextPos[key]
        val targetEncoded = encodePos(safePage, safeRow, safeCol)

        if (prevEncoded != targetEncoded) {
            swapDisplacedOccupant(nextPos, nextPages = pages, nextFolders = nextFolders, moverKey = key, prevEncoded = prevEncoded, targetEncoded = targetEncoded)
        }
        nextPos[key] = targetEncoded
        return config.copy(pages = pages, homePkgs = pages.flatten().distinct(), folders = nextFolders, homePositions = nextPos)
    }

    /** Merges two distinct apps into a folder positioned safely at the target cell. */
    fun mergeIntoFolderAt(
        config: KeelConfig,
        dragPkg: String,
        srcTag: Int,
        targetPkg: String,
        dstPage: Int,
        dstRow: Int,
        dstCol: Int,
    ): KeelConfig {
        if (dragPkg.isBlank() || targetPkg.isBlank() || dragPkg == targetPkg) return config
        val safePage = dstPage.coerceAtLeast(0)
        val safeRow = dstRow.coerceIn(0, config.gridRows.coerceIn(4, 7) - 1)
        val safeCol = dstCol.coerceIn(0, config.gridCols.coerceIn(3, 7) - 1)

        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pages.size <= safePage) pages.add(mutableListOf())
        pages.forEach { it.remove(dragPkg); it.remove(targetPkg) }
        val nextDock = if (srcTag == -1) config.dock - dragPkg else config.dock
        val folder = FolderStore.create("Folder", listOf(targetPkg, dragPkg).distinct(), safePage)
        val targetEncoded = encodePos(safePage, safeRow, safeCol)
        val nextPos = config.homePositions.toMutableMap().apply {
            remove(dragPkg)
            remove(targetPkg)
            entries.filter { it.value == targetEncoded }.map { it.key }.forEach(::remove)
            put(folderKey(folder.id), targetEncoded)
        }
        return config.copy(
            dock = nextDock,
            pages = pages,
            homePkgs = pages.flatten().distinct(),
            folders = config.folders + folder,
            homePositions = nextPos,
        )
    }

    /** Moves any occupant displaced from [targetEncoded] into [prevEncoded] so drag-onto-occupied swaps cleanly. */
    private fun swapDisplacedOccupant(
        nextPos: MutableMap<String, String>,
        nextPages: MutableList<MutableList<String>>,
        nextFolders: MutableList<LauncherFolder>,
        moverKey: String,
        prevEncoded: String?,
        targetEncoded: String,
    ) {
        val displaced = nextPos.entries.firstOrNull { it.key != moverKey && it.value == targetEncoded }?.key ?: return
        val prevCell = decodePos(prevEncoded)
        if (prevCell == null || prevEncoded == null) {
            nextPos.remove(displaced)
            return
        }
        nextPos[displaced] = prevEncoded
        if (displaced.startsWith(FOLDER_KEY_PREFIX)) {
            val fid = displaced.removePrefix(FOLDER_KEY_PREFIX)
            val idx = nextFolders.indexOfFirst { it.id == fid }
            if (idx >= 0) nextFolders[idx] = nextFolders[idx].copy(pageIndex = prevCell.page)
        } else {
            while (nextPages.size <= prevCell.page) nextPages.add(mutableListOf())
            nextPages.forEachIndexed { i, list -> if (i != prevCell.page) list.remove(displaced) }
            if (displaced !in nextPages[prevCell.page]) nextPages[prevCell.page].add(displaced)
        }
    }

    /** Removes a package from its home position map cleanly when moved to dock or deleted. */
    fun clearPosition(config: KeelConfig, key: String): Map<String, String> =
        if (key in config.homePositions) config.homePositions - key else config.homePositions
}
