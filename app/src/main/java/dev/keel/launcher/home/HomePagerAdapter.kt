package dev.keel.launcher.home

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.DragEvent
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.ui.FolderDialog
import dev.keel.launcher.ui.IconShapeMask

/** Multi-page workspace with drag-and-drop reordering, drop-to-create folders, native widgets & spring haptics. */
class HomePagerAdapter(
    private val activity: Activity,
    private val widgetHost: AppWidgetHost,
    private val widgetManager: AppWidgetManager,
    private val onLaunch: (AppEntry) -> Unit,
    private val onCustomizeApp: (AppEntry, Int) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
) : RecyclerView.Adapter<HomePagerAdapter.PageVH>() {

    private var pages: List<List<String>> = listOf(emptyList())
    private var byPkg: Map<String, AppEntry> = emptyMap()
    private var allApps: List<AppEntry> = emptyList()
    private var config: KeelConfig = KeelConfig()
    private var editMode: Boolean = false

    fun update(nextPages: List<List<String>>, apps: List<AppEntry>, cfg: KeelConfig, editing: Boolean) {
        pages = if (nextPages.isEmpty()) listOf(emptyList()) else nextPages
        allApps = apps; byPkg = apps.associateBy { it.pkg }; config = cfg; editMode = editing
        notifyDataSetChanged()
    }

    class PageVH(val container: LinearLayout, itemView: View) : RecyclerView.ViewHolder(itemView)

    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
        val scroll = ScrollView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            isFillViewport = true; overScrollMode = View.OVER_SCROLL_NEVER
        }
        val box = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = FrameLayout.LayoutParams(-1, -2)
        }
        scroll.addView(box); return PageVH(box, scroll)
    }

    override fun onBindViewHolder(holder: PageVH, position: Int) {
        val box = holder.container; box.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val margin = (config.homeMarginDp.coerceIn(4, 24) * d).toInt()
        box.setPadding(margin / 2, (4 * d).toInt(), margin / 2, (10 * d).toInt())

        box.setOnDragListener { _, ev ->
            if (ev.action == DragEvent.ACTION_DROP) {
                val (pkg, src) = HomeDragHelper.parseDrag(ev) ?: return@setOnDragListener false
                onSaveConfig(HomeDragHelper.moveAppToPageEnd(config, pkg, src, position))
                SpringPhysics.hapticSnap(box, config.hapticEnabled); true
            } else ev.action == DragEvent.ACTION_DRAG_STARTED
        }

        config.widgets.filter { it.pageIndex == position }.forEach { wp ->
            val info = widgetManager.getAppWidgetInfo(wp.appWidgetId) ?: return@forEach
            val hostView = try {
                widgetHost.createView(activity, wp.appWidgetId, info).apply { setAppWidget(wp.appWidgetId, info) }
            } catch (_: Exception) { return@forEach }
            val wrap = FrameLayout(activity).apply {
                background = GradientDrawable().apply {
                    cornerRadius = 22 * d; setColor(0x280D1322)
                    setStroke(1, ThemeEngine.withAlpha(Color.WHITE, 0x1A))
                }
                setPadding((6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt(), (6 * d).toInt())
                addView(hostView, FrameLayout.LayoutParams(-1, (wp.heightDp * d).toInt()))
                if (editMode) {
                    val bar = TextView(activity).apply {
                        text = "Resize · Move · Remove"; textSize = 11f; setTextColor(palette.onAccent)
                        background = GradientDrawable().apply { cornerRadius = 14 * d; setColor(palette.accent) }
                        setPadding((12 * d).toInt(), (5 * d).toInt(), (12 * d).toInt(), (5 * d).toInt())
                        setOnClickListener {
                            SpringPhysics.hapticClick(this, config.hapticEnabled)
                            HomeDragHelper.showWidgetMenu(activity, widgetHost, config, wp, onSaveConfig)
                        }
                    }
                    addView(bar, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = (6 * d).toInt(); marginEnd = (6 * d).toInt() })
                }
            }
            box.addView(wrap, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (10 * d).toInt() })
        }

        val grid = GridLayout(activity).apply { columnCount = config.gridCols.coerceIn(4, 6) }
        config.folders.filter { it.pageIndex == position }.forEach { folder ->
            grid.addView(buildFolderCell(folder, palette.text), GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        pages[position].filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] }.forEachIndexed { idx, app ->
            grid.addView(buildAppCell(app, position, idx, palette.accent, palette.text), GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        box.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun buildFolderCell(folder: LauncherFolder, textColor: Int): View {
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val size = (config.iconSizeDp.coerceIn(36, 70) * d).toInt()
        val cell = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(4, (8 * d).toInt(), 4, (8 * d).toInt())
            setOnClickListener {
                SpringPhysics.hapticClick(this, config.hapticEnabled)
                FolderDialog.show(activity, folder, byPkg, allApps, config, onLaunch) { updated ->
                    val nextFolders = if (updated == null) config.folders.filterNot { it.id == folder.id }
                    else config.folders.map { if (it.id == folder.id) updated else it }
                    onSaveConfig(config.copy(folders = nextFolders))
                }
            }
        }
        val thumb = GridLayout(activity).apply {
            columnCount = 2; rowCount = 2
            val p = (6 * d).toInt(); setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                cornerRadius = size * 0.30f
                val c = ThemeEngine.parseColor(folder.colorHex, 0xFF1B2542.toInt())
                setColor(ThemeEngine.withAlpha(c, 0xCC)); setStroke(1, ThemeEngine.withAlpha(Color.WHITE, 0x33))
            }
        }
        val mini = (size - (18 * d).toInt()) / 2
        folder.packages.mapNotNull { byPkg[it] }.take(4).forEach { app ->
            thumb.addView(ImageView(activity).apply {
                setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                IconShapeMask.apply(this, shape)
            }, GridLayout.LayoutParams().apply { width = mini; height = mini; setMargins(2, 2, 2, 2) })
        }
        cell.setOnDragListener { v, ev ->
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> {
                    SpringPhysics.hapticClick(v, config.hapticEnabled)
                    thumb.animate().scaleX(1.12f).scaleY(1.12f).setDuration(140).setInterpolator(SpringPhysics.BOUNCY).start(); true
                }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { thumb.animate().scaleX(1f).scaleY(1f).setDuration(140).start(); true }
                DragEvent.ACTION_DROP -> {
                    val (pkg, src) = HomeDragHelper.parseDrag(ev) ?: return@setOnDragListener false
                    onSaveConfig(HomeDragHelper.addDroppedAppToFolder(config, pkg, src, folder))
                    SpringPhysics.hapticConfirm(v, config.hapticEnabled); true
                }
                else -> false
            }
        }
        cell.addView(thumb, LinearLayout.LayoutParams(size, size))
        if (config.showLabels) {
            cell.addView(TextView(activity).apply {
                text = folder.name; textSize = config.labelSizeSp.toFloat(); maxLines = 1
                gravity = Gravity.CENTER; setTextColor(textColor)
                setShadowLayer(3f, 0f, 1f, Color.BLACK); setPadding(0, (4 * d).toInt(), 0, 0)
            })
        }
        return cell
    }

    private fun buildAppCell(app: AppEntry, pageIdx: Int, idx: Int, accent: Int, textColor: Int): View {
        val v = LayoutInflater.from(activity).inflate(R.layout.item_app, null, false)
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val px = ((config.customIconSizes[app.pkg] ?: config.iconSizeDp).coerceIn(34, 72) * d).toInt()
        val frame = v.findViewById<FrameLayout>(R.id.iconFrame)
        val icon = v.findViewById<ImageView>(R.id.icon)
        val badge = v.findViewById<TextView>(R.id.badge)
        val label = v.findViewById<TextView>(R.id.label)

        frame.layoutParams = frame.layoutParams.apply { width = px + (6 * d).toInt(); height = px + (6 * d).toInt() }
        icon.layoutParams = (icon.layoutParams as FrameLayout.LayoutParams).apply { width = px; height = px; gravity = Gravity.CENTER }
        icon.setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
        IconShapeMask.apply(icon, shape)
        IconPackEngine.applyTreatment(icon, config.monochromeIcons, config.themedIcons, accent)

        val hideLabel = !config.showLabels || app.pkg in config.hiddenLabelPkgs
        label.visibility = if (hideLabel) View.GONE else View.VISIBLE
        label.text = config.customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
        label.textSize = (config.labelSizeSp * (config.textScale / 100f)).coerceIn(9f, 18f)
        label.setTextColor(textColor)

        val unread = if (config.showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
        if (unread > 0) {
            badge.visibility = View.VISIBLE
            badge.text = if (config.badgeStyle == "DOT") "" else if (unread > 99) "99+" else unread.toString()
            badge.background = GradientDrawable().apply { cornerRadius = 24f; setColor(ThemeEngine.parseColor(config.badgeColorHex, accent)) }
        }

        v.setOnClickListener {
            if (editMode) { SpringPhysics.hapticClick(v, config.hapticEnabled); HomeDragHelper.showMoveMenu(activity, config, app, pageIdx, idx, onCustomizeApp, onSaveConfig) }
            else SpringPhysics.tapPop(icon, config.reducedMotion) { onLaunch(app) }
        }
        v.setOnLongClickListener {
            if (config.workspaceLocked) return@setOnLongClickListener true
            SpringPhysics.hapticLong(v, config.hapticEnabled)
            if (editMode) HomeDragHelper.startAppDrag(v, icon, app.pkg, pageIdx) else onCustomizeApp(app, pageIdx)
            true
        }
        v.setOnDragListener { target, ev ->
            when (ev.action) {
                DragEvent.ACTION_DRAG_STARTED -> (ev.localState as? String) != app.pkg
                DragEvent.ACTION_DRAG_ENTERED -> {
                    SpringPhysics.hapticClick(target, config.hapticEnabled)
                    frame.background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(ThemeEngine.withAlpha(accent, 0x38)); setStroke((1.5f * d).toInt(), accent) }
                    icon.animate().scaleX(1.08f).scaleY(1.08f).setDuration(140).setInterpolator(SpringPhysics.BOUNCY).start(); true
                }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { frame.background = null; icon.animate().scaleX(1f).scaleY(1f).setDuration(140).start(); true }
                DragEvent.ACTION_DROP -> {
                    frame.background = null
                    val (dragPkg, srcPage) = HomeDragHelper.parseDrag(ev) ?: return@setOnDragListener false
                    if (dragPkg == app.pkg) return@setOnDragListener false
                    onSaveConfig(HomeDragHelper.mergeAppsIntoFolder(config, dragPkg, srcPage, app.pkg, pageIdx))
                    SpringPhysics.hapticConfirm(target, config.hapticEnabled); true
                }
                else -> false
            }
        }
        return v
    }
}
