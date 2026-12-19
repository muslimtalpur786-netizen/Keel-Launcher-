package dev.keel.launcher.core.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap

/** Lightweight notification listener tracking unread counts per package for launcher badges. */
class BadgeListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        rebuildCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        rebuildCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        rebuildCounts()
    }

    private fun rebuildCounts() {
        val map = mutableMapOf<String, Int>()
        try {
            activeNotifications?.forEach { sbn ->
                if (!sbn.isOngoing) {
                    map[sbn.packageName] = (map[sbn.packageName] ?: 0) + 1
                }
            }
            counts.clear()
            counts.putAll(map)
        } catch (_: Throwable) {
            // never crash launcher on notification query errors
        }
    }

    companion object {
        private val counts = ConcurrentHashMap<String, Int>()
        fun unreadCount(packageName: String): Int = counts[packageName] ?: 0
    }
}
