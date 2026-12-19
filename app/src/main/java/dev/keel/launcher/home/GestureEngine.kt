package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.view.HapticFeedbackConstants
import android.view.View
import dev.keel.launcher.core.healer.GestureAction
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity

/** Real configurable gesture dispatcher with haptic feedback and Shizuku fallbacks. */
object GestureEngine {
    fun run(
        activity: Activity,
        root: View,
        actionName: String,
        config: KeelConfig,
        onOpenDrawer: (focusSearch: Boolean) -> Unit,
        onOverview: () -> Unit,
    ) {
        val action = GestureAction.entries.firstOrNull { it.name == actionName } ?: GestureAction.NONE
        if (action == GestureAction.NONE) return
        if (config.hapticEnabled) root.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        when (action) {
            GestureAction.APP_DRAWER -> onOpenDrawer(false)
            GestureAction.SEARCH -> onOpenDrawer(true)
            GestureAction.SETTINGS -> activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
            GestureAction.HEALTH -> activity.startActivity(Intent(activity, HealthActivity::class.java))
            GestureAction.TROUBLESHOOT -> activity.startActivity(Intent(activity, TroubleshootActivity::class.java))
            GestureAction.OVERVIEW -> onOverview()
            GestureAction.NOTIFICATIONS -> {
                if (ShizukuBridge.status() == ShizukuStatus.READY) {
                    ShizukuBridge.run(ShizukuCommandId.EXPAND_NOTIFICATIONS, activity.packageName)
                } else {
                    try {
                        val sb = activity.getSystemService("statusbar")
                        sb?.javaClass?.getMethod("expandNotificationsPanel")?.invoke(sb)
                    } catch (_: Exception) {
                        onOpenDrawer(false)
                    }
                }
            }
            GestureAction.LOCK_SCREEN -> {
                if (ShizukuBridge.status() == ShizukuStatus.READY) {
                    ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, activity.packageName)
                }
            }
            GestureAction.NONE -> Unit
        }
    }
}
