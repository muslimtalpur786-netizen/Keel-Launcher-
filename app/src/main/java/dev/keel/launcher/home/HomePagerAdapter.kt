package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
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
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.core.widgets.WidgetPlacement
import dev.keel.launcher.ui.FolderDialog
import dev.keel.launcher.ui.IconShapeMask

/** Horizontal multi-page home workspace renderer with real Android AppWidgets, 2x2 preview Folders, and customizable App grids. */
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
        allApps = apps
        byPkg = apps.associateBy { it.pkg }
        config = cfg
        editMode = editing
        notifyDataSetChanged()
    }

    class PageVH(val container: LinearLayout, itemView: View) : RecyclerView.ViewHolder(itemView)

    override fun getItemCount(): Int = pages.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageVH {
        val scroll = ScrollView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val box = LinearLayout(parent.context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(-1, -2)
        }
        scroll.addView(box)
        return PageVH(box, scroll)
    }

    override fun onBindViewHolder(holder: PageVH, position: Int) {
        val box = holder.container
        box.removeAllViews()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val margin = (config.homeMarginDp.coerceIn(4, 24) * d).toInt()
        box.setPadding(margin / 2, (4 * d).toInt(), margin / 2, (8 * d).toInt())

        // 1) Native Android Widgets pinned to this page
        config.widgets.filter { it.pageIndex == position }.forEach { wp ->
            val info = widgetManager.getAppWidgetInfo(wp.appWidgetId) ?: return@forEach
            val hostView = try {
                widgetHost.createView(activity, wp.appWidgetId, info).apply { setAppWidget(wp.appWidgetId, info) }
            } catch (_: Exception) { return@forEach }
            val wrap = FrameLayout(activity).apply {
                background = GradientDrawable().apply { cornerRadius = 18 * d; setColor(0x22000000) }
                setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
                addView(hostView, FrameLayout.LayoutParams(-1, (wp.heightDp * d).toInt()))
                if (editMode) {
                    val bar = TextView(activity).apply {
                        text = "Widget · Tap to resize/remove"
                        textSize = 11f
                        setTextColor(palette.onAccent)
                        setBackgroundColor(palette.accent)
                        setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
                        setOnClickListener { showWidgetMenu(wp) }
                    }
                    addView(bar, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
                }
            }
            box.addView(wrap, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = (10 * d).toInt() })
        }

        // 2) Folders + Apps grid for this page
        val grid = GridLayout(activity).apply {
            columnCount = config.gridCols.coerceIn(4, 6)
        }
        val pageFolders = config.folders.filter { it.pageIndex == position }
        pageFolders.forEach { folder ->
            grid.addView(buildFolderCell(folder, palette.text), GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        val pageApps = pages[position].filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] }
        pageApps.forEachIndexed { idx, app ->
            grid.addView(buildAppCell(app, position, idx, palette.accent, palette.text), GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        box.addView(grid, LinearLayout.LayoutParams(-1, -2))
    }

    private fun buildFolderCell(folder: LauncherFolder, textColor: Int): View {
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val size = (config.iconSizeDp.coerceIn(36, 70) * d).toInt()
        val cell = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(4, (8 * d).toInt(), 4, (8 * d).toInt())
            setOnClickListener {
                FolderDialog.show(activity, folder, byPkg, allApps, config, onLaunch) { updated ->
                    val nextFolders = if (updated == null) config.folders.filterNot { it.id == folder.id }
                    else config.folders.map { if (it.id == folder.id) updated else it }
                    onSaveConfig(config.copy(folders = nextFolders))
                }
            }
        }
        val thumb = GridLayout(activity).apply {
            columnCount = 2; rowCount = 2
            val p = (6 * d).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                cornerRadius = size * 0.30f
                val c = ThemeEngine.parseColor(folder.colorHex, 0xFF1B2542.toInt())
                setColor((0xCC shl 24) or (c and 0xFFFFFF))
                setStroke((1 * d).toInt().coerceAtLeast(1), 0x44FFFFFF)
            }
        }
        val mini = (size - (18 * d).toInt()) / 2
        folder.packages.mapNotNull { byPkg[it] }.take(4).forEach { app ->
            val iv = ImageView(activity).apply {
                setImageDrawable(IconPackEngine.resolve(activity, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                IconShapeMask.apply(this, shape)
            }
            thumb.addView(iv, GridLayout.LayoutParams().apply { width = mini; height = mini; setMargins(2, 2, 2, 2) })
        }
        cell.addView(thumb, LinearLayout.LayoutParams(size, size))
        if (config.showLabels) {
            cell.addView(TextView(activity).apply {
                text = folder.name; textSize = config.labelSizeSp.toFloat(); maxLines = 1
                gravity = Gravity.CENTER; setTextColor(textColor)
                setShadowLayer(3f, 0f, 1f, Color.BLACK)
                setPadding(0, (4 * d).toInt(), 0, 0)
            })
        }
        return cell
    }

    private fun buildAppCell(app: AppEntry, pageIdx: Int, idx: Int, accent: Int, textColor: Int): View {
        val v = LayoutInflater.from(activity).inflate(R.layout.item_app, null, false)
        val d = activity.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val sizeDp = config.customIconSizes[app.pkg] ?: config.iconSizeDp
        val px = (sizeDp.coerceIn(34, 72) * d).toInt()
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
            val dot = config.badgeStyle == "DOT"
            badge.text = if (dot) "" else if (unread > 99) "99+" else unread.toString()
            badge.background = GradientDrawable().apply { cornerRadius = 24f; setColor(ThemeEngine.parseColor(config.badgeColorHex, accent)) }
        }
        v.setOnClickListener { if (editMode) showMoveMenu(app, pageIdx, idx) else onLaunch(app) }
        v.setOnLongClickListener { if (!config.workspaceLocked) onCustomizeApp(app, pageIdx); true }
        return v
    }

    private fun showMoveMenu(app: AppEntry, pageIdx: Int, idx: Int) {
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
            onSaveConfig(config.copy(pages = pList, homePkgs = pList.flatten().distinct()))
        }.show()
    }

    private fun showWidgetMenu(wp: WidgetPlacement) {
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
