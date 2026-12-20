package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.provider.Settings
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
import dev.keel.launcher.core.system.KeelAccessibilityService
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Unified gesture dispatcher with Shizuku-free Accessibility lock fallback, async single-flight Shizuku, and transitions. */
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

    /** Pure strategy resolver for double-tap-to-lock (JVM unit-testable). */
    fun resolveLockStrategy(accessibilityReady: Boolean, shizukuReady: Boolean): String = when {
        accessibilityReady -> "ACCESSIBILITY"
        shizukuReady -> "SHIZUKU"
        else -> "NEEDS_SETUP"
    }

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
            if (!res.ok) showToast(activity, formatShizukuFailure(actionLabel, res))
        }
    }

    private fun performLockScreen(activity: Activity) {
        when (resolveLockStrategy(KeelAccessibilityService.isConnected(), ShizukuBridge.status() == ShizukuStatus.READY)) {
            "ACCESSIBILITY" -> if (!KeelAccessibilityService.lockScreenNow()) {
                showToast(activity, "Could not lock screen via Accessibility")
            }
            "SHIZUKU" -> runCommandAsync(activity, ShizukuCommandId.LOCK_SCREEN_SLEEP, "Lock screen")
            else -> {
                showToast(activity, "Enable Keel Screen Lock in Accessibility (no Shizuku needed)")
                try { activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (_: Exception) { }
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
            GestureAction.SETTINGS -> { activity.startActivity(Intent(activity, KeelSettingsActivity::class.java)); KeelAnimator.applyOpenTransition(activity) }
            GestureAction.HEALTH -> { activity.startActivity(Intent(activity, HealthActivity::class.java)); KeelAnimator.applyOpenTransition(activity) }
            GestureAction.TROUBLESHOOT -> { activity.startActivity(Intent(activity, TroubleshootActivity::class.java)); KeelAnimator.applyOpenTransition(activity) }
            GestureAction.OVERVIEW -> onOverview()
            GestureAction.QUICK_SETTINGS -> expandPanel(activity, "expandSettingsPanel", null) { onOpenDrawer(false) }
            GestureAction.NOTIFICATIONS -> {
                if (!config.swipeDownNotifications) return
                if (ShizukuBridge.status() == ShizukuStatus.READY) {
                    runCommandAsync(activity, ShizukuCommandId.EXPAND_NOTIFICATIONS, "Notifications", silentOnUnavailable = true)
                } else expandPanel(activity, "expandNotificationsPanel", null) { onOpenDrawer(false) }
            }
            GestureAction.LOCK_SCREEN -> if (config.doubleTapLock) performLockScreen(activity)
            GestureAction.LAUNCH_APP -> {
                val target = config.quickLaunchAppPkg
                val launch = if (target.isNotBlank()) activity.packageManager.getLaunchIntentForPackage(target) else null
                if (launch != null) {
                    try { activity.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { showToast(activity, "Can't launch app") }
                } else showToast(activity, "Choose a gesture app in Settings")
            }
            GestureAction.NONE -> Unit
        }
    }

    private fun expandPanel(activity: Activity, method: String, fallback: String?, onFail: () -> Unit) {
        try {
            val sb = activity.getSystemService("statusbar")
            sb?.javaClass?.getMethod(method)?.invoke(sb) ?: fallback?.let { showToast(activity, it) }
        } catch (_: Exception) {
            onFail()
        }
    }
}
