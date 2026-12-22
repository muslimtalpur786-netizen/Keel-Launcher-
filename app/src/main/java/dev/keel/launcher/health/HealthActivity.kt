package dev.keel.launcher.health

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.KeelApp
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFixCatalog
import dev.keel.launcher.core.health.Check
import dev.keel.launcher.core.health.DebugReport
import dev.keel.launcher.core.health.HealthChecks
import dev.keel.launcher.core.health.Status
import dev.keel.launcher.core.mind.OneMind
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuSnapshotStore
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.home.HomeActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import java.util.concurrent.Executors

/** Styled health, setup, navigation diagnostic & quick-action hub with async Shizuku execution. */
class HealthActivity : Activity() {
    private val profile by lazy { DeviceProfile.detect() }
    private val guard get() = (application as KeelApp).crashGuard
    private val executor = Executors.newSingleThreadExecutor()
    private var busy = false
    private var animateInitial = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_health)

        val content = findViewById<View>(R.id.healthContent)
        val basePad = (20 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.healthRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad * 2 + bars.bottom + (28 * resources.displayMetrics.density).toInt(),
            )
            insets
        }

        findViewById<Button>(R.id.setDefault).setOnClickListener {
            when (ShizukuBridge.status()) {
                ShizukuStatus.READY -> applyAllShizukuFixes()
                ShizukuStatus.NEEDS_PERMISSION -> ShizukuBridge.requestPermission()
                ShizukuStatus.NOT_RUNNING ->
                    HealthChecks.startFirstWorking(this, HealthChecks.run(this, profile).firstOrNull()?.fixIntents.orEmpty())
            }
        }
        findViewById<Button>(R.id.openHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }
        findViewById<Button>(R.id.openSettings).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
        findViewById<Button>(R.id.openTroubleshoot).setOnClickListener {
            startActivity(Intent(this, TroubleshootActivity::class.java))
        }
        findViewById<Button>(R.id.copyReport).setOnClickListener {
            val report = DebugReport.build(this, profile, HealthChecks.run(this, profile), guard)
            getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText("Keel report", report))
            Toast.makeText(this, "Copied debug report.", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.exitSafe).setOnClickListener {
            guard.exitSafeMode()
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        KeelAnimator.applyCloseTransition(this)
    }

    private fun applyAllShizukuFixes() {
        if (busy) return
        val ids = OemFixCatalog.forFamily(profile.family).map { it.commandId }
        val btn = findViewById<Button>(R.id.setDefault)
        busy = true
        btn.isEnabled = false
        btn.text = "Applying ${ids.size} Shizuku fixes…"
        executor.execute {
            val summary = ShizukuBridge.runBatch(ids, packageName)
            ids.forEach { ShizukuSnapshotStore.recordApplied(this, it, "Batch fix") }
            runOnUiThread {
                if (isDestroyed || isFinishing) return@runOnUiThread
                busy = false
                btn.isEnabled = true
                val msg = if (summary.timedOut > 0) {
                    "Applied ${summary.succeeded}/${summary.total} fixes (${summary.timedOut} timed out safely)."
                } else {
                    "Applied ${summary.succeeded}/${summary.total} Shizuku fixes."
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                render()
            }
        }
    }

    private fun render() {
        val cfg = OneMind.config()
        val p = ThemeEngine.applyActivityTheme(this, findViewById(R.id.healthRoot), findViewById(R.id.healthContent), cfg)
        findViewById<TextView>(R.id.deviceInfo).apply {
            text = profile.summary()
            setTextColor(p.textDim)
        }
        val safe = guard.isSafeMode
        val safeInfo = findViewById<TextView>(R.id.safeInfo)
        safeInfo.visibility = if (safe) View.VISIBLE else View.GONE
        safeInfo.text = if (safe) "Safe mode is ON.\n${guard.lastCrash ?: ""}" else ""
        findViewById<Button>(R.id.exitSafe).visibility = if (safe) View.VISIBLE else View.GONE

        if (!busy) {
            findViewById<Button>(R.id.setDefault).text = when (ShizukuBridge.status()) {
                ShizukuStatus.READY -> getString(R.string.btn_apply_shizuku)
                ShizukuStatus.NEEDS_PERMISSION -> getString(R.string.btn_grant_shizuku)
                ShizukuStatus.NOT_RUNNING -> getString(R.string.btn_set_default)
            }
        }

        val list = findViewById<LinearLayout>(R.id.list)
        list.removeAllViews()
        val checks = try { HealthChecks.run(this, profile) } catch (_: Throwable) { emptyList() }
        checks.forEach { list.addView(row(list, it, p)) }
        if (animateInitial) {
            animateInitial = false
            KeelAnimator.staggerChildren(list, reducedMotion = cfg.reducedMotion, stepDelayMs = 26L)
        }
    }

    private fun row(parent: LinearLayout, check: Check, p: dev.keel.launcher.core.theme.KeelPalette): View {
        val view = layoutInflater.inflate(R.layout.item_check, parent, false)
        view.background = ThemeEngine.cardSurface(this, p, 18f)
        val badgeView = view.findViewById<TextView>(R.id.checkStatus)
        val (label, colorRes) = when (check.status) {
            Status.OK -> "OK" to R.color.keel_green
            Status.WARN -> "Action needed" to R.color.keel_amber
            Status.INFO -> "Info" to R.color.keel_text_dim
        }
        badgeView.text = label
        badgeView.setTextColor(ContextCompat.getColor(this, colorRes))
        view.findViewById<TextView>(R.id.checkTitle).apply { text = check.title; setTextColor(p.text) }
        view.findViewById<TextView>(R.id.checkDetail).apply { text = check.detail; setTextColor(p.textDim) }
        val fix = view.findViewById<Button>(R.id.checkFix)
        if (check.status != Status.OK && (check.fixIntents.isNotEmpty() || check.shizukuCommand != null)) {
            fix.visibility = View.VISIBLE
            fix.setOnClickListener {
                val cmd = check.shizukuCommand
                if (cmd != null && ShizukuBridge.status() == ShizukuStatus.READY) {
                    fix.isEnabled = false
                    executor.execute {
                        val res = ShizukuBridge.run(cmd, packageName)
                        if (res.ok) ShizukuSnapshotStore.recordApplied(this, cmd, check.title)
                        runOnUiThread {
                            if (isDestroyed || isFinishing) return@runOnUiThread
                            fix.isEnabled = true
                            Toast.makeText(this, res.output, Toast.LENGTH_SHORT).show()
                            render()
                        }
                    }
                } else if (!HealthChecks.startFirstWorking(this, check.fixIntents)) {
                    Toast.makeText(this, "Open this setting manually", Toast.LENGTH_SHORT).show()
                }
            }
        }
        return view
    }
}
