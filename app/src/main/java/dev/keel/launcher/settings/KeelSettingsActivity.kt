package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.BackupManager
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.theme.KeelPalette
import dev.keel.launcher.core.theme.ThemeEngine

/** Material 3 Expressive Liquid Glass Settings dashboard with live real-time SeekBar sliders. */
class KeelSettingsActivity : Activity(), SettingsRenderer {
    private lateinit var store: ConfigStore
    private lateinit var config: KeelConfig
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private var currentPalette: KeelPalette? = null
    private var currentGroup: LinearLayout? = null
    private var pendingSectionTitle: String? = null
    private var animateInitial = true
    private val profile by lazy { DeviceProfile.detect() }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContentView(R.layout.activity_keel_settings)
        store = ConfigStore(this); config = store.load()
        list = findViewById(R.id.settingsList); search = findViewById(R.id.settingsSearch)
        findViewById<View>(R.id.btnSettingsBack).setOnClickListener { finish() }

        val content = findViewById<View>(R.id.settingsContent); val scrim = findViewById<View>(R.id.settingsNavScrim); val padH = dp(16)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsFrame)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(padH + bars.left, bars.top + dp(10), padH + bars.right, bars.bottom + dp(56))
            scrim.layoutParams = scrim.layoutParams.apply { height = maxOf(dp(56), bars.bottom + dp(28)) }
            insets
        }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = render()
        })
        render()
    }

    override fun finish() { super.finish(); KeelAnimator.applyCloseTransition(this) }

    private fun save(next: KeelConfig, rebuild: Boolean = true) {
        config = next
        store.save(next)
        if (rebuild) render()
    }

    private fun installedVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "3.0.0-keel"
    } catch (_: Exception) { "3.0.0-keel" }

    private fun render() {
        val q = search.text.toString().trim().lowercase()
        val p = ThemeEngine.resolve(this, config)
        currentPalette = p
        currentGroup = null
        pendingSectionTitle = null

        val frame = findViewById<View>(R.id.settingsFrame)
        val rootView = findViewById<View>(R.id.settingsRoot)
        if (p.isGlass) {
            frame.background = ThemeEngine.drawerBackdropDrawable(p)
            rootView.setBackgroundColor(Color.TRANSPARENT)
            ThemeEngine.applyWallpaperBlur(window, config.blurAmount, config.reducedMotion)
        } else {
            frame.setBackgroundColor(p.surface)
            rootView.setBackgroundColor(p.surface)
            ThemeEngine.applyWallpaperBlur(window, 0, true)
        }
        val scrimBase = if (p.isGlass) ThemeEngine.withAlpha(p.surface and 0xFFFFFF, 0xD8) else p.surface
        findViewById<View>(R.id.settingsNavScrim).background = GradientDrawable(
            GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(scrimBase, Color.TRANSPARENT),
        )
        findViewById<TextView>(R.id.settingsHeaderTitle).setTextColor(p.text)
        findViewById<View>(R.id.settingsSearchPill).background = ThemeEngine.glassPillBackground(this, config, p, 28f)

        list.removeAllViews()
        val show: (String, String) -> Boolean = { t, d -> q.isEmpty() || t.lowercase().contains(q) || d.lowercase().contains(q) }
        SettingsSections.build(
            a = this, ui = this, c = config, profile = profile, version = installedVersion(),
            save = { transform -> save(transform(config), rebuild = true) },
            saveLive = { transform -> save(transform(config), rebuild = false) },
            onSaveBackupFile = {
                val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json").putExtra(Intent.EXTRA_TITLE, "keel-backup-v3.json")
                try { startActivityForResult(i, REQ_EXPORT) } catch (_: Exception) { SettingsDialogs.copyBackup(this, config, installedVersion()) }
            },
            onOpenBackupFile = {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                try { startActivityForResult(i, REQ_IMPORT) } catch (_: Exception) { SettingsDialogs.showImportWithPreview(this, null) { save(it) } }
            },
            show = show,
        )
        if (animateInitial) { animateInitial = false; KeelAnimator.staggerChildren(list, config.reducedMotion, stepDelayMs = 24L) }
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
                SettingsDialogs.showImportWithPreview(this, text) { save(it) }
            } catch (_: Exception) { Toast.makeText(this, "Could not read backup file", Toast.LENGTH_SHORT).show() }
        }
    }

    override fun section(title: String) {
        pendingSectionTitle = title
        currentGroup = null
    }

    private fun ensureGroup(): LinearLayout {
        currentGroup?.let { return it }
        val p = currentPalette ?: ThemeEngine.resolve(this, config)
        pendingSectionTitle?.let { header ->
            val softAccent = ThemeEngine.blend(p.textDim, p.accent, 0.56f)
            list.addView(TextView(this).apply {
                text = header
                setTextColor(softAccent)
                textSize = 13f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                letterSpacing = 0.02f
                setPadding(dp(12), dp(22), dp(12), dp(8))
            })
            pendingSectionTitle = null
        }
        val group = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ThemeEngine.cardSurface(context, p, 24f)
            clipToOutline = true
        }
        list.addView(group, LinearLayout.LayoutParams(-1, -2))
        currentGroup = group
        return group
    }

    private fun addDivider(group: LinearLayout) {
        if (group.childCount == 0) return
        group.addView(View(this).apply {
            setBackgroundColor(ThemeEngine.withAlpha(Color.WHITE, 0x18))
        }, LinearLayout.LayoutParams(-1, 1).apply {
            marginStart = dp(60)
            marginEnd = dp(16)
        })
    }

    private fun iconBadge(iconRes: Int, p: KeelPalette): View {
        val softFill = ThemeEngine.withAlpha(ThemeEngine.blend(p.surface, p.accent, 0.18f), 0xCC)
        val iconColor = ThemeEngine.blend(p.text, p.accent, 0.58f)
        return LinearLayout(this).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(softFill) }
            addView(ImageView(context).apply {
                setImageResource(iconRes)
                setColorFilter(iconColor)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(18), dp(18)))
        }
    }

    override fun toggle(iconRes: Int, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
        val p = currentPalette ?: ThemeEngine.resolve(this, config)
        val group = ensureGroup()
        addDivider(group)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14)); isClickable = true; isFocusable = true
        }
        row.addView(iconBadge(iconRes, p), LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(14) })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply { text = title; setTextColor(p.text); textSize = 15f })
        if (!subtitle.isNullOrBlank()) {
            labels.addView(TextView(this).apply { text = subtitle; setTextColor(p.textDim); textSize = 12.5f; setPadding(0, dp(2), 0, 0) })
        }
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(12) })
        val sw = M3SwitchView(
            context = this, initialChecked = checked, accentColor = p.accent,
            offTrackColor = ThemeEngine.withAlpha(p.surface, 0xCC), offBorderColor = ThemeEngine.withAlpha(Color.WHITE, 0x55),
            onThumbColor = p.onAccent, offThumbColor = p.textDim,
            onToggle = { on -> HapticEngine.tabSwitch(row, config.hapticEnabled); onChange(on) },
        )
        row.setOnClickListener { sw.performClick() }
        row.addView(sw)
        group.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    override fun action(iconRes: Int, title: String, subtitle: String, showChevron: Boolean, onClick: () -> Unit) {
        val p = currentPalette ?: ThemeEngine.resolve(this, config)
        val group = ensureGroup()
        addDivider(group)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(14), dp(14)); isClickable = true; isFocusable = true
            setOnClickListener { HapticEngine.tap(this, config.hapticEnabled); onClick() }
        }
        row.addView(iconBadge(iconRes, p), LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(14) })
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(TextView(this).apply { text = title; setTextColor(p.text); textSize = 15f })
        if (subtitle.isNotBlank()) labels.addView(TextView(this).apply { text = subtitle; setTextColor(p.textDim); textSize = 12.5f; setPadding(0, dp(2), 0, 0) })
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        if (showChevron) row.addView(ImageView(this).apply { setImageResource(R.drawable.ic_chevron_right); setColorFilter(ThemeEngine.withAlpha(p.textDim, 0x99)) }, LinearLayout.LayoutParams(dp(20), dp(20)))
        group.addView(row, LinearLayout.LayoutParams(-1, -2))
    }

    override fun slider(iconRes: Int, title: String, value: Int, min: Int, max: Int, unit: String, onChange: (Int) -> Unit) {
        val p = currentPalette ?: ThemeEngine.resolve(this, config)
        val group = ensureGroup(); addDivider(group)
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(10)) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(iconBadge(iconRes, p), LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(14) })
        top.addView(TextView(this).apply { text = title; setTextColor(p.text); textSize = 15f }, LinearLayout.LayoutParams(0, -2, 1f))
        val readout = TextView(this).apply {
            text = "${value.coerceIn(min, max)}$unit"; setTextColor(p.accent); textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        top.addView(readout); wrap.addView(top)
        val bar = SeekBar(this).apply {
            this.max = (max - min).coerceAtLeast(1); progress = value.coerceIn(min, max) - min
            progressTintList = ColorStateList.valueOf(p.accent); thumbTintList = ColorStateList.valueOf(p.accent)
            progressBackgroundTintList = ColorStateList.valueOf(ThemeEngine.withAlpha(Color.WHITE, 0x33))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, prog: Int, fromUser: Boolean) {
                    val v = min + prog; readout.text = "$v$unit"
                    if (fromUser) { HapticEngine.gridSnap(sb, config.hapticEnabled); onChange(v) }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) {
                    if (title.contains("blur", true) && p.isGlass) ThemeEngine.applyWallpaperBlur(window, config.blurAmount, config.reducedMotion)
                }
            })
        }
        wrap.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { marginStart = dp(44); topMargin = dp(4) })
        group.addView(wrap, LinearLayout.LayoutParams(-1, -2))
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private companion object { const val REQ_EXPORT = 3001; const val REQ_IMPORT = 3002 }
}
