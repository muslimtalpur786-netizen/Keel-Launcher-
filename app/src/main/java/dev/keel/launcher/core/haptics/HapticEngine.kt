package dev.keel.launcher.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

enum class HapticCue {
    GRID_SNAP,
    TAB_SWITCH,
    FOLDER_CREATED,
    GESTURE_TRIGGER,
    LONG_PRESS,
    TAP,
    CONFIRM,
}

/**
 * Dedicated offline haptic feedback engine with distinct tactile cues.
 * Respects the user's haptic toggle and falls back gracefully on devices without amplitude control.
 */
object HapticEngine {
    /** Pure cue duration mapping (ms) exposed for JVM unit tests. */
    fun durationMs(cue: HapticCue): Long = when (cue) {
        HapticCue.GRID_SNAP -> 8L
        HapticCue.TAB_SWITCH -> 10L
        HapticCue.TAP -> 7L
        HapticCue.GESTURE_TRIGGER -> 14L
        HapticCue.LONG_PRESS -> 18L
        HapticCue.CONFIRM -> 16L
        HapticCue.FOLDER_CREATED -> 24L
    }

    /** Pure cue amplitude mapping (1..255) exposed for JVM unit tests. */
    fun amplitude(cue: HapticCue): Int = when (cue) {
        HapticCue.GRID_SNAP -> 58
        HapticCue.TAB_SWITCH -> 72
        HapticCue.TAP -> 52
        HapticCue.GESTURE_TRIGGER -> 105
        HapticCue.LONG_PRESS -> 135
        HapticCue.CONFIRM -> 150
        HapticCue.FOLDER_CREATED -> 205
    }

    fun play(view: View?, cue: HapticCue, enabled: Boolean) {
        if (!enabled || view == null) return
        val performed = performViewHaptic(view, cue)
        if (!performed) {
            vibrateFallback(view.context, cue)
        }
    }

    fun gridSnap(view: View?, enabled: Boolean) = play(view, HapticCue.GRID_SNAP, enabled)
    fun tabSwitch(view: View?, enabled: Boolean) = play(view, HapticCue.TAB_SWITCH, enabled)
    fun folderCreated(view: View?, enabled: Boolean) = play(view, HapticCue.FOLDER_CREATED, enabled)
    fun gestureTrigger(view: View?, enabled: Boolean) = play(view, HapticCue.GESTURE_TRIGGER, enabled)
    fun longPress(view: View?, enabled: Boolean) = play(view, HapticCue.LONG_PRESS, enabled)
    fun tap(view: View?, enabled: Boolean) = play(view, HapticCue.TAP, enabled)
    fun confirm(view: View?, enabled: Boolean) = play(view, HapticCue.CONFIRM, enabled)

    private fun performViewHaptic(view: View, cue: HapticCue): Boolean {
        val constant = when (cue) {
            HapticCue.GRID_SNAP -> HapticFeedbackConstants.CLOCK_TICK
            HapticCue.TAB_SWITCH -> HapticFeedbackConstants.KEYBOARD_TAP
            HapticCue.TAP -> HapticFeedbackConstants.CLOCK_TICK
            HapticCue.LONG_PRESS -> HapticFeedbackConstants.LONG_PRESS
            HapticCue.GESTURE_TRIGGER -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_START
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            HapticCue.CONFIRM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            HapticCue.FOLDER_CREATED -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.LONG_PRESS
            }
        }
        return try {
            view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateFallback(context: Context, cue: HapticCue) {
        try {
            val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val predefined = when (cue) {
                    HapticCue.GRID_SNAP, HapticCue.TAB_SWITCH, HapticCue.TAP -> VibrationEffect.EFFECT_TICK
                    HapticCue.FOLDER_CREATED -> VibrationEffect.EFFECT_HEAVY_CLICK
                    else -> VibrationEffect.EFFECT_CLICK
                }
                vibrator.vibrate(VibrationEffect.createPredefined(predefined))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = if (vibrator.hasAmplitudeControl()) amplitude(cue) else VibrationEffect.DEFAULT_AMPLITUDE
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs(cue), amp))
            } else {
                vibrator.vibrate(durationMs(cue))
            }
        } catch (_: Throwable) {
            // Never crash on restricted OEM vibrators.
        }
    }
}
