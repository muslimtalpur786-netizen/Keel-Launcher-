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

/** Long-press workspace menu giving direct access to editing, widgets, folders, presets, settings & health. */
object HomeMenus {
    fun homeMenu(
        activity: Activity,
        anchor: View,
        hiddenCount: Int,
        workspaceLocked: Boolean,
        onEditMode: () -> Unit,
        onAddFolder: () -> Unit,
        onAddWidget: () -> Unit,
        onOverview: () -> Unit,
        onOpenHidden: () -> Unit,
    ) {
        val menu = PopupMenu(activity, anchor)
        if (!workspaceLocked) {
            menu.menu.add(0, 1, 0, "Edit workspace")
            menu.menu.add(0, 2, 1, "Add folder")
            menu.menu.add(0, 3, 2, "Add widget")
        }
        menu.menu.add(0, 4, 3, "Workspace pages")
        menu.menu.add(0, 5, 4, "Keel settings")
        menu.menu.add(0, 6, 5, if (hiddenCount > 0) "Hidden apps ($hiddenCount)" else "Hidden apps")
        menu.menu.add(0, 7, 6, "OEM troubleshooting")
        menu.menu.add(0, 8, 7, "Keel health & help")
        menu.menu.add(0, 9, 8, "Change wallpaper")
        if (ShizukuBridge.status() == ShizukuStatus.READY) {
            menu.menu.add(0, 10, 9, "Lock screen (biometric safe)")
        }
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                1 -> onEditMode()
                2 -> onAddFolder()
                3 -> onAddWidget()
                4 -> onOverview()
                5 -> startSafely(activity, Intent(activity, KeelSettingsActivity::class.java))
                6 -> onOpenHidden()
                7 -> startSafely(activity, Intent(activity, TroubleshootActivity::class.java))
                8 -> startSafely(activity, Intent(activity, HealthActivity::class.java))
                9 -> startSafely(activity, Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
                10 -> GestureEngine.runCommandAsync(activity, ShizukuCommandId.LOCK_SCREEN_SLEEP, "Lock screen")
            }
            true
        }
        menu.show()
    }

    private fun startSafely(activity: Activity, intent: Intent) {
        try { activity.startActivity(intent) }
        catch (_: Exception) { Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show() }
    }
}
