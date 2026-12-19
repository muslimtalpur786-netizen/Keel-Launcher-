package dev.keel.launcher.core.folders

data class LauncherFolder(val id: String, val name: String, val packages: List<String>)

object FolderStore {
    const val MAX_FOLDER_ITEMS = 12

    fun selfHeal(folders: List<LauncherFolder>, installed: Set<String>): List<LauncherFolder> =
        folders.mapNotNull { folder ->
            val kept = folder.packages.distinct().filter { it in installed }.take(MAX_FOLDER_ITEMS)
            if (kept.isEmpty()) null else folder.copy(packages = kept)
        }

    fun addApp(folders: List<LauncherFolder>, folderId: String, pkg: String): List<LauncherFolder> =
        folders.map { folder ->
            if (folder.id != folderId || pkg in folder.packages) folder
            else folder.copy(packages = (folder.packages + pkg).take(MAX_FOLDER_ITEMS))
        }

    fun removeApp(folders: List<LauncherFolder>, folderId: String, pkg: String): List<LauncherFolder> =
        folders.mapNotNull { folder ->
            if (folder.id != folderId) folder
            else {
                val kept = folder.packages.filterNot { it == pkg }
                if (kept.isEmpty()) null else folder.copy(packages = kept)
            }
        }

    fun rename(folders: List<LauncherFolder>, folderId: String, newName: String): List<LauncherFolder> {
        val clean = newName.trim().take(20).ifEmpty { "Folder" }
        return folders.map { if (it.id == folderId) it.copy(name = clean) else it }
    }
}
