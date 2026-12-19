package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.EditText
import android.widget.Toast
import dev.keel.launcher.core.apps.AppCategories
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine

/** Complete per-app customization sheet: rename, icon size, image import, hide label, category, favorite, folder, dock, home, info & uninstall. */
object AppCustomizeDialog {
    fun show(
        activity: Activity,
        app: AppEntry,
        config: KeelConfig,
        currentPage: Int = 0,
        onPickCustomIcon: (pkg: String) -> Unit = {},
        onSave: (KeelConfig) -> Unit,
    ) {
        val inDock = app.pkg in config.dock
        val inHome = config.effectivePages().any { app.pkg in it }
        val isFav = app.pkg in config.favoritePkgs
        val labelHidden = app.pkg in config.hiddenLabelPkgs
        val curSize = config.customIconSizes[app.pkg] ?: config.iconSizeDp
        val display = config.customLabels[app.pkg] ?: app.label

        val options = arrayOf(
            if (inDock) "Remove from dock" else "Pin to dock",
            if (inHome) "Remove from home page" else "Add to home page ${currentPage + 1}",
            "Add to folder (or create new)",
            if (isFav) "Remove from Favorites" else "Add to Favorites",
            "Rename app",
            "Custom icon size (${curSize}dp)",
            "Import custom icon image",
            if (labelHidden) "Show label" else "Hide individual label",
            "Set category (${AppCategories.classify(app.pkg, app.label, config.perAppCategories)})",
            "Reset app customizations",
            "Hide from drawer",
            "App info",
            "Uninstall",
        )
        AlertDialog.Builder(activity)
            .setTitle(display)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> onSave(config.copy(dock = if (inDock) config.dock - app.pkg else (config.dock + app.pkg).takeLast(config.dockCols)))
                    1 -> {
                        val pages = config.effectivePages().map { it.toMutableList() }.toMutableList()
                        while (pages.size <= currentPage) pages.add(mutableListOf())
                        if (inHome) pages.forEach { it.remove(app.pkg) }
                        else if (app.pkg !in pages[currentPage]) pages[currentPage].add(app.pkg)
                        val flat = pages.flatten().distinct()
                        onSave(config.copy(pages = pages, homePkgs = flat))
                    }
                    2 -> showFolderPicker(activity, app, config, currentPage, onSave)
                    3 -> onSave(config.copy(favoritePkgs = if (isFav) config.favoritePkgs - app.pkg else (config.favoritePkgs + app.pkg).distinct()))
                    4 -> promptRename(activity, app, config, onSave)
                    5 -> promptIconSize(activity, app, config, onSave)
                    6 -> onPickCustomIcon(app.pkg)
                    7 -> onSave(config.copy(hiddenLabelPkgs = if (labelHidden) config.hiddenLabelPkgs - app.pkg else config.hiddenLabelPkgs + app.pkg))
                    8 -> {
                        val cats = AppCategories.MANUAL_CATEGORIES.toTypedArray()
                        AlertDialog.Builder(activity).setTitle("Category").setItems(cats) { _, i ->
                            onSave(config.copy(perAppCategories = config.perAppCategories + (app.pkg to cats[i])))
                        }.show()
                    }
                    9 -> {
                        IconPackEngine.removeCustomIcon(activity, app.pkg)
                        onSave(config.copy(
                            customLabels = config.customLabels - app.pkg,
                            hiddenLabelPkgs = config.hiddenLabelPkgs - app.pkg,
                            customIconSizes = config.customIconSizes - app.pkg,
                            perAppCategories = config.perAppCategories - app.pkg,
                        ))
                        Toast.makeText(activity, "Reset ${app.label}", Toast.LENGTH_SHORT).show()
                    }
                    10 -> onSave(config.copy(
                        hiddenPkgs = (config.hiddenPkgs + app.pkg).distinct(),
                        dock = config.dock - app.pkg,
                        homePkgs = config.homePkgs - app.pkg,
                        pages = config.pages.map { it - app.pkg },
                    ))
                    11 -> try {
                        activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
                    } catch (_: Exception) { Toast.makeText(activity, "App info unavailable", Toast.LENGTH_SHORT).show() }
                    12 -> try {
                        activity.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
                    } catch (_: Exception) { Toast.makeText(activity, "Uninstall unavailable", Toast.LENGTH_SHORT).show() }
                }
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showFolderPicker(activity: Activity, app: AppEntry, config: KeelConfig, page: Int, onSave: (KeelConfig) -> Unit) {
        val items = (config.folders.map { it.name } + "+ New folder").toTypedArray()
        AlertDialog.Builder(activity).setTitle("Add to folder").setItems(items) { _, i ->
            if (i < config.folders.size) {
                onSave(config.copy(folders = FolderStore.addApp(config.folders, config.folders[i].id, app.pkg)))
            } else {
                val input = EditText(activity).apply { hint = "Folder name" }
                AlertDialog.Builder(activity).setTitle("New folder").setView(input)
                    .setPositiveButton("Create") { _, _ ->
                        val f = FolderStore.create(input.text.toString(), listOf(app.pkg), page)
                        onSave(config.copy(folders = config.folders + f))
                    }.setNegativeButton("Cancel", null).show()
            }
        }.show()
    }

    private fun promptRename(activity: Activity, app: AppEntry, config: KeelConfig, onSave: (KeelConfig) -> Unit) {
        val input = EditText(activity).apply { setText(config.customLabels[app.pkg] ?: app.label) }
        AlertDialog.Builder(activity).setTitle("Rename ${app.label}").setView(input)
            .setPositiveButton("Save") { _, _ ->
                val clean = input.text.toString().trim().take(24)
                val map = if (clean.isEmpty()) config.customLabels - app.pkg else config.customLabels + (app.pkg to clean)
                onSave(config.copy(customLabels = map))
            }.setNegativeButton("Cancel", null).show()
    }

    private fun promptIconSize(activity: Activity, app: AppEntry, config: KeelConfig, onSave: (KeelConfig) -> Unit) {
        val d = activity.resources.displayMetrics.density
        val start = (config.customIconSizes[app.pkg] ?: config.iconSizeDp).coerceIn(24, 96)
        val box = android.widget.LinearLayout(activity).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding((22 * d).toInt(), (14 * d).toInt(), (22 * d).toInt(), (6 * d).toInt())
        }
        val readout = android.widget.TextView(activity).apply { text = "${start}dp"; textSize = 15f }
        var picked = start
        val bar = android.widget.SeekBar(activity).apply {
            max = 96 - 24; progress = start - 24
            setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: android.widget.SeekBar?, p: Int, u: Boolean) { picked = 24 + p; readout.text = "${picked}dp" }
                override fun onStartTrackingTouch(sb: android.widget.SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: android.widget.SeekBar?) = Unit
            })
        }
        box.addView(readout); box.addView(bar)
        AlertDialog.Builder(activity).setTitle("Icon size for ${app.label}").setView(box)
            .setPositiveButton("Apply") { _, _ -> onSave(config.copy(customIconSizes = config.customIconSizes + (app.pkg to picked))) }
            .setNeutralButton("Reset") { _, _ -> onSave(config.copy(customIconSizes = config.customIconSizes - app.pkg)) }
            .setNegativeButton("Cancel", null).show()
    }
}
