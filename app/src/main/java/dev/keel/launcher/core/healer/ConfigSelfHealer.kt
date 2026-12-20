package dev.keel.launcher.core.healer

import dev.keel.launcher.core.workspace.FreeformGrid

/**
 * Pure self-healing utility that prunes uninstalled packages from dock, home pages,
 * folders, favorites, and position maps while clamping defaultPage safely.
 * No-ops when installedPkgs is empty so transient PackageManager failures never wipe a layout.
 */
object ConfigSelfHealer {
    fun heal(config: KeelConfig, installedPkgs: Set<String>): KeelConfig {
        if (installedPkgs.isEmpty()) return config

        val nextDock = config.dock.filter { it in installedPkgs }
        val rawPages = config.effectivePages()
        val nextPages = rawPages.map { page -> page.filter { it in installedPkgs } }
        val nextHomePkgs = nextPages.flatten().distinct()
        val nextFavorites = config.favoritePkgs.filter { it in installedPkgs }

        val nextFolders = config.folders.mapNotNull { folder ->
            val cleaned = folder.packages.filter { it in installedPkgs }
            // Preserve intentionally empty new folders, but drop folders emptied by uninstalls.
            if (folder.packages.isNotEmpty() && cleaned.isEmpty()) null
            else folder.copy(packages = cleaned)
        }
        val aliveFolderKeys = nextFolders.map { FreeformGrid.folderKey(it.id) }.toSet()
        val nextPositions = config.homePositions.filterKeys { key ->
            if (key.startsWith(FreeformGrid.FOLDER_KEY_PREFIX)) key in aliveFolderKeys
            else key in installedPkgs
        }
        val maxPage = (nextPages.size - 1).coerceAtLeast(0)
        val nextDefaultPage = config.defaultPage.coerceIn(0, maxPage)

        if (
            nextDock == config.dock &&
            nextPages == config.pages &&
            nextHomePkgs == config.homePkgs &&
            nextFavorites == config.favoritePkgs &&
            nextFolders == config.folders &&
            nextPositions == config.homePositions &&
            nextDefaultPage == config.defaultPage
        ) {
            return config
        }
        return config.copy(
            dock = nextDock,
            pages = nextPages,
            homePkgs = nextHomePkgs,
            favoritePkgs = nextFavorites,
            folders = nextFolders,
            homePositions = nextPositions,
            defaultPage = nextDefaultPage,
        )
    }
}
