package dev.keel.launcher.core.folders

import org.json.JSONArray
import org.json.JSONObject

data class LauncherFolder(
    val id: String,
    val name: String,
    val packages: List<String>,
    val colorHex: String = "#1B2542",
    val bgStyle: String = "GLASS",
    val pageIndex: Int = 0,
    val cols: Int = 3,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("packages", JSONArray(packages))
        .put("colorHex", colorHex)
        .put("bgStyle", bgStyle)
        .put("pageIndex", pageIndex)
        .put("cols", cols.coerceIn(2, 4))

    companion object {
        fun fromJson(obj: JSONObject): LauncherFolder? {
            val id = obj.optString("id").trim()
            if (id.isEmpty()) return null
            val name = obj.optString("name", "Folder").trim().take(24).ifEmpty { "Folder" }
            val arr = obj.optJSONArray("packages") ?: JSONArray()
            val pkgs = (0 until arr.length())
                .map { arr.optString(it).trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(FolderStore.MAX_FOLDER_ITEMS)
            val color = obj.optString("colorHex", "#1B2542")
                .takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#1B2542"
            val bg = obj.optString("bgStyle", "GLASS").uppercase()
                .takeIf { it in setOf("GLASS", "SOLID", "AMOLED", "TINTED") } ?: "GLASS"
            return LauncherFolder(
                id = id,
                name = name,
                packages = pkgs,
                colorHex = color,
                bgStyle = bg,
                pageIndex = obj.optInt("pageIndex", 0).coerceAtLeast(0),
                cols = obj.optInt("cols", 3).coerceIn(2, 4),
            )
        }
    }
}

object FolderStore {
    const val MAX_FOLDER_ITEMS = 24
    val PRESET_COLORS = listOf("#1B2542", "#2C1E3F", "#143531", "#3D2618", "#101010", "#2A2F3A")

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
        val clean = newName.trim().take(24).ifEmpty { "Folder" }
        return folders.map { if (it.id == folderId) it.copy(name = clean) else it }
    }

    fun recolor(folders: List<LauncherFolder>, folderId: String, colorHex: String, bgStyle: String): List<LauncherFolder> {
        val safeHex = colorHex.takeIf { Regex("^#[0-9A-Fa-f]{6}$").matches(it) } ?: "#1B2542"
        val safeBg = bgStyle.uppercase().takeIf { it in setOf("GLASS", "SOLID", "AMOLED", "TINTED") } ?: "GLASS"
        return folders.map { if (it.id == folderId) it.copy(colorHex = safeHex, bgStyle = safeBg) else it }
    }

    fun create(name: String, pkgs: List<String>, pageIndex: Int = 0): LauncherFolder {
        val clean = name.trim().take(24).ifEmpty { "Folder" }
        val id = "fld_${System.currentTimeMillis()}_${(100..999).random()}"
        return LauncherFolder(id = id, name = clean, packages = pkgs.distinct().take(MAX_FOLDER_ITEMS), pageIndex = pageIndex)
    }

    fun toJsonArray(folders: List<LauncherFolder>): JSONArray =
        JSONArray().apply { folders.forEach { put(it.toJson()) } }

    fun fromJsonArray(arr: JSONArray?): List<LauncherFolder> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let(LauncherFolder::fromJson) }
    }
}
