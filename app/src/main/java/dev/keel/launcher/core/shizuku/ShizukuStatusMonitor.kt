package dev.keel.launcher.core.shizuku

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Automatically checks Shizuku installation, binder liveness, and permission grant. */
class ShizukuStatusMonitor(private val context: Context) {
    private val pkg = "moe.shizuku.privileged.api"
    private var lastStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING

    private val binderReceived = Shizuku.OnBinderReceivedListener { notifyChanged() }
    private val binderDead = Shizuku.OnBinderDeadListener { notifyChanged() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> notifyChanged() }
    private var callback: ((ShizukuStatus) -> Unit)? = null

    fun isInstalled(): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun start(onChanged: (ShizukuStatus) -> Unit) {
        callback = onChanged
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        } catch (_: Throwable) {
            // Shizuku service unavailable
        }
        onChanged(ShizukuBridge.status())
    }

    fun stop() {
        callback = null
        try {
            Shizuku.removeBinderReceivedListener(binderReceived)
            Shizuku.removeBinderDeadListener(binderDead)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        } catch (_: Throwable) {
            // ignore
        }
    }

    private fun notifyChanged() {
        val next = ShizukuBridge.status()
        if (next != lastStatus) {
            lastStatus = next
            callback?.invoke(next)
        }
    }
}
