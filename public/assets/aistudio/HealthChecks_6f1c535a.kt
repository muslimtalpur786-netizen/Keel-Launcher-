package dev.keel.launcher.core.health

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import dev.keel.launcher.core.compat.DeviceProfile

enum class Status { OK, WARN, INFO }

data class Check(
    val title: String,
    val status: Status,
    val detail: String,
    val fixIntents: List<Intent> = emptyList(),
)

/** Each check reads state and offers one-tap fix intents (tried in order). */
object HealthChecks {

    fun run(ctx: Context, profile: DeviceProfile): List<Check> = buildList {
        add(defaultHome(ctx))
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
                // try the next fallback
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
        val current = ctx.packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val ok = current == ctx.packageName
        val shown = if (current == null || current == "android") "none chosen" else current
        return Check(
            title = "Default home app",
            status = if (ok) Status.OK else Status.WARN,
            detail = if (ok) "Keel is your home app." else "Current: $shown. Set Keel as default.",
            fixIntents = listOf(
                Intent(Settings.ACTION_HOME_SETTINGS),
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            ),
        )
    }

    private fun battery(ctx: Context, profile: DeviceProfile): Check {
        val pm = ctx.getSystemService(PowerManager::class.java)
        val ok = pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true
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
        )
    }

    private fun animations(ctx: Context): Check {
        val cr = ctx.contentResolver
        val scales = listOf(
            Settings.Global.WINDOW_ANIMATION_SCALE,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            Settings.Global.ANIMATOR_DURATION_SCALE,
        ).map { Settings.Global.getFloat(cr, it, 1f) }
        val off = scales.any { it == 0f }
        return Check(
            title = "Animation scale",
            status = if (off) Status.WARN else Status.OK,
            detail = if (off) {
                "Animations are off (0x). On some phones this breaks the Recents screen. Use 0.5x."
            } else {
                "Animation scales are fine."
            },
            fixIntents = listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)),
        )
    }

    private fun xiaomiBackground(ctx: Context): Check = Check(
        title = "Xiaomi background permissions",
        status = Status.INFO,
        detail = "Android can't read these. Open the page and turn ON: Autostart, " +
            "Display pop-up windows while running in the background.",
        fixIntents = listOf(
            Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ),
            appDetails(ctx),
        ),
    )
}
