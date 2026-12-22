package dev.keel.launcher.core.health

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavCompatStatus
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus

enum class Status { OK, WARN, INFO }

data class Check(
    val title: String,
    val status: Status,
    val detail: String,
    val fixIntents: List<Intent> = emptyList(),
    val shizukuCommand: ShizukuCommandId? = null,
)

/** Reads device state and offers honest Shizuku fixes plus manual Intent fallbacks. */
object HealthChecks {
    fun run(ctx: Context, profile: DeviceProfile): List<Check> = buildList {
        add(defaultHome(ctx))
        add(navigation(ctx, profile))
        add(shizukuCheck())
        add(accessibilityLockCheck())
        add(notificationsCheck(ctx))
        add(battery(ctx, profile))
        add(animations(ctx))
        if (profile.xiaomiFamily) add(xiaomiBackground(ctx))
    }

    fun startFirstWorking(ctx: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            try {
                ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: Exception) {
                // try next fallback
            }
        }
        return false
    }

    private fun appDetails(ctx: Context) = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${ctx.packageName}"),
    )

    private fun defaultHome(ctx: Context): Check {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val current = try {
            ctx.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        } catch (_: Exception) {
            null
        }
        val ok = current == ctx.packageName
        val shown = if (current == null || current == "android") "none chosen" else current
        return Check(
            title = "Default home app",
            status = if (ok) Status.OK else Status.WARN,
            detail = if (ok) "Keel is your default home app." else "Current: $shown. Set Keel as default.",
            fixIntents = listOf(
                Intent(Settings.ACTION_HOME_SETTINGS),
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            ),
            shizukuCommand = ShizukuCommandId.SET_HOME_ROLE,
        )
    }

    private fun navigation(ctx: Context, profile: DeviceProfile): Check {
        val diag = NavigationDiagnostics.inspect(ctx, profile)
        val status = when (diag.status) {
            NavCompatStatus.SUPPORTED, NavCompatStatus.BUTTON_MODE -> Status.OK
            NavCompatStatus.OEM_RESTRICTED -> Status.WARN
            NavCompatStatus.LIMITED, NavCompatStatus.UNKNOWN -> Status.INFO
        }
        return Check(
            title = "System navigation (${diag.statusLabel})",
            status = status,
            detail = diag.detail,
            fixIntents = listOf(
                Intent(Settings.ACTION_SETTINGS),
                Intent(Settings.ACTION_HOME_SETTINGS),
            ),
            shizukuCommand = if (diag.status == NavCompatStatus.OEM_RESTRICTED) {
                ShizukuCommandId.RESTORE_THREE_BUTTON_NAV
            } else null,
        )
    }

    private fun shizukuCheck(): Check {
        val st = ShizukuBridge.status()
        val (status, detail) = when (st) {
            ShizukuStatus.READY -> Status.OK to "Shizuku connected and authorized."
            ShizukuStatus.NEEDS_PERMISSION -> Status.WARN to "Shizuku running — tap Grant Shizuku."
            ShizukuStatus.NOT_RUNNING -> Status.INFO to "Optional: start Shizuku via Wireless Debugging for one-tap fixes."
        }
        return Check(title = "Shizuku bridge", status = status, detail = detail)
    }

    private fun accessibilityLockCheck(): Check {
        val ready = dev.keel.launcher.core.system.KeelAccessibilityService.isConnected()
        return Check(
            title = "Screen lock gesture (no Shizuku)",
            status = if (ready) Status.OK else Status.INFO,
            detail = if (ready) "Keel Screen Lock active — double-tap locks safely with biometrics."
            else "Optional: enable Keel Screen Lock in Accessibility for Shizuku-free double-tap lock.",
            fixIntents = listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        )
    }

    private fun notificationsCheck(ctx: Context): Check {
        val listeners = try {
            Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty()
        } catch (_: Exception) {
            ""
        }
        val ok = listeners.contains(ctx.packageName)
        return Check(
            title = "Notification badges",
            status = if (ok) Status.OK else Status.INFO,
            detail = if (ok) "BadgeListenerService authorized." else "Grant Notification access to show unread dots.",
            fixIntents = listOf(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), appDetails(ctx)),
            shizukuCommand = ShizukuCommandId.ENABLE_NOTIFICATION_BADGES,
        )
    }

    private fun battery(ctx: Context, profile: DeviceProfile): Check {
        val ok = try {
            ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) == true
        } catch (_: Exception) {
            false
        }
        val fixes = mutableListOf<Intent>()
        if (profile.xiaomiFamily) {
            fixes += Intent().setComponent(
                ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"),
            ).putExtra("package_name", ctx.packageName).putExtra("package_label", "Keel")
        }
        fixes += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        fixes += appDetails(ctx)
        val extra = if (profile.xiaomiFamily) " On Xiaomi also set Battery saver to No restrictions." else ""
        return Check(
            title = "Battery restrictions",
            status = if (ok) Status.OK else Status.WARN,
            detail = (if (ok) "Keel is not battery-restricted." else "Android may kill Keel in the background.") + extra,
            fixIntents = fixes,
            shizukuCommand = ShizukuCommandId.EXEMPT_DOZE,
        )
    }

    private fun animations(ctx: Context): Check {
        val off = try {
            val cr = ctx.contentResolver
            listOf(
                Settings.Global.WINDOW_ANIMATION_SCALE,
                Settings.Global.TRANSITION_ANIMATION_SCALE,
                Settings.Global.ANIMATOR_DURATION_SCALE,
            ).map { Settings.Global.getFloat(cr, it, 1f) }.any { it == 0f }
        } catch (_: Exception) {
            false
        }
        return Check(
            title = "Animation scale",
            status = if (off) Status.WARN else Status.OK,
            detail = if (off) "Animations are 0x. Use 0.5x to prevent Recents bugs." else "Animation scales are healthy.",
            fixIntents = listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)),
            shizukuCommand = ShizukuCommandId.SET_ANIMATION_HALF,
        )
    }

    private fun xiaomiBackground(ctx: Context): Check = Check(
        title = "Xiaomi background permissions",
        status = Status.INFO,
        detail = "Enable Autostart and Display pop-up windows while running in the background.",
        fixIntents = listOf(
            Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ),
            appDetails(ctx),
        ),
        shizukuCommand = ShizukuCommandId.HYPEROS_AUTOSTART_OPS,
    )
}
