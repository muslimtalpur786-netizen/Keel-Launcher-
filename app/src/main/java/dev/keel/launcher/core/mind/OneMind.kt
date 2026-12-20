package dev.keel.launcher.core.mind

import dev.keel.launcher.core.healer.KeelConfig
import java.util.concurrent.CopyOnWriteArraySet

/**
 * ONE MIND: single authoritative runtime configuration coordinator.
 * Ensures Home, Studio, Settings, Drawer, Dock, Themes, Motion, Health, and Backup
 * all observe and mutate the same validated KeelConfig state with safe rollback.
 */
object OneMind {
    fun interface Listener {
        fun onConfigChanged(config: KeelConfig)
    }

    @Volatile
    private var currentConfig: KeelConfig = KeelConfig()

    @Volatile
    private var lastValidConfig: KeelConfig? = null

    private val listeners = CopyOnWriteArraySet<Listener>()

    fun config(): KeelConfig = currentConfig

    fun lastValid(): KeelConfig? = lastValidConfig

    fun subscribe(listener: Listener) {
        listeners.add(listener)
    }

    fun unsubscribe(listener: Listener) {
        listeners.remove(listener)
    }

    /** Replaces the active config after clamping invalid bounds and notifies all observers. */
    fun publish(next: KeelConfig, recordRollback: Boolean = true): KeelConfig {
        val safe = sanitize(next)
        if (recordRollback && safe != currentConfig) {
            lastValidConfig = currentConfig
        }
        currentConfig = safe
        listeners.forEach { l ->
            try {
                l.onConfigChanged(safe)
            } catch (_: Throwable) {
                // Keep other observers healthy even if one UI listener is tearing down.
            }
        }
        return safe
    }

    /** Functional update helper that avoids stale closures in live sliders and studio controls. */
    fun update(transform: (KeelConfig) -> KeelConfig): KeelConfig =
        publish(transform(currentConfig))

    /** Restores the previous in-memory valid config when available. */
    fun rollback(): KeelConfig? {
        val prev = lastValidConfig ?: return null
        lastValidConfig = null
        return publish(prev, recordRollback = false)
    }

    /** Pure bounds validator so no component can push unsafe values into the shared state. */
    fun sanitize(c: KeelConfig): KeelConfig = c.copy(
        defaultPage = c.defaultPage.coerceAtLeast(0),
        gridCols = c.gridCols.coerceIn(3, 7),
        gridRows = c.gridRows.coerceIn(4, 7),
        homeMarginDp = c.homeMarginDp.coerceIn(0, 48),
        homeIconPaddingDp = c.homeIconPaddingDp.coerceIn(0, 32),
        iconSizeDp = c.iconSizeDp.coerceIn(24, 96),
        labelSizeSp = c.labelSizeSp.coerceIn(9, 16),
        clockSizeSp = c.clockSizeSp.coerceIn(36, 80),
        wallpaperScrimOpacity = c.wallpaperScrimOpacity.coerceIn(0, 85),
        dockCols = c.dockCols.coerceIn(2, KeelConfig.MAX_DOCK),
        dockHeightDp = c.dockHeightDp.coerceIn(44, 140),
        dockMarginDp = c.dockMarginDp.coerceIn(0, 64),
        dockRadiusDp = c.dockRadiusDp.coerceIn(0, 64),
        dockPaddingDp = c.dockPaddingDp.coerceIn(0, 40),
        dockIconSizeDp = c.dockIconSizeDp.coerceIn(24, 96),
        drawerCols = c.drawerCols.coerceIn(4, 6),
        drawerAlpha = c.drawerAlpha.coerceIn(35, 100),
        themeSurfaceOpacity = c.themeSurfaceOpacity.coerceIn(35, 100),
        blurAmount = c.blurAmount.coerceIn(0, 32),
        textScale = c.textScale.coerceIn(85, 125),
        animDurationMs = c.animDurationMs.coerceIn(0, 450),
        motionIntensity = c.motionIntensity.coerceIn(50, 150),
        springDamping = c.springDamping.coerceIn(40, 100),
        badgeSizeDp = c.badgeSizeDp.coerceIn(8, 24),
    )

    fun resetForTest() {
        currentConfig = KeelConfig()
        lastValidConfig = null
        listeners.clear()
    }
}
