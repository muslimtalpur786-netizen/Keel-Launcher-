package dev.keel.launcher.core.shizuku

enum class ShizukuCommandId {
    SET_HOME_ROLE,
    GRANT_SECURE_SETTINGS,
    EXEMPT_DOZE,
    SET_ANIMATION_HALF,
    DISABLE_PHANTOM_KILLER,
    ALLOW_BG_OPS,
    HYPEROS_NAV_BRIDGE,
    RESTORE_THREE_BUTTON_NAV,
    HYPEROS_AUTOSTART_OPS,
    EXPAND_NOTIFICATIONS,
    LOCK_SCREEN_SLEEP,
    COMPILE_SPEED_PROFILE,
    ENABLE_NOTIFICATION_BADGES,
    UNLOCK_PEAK_REFRESH,
}

data class CommandPair(
    val apply: String,
    val rollback: String,
)

/**
 * Pure, allowlisted command definitions.
 * Package name is strictly validated to prevent shell injection.
 * Note: HyperOS 3.0 blocks native 3rd-party gesture dispatch without root;
 * Keel NEVER hides the nav bar just to show a non-functional gesture pill.
 */
object ShizukuCommands {
    private val pkgRegex = Regex("^[a-zA-Z0-9._]+$")

    fun build(id: ShizukuCommandId, packageName: String): CommandPair {
        require(pkgRegex.matches(packageName)) { "Invalid package name" }
        return when (id) {
            ShizukuCommandId.SET_HOME_ROLE -> CommandPair(
                apply = "cmd role add-role-holder --user 0 android.app.role.HOME $packageName",
                rollback = "cmd role remove-role-holder --user 0 android.app.role.HOME $packageName",
            )
            ShizukuCommandId.GRANT_SECURE_SETTINGS -> CommandPair(
                apply = "pm grant $packageName android.permission.WRITE_SECURE_SETTINGS",
                rollback = "pm revoke $packageName android.permission.WRITE_SECURE_SETTINGS",
            )
            ShizukuCommandId.EXEMPT_DOZE -> CommandPair(
                apply = "dumpsys deviceidle whitelist +$packageName && am set-standby-bucket $packageName active",
                rollback = "dumpsys deviceidle whitelist -$packageName && am set-standby-bucket $packageName working_set",
            )
            ShizukuCommandId.SET_ANIMATION_HALF -> CommandPair(
                apply = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
                rollback = "settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0",
            )
            ShizukuCommandId.DISABLE_PHANTOM_KILLER -> CommandPair(
                apply = "settings put global settings_enable_monitor_phantom_procs false && device_config put activity_manager max_phantom_processes 2147483647",
                rollback = "settings put global settings_enable_monitor_phantom_procs true && device_config put activity_manager max_phantom_processes 32",
            )
            ShizukuCommandId.ALLOW_BG_OPS -> CommandPair(
                apply = "appops set $packageName RUN_IN_BACKGROUND allow && appops set $packageName RUN_ANY_IN_BACKGROUND allow && appops set $packageName SYSTEM_ALERT_WINDOW allow",
                rollback = "appops set $packageName RUN_IN_BACKGROUND default && appops set $packageName RUN_ANY_IN_BACKGROUND default && appops set $packageName SYSTEM_ALERT_WINDOW default",
            )
            ShizukuCommandId.HYPEROS_NAV_BRIDGE -> CommandPair(
                apply = "settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
                rollback = "settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
            )
            ShizukuCommandId.RESTORE_THREE_BUTTON_NAV -> CommandPair(
                apply = "cmd overlay enable com.android.internal.systemui.navbar.threebutton && settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
                rollback = "cmd overlay enable com.android.internal.systemui.navbar.threebutton && settings put global force_fsg_nav_bar 0",
            )
            ShizukuCommandId.HYPEROS_AUTOSTART_OPS -> CommandPair(
                apply = "cmd appops set $packageName 10008 allow && cmd appops set $packageName 10021 allow",
                rollback = "cmd appops set $packageName 10008 default && cmd appops set $packageName 10021 default",
            )
            ShizukuCommandId.EXPAND_NOTIFICATIONS -> CommandPair(
                apply = "cmd statusbar expand-notifications",
                rollback = "cmd statusbar collapse",
            )
            ShizukuCommandId.LOCK_SCREEN_SLEEP -> CommandPair(
                apply = "input keyevent 223",
                rollback = "input keyevent 224",
            )
            ShizukuCommandId.COMPILE_SPEED_PROFILE -> CommandPair(
                apply = "cmd package compile -m speed-profile -f $packageName",
                rollback = "cmd package compile --reset $packageName",
            )
            ShizukuCommandId.ENABLE_NOTIFICATION_BADGES -> CommandPair(
                apply = "cmd notification allow_listener $packageName/$packageName.core.notifications.BadgeListenerService && settings put secure notification_badging 1",
                rollback = "cmd notification disallow_listener $packageName/$packageName.core.notifications.BadgeListenerService && settings put secure notification_badging 0",
            )
            ShizukuCommandId.UNLOCK_PEAK_REFRESH -> CommandPair(
                apply = "settings put system peak_refresh_rate 120.0 && settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
                rollback = "settings delete system peak_refresh_rate && settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0",
            )
        }
    }
}
