package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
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
import dev.keel.launcher.core.healer.BackupManager
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.theme.ThemeEngine

/** Complete, persistent, searchable 16-section Keel launcher settings application. */
class KeelSettingsActivity : Activity(), SettingsRenderer {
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

    private fun installedVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "3.0.0-keel"
    } catch (_: Exception) { "3.0.0-keel" }

    private fun render() {
        val q = search.text.toString().trim().lowercase()
        val palette = ThemeEngine.resolve(this, config)
        findViewById<View>(R.id.settingsRoot).setBackgroundColor(palette.surface)
        list.removeAllViews()
        val show: (String, String) -> Boolean = { t, d -> q.isEmpty() || t.lowercase().contains(q) || d.lowercase().contains(q) }
        SettingsSections.build(
            a = this,
            ui = this,
            c = config,
            profile = profile,
            version = installedVersion(),
            save = ::save,
            onSaveBackupFile = {
                val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json").putExtra(Intent.EXTRA_TITLE, "keel-backup-v3.json")
                try { startActivityForResult(i, REQ_EXPORT) } catch (_: Exception) { SettingsDialogs.copyBackup(this, config, installedVersion()) }
            },
            onOpenBackupFile = {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                try { startActivityForResult(i, REQ_IMPORT) } catch (_: Exception) { SettingsDialogs.showImportWithPreview(this, null, ::save) }
            },
            show = show,
        )
    }

    @Deprecated("SAF document callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        if (requestCode == REQ_EXPORT) {
            try {
                contentResolver.openOutputStream(uri)?.use { it.write(BackupManager.export(config, installedVersion()).toByteArray()) }
                Toast.makeText(this, "Backup saved to file", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) { Toast.makeText(this, "Save failed", Toast.LENGTH_SHORT).show() }
        } else if (requestCode == REQ_IMPORT) {
            try {
                val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                SettingsDialogs.showImportWithPreview(this, text, ::save)
            } catch (_: Exception) { Toast.makeText(this, "Could not read backup file", Toast.LENGTH_SHORT).show() }
        }
    }

    override fun section(title: String) {
        val p = ThemeEngine.resolve(this, config)
        list.addView(TextView(this).apply {
            text = title; setTextColor(p.accent); textSize = 13f; setPadding(4, 24, 4, 8)
        })
    }

    override fun toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val p = ThemeEngine.resolve(this, config)
        val sw = Switch(this).apply {
            text = title; isChecked = checked; setTextColor(p.text)
            setBackgroundResource(R.drawable.bg_card); setPadding(36, 26, 36, 26)
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        list.addView(sw, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
    }

    override fun action(title: String, subtitle: String, onClick: () -> Unit) {
        val p = ThemeEngine.resolve(this, config)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundResource(R.drawable.bg_card)
            setPadding(36, 22, 36, 22); isClickable = true; isFocusable = true; setOnClickListener { onClick() }
        }
        box.addView(TextView(this).apply { text = title; setTextColor(p.text); textSize = 14f })
        box.addView(TextView(this).apply { text = subtitle; setTextColor(p.textDim); textSize = 12f; setPadding(0, 5, 0, 0) })
        list.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
    }

    private companion object { const val REQ_EXPORT = 3001; const val REQ_IMPORT = 3002 }
}
