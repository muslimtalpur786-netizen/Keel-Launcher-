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
        onAddPage: (KeelConfig, Int) -> Unit,
    ) {
        val pList = config.effectivePages()
        val opts = pList.mapIndexed { idx, p -> "Go to Page ${idx + 1} (${p.size} apps)" } + "+ Add new page"
        AlertDialog.Builder(activity)
            .setTitle("Workspace pages")
            .setItems(opts.toTypedArray()) { _, i ->
                if (i < pList.size) onGoToPage(i)
                else onAddPage(config.copy(pages = pList + listOf(emptyList())), pList.size)
            }
            .show()
    }
}
