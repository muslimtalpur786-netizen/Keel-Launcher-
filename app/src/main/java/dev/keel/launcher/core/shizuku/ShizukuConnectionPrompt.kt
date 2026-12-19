package dev.keel.launcher.core.shizuku

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.provider.Settings
import android.widget.Toast

/** Prompts the user with actionable Wireless Debugging steps if Shizuku is missing or stopped. */
object ShizukuConnectionPrompt {
    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun showIfNeeded(activity: Activity, monitor: ShizukuStatusMonitor): Boolean {
        val status = ShizukuBridge.status()
        if (status == ShizukuStatus.READY) return false

        if (status == ShizukuStatus.NEEDS_PERMISSION) {
            AlertDialog.Builder(activity)
                .setTitle("Allow Shizuku access")
                .setMessage("Shizuku is running. Grant Keel permission to run reversible OEM fixes (animations, gesture bridge, notification badges).")
                .setPositiveButton("Request permission") { _, _ -> ShizukuBridge.requestPermission() }
                .setNegativeButton("Later", null)
                .show()
            return true
        }

        val installed = monitor.isInstalled()
        val message = if (installed) {
            "Shizuku is installed but not running.\n\n1. Open Shizuku\n2. Tap Start under Wireless Debugging\n3. Return to Keel to apply one-click fixes."
        } else {
            "Shizuku is not installed.\n\nInstall moe.shizuku.privileged.api, pair Wireless Debugging once, then reopen Keel Troubleshooting."
        }
        AlertDialog.Builder(activity)
            .setTitle(if (installed) "Start Shizuku" else "Install Shizuku")
            .setMessage(message)
            .setPositiveButton(if (installed) "Open Shizuku" else "Developer options") { _, _ ->
                openFallback(activity, installed)
            }
            .setNegativeButton("Continue manually", null)
            .show()
        return true
    }

    private fun openFallback(activity: Activity, installed: Boolean) {
        val intent = if (installed) {
            activity.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        } else {
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        }
        try {
            if (intent != null) activity.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(activity, "Open Shizuku manually", Toast.LENGTH_SHORT).show()
        }
    }
}
