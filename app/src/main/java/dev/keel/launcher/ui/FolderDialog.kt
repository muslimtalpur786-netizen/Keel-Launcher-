package dev.keel.launcher.ui

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import dev.keel.launcher.core.folders.LauncherFolder

object FolderDialog {
    fun show(
        context: Context,
        folder: LauncherFolder,
        onLaunchPkg: (String) -> Unit,
        onRename: (String) -> Unit,
        onRemoveFolder: () -> Unit,
    ) {
        val labels = folder.packages.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle(folder.name)
            .setItems(labels) { _, idx -> onLaunchPkg(labels[idx]) }
            .setNeutralButton("Rename") { _, _ ->
                val input = EditText(context).apply { setText(folder.name) }
                AlertDialog.Builder(context)
                    .setTitle("Rename folder")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ -> onRename(input.text.toString()) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Delete") { _, _ -> onRemoveFolder() }
            .setPositiveButton("Close", null)
            .show()
    }
}
