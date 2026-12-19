package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.EditText
import android.widget.Toast
import dev.keel.launcher.core.healer.KeelConfig

/** Per-app customization dialog: rename, reset label, dock, home grid, hide, info, uninstall. */
object AppCustomizeDialog {
    fun show(
        activity: Activity,
        app: AppEntry,
        config: KeelConfig,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val inDock = app.pkg in config.dock
        val onHome = app.pkg in config.homePkgs
        val isHidden = app.pkg in config.hiddenPkgs
        val hasCustomLabel = config.customLabels.containsKey(app.pkg)

        val options = mutableListOf<Pair<String, () -> Unit>>()
        options += (if (inDock) "Remove from dock" else "Pin to dock") to {
            val next = if (inDock) config.dock - app.pkg else (config.dock + app.pkg).takeLast(KeelConfig.MAX_DOCK)
            onSaveConfig(config.copy(dock = next))
        }
        options += (if (onHome) "Remove from home screen" else "Add to home screen") to {
            val next = if (onHome) config.homePkgs - app.pkg else (config.homePkgs + app.pkg).takeLast(KeelConfig.MAX_HOME)
            onSaveConfig(config.copy(homePkgs = next))
        }
        options += "Rename app" to { showRename(activity, app, config, onSaveConfig) }
        if (hasCustomLabel) {
            options += "Reset original name" to {
                onSaveConfig(config.copy(customLabels = config.customLabels - app.pkg))
            }
        }
        options += (if (isHidden) "Unhide app" else "Hide from drawer") to {
            val nextHidden = if (isHidden) config.hiddenPkgs - app.pkg else (config.hiddenPkgs + app.pkg).distinct()
            val nextDock = if (isHidden) config.dock else config.dock - app.pkg
            val nextHome = if (isHidden) config.homePkgs else config.homePkgs - app.pkg
            onSaveConfig(config.copy(hiddenPkgs = nextHidden, dock = nextDock, homePkgs = nextHome))
        }
        options += "App info" to {
            safeStart(activity, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
        }
        options += "Uninstall" to {
            safeStart(activity, Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
        }

        val currentName = config.customLabels[app.pkg] ?: app.label
        AlertDialog.Builder(activity)
            .setTitle(currentName)
            .setItems(options.map { it.first }.toTypedArray()) { _, idx -> options[idx].second() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showRename(
        activity: Activity,
        app: AppEntry,
        config: KeelConfig,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val input = EditText(activity).apply {
            setText(config.customLabels[app.pkg] ?: app.label)
            hint = app.label
        }
        AlertDialog.Builder(activity)
            .setTitle("Rename ${app.label}")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val cleaned = input.text.toString().trim().take(20)
                val nextLabels = if (cleaned.isEmpty() || cleaned == app.label) {
                    config.customLabels - app.pkg
                } else {
                    config.customLabels + (app.pkg to cleaned)
                }
                onSaveConfig(config.copy(customLabels = nextLabels))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun safeStart(activity: Activity, intent: Intent) {
        try { activity.startActivity(intent) } catch (_: Exception) {
            Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show()
        }
    }
}
