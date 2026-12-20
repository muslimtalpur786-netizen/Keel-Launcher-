package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.content.ClipData
import android.graphics.Point
import android.view.DragEvent
import android.view.View
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.widgets.WidgetLifecyclePolicy
import dev.keel.launcher.core.widgets.WidgetPlacement
import dev.keel.launcher.core.workspace.FreeformGrid
import java.lang.ref.WeakReference
import kotlin.math.hypot

/**
 * Freeform drag-and-drop coordinator (Fossify stability pattern):
 * NEVER overwrites a cell's existing OnDragListener (preserving drop-to-merge across drags),
 * guards detached views before startDragAndDrop, and tracks each drag in an explicit session.
 */
object HomeDragHelper {
    const val SRC_DOCK = -1
    const val SRC_DRAWER = -2
    const val KIND_APP = "APP"
    const val KIND_FOLDER = "FOLDER"

    private data class DragSession(
        val visualRef: WeakReference<View>,
        val reducedMotion: Boolean,
        val onLiftWithoutDrag: () -> Unit,
        var startX: Float = -1f,
        var startY: Float = -1f,
        var movedBeyondSlop: Boolean = false,
        var dropHandled: Boolean = false,
    )

    @Volatile
    private var activeSession: DragSession? = null

    fun startAppDrag(source: View, icon: View, pkg: String, srcTag: Int, reducedMotion: Boolean, onLiftWithoutDrag: () -> Unit) {
        startDrag(source, icon, "$KIND_APP|$pkg|$srcTag", pkg, reducedMotion, onLiftWithoutDrag)
    }

    fun startFolderDrag(source: View, thumb: View, folderId: String, srcPage: Int, reducedMotion: Boolean, onOpenFolder: () -> Unit) {
        startDrag(source, thumb, "$KIND_FOLDER|$folderId|$srcPage", FreeformGrid.folderKey(folderId), reducedMotion, onOpenFolder)
    }

    private fun startDrag(source: View, visual: View, payload: String, localKey: String, reducedMotion: Boolean, onNoMove: () -> Unit) {
        // Clean up any abandoned prior session before starting a new one.
        finishSession(result = false, fireNoMove = false)
        val session = DragSession(WeakReference(visual), reducedMotion, onNoMove)
        activeSession = session
        KeelAnimator.liftStart(visual, reducedMotion)
        val clip = ClipData.newPlainText("keel_drag", payload)
        val shadow = object : View.DragShadowBuilder(visual) {
            override fun onProvideShadowMetrics(outSize: Point, outTouch: Point) {
                val s = (visual.width * 1.15f).toInt().coerceAtLeast(1)
                outSize.set(s, s); outTouch.set(s / 2, s / 2)
            }
        }
        source.post {
            if (activeSession !== session || !source.isAttachedToWindow) {
                KeelAnimator.liftEnd(visual, reducedMotion)
                if (activeSession === session) activeSession = null
                return@post
            }
            val started = try {
                source.startDragAndDrop(clip, shadow, localKey, 0)
            } catch (_: Throwable) { false }
            if (!started) {
                KeelAnimator.liftEnd(visual, reducedMotion)
                if (activeSession === session) activeSession = null
                onNoMove()
            }
        }
    }

    /** Called from existing cell/slot/dock drag listeners so drop listeners are never clobbered. */
    fun observeDrag(view: View, ev: DragEvent) {
        val s = activeSession ?: return
        when (ev.action) {
            DragEvent.ACTION_DRAG_STARTED -> if (s.startX < 0f) { s.startX = ev.x; s.startY = ev.y }
            DragEvent.ACTION_DRAG_LOCATION -> {
                if (s.startX < 0f) { s.startX = ev.x; s.startY = ev.y }
                val slop = 12f * view.resources.displayMetrics.density
                if (hypot(ev.x - s.startX, ev.y - s.startY) > slop) s.movedBeyondSlop = true
            }
            DragEvent.ACTION_DROP -> { s.movedBeyondSlop = true; s.dropHandled = true }
            DragEvent.ACTION_DRAG_ENDED -> finishSession(result = ev.result, fireNoMove = true)
        }
    }

    private fun finishSession(result: Boolean, fireNoMove: Boolean) {
        val s = activeSession ?: return
        activeSession = null
        val visual = s.visualRef.get()
        if (visual != null) KeelAnimator.liftEnd(visual, s.reducedMotion)
        if (fireNoMove && !result && !s.dropHandled && !s.movedBeyondSlop) {
            visual?.post { s.onLiftWithoutDrag() } ?: s.onLiftWithoutDrag()
        }
    }

