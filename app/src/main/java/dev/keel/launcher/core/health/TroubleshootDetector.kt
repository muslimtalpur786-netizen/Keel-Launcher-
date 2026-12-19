package dev.keel.launcher.core.health

import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import dev.keel.launcher.core.shizuku.ShizukuCommandId

data class TroubleshootItem(
    val id: String,
    val title: String,
    val reason: String,
    val commandId: ShizukuCommandId,
    val detected: Boolean,
)

/** Pure detector listing active OEM restrictions that Keel can repair via Shizuku. */
object TroubleshootDetector {
    fun detect(
        profile: DeviceProfile,
        animationsZeroed: Boolean,
        badgesDisabled: Boolean,
        batteryRestricted: Boolean,
    ): List<TroubleshootItem> = buildList {
        if (profile.xiaomiFamily) {
            add(
                TroubleshootItem(
                    id = "hyperos_gestures",
                    title = "HyperOS 3-button nav protection",
                    reason = "OEM restricts 3rd-party gestures without root. Restores safe visible 3-button bar instead of hiding it.",
                    commandId = ShizukuCommandId.RESTORE_THREE_BUTTON_NAV,
                    detected = true,
                ),
            )
        }
        if (animationsZeroed) {
            add(
                TroubleshootItem(
                    id = "anim_zero",
                    title = "Animation scale set to 0x",
                    reason = "0x breaks Recents transitions; restore 0.5x.",
                    commandId = ShizukuCommandId.SET_ANIMATION_HALF,
                    detected = true,
                ),
            )
        }
        if (profile.family != OemFamily.AOSP) {
            add(
                TroubleshootItem(
                    id = "refresh_throttle",
                    title = "Third-party launcher refresh throttle",
                    reason = "Unlock smooth 120Hz transitions and 0.5x scales.",
                    commandId = ShizukuCommandId.UNLOCK_PEAK_REFRESH,
                    detected = true,
                ),
            )
        }
        if (badgesDisabled) {
            add(
                TroubleshootItem(
                    id = "badges",
                    title = "Notification badges disabled",
                    reason = "Authorize BadgeListenerService and enable badging.",
                    commandId = ShizukuCommandId.ENABLE_NOTIFICATION_BADGES,
                    detected = true,
                ),
            )
        }
        if (batteryRestricted) {
            add(
                TroubleshootItem(
                    id = "battery",
                    title = "Background kill / Doze restriction",
                    reason = "Whitelist Keel from Doze and force active standby bucket.",
                    commandId = ShizukuCommandId.EXEMPT_DOZE,
                    detected = true,
                ),
            )
        }
    }
}
