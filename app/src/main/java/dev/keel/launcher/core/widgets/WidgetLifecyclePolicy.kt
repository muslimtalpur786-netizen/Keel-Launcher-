package dev.keel.launcher.core.widgets

/**
 * Pure JVM-testable AppWidgetHost lifecycle policies (modeled after Fossify Launcher stability rules):
 * orphan widget ID reaping, idempotent placement registration, and safe removal.
 */
object WidgetLifecyclePolicy {
    /**
     * Returns host-allocated widget IDs that are neither persisted in [activeIds]
     * nor protected by an in-flight [pendingId] picker/configure flow.
     */
    fun computeOrphans(hostIds: IntArray, activeIds: Set<Int>, pendingId: Int?): List<Int> =
        hostIds.filter { id -> id >= 0 && id !in activeIds && id != pendingId }.distinct()

    /** Adds [placement] only if its appWidgetId is valid and not already persisted. */
    fun addIdempotent(existing: List<WidgetPlacement>, placement: WidgetPlacement): List<WidgetPlacement> {
        if (placement.appWidgetId < 0) return existing
        if (existing.any { it.appWidgetId == placement.appWidgetId }) return existing
        return existing + placement
    }

    /** Removes any persisted placement matching [appWidgetId]. */
    fun removeById(existing: List<WidgetPlacement>, appWidgetId: Int): List<WidgetPlacement> =
        existing.filterNot { it.appWidgetId == appWidgetId }
}
