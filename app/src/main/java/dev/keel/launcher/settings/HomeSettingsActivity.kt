package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/** Compatibility shim routing directly to the unified 16-section KeelSettingsActivity. */
class HomeSettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, KeelSettingsActivity::class.java))
        finish()
    }
}
