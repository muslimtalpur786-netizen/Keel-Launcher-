package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.Toast
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.GestureAction
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShellResult
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuExecutor
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Real configurable gesture dispatcher with haptic feedback, async single-flight Shizuku execution, and Activity transitions. */
object GestureEngine {
    private val bgExecutor = Executors.newSingleThreadExecutor()
    private val commandInFlight = AtomicBoolean(false)

    /** Pure user-facing error formatter exposed for JVM testing. */
    fun formatShizukuFailure(actionLabel: String, result: ShellResult): String = when {
        result.ok -> ""
        result.output.contains("timed out", ignoreCase = true) -> "$actionLabel timed out safely"
        result.output.contains("not connected", ignoreCase = true) ||
            result.output.contains("not ready", ignoreCase = true) -> "Shizuku is not ready"
        result.output.isBlank() -> "$actionLabel failed"
        else -> "$actionLabel failed: ${result.output}"
    }

    /** Executes an allowlisted Shizuku command off the main thread, preventing duplicate taps and Activity leaks. */
    fun runCommandAsync(
        activity: Activity,
        id: ShizukuCommandId,
        actionLabel: String,
        silentOnUnavailable: Boolean = false,
    ) {
        when (ShizukuBridge.status()) {
            ShizukuStatus.NOT_RUNNING -> {
                if (!silentOnUnavailable) showToast(activity, "Start Shizuku to use $actionLabel")
                return
            }
            ShizukuStatus.NEEDS_PERMISSION -> {
                if (!silentOnUnavailable) showToast(activity, "Authorize Shizuku permission to use $actionLabel")
                return
            }
            ShizukuStatus.READY -> Unit
        }
        if (!commandInFlight.compareAndSet(false, true)) return
        val pkg = activity.packageName
        bgExecutor.execute {
            val res = try {
                ShizukuExecutor.execute(id, pkg)
            } catch (e: Throwable) {
                ShellResult(false, e.message ?: "$actionLabel failed")
            } finally {
                commandInFlight.set(false)
            }
            if (!res.ok) {
                val msg = formatShizukuFailure(actionLabel, res)
                showToast(activity, msg)
            }
        }
    }

    private fun showToast(activity: Activity, message: String) {
        activity.runOnUiThread {
            if (!activity.isDestroyed && !activity.isFinishing && message.isNotBlank()) {
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            }
        }
    }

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
                    runCommandAsync(activity, ShizukuCommandId.EXPAND_NOTIFICATIONS, "Notifications", silentOnUnavailable = true)
                } else {
                    try {
                        val sb = activity.getSystemService("statusbar")
                        sb?.javaClass?.getMethod("expandNotificationsPanel")?.invoke(sb)
                    } catch (_: Exception) {
                        onOpenDrawer(false)
                    }
                }
            }
            GestureAction.LOCK_SCREEN -> runCommandAsync(activity, ShizukuCommandId.LOCK_SCREEN_SLEEP, "Lock screen")
            GestureAction.NONE -> Unit
        }
    }
}
