package dev.keel.launcher.core.device

import android.content.Context
import android.os.Build
import android.view.WindowManager
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import kotlin.math.roundToInt

data class DeviceAdaptationPlan(
    val profile: DeviceProfile,
    val density: Float,
    val screenWidthDp: Int,
    val refreshRateHz: Float,
    val isHighRefresh: Boolean,
    val optimalBlurPx: Int,
    val recommendedIconPaddingDp: Int,
    val recommendedDockSpacingDp: Int,
    val safeNavRecommended: Boolean,
) {
    fun summary(): String {
        val hz = refreshRateHz.roundToInt()
        val mode = if (profile.xiaomiFamily) "HyperOS/MIUI tuned" else if (isHighRefresh) "High-refresh tuned" else "Standard tuned"
        return "${profile.manufacturer} ${profile.model} · ${hz}Hz · Blur ${optimalBlurPx}px · $mode"
    }
}

/**
 * Offline device adaptation engine (zero network).
 * Automatically detects OEM family, Android API, density, and refresh rate at startup,
 * tuning blur radius, icon padding, dock spacing, and safe navigation defaults.
 */
object DeviceAdaptationEngine {
    @Volatile
    private var cached: DeviceAdaptationPlan? = null

    fun current(): DeviceAdaptationPlan? = cached

    fun detect(context: Context): DeviceAdaptationPlan {
        cached?.let { return it }
        val profile = DeviceProfile.detect()
        val dm = context.resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val widthDp = (dm.widthPixels / density).roundToInt().coerceAtLeast(320)
        val refreshRate = readRefreshRateHz(context)
        val plan = computePlan(profile, density, widthDp, refreshRate)
        cached = plan
        return plan
    }

    /** Pure tuning algorithm exposed for JVM unit testing. */
    fun computePlan(
        profile: DeviceProfile,
        density: Float,
        screenWidthDp: Int,
        refreshRateHz: Float,
    ): DeviceAdaptationPlan {
        val safeHz = refreshRateHz.coerceIn(60f, 165f)
        val highRefresh = safeHz >= 90f
        val supportsBlur = profile.sdk >= Build.VERSION_CODES.S
        val optimalBlur = when {
            !supportsBlur -> 0
            profile.xiaomiFamily && highRefresh -> 16
            profile.xiaomiFamily -> 20
            highRefresh -> 22
            else -> 20
        }
        val iconPadding = when {
            screenWidthDp <= 360 -> 5
            profile.xiaomiFamily -> 7
            density >= 3.0f -> 8
            else -> 8
        }
        val dockSpacing = when {
            profile.xiaomiFamily -> 10
            screenWidthDp >= 412 -> 12
            else -> 8
        }
        return DeviceAdaptationPlan(
            profile = profile,
            density = density,
            screenWidthDp = screenWidthDp,
            refreshRateHz = safeHz,
            isHighRefresh = highRefresh,
            optimalBlurPx = optimalBlur,
            recommendedIconPaddingDp = iconPadding,
            recommendedDockSpacingDp = dockSpacing,
            safeNavRecommended = profile.needsNavWorkaround || profile.family == OemFamily.HYPEROS,
        )
    }

    @Suppress("DEPRECATION")
    private fun readRefreshRateHz(context: Context): Float = try {
        val wm = context.getSystemService(WindowManager::class.java)
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try { context.display } catch (_: Throwable) { wm?.defaultDisplay }
        } else {
            wm?.defaultDisplay
        }
        display?.refreshRate?.takeIf { it > 0f } ?: 60f
    } catch (_: Throwable) {
        60f
    }
}
