package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import dev.keel.launcher.health.HealthActivity

/** Long-press menus. Kept out of HomeActivity so each file stays small. */
object HomeMenus {
    private const val PIN = 1
    private const val INFO = 2
    private const val UNINSTALL = 3
    private const val HEALTH = 4
    private const val WALLPAPER = 5

    fun appMenu(
        activity: Activity,
        anchor: View,
        pinned: Boolean,
        app: AppEntry,
        onTogglePin: (AppEntry) -> Unit,
    ) {
        val menu = PopupMenu(activity, anchor)
        menu.menu.add(0, PIN, 0, if (pinned) "Remove from dock" else "Pin to dock")
        menu.menu.add(0, INFO, 1, "App info")
        menu.menu.add(0, UNINSTALL, 2, "Uninstall")
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                PIN -> onTogglePin(app)
                INFO -> startSafely(
                    activity,
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")),
                )
                UNINSTALL -> startSafely(activity, Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
            }
            true
        }
        menu.show()
    }

    fun homeMenu(activity: Activity, anchor: View) {
        val menu = PopupMenu(activity, anchor)
        menu.menu.add(0, HEALTH, 0, "Keel health & keelp")
        menu.menu.add(0, WALLPAPER, 1, "Change wallpaper")
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                HEALTH -> startSafely(activity, Intent(activity, HealthActivity::class.java))
                WALLPAPER -> startSafely(
                    activity,
                    Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"),
                )
            }
            true
        }
        menu.show()
    }

    private fun startSafely(activity: Activity, intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show()
        }
    }
}
