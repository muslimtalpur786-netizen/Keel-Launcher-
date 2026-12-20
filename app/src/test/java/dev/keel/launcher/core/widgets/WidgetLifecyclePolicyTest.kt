package dev.keel.launcher.core.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLifecyclePolicyTest {
    @Test fun computesOrphansWhileSparingActiveAndPendingIds() {
        val orphans = WidgetLifecyclePolicy.computeOrphans(
            hostIds = intArrayOf(1, 2, 3, 4, 4, -1),
            activeIds = setOf(1, 3),
            pendingId = 4,
        )
        assertEquals(listOf(2), orphans)
    }

    @Test fun addIdempotentRejectsDuplicatesAndNegativeIds() {
        val w1 = WidgetPlacement(10, 0, 150, "Clock")
        val dup = WidgetPlacement(10, 1, 200, "ClockDup")
        val neg = WidgetPlacement(-1, 0, 150, "Invalid")
        val list = WidgetLifecyclePolicy.addIdempotent(emptyList(), w1)
        assertEquals(listOf(w1), WidgetLifecyclePolicy.addIdempotent(list, dup))
        assertEquals(listOf(w1), WidgetLifecyclePolicy.addIdempotent(list, neg))
    }

    @Test fun removeByIdDeletesOnlyMatchingWidget() {
        val a = WidgetPlacement(10, 0, 150, "A")
        val b = WidgetPlacement(11, 1, 150, "B")
        assertEquals(listOf(b), WidgetLifecyclePolicy.removeById(listOf(a, b), 10))
    }
}
