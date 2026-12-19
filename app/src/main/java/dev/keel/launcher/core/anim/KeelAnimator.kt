package dev.keel.launcher.core.anim

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator

/**
 * Unified UI/UX animation engine (60–120fps GPU RenderThread friendly).
 * Drives staggered entrances, page indicator morphs, home depth scaling,
 * dialog springs, switch pops, and smooth Activity transitions across the whole launcher.
 */
object KeelAnimator {
    private val OUT = DecelerateInterpolator(2.2f)

    /** Smooth staggered spring rise + fade entrance for cards, icon rows, and drawer items. */
    fun staggerChildren(parent: ViewGroup, reducedMotion: Boolean, stepDelayMs: Long = 26L, maxAnimated: Int = 14) {
        if (reducedMotion) return
        val d = parent.resources.displayMetrics.density
        val count = minOf(parent.childCount, maxAnimated)
        for (i in 0 until count) {
            val child = parent.getChildAt(i)
            child.animate().cancel()
            child.alpha = 0f
            child.translationY = 18f * d
            child.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(i * stepDelayMs)
                .setDuration(260L)
                .setInterpolator(SpringPhysics.SNAPPY)
                .start()
        }
    }

    /** Tactile GPU depth zoom behind the app drawer (NEVER blurs icons — stays razor crisp!). */
    fun applyHomeDepth(homeContent: View, openFraction: Float, reducedMotion: Boolean) {
        val f = openFraction.coerceIn(0f, 1f)
        if (reducedMotion) {
            homeContent.scaleX = 1f; homeContent.scaleY = 1f
            homeContent.alpha = 1f - f * 0.45f
            return
        }
        val scale = 1f - f * 0.065f
        homeContent.scaleX = scale
        homeContent.scaleY = scale
        homeContent.alpha = (1f - f * 0.55f).coerceIn(0.35f, 1f)
    }

    /** Smooth animated return of Home when closing the drawer. */
    fun restoreHomeDepth(homeContent: View, durationMs: Long, reducedMotion: Boolean) {
        homeContent.animate().cancel()
        if (reducedMotion || durationMs <= 0L) {
            homeContent.scaleX = 1f; homeContent.scaleY = 1f; homeContent.alpha = 1f
            return
        }
        homeContent.animate()
            .scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(durationMs)
            .setInterpolator(SpringPhysics.SNAPPY)
            .start()
    }

    /** Celebratory spring pop on drop snap, folder creation, or pin. */
    fun snapPop(view: View, reducedMotion: Boolean) {
        if (reducedMotion) return
        view.animate().cancel()
        view.scaleX = 0.86f; view.scaleY = 0.86f
        view.animate().scaleX(1f).scaleY(1f).setDuration(280L).setInterpolator(SpringPhysics.BOUNCY).start()
    }

    /** Smooth subtle floating lift when dragging starts. */
    fun liftStart(view: View, reducedMotion: Boolean) {
        if (reducedMotion) return
        view.animate().cancel()
        view.animate().scaleX(1.09f).scaleY(1.09f).alpha(0.72f).setDuration(130L).setInterpolator(SpringPhysics.SNAPPY).start()
    }

    fun liftEnd(view: View, reducedMotion: Boolean) {
        if (reducedMotion) { view.scaleX = 1f; view.scaleY = 1f; view.alpha = 1f; return }
        view.animate().cancel()
        view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220L).setInterpolator(SpringPhysics.BOUNCY).start()
    }

    /** Clean Activity enter animation (Settings, Health, Troubleshoot). */
    @Suppress("DEPRECATION")
    fun applyOpenTransition(activity: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, android.R.anim.fade_out)
            } else {
                activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        } catch (_: Throwable) { }
    }

    @Suppress("DEPRECATION")
    fun applyCloseTransition(activity: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
            } else {
                activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            }
        } catch (_: Throwable) { }
    }

    /** Gentle top-to-bottom header fade for Settings/Health/Home cold open. */
    fun reveal(view: View, reducedMotion: Boolean, delayMs: Long = 0L) {
        if (reducedMotion) return
        val d = view.resources.displayMetrics.density
        view.alpha = 0f
        view.translationY = -10f * d
        view.animate().alpha(1f).translationY(0f).setStartDelay(delayMs).setDuration(260L).setInterpolator(OUT).start()
    }
}
