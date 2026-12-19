package dev.keel.launcher.core.anim

import android.animation.TimeInterpolator
import android.view.HapticFeedbackConstants
import android.view.View
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Pure analytical damped spring interpolator & haptic helpers (60–120fps Choreographer friendly).
 * Mirrors Compose spring(dampingRatio, stiffness) without adding extra Gradle dependencies.
 */
object SpringPhysics {
    fun interpolator(dampingRatio: Float = 0.78f, stiffness: Float = 380f): TimeInterpolator {
        val zeta = dampingRatio.coerceIn(0.25f, 1.0f).toDouble()
        val omegaN = sqrt(stiffness.coerceIn(40f, 1500f).toDouble()) / 12.0
        return TimeInterpolator { input ->
            sample(input, zeta, omegaN)
        }
    }

    /** Pure math sampler exposed for JVM unit testing. */
    fun sample(progress: Float, dampingRatio: Double = 0.78, frequency: Double = 1.62): Float {
        val t = progress.coerceIn(0f, 1f).toDouble()
        if (t <= 0.0) return 0f
        if (t >= 1.0) return 1f
        val x = t * 4.2
        return if (dampingRatio < 1.0) {
            val omegaD = frequency * sqrt(1.0 - dampingRatio * dampingRatio)
            val env = exp(-dampingRatio * frequency * x)
            val coeff = (dampingRatio * frequency) / omegaD
            (1.0 - env * (cos(omegaD * x) + coeff * kotlin.math.sin(omegaD * x))).toFloat()
        } else {
            val env = exp(-frequency * x)
            (1.0 - env * (1.0 + frequency * x)).toFloat()
        }
    }

    val SNAPPY: TimeInterpolator get() = interpolator(dampingRatio = 0.82f, stiffness = 420f)
    val BOUNCY: TimeInterpolator get() = interpolator(dampingRatio = 0.62f, stiffness = 360f)
    val GENTLE: TimeInterpolator get() = interpolator(dampingRatio = 0.90f, stiffness = 280f)
    val DISMISS: TimeInterpolator get() = interpolator(dampingRatio = 1.0f, stiffness = 500f)

    fun tapPop(icon: View, reducedMotion: Boolean, onDone: () -> Unit) {
        if (reducedMotion) {
            onDone()
            return
        }
        icon.animate().cancel()
        icon.animate().scaleX(0.90f).scaleY(0.90f).setDuration(55).withEndAction {
            icon.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(BOUNCY).start()
            onDone()
        }.start()
    }

    fun hapticClick(view: View, enabled: Boolean) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun hapticSnap(view: View, enabled: Boolean) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun hapticLong(view: View, enabled: Boolean) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun hapticConfirm(view: View, enabled: Boolean) {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }
}
