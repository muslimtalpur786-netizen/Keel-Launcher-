package dev.keel.launcher.home

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Build
import dev.keel.launcher.core.widgets.WidgetLifecyclePolicy

/**
 * Owns AppWidgetHost lifecycle safely across OEMs (idempotent start/stop listening,
 * view teardown on destroy, orphan ID reaping, and guarded bind/configure/inflate).
 */
class WidgetHostManager(private val activity: Activity) {
    private class KeelAppWidgetHost(activity: Activity, hostId: Int) : AppWidgetHost(activity, hostId) {
        fun releaseViews() = clearViews()
    }

    val manager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    private val keelHost = KeelAppWidgetHost(activity, WIDGET_HOST_ID)
    val host: AppWidgetHost get() = keelHost
    private var listening = false

    fun startListening() {
        if (listening) return
        try {
            host.startListening()
            listening = true
        } catch (_: Throwable) {
            listening = false
        }
    }

    fun stopListening() {
        if (!listening) return
        listening = false
        try {
            host.stopListening()
        } catch (_: Throwable) { }
    }

    fun destroy() {
        stopListening()
        try {
            keelHost.releaseViews()
        } catch (_: Throwable) { }
    }

    fun safeAllocateId(): Int = try {
        host.allocateAppWidgetId()
    } catch (_: Throwable) {
        -1
    }

    fun safeDeleteId(id: Int) {
        if (id < 0) return
        try {
            host.deleteAppWidgetId(id)
        } catch (_: Throwable) { }
    }

    /** Deletes host-allocated IDs orphaned by process death, crashes, or canceled flows. */
    fun reconcileOrphans(activeIds: Set<Int>, pendingId: Int?) {
        val allocated = try { host.appWidgetIds } catch (_: Throwable) { return } ?: return
        WidgetLifecyclePolicy.computeOrphans(allocated, activeIds, pendingId).forEach(::safeDeleteId)
    }

    fun safeCreateView(appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? = try {
        host.createView(activity, appWidgetId, info)?.apply {
            setAppWidget(appWidgetId, info)
        }
    } catch (_: Throwable) {
        null
    }

    fun safeBindIfAllowed(appWidgetId: Int, info: AppWidgetProviderInfo?): Boolean {
        if (appWidgetId < 0 || info == null) return false
        return try {
            manager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        } catch (_: Throwable) {
            false
        }
    }

    fun getInfo(appWidgetId: Int): AppWidgetProviderInfo? = try {
        manager.getAppWidgetInfo(appWidgetId)
    } catch (_: Throwable) {
        null
    }

    /** Returns an explicit configure intent when configuration is required (skipping optional on API 31+). */
    fun requiredConfigureIntent(appWidgetId: Int, info: AppWidgetProviderInfo?): Intent? {
        val cfg = info?.configure ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val optional = (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0
            if (optional) return null
        }
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .setComponent(cfg)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }

    companion object {
        const val WIDGET_HOST_ID = 1024
    }
}
