package dev.keel.launcher.core.system

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Standard Android Accessibility lock-screen helper (API 28+).
 * Lets double-tap-to-lock work cleanly WITHOUT Shizuku or Device Admin while preserving biometrics.
 * Keel reads zero window content and performs zero background tracking.
 */
class KeelAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance?.get() === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: WeakReference<KeelAccessibilityService>? = null

        fun isConnected(): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && instance?.get() != null

        fun lockScreenNow(): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            val service = instance?.get() ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } catch (_: Throwable) {
                false
            }
        }
    }
}
