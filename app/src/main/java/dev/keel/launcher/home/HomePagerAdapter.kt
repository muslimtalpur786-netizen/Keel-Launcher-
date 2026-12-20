package dev.keel.launcher.home

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.DragEvent
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.KeelAnimator
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.core.workspace.CellOccupant
import dev.keel.launcher.core.workspace.FreeformGrid
import dev.keel.launcher.ui.FolderDialog
import dev.keel.launcher.ui.IconShapeMask

/**
 * True full-height (gridRows x gridCols) freeform home workspace.
 * Every cell anywhere on screen accepts drops — leave gaps anywhere, drag folders & apps freely,
 * drag into/out of dock, and preview crisp symmetric 2x2 Liquid Glass folder icons.
 */
class HomePagerAdapter(
    private val activity: Activity,
    private val widgets: WidgetHostManager,
    private val onLaunch: (AppEntry, View?) -> Unit,
    private val onPickIcon: (String) -> Unit,
    private val onCustomizeApp: (AppEntry, Int) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
) : RecyclerView.Adapter<HomePagerAdapter.PageVH>() {

    private var pages: List<List<String>> = listOf(emptyList())
    private var byPkg: Map<String, AppEntry> = emptyMap()
    private var allApps: List<AppEntry> = emptyList()
    private var config: KeelConfig = KeelConfig()
    private var editMode: Boolean = false
    private var animateNextBind = true

    fun update(nextPages: List<List<String>>, apps: List<AppEntry>, cfg: KeelConfig, editing: Boolean, animate: Boolean = false) {
        pages = if (nextPages.isEmpty()) listOf(emptyList()) else nextPages
        allApps = apps; byPkg = apps.sortedByDescending { it.isWorkProfile }.associateBy { it.pkg }; config = cfg; editMode = editing; animateNextBind = animate
        notifyDataSetChanged()
    }

    class PageVH(val container: LinearLayout, itemView: View) : RecyclerView.ViewHolder(itemView)
    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
        val scroll = FrameLayout(parent.context).apply { layoutParams = ViewGroup.LayoutParams(-1, -1) }
        val box = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        scroll.addView(box); return PageVH(box, scroll)
    }

    override fun onBindViewHolder(holder: PageVH, position: Int) {
        val box = holder.container; box.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val margin = (config.homeMarginDp.coerceIn(0, 48) * d).toInt()
        box.setPadding(margin, (2 * d).toInt(), margin, (4 * d).toInt())

        config.widgets.filter { it.pageIndex == position }.forEach { wp ->
            val info = widgets.getInfo(wp.appWidgetId) ?: return@forEach
            val hostView = widgets.safeCreateView(wp.appWidgetId, info) ?: return@forEach
            val wDp = ((activity.resources.displayMetrics.widthPixels / d) - (config.homeMarginDp * 2) - 12f).toInt().coerceAtLeast(100)
            try { @Suppress("DEPRECATION") hostView.updateAppWidgetSize(null, wDp, wp.heightDp, wDp, wp.heightDp) } catch (_: Exception) { }
            val wrap = FrameLayout(activity).apply {
                background = ThemeEngine.glassSurface(activity, palette, 22f, fillAlpha = 0x42)
                setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt())
                addView(hostView, FrameLayout.LayoutParams(-1, (wp.heightDp * d).toInt()))
                if (editMode) {
                    addView(TextView(activity).apply {
                        text = "Resize · Move · Remove"; textSize = 11f; setTextColor(palette.onAccent)
                        background = GradientDrawable().apply { cornerRadius = 14 * d; setColor(palette.accent) }
                        setPadding((12 * d).toInt(), (5 * d).toInt(), (12 * d).toInt(), (5 * d).toInt())
                        setOnClickListener { HapticEngine.tabSwitch(this, config.hapticEnabled); HomeDragHelper.showWidgetMenu(activity, widgets.host, config, wp, onSaveConfig) }
                    }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = (6 * d).toInt(); marginEnd = (6 * d).toInt() })
                }
            }
            box.addView(wrap, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (8 * d).toInt() })
        }

        val rows = config.gridRows.coerceIn(4, 7)
        val cols = config.gridCols.coerceIn(3, 7)
        val cellMap = FreeformGrid.resolvePage(config, position)
        val cellPad = (config.homeIconPaddingDp.coerceIn(0, 32) * d).toInt()
        val matrix = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

        for (r in 0 until rows) {
            val rowView = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            for (c in 0 until cols) {
                val occ = cellMap[r to c]
                val slotView: View = when (occ) {
                    is CellOccupant.FolderItem -> buildFolderCell(occ.folder, position, r, c, cellPad, palette)
                    is CellOccupant.AppItem -> byPkg[occ.pkg]?.let { buildAppCell(it, position, r, c, cellPad, palette) }
                        ?: buildEmptySlot(position, r, c, d, palette)
                    null -> buildEmptySlot(position, r, c, d, palette)
                }
                rowView.addView(slotView, LinearLayout.LayoutParams(0, -1, 1f))
            }
            matrix.addView(rowView, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        box.addView(matrix, LinearLayout.LayoutParams(-1, 0, 1f))
        if (animateNextBind) KeelAnimator.staggerChildren(matrix, config.reducedMotion, stepDelayMs = 34L)
    }

    private fun buildEmptySlot(page: Int, row: Int, col: Int, d: Float, palette: dev.keel.launcher.core.theme.KeelPalette): View {
        val baseOutline = { GradientDrawable().apply { cornerRadius = 18 * d; setStroke((0.8f * d).toInt().coerceAtLeast(1), ThemeEngine.withAlpha(Color.WHITE, 0x22)); setColor(ThemeEngine.withAlpha(Color.WHITE, 0x08)) } }
        return FrameLayout(activity).apply {
            val p = (3 * d).toInt()
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f).apply { setMargins(p, p, p, p) }
            background = if (editMode) baseOutline() else null
            setOnDragListener { v, ev ->
                HomeDragHelper.observeDrag(v, ev)
                when (ev.action) {
                    DragEvent.ACTION_DRAG_STARTED -> { v.background = baseOutline(); true }
                    DragEvent.ACTION_DRAG_ENTERED -> {
                        HapticEngine.gridSnap(v, config.hapticEnabled)
                        v.background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(ThemeEngine.withAlpha(palette.accent, 0x2E)); setStroke((1.5f * d).toInt().coerceAtLeast(1), palette.accent) }; true
                    }
                    DragEvent.ACTION_DRAG_EXITED -> { v.background = baseOutline(); true }
                    DragEvent.ACTION_DRAG_ENDED -> { v.background = if (editMode) baseOutline() else null; true }
                    DragEvent.ACTION_DROP -> {
                        HomeDragHelper.markMoved(); v.background = null
                        val payload = HomeDragHelper.parsePayload(ev) ?: return@setOnDragListener false
                        val next = if (payload.kind == HomeDragHelper.KIND_FOLDER) FreeformGrid.placeFolderAt(config, payload.id, page, row, col)
                        else FreeformGrid.placeAppAt(config, payload.id, payload.srcTag, page, row, col)
                        HapticEngine.gridSnap(v, config.hapticEnabled); onSaveConfig(next); true
                    }
                    else -> false
                }
            }
        }
    }

    private fun buildFolderCell(folder: LauncherFolder, page: Int, row: Int, col: Int, cellPad: Int, palette: dev.keel.launcher.core.theme.KeelPalette): View {
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val size = (config.iconSizeDp.coerceIn(24, 96) * d).toInt()
        val cell = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(cellPad / 2, cellPad / 2, cellPad / 2, cellPad / 2) }
        val openFolder: () -> Unit = {
            HapticEngine.tabSwitch(cell, config.hapticEnabled)
            FolderDialog.show(activity, folder, byPkg, allApps, config, onLaunch, onUpdate = { updated ->
                onSaveConfig(config.copy(folders = if (updated == null) config.folders.filterNot { it.id == folder.id } else config.folders.map { if (it.id == folder.id) updated else it }))
            }, onMoveToHome = { pkg, updated ->
                val pList = config.effectivePages().map { it.toMutableList() }.toMutableList(); while (pList.size <= page) pList.add(mutableListOf())
                if (pkg !in pList[page]) pList[page].add(pkg)
                onSaveConfig(config.copy(pages = pList, homePkgs = pList.flatten().distinct(), folders = if (updated == null) config.folders.filterNot { it.id == folder.id } else config.folders.map { if (it.id == folder.id) updated else it }))
            })
        }
        // Symmetric centered 2x2 LinearLayout matrix (fixes tiny top-left corner icon bug).
        val thumb = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            val p = (6 * d).toInt(); setPadding(p, p, p, p)
            val tint = ThemeEngine.parseColor(folder.colorHex, 0xFF1F2B47.toInt())
            background = ThemeEngine.glassSurface(activity, palette, (size * 0.30f) / d, tintRgb = tint and 0xFFFFFF, fillAlpha = 0xAA)
        }
        val items = folder.packages.mapNotNull { byPkg[it] }.take(4)
        for (ri in 0..1) {
            val lr = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
            for (ci in 0..1) {
                val app = items.getOrNull(ri * 2 + ci)
                val slot = FrameLayout(activity).apply {
                    if (app != null) {
                        addView(ImageView(activity).apply {
                            setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                            IconShapeMask.apply(this, shape); scaleType = ImageView.ScaleType.FIT_CENTER
                        }, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER).apply { setMargins((1.5f * d).toInt(), (1.5f * d).toInt(), (1.5f * d).toInt(), (1.5f * d).toInt()) })
                    }
                }
                lr.addView(slot, LinearLayout.LayoutParams(0, -1, 1f))
            }
            thumb.addView(lr, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        cell.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> SpringPhysics.pressScale(thumb, config.reducedMotion)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> SpringPhysics.releaseScale(thumb, config.reducedMotion)
            }; false
        }
        cell.setOnClickListener { SpringPhysics.tapPop(thumb, config.reducedMotion, openFolder) }
        cell.setOnLongClickListener {
            HapticEngine.longPress(cell, config.hapticEnabled)
            if (!config.workspaceLocked) HomeDragHelper.startFolderDrag(cell, thumb, folder.id, page, config.reducedMotion, openFolder)
            true
        }
        cell.setOnDragListener { v, ev ->
            HomeDragHelper.observeDrag(v, ev)
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> { HapticEngine.tabSwitch(v, config.hapticEnabled); thumb.animate().scaleX(1.12f).scaleY(1.12f).setDuration(140).setInterpolator(SpringPhysics.BOUNCY).start(); true }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { thumb.animate().scaleX(1f).scaleY(1f).setDuration(140).start(); true }
                DragEvent.ACTION_DROP -> {
                    HomeDragHelper.markMoved()
                    val payload = HomeDragHelper.parsePayload(ev) ?: return@setOnDragListener false
                    if (payload.kind == HomeDragHelper.KIND_FOLDER) {
                        if (payload.id == folder.id) return@setOnDragListener false
                        onSaveConfig(FreeformGrid.placeFolderAt(config, payload.id, page, row, col)); true
                    } else {
                        onSaveConfig(HomeDragHelper.addDroppedAppToFolder(config, payload.id, payload.srcTag, folder))
                        HapticEngine.folderCreated(v, config.hapticEnabled); true
                    }
                }
                else -> false
            }
        }
        val thumbWrap = FrameLayout(activity).apply { addView(thumb, FrameLayout.LayoutParams(size, size, Gravity.CENTER)) }
        val folderUnread = if (config.showBadges) BadgeListenerService.totalUnread(folder.packages) else 0
        if (folderUnread > 0) {
            val fb = TextView(activity).also { thumbWrap.addView(it, FrameLayout.LayoutParams(-2, -2)) }
            AppBadgeHelper.apply(activity, fb, folderUnread, config, palette.accent)
        }
        cell.addView(thumbWrap, LinearLayout.LayoutParams(size + (6 * d).toInt(), size + (6 * d).toInt()))
        if (config.showLabels) cell.addView(TextView(activity).apply {
            text = folder.name; textSize = config.labelSizeSp.toFloat(); maxLines = 1; gravity = Gravity.CENTER
            setTextColor(palette.text); setShadowLayer(4f, 0f, 1.5f, 0xCC000000.toInt()); setPadding(0, (4 * d).toInt(), 0, 0)
        })
        return cell
    }

    private fun buildAppCell(app: AppEntry, page: Int, row: Int, col: Int, cellPad: Int, palette: dev.keel.launcher.core.theme.KeelPalette): View {
        val v = LayoutInflater.from(activity).inflate(R.layout.item_app, null, false)
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val px = ((config.customIconSizes[app.pkg] ?: config.iconSizeDp).coerceIn(24, 96) * d).toInt()
        val frame = v.findViewById<FrameLayout>(R.id.iconFrame); val icon = v.findViewById<ImageView>(R.id.icon)
        val badge = v.findViewById<TextView>(R.id.badge); val label = v.findViewById<TextView>(R.id.label)

        (v as? LinearLayout)?.gravity = Gravity.CENTER
        v.setPadding(cellPad / 2, cellPad / 2, cellPad / 2, cellPad / 2)
        frame.layoutParams = frame.layoutParams.apply { width = px + (6 * d).toInt(); height = px + (6 * d).toInt() }
        icon.layoutParams = (icon.layoutParams as FrameLayout.LayoutParams).apply { width = px; height = px; gravity = Gravity.CENTER }
        icon.setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
        IconShapeMask.apply(icon, shape); IconPackEngine.applyTreatment(icon, config.monochromeIcons, config.themedIcons, palette.accent)

        label.visibility = if (!config.showLabels || app.pkg in config.hiddenLabelPkgs) View.GONE else View.VISIBLE
        label.text = config.customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
        label.textSize = (config.labelSizeSp * (config.textScale / 100f)).coerceIn(9f, 18f); label.setTextColor(palette.text)

        AppBadgeHelper.apply(activity, badge, if (config.showBadges) BadgeListenerService.unreadCount(app.pkg) else 0, config, palette.accent)
        v.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> SpringPhysics.pressScale(icon, config.reducedMotion)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> SpringPhysics.releaseScale(icon, config.reducedMotion)
            }; false
        }
        v.setOnClickListener {
            if (editMode) { HapticEngine.tabSwitch(v, config.hapticEnabled); HomeDragHelper.showMoveMenu(activity, config, app, page, row, col, onCustomizeApp, onSaveConfig) }
            else SpringPhysics.tapPop(icon, config.reducedMotion) { onLaunch(app, icon) }
        }
        v.setOnLongClickListener {
            HapticEngine.longPress(v, config.hapticEnabled)
            if (config.workspaceLocked) QuickActionBubble.show(activity, v, app, config, page, false, onPickIcon, onCustomizeApp, onSaveConfig)
            else HomeDragHelper.startAppDrag(v, icon, app.pkg, page, config.reducedMotion) { QuickActionBubble.show(activity, v, app, config, page, false, onPickIcon, onCustomizeApp, onSaveConfig) }
            true
        }
        v.setOnDragListener { target, ev ->
            HomeDragHelper.observeDrag(target, ev)
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> {
                    if ((ev.localState as? String) == app.pkg) return@setOnDragListener true
                    HapticEngine.gridSnap(target, config.hapticEnabled)
                    frame.background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(ThemeEngine.withAlpha(palette.accent, 0x38)); setStroke((1.5f * d).toInt(), palette.accent) }
                    icon.animate().scaleX(1.08f).scaleY(1.08f).setDuration(140).setInterpolator(SpringPhysics.BOUNCY).start(); true
                }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { frame.background = null; icon.animate().scaleX(1f).scaleY(1f).setDuration(140).start(); true }
                DragEvent.ACTION_DROP -> {
                    HomeDragHelper.markMoved(); frame.background = null
                    val payload = HomeDragHelper.parsePayload(ev) ?: return@setOnDragListener false
                    if (payload.kind == HomeDragHelper.KIND_FOLDER) { onSaveConfig(FreeformGrid.placeFolderAt(config, payload.id, page, row, col)); return@setOnDragListener true }
                    if (payload.id == app.pkg) return@setOnDragListener false
                    onSaveConfig(FreeformGrid.mergeIntoFolderAt(config, payload.id, payload.srcTag, app.pkg, page, row, col))
                    HapticEngine.folderCreated(target, config.hapticEnabled); true
                }
                else -> false
            }
        }
        return v
    }
}
