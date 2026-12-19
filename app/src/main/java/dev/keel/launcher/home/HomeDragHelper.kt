package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.content.ClipData
import android.graphics.Point
import android.view.DragEvent
import android.view.View
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.widgets.WidgetPlacement
import kotlin.math.hypot

/**
 * Freeform drag-and-drop engine supporting empty-slot placement, dock pin/unpin drags,
 * drop-to-create Liquid Glass folders, and lift-without-drag quick-action detection.
 */
object HomeDragHelper {
    const val SRC_DOCK = -1
    const val SRC_DRAWER = -2

    @Volatile
    var dragMovedBeyondSlop: Boolean = false
    private var startX = 0f
    private var startY = 0f

    fun startAppDrag(source: View, icon: View, pkg: String, srcTag: Int, onLiftWithoutDrag: () -> Unit) {
        dragMovedBeyondSlop = false
        startX = 0f
        startY = 0f
        val clip = ClipData.newPlainText("keel_drag", "$pkg|$srcTag")
        val shadow = object : View.DragShadowBuilder(icon) {
            override fun onProvideShadowMetrics(outSize: Point, outTouch: Point) {
                val s = (icon.width * 1.15f).toInt().coerceAtLeast(1)
                outSize.set(s, s)
                outTouch.set(s / 2, s / 2)
            }
        }
        source.post {
            source.startDragAndDrop(clip, shadow, pkg, 0)
        }
        // Track whether user dropped/moved or simply lifted in place on the source view.
        source.setOnDragListener { _, ev ->
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> { startX = ev.x; startY = ev.y; true }
                DragEvent.ACTION_DRAG_LOCATION -> {
                    val slop = 12f * source.resources.displayMetrics.density
                    if (hypot(ev.x - startX, ev.y - startY) > slop) dragMovedBeyondSlop = true
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    source.setOnDragListener(null)
                    if (!ev.result && !dragMovedBeyondSlop) {
                        source.post { onLiftWithoutDrag() }
                    }
                    true
                }
                else -> true
            }
        }
    }

    fun parseDrag(ev: DragEvent): Pair<String, Int>? {
        val raw = ev.clipData?.getItemAt(0)?.text?.toString() ?: return null
        val parts = raw.split("|")
        return if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
    }

    fun markMoved() {
        dragMovedBeyondSlop = true
    }

    fun removeFromSource(config: KeelConfig, pkg: String, srcTag: Int): KeelConfig {
        return when (srcTag) {
            SRC_DOCK -> config.copy(dock = config.dock - pkg)
            SRC_DRAWER -> config
            else -> {
                val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
                if (srcTag in pList.indices) pList[srcTag].remove(pkg)
                config.copy(pages = pList, homePkgs = pList.flatten().distinct())
            }
        }
    }

    fun moveAppToPageEnd(config: KeelConfig, pkg: String, srcTag: Int, dstPage: Int): KeelConfig {
        val base = removeFromSource(config, pkg, srcTag)
        val pList = base.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pList.size <= dstPage) pList.add(mutableListOf())
        pList[dstPage].remove(pkg)
        pList[dstPage].add(pkg)
        return base.copy(pages = pList, homePkgs = pList.flatten().distinct())
    }

    fun moveAppToSlot(config: KeelConfig, pkg: String, srcTag: Int, dstPage: Int, dstIdx: Int): KeelConfig {
        val base = removeFromSource(config, pkg, srcTag)
        val pList = base.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pList.size <= dstPage) pList.add(mutableListOf())
        pList[dstPage].remove(pkg)
        val safeIdx = dstIdx.coerceIn(0, pList[dstPage].size)
        pList[dstPage].add(safeIdx, pkg)
        return base.copy(pages = pList, homePkgs = pList.flatten().distinct())
    }

    fun pinToDock(config: KeelConfig, pkg: String, srcTag: Int): KeelConfig {
        val base = removeFromSource(config, pkg, srcTag)
        val nextDock = (base.dock.filterNot { it == pkg } + pkg).takeLast(config.dockCols.coerceIn(4, 6))
        return base.copy(dock = nextDock)
    }

    fun addDroppedAppToFolder(config: KeelConfig, pkg: String, srcTag: Int, folder: LauncherFolder): KeelConfig {
        val base = removeFromSource(config, pkg, srcTag)
        val updated = folder.copy(packages = (folder.packages + pkg).distinct().take(FolderStore.MAX_FOLDER_ITEMS))
        val folders = base.folders.map { if (it.id == folder.id) updated else it }
        return base.copy(folders = folders)
    }

    fun mergeAppsIntoFolder(config: KeelConfig, dragPkg: String, srcTag: Int, targetPkg: String, dstPage: Int): KeelConfig {
        val base = removeFromSource(config, dragPkg, srcTag)
        val pList = base.effectivePages().map { it.toMutableList() }.toMutableList()
        if (dstPage in pList.indices) pList[dstPage].remove(targetPkg)
        val folder = FolderStore.create("Folder", listOf(targetPkg, dragPkg), dstPage)
        return base.copy(pages = pList, homePkgs = pList.flatten().distinct(), folders = base.folders + folder)
    }

    fun showMoveMenu(
        activity: Activity,
        config: KeelConfig,
        app: AppEntry,
        pageIdx: Int,
        idx: Int,
        onCustomizeApp: (AppEntry, Int) -> Unit,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val opts = arrayOf("Move left", "Move right", "Move to next page", "Pin to dock", "Remove from home", "Customize app")
        AlertDialog.Builder(activity).setTitle(app.label).setItems(opts) { _, i ->
            val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
            when (i) {
                0 -> if (idx > 0) { val t = pList[pageIdx][idx - 1]; pList[pageIdx][idx - 1] = app.pkg; pList[pageIdx][idx] = t }
                1 -> if (idx < pList[pageIdx].lastIndex) { val t = pList[pageIdx][idx + 1]; pList[pageIdx][idx + 1] = app.pkg; pList[pageIdx][idx] = t }
                2 -> { pList[pageIdx].remove(app.pkg); val nxt = pageIdx + 1; while (pList.size <= nxt) pList.add(mutableListOf()); pList[nxt].add(app.pkg) }
                3 -> { HapticEngine.gridSnap(activity.window.decorView, config.hapticEnabled); onSaveConfig(pinToDock(config, app.pkg, pageIdx)); return@setItems }
                4 -> pList[pageIdx].remove(app.pkg)
                5 -> { onCustomizeApp(app, pageIdx); return@setItems }
            }
            HapticEngine.gridSnap(activity.window.decorView, config.hapticEnabled)
            onSaveConfig(config.copy(pages = pList, homePkgs = pList.flatten().distinct()))
        }.show()
    }

    fun showWidgetMenu(
        activity: Activity,
        widgetHost: AppWidgetHost,
        config: KeelConfig,
        wp: WidgetPlacement,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val opts = arrayOf("Compact (100dp)", "Medium (160dp)", "Tall (240dp)", "Extra tall (320dp)", "Move to next page", "Remove widget")
        AlertDialog.Builder(activity).setTitle(wp.label).setItems(opts) { _, i ->
            val next = when (i) {
                0 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 100) else it }
                1 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 160) else it }
                2 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 240) else it }
                3 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(heightDp = 320) else it }
                4 -> config.widgets.map { if (it.appWidgetId == wp.appWidgetId) it.copy(pageIndex = wp.pageIndex + 1) else it }
                else -> { widgetHost.deleteAppWidgetId(wp.appWidgetId); config.widgets.filterNot { it.appWidgetId == wp.appWidgetId } }
            }
            onSaveConfig(config.copy(widgets = next))
        }.show()
    }
}