    fun cancelActiveDrag() = finishSession(result = false, fireNoMove = false)

    fun markMoved() {
        activeSession?.let { it.movedBeyondSlop = true; it.dropHandled = true }
    }

    data class DragPayload(val kind: String, val id: String, val srcTag: Int)

    fun parsePayload(ev: DragEvent): DragPayload? {
        val raw = ev.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString() ?: return null
        val p = raw.split("|")
        return when (p.size) {
            3 -> DragPayload(p[0], p[1], p[2].toIntOrNull() ?: 0)
            2 -> DragPayload(KIND_APP, p[0], p[1].toIntOrNull() ?: 0)
            else -> null
        }
    }

    fun parseDrag(ev: DragEvent): Pair<String, Int>? {
        val p = parsePayload(ev) ?: return null
        return if (p.kind == KIND_APP) p.id to p.srcTag else null
    }

    fun removeFromSource(config: KeelConfig, pkg: String, srcTag: Int): KeelConfig = when (srcTag) {
        SRC_DOCK -> config.copy(dock = config.dock - pkg)
        SRC_DRAWER -> config
        else -> {
            val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
            if (srcTag in pList.indices) pList[srcTag].remove(pkg)
            config.copy(pages = pList, homePkgs = pList.flatten().distinct(), homePositions = FreeformGrid.clearPosition(config, pkg))
        }
    }

    fun pinToDock(config: KeelConfig, pkg: String, srcTag: Int): KeelConfig {
        if (pkg.isBlank()) return config
        val base = removeFromSource(config, pkg, srcTag)
        val nextDock = (base.dock.filterNot { it == pkg } + pkg).takeLast(config.dockCols.coerceIn(2, KeelConfig.MAX_DOCK))
        return base.copy(dock = nextDock)
    }

    fun addDroppedAppToFolder(config: KeelConfig, pkg: String, srcTag: Int, folder: LauncherFolder): KeelConfig {
        if (pkg.isBlank()) return config
        val base = removeFromSource(config, pkg, srcTag)
        val updated = folder.copy(packages = (folder.packages + pkg).distinct().take(FolderStore.MAX_FOLDER_ITEMS))
        return base.copy(folders = base.folders.map { if (it.id == folder.id) updated else it })
    }

    fun showMoveMenu(
        activity: Activity, config: KeelConfig, app: AppEntry, pageIdx: Int, row: Int, col: Int,
        onCustomizeApp: (AppEntry, Int) -> Unit, onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val opts = arrayOf("Move down 1 row", "Move to next page", "Pin to dock", "Remove from home", "Customize app")
        AlertDialog.Builder(activity).setTitle(app.label).setItems(opts) { _, i ->
            when (i) {
                0 -> onSaveConfig(FreeformGrid.placeAppAt(config, app.pkg, pageIdx, pageIdx, row + 1, col))
                1 -> onSaveConfig(FreeformGrid.placeAppAt(config, app.pkg, pageIdx, pageIdx + 1, 0, 0))
                2 -> onSaveConfig(pinToDock(config, app.pkg, pageIdx))
                3 -> {
                    val pList = config.effectivePages().map { it.filterNot { x -> x == app.pkg } }
                    onSaveConfig(config.copy(pages = pList, homePkgs = pList.flatten().distinct(), homePositions = FreeformGrid.clearPosition(config, app.pkg)))
                }
                4 -> { onCustomizeApp(app, pageIdx); return@setItems }
            }
            HapticEngine.gridSnap(activity.window.decorView, config.hapticEnabled)
        }.show()
    }

    fun showWidgetMenu(
        activity: Activity, widgetHost: AppWidgetHost, config: KeelConfig, wp: WidgetPlacement, onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val opts = arrayOf("Compact (100dp)", "Medium (160dp)", "Tall (240dp)", "Move to next page", "Remove widget")
        AlertDialog.Builder(activity).setTitle(wp.label).setItems(opts) { _, i ->
            val next = when (i) {
                0 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 100) else it }
                1 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 160) else it }
                2 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 240) else it }
                3 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(pageIndex = wp.pageIndex + 1) else it }
                else -> {
                    try { widgetHost.deleteAppWidgetId(wp.appWidgetId) } catch (_: Throwable) { }
                    WidgetLifecyclePolicy.removeById(config.widgets, wp.appWidgetId)
                }
            }
            onSaveConfig(config.copy(widgets = next))
        }.show()
    }
}
