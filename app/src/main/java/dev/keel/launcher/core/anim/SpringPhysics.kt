package dev.keel.launcher.core.anim

import android.animation.TimeInterpolator
import android.view.View
import dev.keel.launcher.core.haptics.HapticEngine
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Motion & Spring Physics Engine (60–120fps Choreographer friendly).
 * Pure analytical damped spring interpolators, 1:1 finger-tracking drawer math,
 * elastic overscroll bounce, and icon press/release spring animations.
 */
object SpringPhysics {
    fun interpolator(dampingRatio: Float = 0.78f, stiffness: Float = 380f): TimeInterpolator {
        val zeta = dampingRatio.coerceIn(0.25f, 1.0f).toDouble()
        val omegaN = sqrt(stiffness.coerceIn(40f, 1500f).toDouble()) / 12.0
        return TimeInterpolator { input -> sample(input, zeta, omegaN) }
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

    /** Elastic rubber-band curve for home page overscroll pull (pure math for JVM tests). */
    fun dampOverscroll(rawDelta: Float, maxPullPx: Float = 110f): Float {
        if (maxPullPx <= 0f || rawDelta == 0f) return 0f
        val mag = abs(rawDelta)
        val damped = (maxPullPx * (1f - exp((-mag / maxPullPx).toDouble()))).toFloat()
        return damped * sign(rawDelta)
    }

    /** Maps vertical drag translation into normalized open fraction [0..1] for 1:1 drawer tracking. */
    fun drawerOpenFraction(translationY: Float, drawerHeight: Float): Float {
        if (drawerHeight <= 1f) return 1f
        return (1f - (translationY / drawerHeight)).coerceIn(0f, 1f)
    }

    val SNAPPY: TimeInterpolator get() = interpolator(dampingRatio = 0.82f, stiffness = 420f)
    val BOUNCY: TimeInterpolator get() = interpolator(dampingRatio = 0.60f, stiffness = 360f)
    val GENTLE: TimeInterpolator get() = interpolator(dampingRatio = 0.90f, stiffness = 280f)
    val DISMISS: TimeInterpolator get() = interpolator(dampingRatio = 1.0f, stiffness = 500f)

    fun tapPop(icon: View, reducedMotion: Boolean, onDone: () -> Unit) {
        if (reducedMotion) {
            onDone()
            return
        }
        icon.animate().cancel()
        icon.animate().scaleX(0.89f).scaleY(0.89f).setDuration(46).setInterpolator(SNAPPY).withEndAction {
            icon.animate().scaleX(1f).scaleY(1f).setDuration(190).setInterpolator(BOUNCY).start()
            onDone()
        }.start()
    }

    /** Crisp micro-bounce on the dock icon plus a subtle cushion pulse on the dock pill. */
    fun dockBounce(icon: View, dock: View, reducedMotion: Boolean, onDone: () -> Unit) {
        if (reducedMotion) {
            onDone()
            return
        }
        dock.animate().cancel()
        dock.animate().scaleX(0.985f).scaleY(0.97f).setDuration(52).withEndAction {
            dock.animate().scaleX(1f).scaleY(1f).setDuration(200).setInterpolator(BOUNCY).start()
        }.start()
        tapPop(icon, false, onDone)
    }

    /** Fast, subtle GPU spring settle for drawer rows after opening, filtering, or fling stop. */
    fun drawerItemSettle(view: View, reducedMotion: Boolean, offsetDp: Float = 8f) {
        if (reducedMotion) return
        val d = view.resources.displayMetrics.density
        view.animate().cancel()
        view.translationY = offsetDp * d
        view.scaleX = 0.97f
        view.scaleY = 0.97f
        view.animate()
            .translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(190L)
            .setInterpolator(SNAPPY)
            .start()
    }

    fun pressScale(view: View, reducedMotion: Boolean) {
        if (reducedMotion) return
        view.animate().cancel()
        view.animate().scaleX(0.90f).scaleY(0.90f).setDuration(70).setInterpolator(SNAPPY).start()
    }

    fun releaseScale(view: View, reducedMotion: Boolean) {
        if (reducedMotion) {
            view.scaleX = 1f; view.scaleY = 1f
            return
        }
        view.animate().cancel()
        view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(BOUNCY).start()
    }

    fun springBackX(view: View, reducedMotion: Boolean) {
        if (reducedMotion) {
            view.translationX = 0f
            return
        }
        view.animate().translationX(0f).setDuration(260).setInterpolator(BOUNCY).start()
    }

    fun springBackY(view: View, reducedMotion: Boolean) {
        if (reducedMotion) {
            view.translationY = 0f
            return
        }
        view.animate().translationY(0f).setDuration(240).setInterpolator(BOUNCY).start()
    }

    fun hapticClick(view: View, enabled: Boolean) = HapticEngine.tabSwitch(view, enabled)
    fun hapticSnap(view: View, enabled: Boolean) = HapticEngine.gridSnap(view, enabled)
    fun hapticLong(view: View, enabled: Boolean) = HapticEngine.longPress(view, enabled)
    fun hapticConfirm(view: View, enabled: Boolean) = HapticEngine.folderCreated(view, enabled)
}
