package dev.keel.launcher.home

import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.ui.IconShapeMask

/** Full-featured app icon adapter supporting icon packs, custom icons, monochrome/themed, sizing, per-app hidden labels & custom badges. */
class AppAdapter(
    private val onClick: (AppEntry, View?) -> Unit,
    private val onLongClick: (View, AppEntry) -> Unit,
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppEntry> = emptyList()
    private var cfg: KeelConfig = KeelConfig()
    private var accentColor: Int = 0xFFFFB84D.toInt()
    private var textColor: Int = 0xFFF1F5F9.toInt()

    fun applyConfig(next: KeelConfig, accent: Int, labelColor: Int) {
        val changed = next != cfg || accent != accentColor || labelColor != textColor
        cfg = next
        accentColor = accent
        textColor = labelColor
        if (changed && items.isNotEmpty()) notifyItemRangeChanged(0, items.size)
    }

    fun submit(list: List<AppEntry>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = items.size
            override fun getNewListSize(): Int = list.size
            override fun areItemsTheSame(o: Int, n: Int): Boolean =
                items[o].component == list[n].component && items[o].user == list[n].user
            override fun areContentsTheSame(o: Int, n: Int): Boolean =
                items[o].label == list[n].label && items[o].pkg == list[n].pkg && items[o].isWorkProfile == list[n].isWorkProfile
        })
        items = list
        diff.dispatchUpdatesTo(this)
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val iconFrame: FrameLayout = view.findViewById(R.id.iconFrame)
        val icon: ImageView = view.findViewById(R.id.icon)
        val badge: TextView = view.findViewById(R.id.badge)
        val label: TextView = view.findViewById(R.id.label)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        val ctx = holder.itemView.context
        val d = ctx.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == cfg.iconShape } ?: IconShape.SQUIRCLE

        val sizeDp = cfg.customIconSizes[app.pkg] ?: cfg.iconSizeDp
        val px = (sizeDp.coerceIn(24, 96) * d).toInt()
        holder.iconFrame.layoutParams = holder.iconFrame.layoutParams.apply {
            width = px + (6 * d).toInt()
            height = px + (6 * d).toInt()
        }
        holder.icon.layoutParams = (holder.icon.layoutParams as FrameLayout.LayoutParams).apply {
            width = px
            height = px
            gravity = Gravity.CENTER
        }

        val resolved = IconPackEngine.resolve(ctx, app.pkg, app.component.flattenToShortString(), cfg.iconPackPkg, app.icon)
        holder.icon.setImageDrawable(resolved)
        IconShapeMask.apply(holder.icon, shape)
        IconPackEngine.applyTreatment(holder.icon, cfg.monochromeIcons, cfg.themedIcons, accentColor)

        val hideThisLabel = !cfg.showLabels || app.pkg in cfg.hiddenLabelPkgs
        holder.label.visibility = if (hideThisLabel) View.GONE else View.VISIBLE
        holder.label.text = cfg.customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
        holder.label.setTextColor(textColor)
        holder.label.textSize = (cfg.labelSizeSp * (cfg.textScale / 100f)).coerceIn(9f, 18f)

        val unread = if (cfg.showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
        if (unread > 0) {
            holder.badge.visibility = View.VISIBLE
            val bSize = (cfg.badgeSizeDp.coerceIn(8, 24) * d).toInt()
            val dot = cfg.badgeStyle == "DOT"
            holder.badge.text = if (dot) "" else if (unread > 99) "99+" else unread.toString()
            holder.badge.minWidth = if (dot) (10 * d).toInt() else bSize
            holder.badge.layoutParams = (holder.badge.layoutParams as FrameLayout.LayoutParams).apply {
                height = if (dot) (10 * d).toInt() else bSize
                width = if (dot) (10 * d).toInt() else FrameLayout.LayoutParams.WRAP_CONTENT
                gravity = when (cfg.badgePosition) {
                    "TOP_LEFT" -> Gravity.TOP or Gravity.START
                    "BOTTOM_RIGHT" -> Gravity.BOTTOM or Gravity.END
                    else -> Gravity.TOP or Gravity.END
                }
            }
            val bgColor = ThemeEngine.parseColor(cfg.badgeColorHex, accentColor)
            holder.badge.background = GradientDrawable().apply {
                cornerRadius = bSize.toFloat()
                setColor(bgColor)
            }
        } else {
            holder.badge.visibility = View.GONE
        }

        holder.itemView.contentDescription = holder.label.text
        holder.itemView.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> SpringPhysics.pressScale(holder.icon, cfg.reducedMotion)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> SpringPhysics.releaseScale(holder.icon, cfg.reducedMotion)
            }
            false
        }
        holder.itemView.setOnClickListener {
            HapticEngine.tap(it, cfg.hapticEnabled)
            SpringPhysics.tapPop(holder.icon, cfg.reducedMotion) { onClick(app, holder.icon) }
        }
        holder.itemView.setOnLongClickListener {
            HapticEngine.longPress(it, cfg.hapticEnabled)
            onLongClick(it, app)
            true
        }
    }
}
