package dev.keel.launcher.core.compat

import dev.keel.launcher.core.shizuku.ShizukuCommandId

data class OemFixRule(
    val id: String,
    val title: String,
    val detail: String,
    val commandId: ShizukuCommandId,
    val families: Set<OemFamily>?, // null = all devices
)

/** Pure catalog mapping OEM families to safe, reversible Shizuku command IDs. */
object OemFixCatalog {
    val all: List<OemFixRule> = listOf(
        OemFixRule(
            id = "role_home",
            title = "Force default HOME role",
            detail = "Assigns android.app.role.HOME to Keel directly via RoleManager.",
            commandId = ShizukuCommandId.SET_HOME_ROLE,
            families = null,
        ),
        OemFixRule(
            id = "secure_settings",
            title = "Grant WRITE_SECURE_SETTINGS",
            detail = "One-time grant so Keel self-heals animations and gestures after reboot.",
            commandId = ShizukuCommandId.GRANT_SECURE_SETTINGS,
            families = null,
        ),
        OemFixRule(
            id = "doze_exempt",
            title = "Exempt from Doze & battery kill",
            detail = "Adds Keel to DeviceIdle whitelist and sets active standby bucket.",
            commandId = ShizukuCommandId.EXEMPT_DOZE,
            families = null,
        ),
        OemFixRule(
            id = "anim_half",
            title = "Normalize animations to 0.5x",
            detail = "Avoids Recents glitches caused by 0x animation scale.",
            commandId = ShizukuCommandId.SET_ANIMATION_HALF,
            families = null,
        ),
        OemFixRule(
            id = "phantom_procs",
            title = "Lift phantom process killer",
            detail = "Prevents Android 12–15 from killing helper processes after 32 instances.",
            commandId = ShizukuCommandId.DISABLE_PHANTOM_KILLER,
            families = null,
        ),
        OemFixRule(
            id = "hyperos_nav",
            title = "Keep 3-button nav bar safe",
            detail = "Clears broken immersive/hidden nav flags so HyperOS navigation stays usable.",
            commandId = ShizukuCommandId.HYPEROS_NAV_BRIDGE,
            families = setOf(OemFamily.HYPEROS, OemFamily.MIUI),
        ),
        OemFixRule(
            id = "hyperos_appops",
            title = "HyperOS autostart & pop-up AppOps",
            detail = "Enables custom MIUI/HyperOS AppOps 10008 and 10021.",
            commandId = ShizukuCommandId.HYPEROS_AUTOSTART_OPS,
            families = setOf(OemFamily.HYPEROS, OemFamily.MIUI),
        ),
        OemFixRule(
            id = "notification_badges",
            title = "Enable notification dot listener",
            detail = "Authorizes Keel's local BadgeListenerService without opening Restricted Settings.",
            commandId = ShizukuCommandId.ENABLE_NOTIFICATION_BADGES,
            families = null,
        ),
        OemFixRule(
            id = "peak_refresh_120",
            title = "Unlock smooth 120Hz & 0.5x scales",
            detail = "Sets peak_refresh_rate=120.0 and crisp 0.5x transition scales on HyperOS & high-refresh phones.",
            commandId = ShizukuCommandId.UNLOCK_PEAK_REFRESH,
            families = setOf(OemFamily.HYPEROS, OemFamily.MIUI),
        ),
    )

    fun forFamily(family: OemFamily): List<OemFixRule> =
        all.filter { it.families == null || family in it.families }
}
