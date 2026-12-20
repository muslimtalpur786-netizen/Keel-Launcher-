package dev.keel.launcher.core.notifications

import android.app.Notification
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

/** Lightweight notification listener tracking unread counts per package for launcher badges. */
class BadgeListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        rebuildCounts()
    }

    override fun onListenerDisconnected() {
        counts.clear()
        notifyListeners()
        try {
            requestRebind(ComponentName(this, BadgeListenerService::class.java))
        } catch (_: Throwable) {
            // OEM may restrict rebind while listener permission is revoked
        }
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
                val isSummary = (sbn.notification?.flags ?: 0) and Notification.FLAG_GROUP_SUMMARY != 0
                if (!sbn.isOngoing && !isSummary) {
                    map[sbn.packageName] = (map[sbn.packageName] ?: 0) + 1
                }
            }
            counts.clear()
            counts.putAll(map)
            notifyListeners()
        } catch (_: Throwable) {
            // never crash launcher on notification query errors
        }
    }

    companion object {
        private val counts = ConcurrentHashMap<String, Int>()
        private val listeners = CopyOnWriteArraySet<() -> Unit>()

        fun unreadCount(packageName: String): Int = counts[packageName] ?: 0
        fun totalUnread(packages: Collection<String>): Int = packages.distinct().sumOf { counts[it] ?: 0 }
        fun addListener(listener: () -> Unit) { listeners.add(listener) }
        fun removeListener(listener: () -> Unit) { listeners.remove(listener) }
        private fun notifyListeners() { listeners.forEach { try { it() } catch (_: Throwable) {} } }
    }
}
