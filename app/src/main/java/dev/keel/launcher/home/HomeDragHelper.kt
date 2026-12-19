package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.content.ClipData
import android.graphics.Point
import android.view.DragEvent
import android.view.View
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.widgets.WidgetPlacement

/** Drag-and-drop payload, folder merge, page move, and widget edit dialogs for HomePagerAdapter. */
object HomeDragHelper {
    fun startAppDrag(source: View, icon: View, pkg: String, pageIdx: Int) {
        val clip = ClipData.newPlainText("keel_drag", "$pkg|$pageIdx")
        val shadow = object : View.DragShadowBuilder(icon) {
            override fun onProvideShadowMetrics(outSize: Point, outTouch: Point) {
                val s = (icon.width * 1.12f).toInt().coerceAtLeast(1)
                outSize.set(s, s)
                outTouch.set(s / 2, s / 2)
            }
        }
        source.startDragAndDrop(clip, shadow, pkg, 0)
    }

    fun parseDrag(ev: DragEvent): Pair<String, Int>? {
        val raw = ev.clipData?.getItemAt(0)?.text?.toString() ?: return null
        val parts = raw.split("|")
        return if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
    }

    fun moveAppToPageEnd(config: KeelConfig, pkg: String, srcPage: Int, dstPage: Int): KeelConfig {
        val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
        while (pList.size <= dstPage) pList.add(mutableListOf())
        if (srcPage in pList.indices) pList[srcPage].remove(pkg)
        pList[dstPage].remove(pkg)
        pList[dstPage].add(pkg)
        return config.copy(pages = pList, homePkgs = pList.flatten().distinct())
    }

    fun addDroppedAppToFolder(config: KeelConfig, pkg: String, srcPage: Int, folder: LauncherFolder): KeelConfig {
        if (pkg !in folder.packages && folder.packages.size >= FolderStore.MAX_FOLDER_ITEMS) return config
        val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
        if (srcPage in pList.indices) pList[srcPage].remove(pkg)
        val updated = folder.copy(packages = (folder.packages + pkg).distinct().take(FolderStore.MAX_FOLDER_ITEMS))
        val folders = config.folders.map { if (it.id == folder.id) updated else it }
        return config.copy(pages = pList, homePkgs = pList.flatten().distinct(), folders = folders)
    }

    fun mergeAppsIntoFolder(config: KeelConfig, dragPkg: String, srcPage: Int, targetPkg: String, dstPage: Int): KeelConfig {
        val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
        if (srcPage in pList.indices) pList[srcPage].remove(dragPkg)
        if (dstPage in pList.indices) pList[dstPage].remove(targetPkg)
        val folder = FolderStore.create("Folder", listOf(targetPkg, dragPkg), dstPage)
        return config.copy(pages = pList, homePkgs = pList.flatten().distinct(), folders = config.folders + folder)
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
        val opts = arrayOf("Move left", "Move right", "Move to next page", "Remove from home", "Customize app")
        AlertDialog.Builder(activity).setTitle(app.label).setItems(opts) { _, i ->
            val pList = config.effectivePages().map { it.toMutableList() }.toMutableList()
            when (i) {
                0 -> if (idx > 0) { val t = pList[pageIdx][idx - 1]; pList[pageIdx][idx - 1] = app.pkg; pList[pageIdx][idx] = t }
                1 -> if (idx < pList[pageIdx].lastIndex) { val t = pList[pageIdx][idx + 1]; pList[pageIdx][idx + 1] = app.pkg; pList[pageIdx][idx] = t }
                2 -> { pList[pageIdx].remove(app.pkg); val nxt = pageIdx + 1; while (pList.size <= nxt) pList.add(mutableListOf()); pList[nxt].add(app.pkg) }
                3 -> pList[pageIdx].remove(app.pkg)
                4 -> { onCustomizeApp(app, pageIdx); return@setItems }
            }
            SpringPhysics.hapticSnap(activity.window.decorView, config.hapticEnabled)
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
