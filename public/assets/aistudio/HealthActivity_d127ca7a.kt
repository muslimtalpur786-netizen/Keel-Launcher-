package dev.keel.launcher.health

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.KeelApp
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.health.Check
import dev.keel.launcher.core.health.DebugReport
import dev.keel.launcher.core.health.HealthChecks
import dev.keel.launcher.core.health.Status

/** First screen users see: keelp wizard + health checks + "copy report" for AI chats. */
class HealthActivity : Activity() {

    private val profile by lazy { DeviceProfile.detect() }
    private val guard get() = (application as KeelApp).crashGuard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_health)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.healthRoot)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        findViewById<Button>(R.id.setDefault).setOnClickListener {
            val checks = HealthChecks.run(this, profile)
            HealthChecks.startFirstWorking(this, checks.first().fixIntents)
        }
        findViewById<Button>(R.id.copyReport).setOnClickListener {
            val report = DebugReport.build(this, profile, HealthChecks.run(this, profile), guard)
            getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText("Keel report", report))
            Toast.makeText(this, "Copied. Paste it into your AI chat.", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.exitSafe).setOnClickListener {
            guard.exitSafeMode()
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        render() // re-check after the user comes back from a settings page
    }

    private fun render() {
        findViewById<TextView>(R.id.deviceInfo).text = profile.summary()
        val safe = guard.isSafeMode
        findViewById<TextView>(R.id.safeInfo).text =
            if (safe) "Safe mode is ON.\n${guard.lastCrash ?: ""}" else ""
        findViewById<Button>(R.id.exitSafe).visibility = if (safe) View.VISIBLE else View.GONE

        val list = findViewById<LinearLayout>(R.id.list)
        list.removeAllViews()
        HealthChecks.run(this, profile).forEach { list.addView(row(list, it)) }
    }

    private fun row(parent: LinearLayout, check: Check): View {
        val view = layoutInflater.inflate(R.layout.item_check, parent, false)
        val icon = when (check.status) {
            Status.OK -> "✅"
            Status.WARN -> "⚠️"
            Status.INFO -> "ℹ️"
        }
        view.findViewById<TextView>(R.id.checkTitle).text = "$icon ${check.title}"
        view.findViewById<TextView>(R.id.checkDetail).text = check.detail
        val fix = view.findViewById<Button>(R.id.checkFix)
        if (check.status != Status.OK && check.fixIntents.isNotEmpty()) {
            fix.visibility = View.VISIBLE
            fix.setOnClickListener {
                if (!HealthChecks.startFirstWorking(this, check.fixIntents)) {
                    Toast.makeText(this, "Open this setting manually", Toast.LENGTH_SHORT).show()
                }
            }
        }
        return view
    }
}
