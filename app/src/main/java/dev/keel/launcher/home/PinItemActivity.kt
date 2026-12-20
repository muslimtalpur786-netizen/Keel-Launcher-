package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.pm.LauncherApps
import android.os.Bundle
import android.widget.Toast
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.widgets.WidgetLifecyclePolicy
import dev.keel.launcher.core.widgets.WidgetPlacement

/**
 * Handles standard Android PinItemRequest intents so other apps (browsers, messengers,
 * media apps) can pin shortcuts and widgets to Keel Home with safe AppWidgetHost cleanup.
 */
class PinItemActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcherApps = try { getSystemService(LauncherApps::class.java) } catch (_: Throwable) { null }
        val req = try { launcherApps?.getPinItemRequest(intent) } catch (_: Throwable) { null }
        if (req == null || !req.isValid) {
            finish()
            return
        }
        when (req.requestType) {
            LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT -> confirmShortcut(req)
            LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET -> confirmWidget(req)
            else -> finish()
        }
    }

    private fun confirmShortcut(req: LauncherApps.PinItemRequest) {
        val info = req.shortcutInfo
        val label = (info?.shortLabel ?: info?.longLabel ?: "Shortcut").toString()
        AlertDialog.Builder(this)
            .setTitle("Add shortcut?")
            .setMessage("Pin \"$label\" to Keel?")
            .setPositiveButton("Add") { _, _ ->
                val ok = try { req.accept() } catch (_: Throwable) { false }
                Toast.makeText(
                    this,
                    if (ok) "Pinned \"$label\" (available in app long-press menu)" else "Could not pin shortcut",
                    Toast.LENGTH_SHORT,
                ).show()
                finish()
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }

    private fun confirmWidget(req: LauncherApps.PinItemRequest) {
        val info = req.getAppWidgetProviderInfo(this)
        val label = info?.loadLabel(packageManager) ?: "Widget"
        AlertDialog.Builder(this)
            .setTitle("Add widget?")
            .setMessage("Place \"$label\" on your home screen?")
            .setPositiveButton("Add") { _, _ ->
                val widgets = WidgetHostManager(this)
                val id = widgets.safeAllocateId()
                if (id < 0) {
                    Toast.makeText(this, "Could not allocate widget slot", Toast.LENGTH_SHORT).show()
                    finish()
                    return@setPositiveButton
                }
                val bound = widgets.safeBindIfAllowed(id, info)
                val extras = Bundle().apply { putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id) }
                val ok = if (bound) try { req.accept(extras) } catch (_: Throwable) { false } else false
                if (ok) {
                    val store = ConfigStore(this)
                    val cfg = store.load()
                    val page = cfg.defaultPage.coerceIn(0, (cfg.effectivePages().size - 1).coerceAtLeast(0))
                    val nextWidgets = WidgetLifecyclePolicy.addIdempotent(cfg.widgets, WidgetPlacement(id, page, 150, label))
                    store.save(cfg.copy(widgets = nextWidgets), sync = true)
                    Toast.makeText(this, "Added \"$label\" to Home", Toast.LENGTH_SHORT).show()
                } else {
                    widgets.safeDeleteId(id)
                    Toast.makeText(this, "Open Edit mode > Add widget to grant permission", Toast.LENGTH_SHORT).show()
                }
                finish()
            }
            .setNegativeButton("Cancel") { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
