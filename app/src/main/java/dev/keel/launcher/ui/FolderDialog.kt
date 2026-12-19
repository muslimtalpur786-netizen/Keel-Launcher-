package dev.keel.launcher.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.home.AppEntry

/** Rich themed folder popup with grid layout, icon previews, add app, rename, recolor & delete. */
object FolderDialog {
    fun show(
        context: Context,
        folder: LauncherFolder,
        byPkg: Map<String, AppEntry>,
        allApps: List<AppEntry>,
        config: KeelConfig,
        onLaunch: (AppEntry) -> Unit,
        onUpdate: (LauncherFolder?) -> Unit,
    ) {
        val d = context.resources.displayMetrics.density
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * d).toInt()
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                cornerRadius = 26 * d
                val base = try { Color.parseColor(folder.colorHex) } catch (_: Exception) { 0xFF1B2542.toInt() }
                val alpha = when (folder.bgStyle) {
                    "AMOLED" -> 0xF5000000.toInt()
                    "SOLID" -> (0xFF shl 24) or (base and 0xFFFFFF)
                    else -> (0xEB shl 24) or (base and 0xFFFFFF)
                }
                setColor(alpha)
                setStroke((1 * d).toInt().coerceAtLeast(1), 0x44FFFFFF)
            }
        }

        val title = TextView(context).apply {
            text = folder.name
            textSize = 18f
            setTextColor(Color.WHITE)
            setPadding(4, 0, 4, (14 * d).toInt())
        }
        root.addView(title)

        val grid = GridLayout(context).apply { columnCount = folder.cols.coerceIn(2, 4) }
        val dialog = AlertDialog.Builder(context).setView(root).create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        folder.packages.mapNotNull { byPkg[it] }.forEach { app ->
            val cell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val p = (8 * d).toInt()
                setPadding(p, p, p, p)
                setOnClickListener {
                    dialog.dismiss()
                    onLaunch(app)
                }
                setOnLongClickListener {
                    AlertDialog.Builder(context)
                        .setTitle("Remove ${app.label} from ${folder.name}?")
                        .setPositiveButton("Remove") { _, _ ->
                            val nextPkgs = folder.packages - app.pkg
                            dialog.dismiss()
                            onUpdate(if (nextPkgs.isEmpty()) null else folder.copy(packages = nextPkgs))
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                    true
                }
            }
            val iv = ImageView(context).apply {
                val sz = (48 * d).toInt()
                layoutParams = ViewGroup.LayoutParams(sz, sz)
                val dr = IconPackEngine.resolve(context, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon)
                setImageDrawable(dr)
                IconShapeMask.apply(this, shape)
            }
            val tv = TextView(context).apply {
                text = config.customLabels[app.pkg] ?: app.label
                textSize = 11f
                setTextColor(0xFFE2E8F0.toInt())
                maxLines = 1
                gravity = Gravity.CENTER
                setPadding(0, (4 * d).toInt(), 0, 0)
            }
            cell.addView(iv)
            cell.addView(tv)
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        root.addView(grid)

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(0, (14 * d).toInt(), 0, 0)
        }
        fun addAction(label: String, color: Int, onClick: () -> Unit) {
            actions.addView(TextView(context).apply {
                text = label
                textSize = 12f
                setTextColor(color)
                setPadding((10 * d).toInt(), (8 * d).toInt(), (10 * d).toInt(), (8 * d).toInt())
                setOnClickListener { onClick() }
            })
        }
        addAction("+ App", 0xFFFFB84D.toInt()) {
            val avail = allApps.filter { it.pkg !in folder.packages }
            val names = avail.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()
            AlertDialog.Builder(context).setTitle("Add app to ${folder.name}").setItems(names) { _, i ->
                dialog.dismiss()
                onUpdate(folder.copy(packages = (folder.packages + avail[i].pkg).take(FolderStore.MAX_FOLDER_ITEMS)))
            }.setNegativeButton("Cancel", null).show()
        }
        addAction("Style", 0xFFE2E8F0.toInt()) {
            val names = arrayOf("Navy Glass", "Plum Glass", "Teal Glass", "Amber Glass", "AMOLED Black", "Slate Solid")
            AlertDialog.Builder(context).setTitle("Folder style").setItems(names) { _, i ->
                val bg = if (i == 4) "AMOLED" else if (i == 5) "SOLID" else "GLASS"
                dialog.dismiss()
                onUpdate(folder.copy(colorHex = FolderStore.PRESET_COLORS[i], bgStyle = bg))
            }.show()
        }
        addAction("Rename", 0xFFE2E8F0.toInt()) {
            val input = EditText(context).apply { setText(folder.name) }
            AlertDialog.Builder(context).setTitle("Rename folder").setView(input)
                .setPositiveButton("Save") { _, _ ->
                    dialog.dismiss()
                    val clean = input.text.toString().trim().take(24).ifEmpty { "Folder" }
                    onUpdate(folder.copy(name = clean))
                }.setNegativeButton("Cancel", null).show()
        }
        addAction("Delete", 0xFFF87171.toInt()) { dialog.dismiss(); onUpdate(null) }
        root.addView(actions)

        if (!config.reducedMotion) {
            root.scaleX = 0.86f; root.scaleY = 0.86f; root.alpha = 0f
            root.animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(config.animDurationMs.coerceIn(180, 320).toLong())
                .setInterpolator(dev.keel.launcher.core.anim.SpringPhysics.BOUNCY)
                .start()
        }
        dev.keel.launcher.core.anim.SpringPhysics.hapticClick(root, config.hapticEnabled)
        dialog.show()
    }
}
