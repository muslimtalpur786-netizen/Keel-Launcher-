package dev.keel.launcher.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.ui.IconShapeMask

class AppAdapter(
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (View, AppEntry) -> Unit,
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppEntry> = emptyList()
    private var iconShape: IconShape = IconShape.SQUIRCLE
    private var showLabels: Boolean = true
    private var showBadges: Boolean = true
    private var customLabels: Map<String, String> = emptyMap()

    fun updateStyle(
        shape: IconShape,
        labels: Boolean,
        badges: Boolean,
        renames: Map<String, String>,
    ) {
        val changed = shape != iconShape || labels != showLabels || badges != showBadges || renames != customLabels
        iconShape = shape
        showLabels = labels
        showBadges = badges
        customLabels = renames
        if (changed && items.isNotEmpty()) notifyItemRangeChanged(0, items.size)
    }

    fun submit(list: List<AppEntry>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = items.size
            override fun getNewListSize(): Int = list.size
            override fun areItemsTheSame(o: Int, n: Int): Boolean =
                items[o].component == list[n].component
            override fun areContentsTheSame(o: Int, n: Int): Boolean =
                items[o].label == list[n].label && items[o].pkg == list[n].pkg
        })
        items = list
        diff.dispatchUpdatesTo(this)
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.icon)
        val badge: TextView = view.findViewById(R.id.badge)
        val label: TextView = view.findViewById(R.id.label)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        holder.icon.setImageDrawable(app.icon)
        IconShapeMask.apply(holder.icon, iconShape)
        holder.label.visibility = if (showLabels) View.VISIBLE else View.GONE
        holder.label.text = customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
        val unread = if (showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
        holder.badge.visibility = if (unread > 0) View.VISIBLE else View.GONE
        holder.badge.text = if (unread > 9) "9+" else unread.toString()
        holder.itemView.setOnClickListener { onClick(app) }
        holder.itemView.setOnLongClickListener {
            onLongClick(it, app)
            true
        }
    }
}
