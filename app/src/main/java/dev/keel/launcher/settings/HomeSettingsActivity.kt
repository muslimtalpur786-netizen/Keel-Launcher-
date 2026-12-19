package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.health.TroubleshootActivity

class HomeSettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_settings)

        val prefs = getSharedPreferences("keel_layout", MODE_PRIVATE)
        val glanceSwitch = findViewById<Switch>(R.id.switchAtAGlance)
        val labelsSwitch = findViewById<Switch>(R.id.switchLabels)
        val badgesSwitch = findViewById<Switch>(R.id.switchBadges)

        glanceSwitch.isChecked = prefs.getBoolean("show_at_a_glance", true)
        labelsSwitch.isChecked = prefs.getBoolean("show_labels", true)
        badgesSwitch.isChecked = prefs.getBoolean("show_badges", true)

        glanceSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_at_a_glance", on).apply() }
        labelsSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_labels", on).apply() }
        badgesSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_badges", on).apply() }

        findViewById<Button>(R.id.btnCycleShape).setOnClickListener {
            val current = prefs.getString("icon_shape", IconShape.SQUIRCLE.name)
            val all = IconShape.values()
            val next = all[(all.indexOfFirst { it.name == current }.coerceAtLeast(0) + 1) % all.size]
            prefs.edit().putString("icon_shape", next.name).apply()
            it.let { b -> (b as Button).text = "Icon shape: ${next.name.lowercase()}" }
        }

        findViewById<Button>(R.id.btnOpenTroubleshoot).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
    }
}
