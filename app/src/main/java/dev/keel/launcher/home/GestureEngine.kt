package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.Toast
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.GestureAction
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import java.util.concurrent.Executors

/** Real configurable gesture dispatcher with haptic feedback, async Shizuku execution, and smooth Activity transitions. */
object GestureEngine {
    private val bgExecutor = Executors.newSingleThreadExecutor()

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
        HapticEngine.gestureTrigger(root, config.hapticEnabled)
        when (action) {
            GestureAction.APP_DRAWER -> onOpenDrawer(false)
            GestureAction.SEARCH -> onOpenDrawer(true)
            GestureAction.SETTINGS -> {
                activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
                KeelAnimator.applyOpenTransition(activity)
            }
            GestureAction.HEALTH -> {
                activity.startActivity(Intent(activity, HealthActivity::class.java))
                KeelAnimator.applyOpenTransition(activity)
            }
            GestureAction.TROUBLESHOOT -> {
                activity.startActivity(Intent(activity, TroubleshootActivity::class.java))
                KeelAnimator.applyOpenTransition(activity)
            }
            GestureAction.OVERVIEW -> onOverview()
            GestureAction.NOTIFICATIONS -> {
                if (ShizukuBridge.status() == ShizukuStatus.READY) {
                    val pkg = activity.packageName
                    bgExecutor.execute { ShizukuBridge.run(ShizukuCommandId.EXPAND_NOTIFICATIONS, pkg) }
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
                    val pkg = activity.packageName
                    bgExecutor.execute {
                        val res = ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, pkg)
                        if (!res.ok) {
                            activity.runOnUiThread {
                                if (!activity.isDestroyed && !activity.isFinishing) {
                                    Toast.makeText(activity, "Lock failed: ${res.output}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                } else {
                    Toast.makeText(activity, "Start & authorize Shizuku to lock screen on double tap", Toast.LENGTH_SHORT).show()
                }
            }
            GestureAction.NONE -> Unit
        }
    }
}
