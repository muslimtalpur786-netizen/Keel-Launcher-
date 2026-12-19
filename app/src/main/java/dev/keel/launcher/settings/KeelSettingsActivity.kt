package dev.keel.launcher.settings

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.healer.BackupManager
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.update.UpdateChecker
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import android.net.Uri
import kotlin.concurrent.thread

/** Complete, persistent, searchable Keel launcher settings dashboard. */
class KeelSettingsActivity : Activity() {
    private lateinit var store: ConfigStore
    private lateinit var config: KeelConfig
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private val profile by lazy { DeviceProfile.detect() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_keel_settings)
        store = ConfigStore(this)
        config = store.load()
        list = findViewById(R.id.settingsList)
        search = findViewById(R.id.settingsSearch)

        val content = findViewById<View>(R.id.settingsContent)
        val pad = (18 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad * 2 + bars.bottom)
            insets
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = render()
        })
        render()
    }

    private fun save(next: KeelConfig) {
        config = next
        store.save(next)
        render()
    }

    private fun render() {
        val q = search.text.toString().trim().lowercase()
        list.removeAllViews()
        val diag = NavigationDiagnostics.inspect(this, profile)
        val show: (String, String) -> Boolean = { t, d -> q.isEmpty() || t.lowercase().contains(q) || d.lowercase().contains(q) }

        addSection("Appearance & Icons")
        if (show("Theme mode", config.themeMode)) addButton("Theme: ${config.themeMode}", "Tap to cycle Adaptive / AMOLED / Frosted") {
            val modes = listOf("ADAPTIVE", "AMOLED", "FROSTED")
            save(config.copy(themeMode = modes[(modes.indexOf(config.themeMode) + 1) % modes.size]))
        }
        if (show("Icon shape", config.iconShape)) addButton("Icon shape: ${config.iconShape}", "Tap to cycle Squircle / Circle / Rounded / Teardrop") {
            val shapes = listOf("SQUIRCLE", "CIRCLE", "ROUNDED", "TEARDROP")
            save(config.copy(iconShape = shapes[(shapes.indexOf(config.iconShape) + 1) % shapes.size]))
        }
        if (show("Grid columns", "${config.gridCols}")) addButton("Grid columns: ${config.gridCols}", "Switch between 4 and 5 columns") {
            save(config.copy(gridCols = if (config.gridCols == 4) 5 else 4))
        }

        addSection("Home, Dock & Drawer")
        if (show("At a Glance", "date header")) addToggle("At a Glance header", config.showAtAGlance) { save(config.copy(showAtAGlance = it)) }
        if (show("Show app labels", "names")) addToggle("Show app labels", config.showLabels) { save(config.copy(showLabels = it)) }
        if (show("Dock background pill", "frosted")) addToggle("Dock frosted background", config.showDockBg) { save(config.copy(showDockBg = it)) }
        if (show("Search bar placement", config.searchPlacement)) addButton("Search bar: ${config.searchPlacement}", "Cycle BELOW_DOCK / ABOVE_DOCK / HIDDEN") {
            val opts = listOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN")
            save(config.copy(searchPlacement = opts[(opts.indexOf(config.searchPlacement) + 1) % opts.size]))
        }
        if (show("Drawer sorting", config.drawerSort)) addButton("Drawer sort: ${config.drawerSort}", "Switch alphabetical or recent order") {
            save(config.copy(drawerSort = if (config.drawerSort == "ALPHA") "RECENT" else "ALPHA"))
        }
        if (show("Notification badges", "dots")) addToggle("Notification badges", config.showBadges) { save(config.copy(showBadges = it)) }

        addSection("Gestures & Navigation Diagnostics")
        if (show("Navigation status", diag.statusLabel)) addButton("Navigation: ${diag.statusLabel}", diag.detail) {
            Toast.makeText(this, diag.recommendation, Toast.LENGTH_LONG).show()
        }
        if (show("Swipe down notifications", "shade")) addToggle("Swipe down opens notifications", config.swipeDownNotifications) { save(config.copy(swipeDownNotifications = it)) }
        if (show("Double tap lock", "biometric")) addToggle("Double-tap to lock (Shizuku)", config.doubleTapLock) { save(config.copy(doubleTapLock = it)) }

        addSection("Backup, Health & Reset")
        if (show("Export backup", "json clipboard")) addButton("Export backup JSON", "Copies versioned layout JSON to clipboard") {
            val json = BackupManager.export(config, "2.0.0-keel")
            getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Keel backup", json))
            Toast.makeText(this, "Backup JSON copied.", Toast.LENGTH_SHORT).show()
        }
        if (show("Restore backup", "import json")) addButton("Restore backup JSON", "Paste & validate JSON before overwriting") { showImportDialog() }
        if (show("Health", "setup")) addButton("Open Keel health & help", "Check default home, battery, nav & Shizuku") {
            startActivity(Intent(this, HealthActivity::class.java))
        }
        if (show("Troubleshoot", "oem")) addButton("Open OEM troubleshooting", "Honest restrictions & reversible fixes") {
            startActivity(Intent(this, TroubleshootActivity::class.java))
        }
        if (show("Reset defaults", "wipe")) addButton("Reset layout to defaults", "Clears custom labels, hidden apps & layout") {
            save(KeelConfig())
            Toast.makeText(this, "Layout reset to defaults.", Toast.LENGTH_SHORT).show()
        }
        addSection("Updates (GitHub Repo)")
        val configuredRepo = UpdateChecker.getSavedRepo(this)
        if (show("GitHub repo", configuredRepo.ifEmpty { "single repo" })) {
            val label = configuredRepo.ifEmpty { "Not set yet — tap to configure" }
            addButton("Repo: ${label}", "Single owner/repo used for direct APK releases") { showRepoDialog() }
        }
        if (show("Check for updates", "apk release download")) {
            addButton("Check for updates", "Checks your GitHub repo Releases (HTTPS, opt-in only)") { runUpdateCheck() }
        }

        addSection("About")
        addInfo("Keel Launcher ${installedVersion()}", "${profile.manufacturer} ${profile.model} · Android ${profile.release} (API ${profile.sdk})")
    }

    private fun installedVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0-keel"
    } catch (_: Exception) {
        "2.0.0-keel"
    }

    private fun showRepoDialog() {
        val input = EditText(this).apply {
            hint = "owner/keel-launcher"
            setText(UpdateChecker.getSavedRepo(this@KeelSettingsActivity))
        }
        AlertDialog.Builder(this)
            .setTitle("GitHub repo for updates")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val raw = input.text.toString()
                if (UpdateChecker.saveRepo(this, raw)) {
                    Toast.makeText(this, "Saved repo.", Toast.LENGTH_SHORT).show()
                    render()
                } else {
                    Toast.makeText(this, "Use owner/repo format (example: alice/keel-launcher).", Toast.LENGTH_LONG).show()
                }
            }
            .setNeutralButton("Clear") { _, _ ->
                UpdateChecker.clearRepo(this)
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun runUpdateCheck() {
        val repo = UpdateChecker.getSavedRepo(this)
        if (repo.isEmpty()) {
            showRepoDialog()
            return
        }
        Toast.makeText(this, "Checking ${repo}...", Toast.LENGTH_SHORT).show()
        val current = installedVersion()
        thread {
            val res = UpdateChecker.checkLatest(repo, current)
            runOnUiThread {
                val url = res.apkUrl ?: res.releaseUrl
                if (res.ok && url != null) {
                    val title = if (res.hasUpdate) "Update available: ${res.releaseName}" else "Latest release: ${res.releaseName}"
                    AlertDialog.Builder(this)
                        .setTitle(title)
                        .setMessage(res.message)
                        .setPositiveButton("Open APK / Release") { _, _ ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                        .setNegativeButton("Close", null)
                        .show()
                } else {
                    Toast.makeText(this, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showImportDialog() {
        val input = EditText(this).apply { hint = "Paste Keel backup JSON" }
        AlertDialog.Builder(this)
            .setTitle("Restore backup")
            .setView(input)
            .setPositiveButton("Validate & Restore") { _, _ ->
                val res = BackupManager.validateAndParse(input.text.toString())
                if (res.ok && res.config != null) save(res.config)
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addSection(title: String) {
        val tv = TextView(this).apply {
            text = title
            setTextColor(getColor(R.color.keel_amber))
            textSize = 13f
            setPadding(4, 24, 4, 8)
        }
        list.addView(tv)
    }

    private fun addToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val sw = Switch(this).apply {
            text = title
            isChecked = checked
            setTextColor(getColor(R.color.keel_text))
            setBackgroundResource(R.drawable.bg_card)
            setPadding(36, 28, 36, 28)
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
        list.addView(sw, lp)
    }

    private fun addButton(title: String, subtitle: String, onClick: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(36, 24, 36, 24)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        box.addView(TextView(this).apply { text = title; setTextColor(getColor(R.color.keel_text)); textSize = 14f })
        box.addView(TextView(this).apply { text = subtitle; setTextColor(getColor(R.color.keel_text_dim)); textSize = 12f; setPadding(0, 6, 0, 0) })
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
        list.addView(box, lp)
    }

    private fun addInfo(title: String, subtitle: String) = addButton(title, subtitle) {}
}
