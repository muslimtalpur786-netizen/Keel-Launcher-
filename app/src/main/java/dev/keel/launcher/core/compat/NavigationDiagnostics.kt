package dev.keel.launcher.core.compat

import android.content.Context
import android.provider.Settings

enum class NavCompatStatus(val label: String) {
    SUPPORTED("SUPPORTED"),
    LIMITED("LIMITED"),
    OEM_RESTRICTED("OEM RESTRICTED"),
    UNKNOWN("UNKNOWN"),
    BUTTON_MODE("BUTTON MODE"),
}

data class NavigationReport(
    val status: NavCompatStatus,
    val statusLabel: String,
    val systemNavMode: Int,
    val detail: String,
    val recommendation: String,
)

/** Honest 5-state navigation compatibility inspector. Never fakes gestures. */
object NavigationDiagnostics {
    fun evaluate(family: OemFamily, systemNavMode: Int): NavigationReport {
        if (systemNavMode == 0) {
            return NavigationReport(
                status = NavCompatStatus.BUTTON_MODE,
                statusLabel = NavCompatStatus.BUTTON_MODE.label,
                systemNavMode = systemNavMode,
                detail = "3-button system navigation is active and fully reliable with Keel.",
                recommendation = "Recommended on HyperOS/MIUI. Keep system buttons visible.",
            )
        }
        return when (family) {
            OemFamily.HYPEROS, OemFamily.MIUI -> NavigationReport(
                status = NavCompatStatus.OEM_RESTRICTED,
                statusLabel = NavCompatStatus.OEM_RESTRICTED.label,
                systemNavMode = systemNavMode,
                detail = "Xiaomi couples full-screen gesture recents to com.miui.home. No non-root app can safely replace them.",
                recommendation = "Switch System navigation to Buttons, or keep stock launcher for native gestures.",
            )
            OemFamily.COLOROS, OemFamily.ORIGINOS, OemFamily.OXYGENOS,
            OemFamily.REALMEUI, OemFamily.MAGICOS, OemFamily.HARMONYOS -> NavigationReport(
                status = NavCompatStatus.LIMITED,
                statusLabel = NavCompatStatus.LIMITED.label,
                systemNavMode = systemNavMode,
                detail = "Gestures work with occasional QuickStep transition lag on third-party launchers.",
                recommendation = "Normalize animations to 0.5x or use 3-button mode for zero delay.",
            )
            OemFamily.AOSP, OemFamily.NOTHINGOS, OemFamily.ONEUI -> NavigationReport(
                status = NavCompatStatus.SUPPORTED,
                statusLabel = NavCompatStatus.SUPPORTED.label,
                systemNavMode = systemNavMode,
                detail = "Native Android gesture navigation works with Keel.",
                recommendation = "Keep Keel set as default Home role.",
            )
        }
    }

    fun inspect(ctx: Context, profile: DeviceProfile): NavigationReport {
        val mode = try {
            Settings.Secure.getInt(ctx.contentResolver, "navigation_mode", -1)
        } catch (_: Exception) {
            -1
        }
        if (mode < 0) {
            return NavigationReport(
                status = NavCompatStatus.UNKNOWN,
                statusLabel = NavCompatStatus.UNKNOWN.label,
                systemNavMode = mode,
                detail = "Could not read Android navigation_mode setting on this build.",
                recommendation = "Check Settings > System navigation manually.",
            )
        }
        return evaluate(profile.family, mode)
    }
}
