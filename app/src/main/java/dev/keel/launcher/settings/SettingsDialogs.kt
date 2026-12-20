package dev.keel.launcher.settings

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.EditText
import android.widget.Toast
import dev.keel.launcher.core.healer.BackupManager
import dev.keel.launcher.core.healer.GestureAction
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.healer.LayoutPreset
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.core.update.UpdateChecker
import kotlin.concurrent.thread

/** Real dialogs used by KeelSettingsActivity: pickers, presets, icon packs, accents, backup preview & GitHub updater. */
object SettingsDialogs {
    fun pickOne(activity: Activity, title: String, labels: Array<String>, onPick: (Int) -> Unit) {
        AlertDialog.Builder(activity).setTitle(title).setItems(labels) { _, i -> onPick(i) }.show()
    }

    fun pickPreset(activity: Activity, config: KeelConfig, onSave: (KeelConfig) -> Unit) {
        val list = LayoutPreset.BUILT_INS
        val names = list.map { "${it.name} — ${it.description}" }.toTypedArray()
        pickOne(activity, "Apply workspace preset", names) { i ->
            val p = list[i]
            onSave(config.copy(
                themeMode = p.themeMode.name,
                iconShape = p.iconShape.name,
                gridCols = p.gridPreset.cols,
                gridRows = p.gridPreset.rows,
                dockStyle = p.dockStyle.name,
                searchPlacement = p.searchBarPlacement.name,
                searchSuggestions = p.showSuggestions,
                showAtAGlance = p.showAtAGlance,
                showDockBg = p.showDockBackground,
                showBadges = p.showBadges,
                showDrawerCategories = p.showDrawerCategories,
                wallpaperScrimEnabled = p.wallpaperScrimEnabled,
                highContrast = p.highContrast,
            ))
            Toast.makeText(activity, "Applied ${p.name}", Toast.LENGTH_SHORT).show()
        }
    }

    fun accentLabel(hex: String): String =
        ThemeEngine.ACCENT_PRESETS.firstOrNull { it.first.equals(hex, true) }?.second ?: hex

    fun pickAccent(activity: Activity, current: String, onPick: (String) -> Unit) {
        val items = ThemeEngine.ACCENT_PRESETS.map { it.second }.toTypedArray()
        pickOne(activity, "Accent color (${accentLabel(current)})", items) { i ->
            onPick(ThemeEngine.ACCENT_PRESETS[i].first)
        }
    }

    fun pickIconPack(activity: Activity, onPick: (String) -> Unit) {
        val packs = IconPackEngine.discoverPacks(activity)
        val labels = (listOf("System default icons") + packs.map { it.label }).toTypedArray()
        pickOne(activity, if (packs.isEmpty()) "No icon packs installed" else "Choose icon pack", labels) { i ->
            IconPackEngine.clearCache()
            onPick(if (i == 0) "" else packs[i - 1].pkg)
        }
    }

    fun pickGesture(activity: Activity, title: String, onPick: (String) -> Unit) {
        val actions = GestureAction.entries
        pickOne(activity, title, actions.map { it.label }.toTypedArray()) { i -> onPick(actions[i].name) }
    }

    fun showImportWithPreview(activity: Activity, raw: String?, onConfirm: (KeelConfig) -> Unit) {
        if (raw == null) {
            val input = EditText(activity).apply { hint = "Paste Keel backup JSON" }
            AlertDialog.Builder(activity).setTitle("Import backup JSON").setView(input)
                .setPositiveButton("Preview") { _, _ -> showImportWithPreview(activity, input.text.toString(), onConfirm) }
                .setNegativeButton("Cancel", null).show()
            return
        }
        val res = BackupManager.validateAndParse(raw)
        if (!res.ok || res.config == null) {
            Toast.makeText(activity, res.message, Toast.LENGTH_LONG).show()
            return
        }
        AlertDialog.Builder(activity)
            .setTitle("Restore backup?")
            .setMessage("${res.summary}\n\nYour existing layout is saved to last_good rollback automatically.")
            .setPositiveButton("Restore now") { _, _ -> onConfirm(res.config) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    fun copyBackup(activity: Activity, config: KeelConfig, version: String) {
        val json = BackupManager.export(config, version)
        activity.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Keel backup", json))
        Toast.makeText(activity, "Backup JSON copied.", Toast.LENGTH_SHORT).show()
    }

    fun showRepoDialog(activity: Activity, onSaved: () -> Unit) {
        val input = EditText(activity).apply {
            hint = "owner/keel-launcher"
            setText(UpdateChecker.getSavedRepo(activity))
        }
        AlertDialog.Builder(activity).setTitle("GitHub repo for updates").setView(input)
            .setPositiveButton("Save") { _, _ ->
                if (UpdateChecker.saveRepo(activity, input.text.toString())) { Toast.makeText(activity, "Saved repo.", Toast.LENGTH_SHORT).show(); onSaved() }
                else Toast.makeText(activity, "Use owner/repo format.", Toast.LENGTH_LONG).show()
            }
            .setNeutralButton("Clear") { _, _ -> UpdateChecker.clearRepo(activity); onSaved() }
            .setNegativeButton("Cancel", null).show()
    }

    fun runUpdateCheck(activity: Activity, version: String, onNeedRepo: () -> Unit) {
        val repo = UpdateChecker.getSavedRepo(activity)
        if (repo.isEmpty()) { onNeedRepo(); return }
        Toast.makeText(activity, "Checking $repo...", Toast.LENGTH_SHORT).show()
        thread {
            val res = UpdateChecker.checkLatest(repo, version)
            activity.runOnUiThread {
                val url = res.apkUrl ?: res.releaseUrl
                if (res.ok && url != null) {
                    val title = if (res.hasUpdate) "Update available: ${res.releaseName}" else "Latest release: ${res.releaseName}"
                    AlertDialog.Builder(activity).setTitle(title).setMessage(res.message)
                        .setPositiveButton("Open APK / Release") { _, _ -> activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                        .setNegativeButton("Close", null).show()
                } else Toast.makeText(activity, res.message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
