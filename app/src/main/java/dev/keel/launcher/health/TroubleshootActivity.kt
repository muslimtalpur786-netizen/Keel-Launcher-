package dev.keel.launcher.health

import android.app.Activity
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.health.TroubleshootDetector
import dev.keel.launcher.core.health.TroubleshootItem
import dev.keel.launcher.core.mind.OneMind
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuConnectionPrompt
import dev.keel.launcher.core.shizuku.ShizukuExecutor
import dev.keel.launcher.core.shizuku.ShizukuSnapshotStore
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.core.shizuku.ShizukuStatusMonitor
import dev.keel.launcher.core.theme.ThemeEngine
import java.util.concurrent.Executors

/** Dedicated troubleshooting dashboard with honest navigation diagnostics & background-safe Shizuku fix cards. */
class TroubleshootActivity : Activity() {
    private val profile by lazy { DeviceProfile.detect() }
    private lateinit var monitor: ShizukuStatusMonitor
    private val executor = Executors.newSingleThreadExecutor()
    private var lastItems: List<TroubleshootItem> = emptyList()
    private var busy = false
    private var animateInitial = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_troubleshoot)
        monitor = ShizukuStatusMonitor(this)

        val content = findViewById<View>(R.id.troubleshootContent)
        val basePad = (20 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.troubleshootRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad * 2 + bars.bottom + (28 * resources.displayMetrics.density).toInt(),
            )
            insets
        }

        findViewById<Button>(R.id.btnCheckShizuku).setOnClickListener {
            if (!ShizukuConnectionPrompt.showIfNeeded(this, monitor)) {
                Toast.makeText(this, "Shizuku is connected and ready", Toast.LENGTH_SHORT).show()
            }
            render()
        }

        findViewById<Button>(R.id.btnApplyAllFixes).setOnClickListener {
            if (busy || lastItems.isEmpty()) return@setOnClickListener
            if (ShizukuConnectionPrompt.showIfNeeded(this, monitor)) return@setOnClickListener
            val btn = it as Button
            val toRun = lastItems.map { item -> item.commandId }
            busy = true
            btn.isEnabled = false
            btn.text = "Applying ${toRun.size} fixes…"
            executor.execute {
                val summary = ShizukuBridge.runBatch(toRun, packageName)
                toRun.forEach { id -> ShizukuSnapshotStore.recordApplied(this, id, "Troubleshoot fix") }
                runOnUiThread {
                    if (isDestroyed || isFinishing) return@runOnUiThread
                    busy = false
                    btn.isEnabled = true
                    btn.text = "Apply all Shizuku fixes"
                    val msg = if (summary.timedOut > 0) {
                        "Applied ${summary.succeeded}/${summary.total} (${summary.timedOut} timed out safely)."
                    } else {
                        "Applied ${summary.succeeded}/${summary.total} Shizuku fixes."
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    render()
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        monitor.start { runOnUiThread { render() } }
    }

    override fun onStop() {
        monitor.stop()
        super.onStop()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    override fun finish() {
        super.finish()
        KeelAnimator.applyCloseTransition(this)
    }

    private fun render() {
        val cfg = OneMind.config()
        val p = ThemeEngine.applyActivityTheme(this, findViewById(R.id.troubleshootRoot), findViewById(R.id.troubleshootContent), cfg)
        val status = ShizukuBridge.status()
        val diag = NavigationDiagnostics.inspect(this, profile)
        findViewById<TextView>(R.id.shizukuStatus).apply {
            setTextColor(p.textDim)
            text = buildString {
                appendLine(when (status) {
                    ShizukuStatus.READY -> "Shizuku: Connected & authorized"
                    ShizukuStatus.NEEDS_PERMISSION -> "Shizuku: Running — permission needed"
                    ShizukuStatus.NOT_RUNNING -> "Shizuku: Not running (optional)"
                })
                append("Navigation: ${diag.statusLabel} — ${diag.detail}")
            }
        }

        val pm = getSystemService(PowerManager::class.java)
        val batteryRestricted = pm?.isIgnoringBatteryOptimizations(packageName) != true
        val animOff = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val listeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val badgesDisabled = !listeners.contains(packageName)

        lastItems = TroubleshootDetector.detect(profile, animOff, badgesDisabled, batteryRestricted)
        val allBtn = findViewById<Button>(R.id.btnApplyAllFixes)
        allBtn.visibility = if (lastItems.isNotEmpty()) View.VISIBLE else View.GONE

        val list = findViewById<LinearLayout>(R.id.troubleshootList)
        list.removeAllViews()
        lastItems.forEach { item ->
            val row = layoutInflater.inflate(R.layout.item_check, list, false)
            row.background = ThemeEngine.cardSurface(this, p, 18f)
            row.findViewById<TextView>(R.id.checkTitle).apply { text = item.title; setTextColor(p.text) }
            row.findViewById<TextView>(R.id.checkStatus).text = "Fixable"
            row.findViewById<TextView>(R.id.checkDetail).apply { text = item.reason; setTextColor(p.textDim) }
            val fixBtn = row.findViewById<Button>(R.id.checkFix)
            fixBtn.visibility = View.VISIBLE
            fixBtn.setOnClickListener {
                if (ShizukuConnectionPrompt.showIfNeeded(this, monitor)) return@setOnClickListener
                fixBtn.isEnabled = false
                executor.execute {
                    val res = ShizukuExecutor.execute(item.commandId, packageName)
                    if (res.ok) ShizukuSnapshotStore.recordApplied(this, item.commandId, item.title)
                    runOnUiThread {
                        if (isDestroyed || isFinishing) return@runOnUiThread
                        fixBtn.isEnabled = true
                        Toast.makeText(this, res.output, Toast.LENGTH_SHORT).show()
                        render()
                    }
                }
            }
            list.addView(row)
        }
        if (animateInitial) {
            animateInitial = false
            KeelAnimator.staggerChildren(list, reducedMotion = cfg.reducedMotion, stepDelayMs = 28L)
        }
    }
}
