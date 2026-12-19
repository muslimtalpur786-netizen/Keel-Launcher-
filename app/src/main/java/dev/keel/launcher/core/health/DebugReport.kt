package dev.keel.launcher.core.health

import android.content.Context
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.shizuku.ShizukuBridge

/** Plain text block users can paste anywhere for rapid troubleshooting. */
object DebugReport {
    fun build(ctx: Context, profile: DeviceProfile, checks: List<Check>, guard: CrashGuard): String =
        buildString {
            appendLine("Keel debug report")
            appendLine("App: ${versionName(ctx)}")
            appendLine(profile.summary())
            appendLine("Shizuku: ${ShizukuBridge.status()}")
            appendLine("Safe mode: ${guard.isSafeMode}")
            appendLine("Checks:")
            checks.forEach { appendLine("- [${it.status}] ${it.title}: ${it.detail}") }
            appendLine("Last crash:")
            appendLine(guard.lastCrash ?: "none")
        }

    private fun versionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (_: Exception) {
        "?"
    }
}
