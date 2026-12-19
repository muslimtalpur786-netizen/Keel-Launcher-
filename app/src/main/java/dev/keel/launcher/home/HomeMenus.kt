package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity

/** Long-press menus kept out of HomeActivity so each file stays concise. */
object HomeMenus {
    private const val SETTINGS = 1
    private const val HIDDEN = 2
    private const val TROUBLESHOOT = 3
    private const val HEALTH = 4
    private const val WALLPAPER = 5
    private const val LOCK = 6

    fun homeMenu(activity: Activity, anchor: View, hiddenCount: Int, onOpenHidden: () -> Unit) {
        val menu = PopupMenu(activity, anchor)
        menu.menu.add(0, SETTINGS, 0, "Keel settings")
        menu.menu.add(0, HIDDEN, 1, if (hiddenCount > 0) "Hidden apps ($hiddenCount)" else "Hidden apps")
        menu.menu.add(0, TROUBLESHOOT, 2, "OEM troubleshooting")
        menu.menu.add(0, HEALTH, 3, "Keel health & help")
        menu.menu.add(0, WALLPAPER, 4, "Change wallpaper")
        if (ShizukuBridge.status() == ShizukuStatus.READY) {
            menu.menu.add(0, LOCK, 5, "Lock screen (biometric safe)")
        }
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                SETTINGS -> startSafely(activity, Intent(activity, KeelSettingsActivity::class.java))
                HIDDEN -> onOpenHidden()
                TROUBLESHOOT -> startSafely(activity, Intent(activity, TroubleshootActivity::class.java))
                HEALTH -> startSafely(activity, Intent(activity, HealthActivity::class.java))
                WALLPAPER -> startSafely(activity, Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
                LOCK -> ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, activity.packageName)
            }
            true
        }
        menu.show()
    }

    private fun startSafely(activity: Activity, intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show()
        }
    }
}
