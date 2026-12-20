package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.widget.EditText
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.healer.KeelConfig

/** Dialog helpers extracted from HomeActivity so both files stay cleanly under 300 lines. */
object HomeWorkspaceDialogs {
    fun pickAppForPage(
        activity: Activity,
        allApps: List<AppEntry>,
        config: KeelConfig,
        currentPage: Int,
        onSave: (KeelConfig) -> Unit,
    ) {
        val names = allApps.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()
        AlertDialog.Builder(activity)
            .setTitle("Add app to page ${currentPage + 1}")
            .setItems(names) { _, i ->
                val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
                while (pList.size <= currentPage) pList.add(mutableListOf())
                if (allApps[i].pkg !in pList[currentPage]) pList[currentPage].add(allApps[i].pkg)
                onSave(config.copy(pages = pList, homePkgs = pList.flatten().distinct()))
            }
            .show()
    }

    fun createNewFolder(
        activity: Activity,
        config: KeelConfig,
        currentPage: Int,
        onSave: (KeelConfig) -> Unit,
    ) {
        val input = EditText(activity).apply { hint = "Folder name" }
        AlertDialog.Builder(activity)
            .setTitle("New folder on page ${currentPage + 1}")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val f = FolderStore.create(input.text.toString(), emptyList(), currentPage)
                onSave(config.copy(folders = config.folders + f))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun showOverview(
        activity: Activity,
        config: KeelConfig,
        onGoToPage: (Int) -> Unit,
        onSaveAndGo: (KeelConfig, Int) -> Unit,
    ) {
        val pList = config.effectivePages()
        val opts = pList.mapIndexed { idx, p ->
            val mark = if (idx == config.defaultPage.coerceIn(0, pList.lastIndex)) " ★" else ""
            "Page ${idx + 1}$mark (${p.size} apps)"
        } + "+ Add new page" + "Set default page…" + (if (pList.size > 1) listOf("Swap/reorder pages…", "Delete page…") else emptyList())
        AlertDialog.Builder(activity)
            .setTitle("Workspace pages")
            .setItems(opts.toTypedArray()) { _, i ->
                when {
                    i < pList.size -> onGoToPage(i)
                    i == pList.size -> onSaveAndGo(config.copy(pages = pList + listOf(emptyList())), pList.size)
                    i == pList.size + 1 -> {
                        val labels = pList.indices.map { "Page ${it + 1}" }.toTypedArray()
                        AlertDialog.Builder(activity).setTitle("Default home page").setItems(labels) { _, idx ->
                            onSaveAndGo(config.copy(defaultPage = idx), idx)
                        }.show()
                    }
                    i == pList.size + 2 && pList.size > 1 -> showReorder(activity, config, onSaveAndGo)
                    else -> {
                        val labels = pList.mapIndexed { idx, p -> "Delete Page ${idx + 1} (${p.size} apps)" }.toTypedArray()
                        AlertDialog.Builder(activity).setTitle("Delete page").setItems(labels) { _, idx ->
                            if (pList.size <= 1) return@setItems
                            val nextPages = pList.filterIndexed { pi, _ -> pi != idx }
                            val nextDef = config.defaultPage.coerceIn(0, nextPages.lastIndex)
                            val nextWidgets = config.widgets.filterNot { it.pageIndex == idx }.map { if (it.pageIndex > idx) it.copy(pageIndex = it.pageIndex - 1) else it }
                            val nextFolders = config.folders.filterNot { it.pageIndex == idx }.map { if (it.pageIndex > idx) it.copy(pageIndex = it.pageIndex - 1) else it }
                            onSaveAndGo(config.copy(pages = nextPages, homePkgs = nextPages.flatten().distinct(), defaultPage = nextDef, widgets = nextWidgets, folders = nextFolders), nextDef)
                        }.show()
                    }
                }
            }
            .show()
    }

    private fun showReorder(activity: Activity, config: KeelConfig, onSaveAndGo: (KeelConfig, Int) -> Unit) {
        val pList = config.effectivePages()
        val labels = pList.indices.map { idx ->
            when {
                idx == 0 -> "Move Page 1 right →"
                idx == pList.lastIndex -> "← Move Page ${idx + 1} left"
                else -> "← Move Page ${idx + 1} left"
            }
        }.toTypedArray()
        AlertDialog.Builder(activity).setTitle("Reorder pages").setItems(labels) { _, i ->
            val target = if (i == 0) 1 else i - 1
            val nextPages = pList.toMutableList().apply { val tmp = this[i]; this[i] = this[target]; this[target] = tmp }
            val remap: (Int) -> Int = { pg -> when (pg) { i -> target; target -> i; else -> pg } }
            val nextPos = config.homePositions.mapValues { (_, v) ->
                val parts = v.split(":")
                if (parts.size == 3) parts[0].toIntOrNull()?.let { "${remap(it)}:${parts[1]}:${parts[2]}" } ?: v else v
            }
            onSaveAndGo(config.copy(
                pages = nextPages,
                defaultPage = remap(config.defaultPage),
                widgets = config.widgets.map { it.copy(pageIndex = remap(it.pageIndex)) },
                folders = config.folders.map { it.copy(pageIndex = remap(it.pageIndex)) },
                homePositions = nextPos,
            ), target)
        }.show()
    }
}
