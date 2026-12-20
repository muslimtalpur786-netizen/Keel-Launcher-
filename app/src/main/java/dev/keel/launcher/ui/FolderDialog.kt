package dev.keel.launcher.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.folders.FolderStore
import dev.keel.launcher.core.folders.LauncherFolder
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.icons.IconPackEngine
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.core.theme.ThemeEngine
import dev.keel.launcher.home.AppBadgeHelper
import dev.keel.launcher.home.AppEntry

/** Liquid Glass themed folder popup with optical specular border, blurred window backdrop & spring expand. */
object FolderDialog {
    fun show(
        context: Context,
        folder: LauncherFolder,
        byPkg: Map<String, AppEntry>,
        allApps: List<AppEntry>,
        config: KeelConfig,
        onLaunch: (AppEntry, View?) -> Unit,
        onUpdate: (LauncherFolder?) -> Unit,
        onMoveToHome: ((String, LauncherFolder?) -> Unit)? = null,
    ) {
        val d = context.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(context, config)
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        val baseColor = ThemeEngine.parseColor(folder.colorHex, 0xFF1B2542.toInt())
        val fillAlpha = when (folder.bgStyle) {
            "AMOLED" -> 0xE8
            "SOLID" -> 0xF5
            else -> if (palette.isGlass) 0xA8 else 0xD8
        }
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (18 * d).toInt()
            setPadding(pad, pad, pad, pad)
            background = ThemeEngine.glassSurface(
                ctx = context,
                palette = palette,
                radiusDp = 28f,
                tintRgb = if (folder.bgStyle == "AMOLED") 0x000000 else baseColor and 0xFFFFFF,
                fillAlpha = fillAlpha,
                strokeColor = palette.specularRim,
            )
            elevation = 16f * d
        }

        val title = TextView(context).apply {
            text = folder.name
            textSize = 18f
            setTextColor(palette.text)
            setPadding(4, 0, 4, (14 * d).toInt())
        }
        root.addView(title)

        val grid = GridLayout(context).apply { columnCount = folder.cols.coerceIn(2, 4) }
        val dialog = AlertDialog.Builder(context).setView(root).create()
        dialog.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !config.reducedMotion) {
                try {
                    addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    attributes = attributes.apply { blurBehindRadius = config.blurAmount.coerceIn(12, 32) }
                } catch (_: Exception) { }
            }
        }

        var closing = false
        fun dismissSmooth(after: (() -> Unit)? = null) {
            if (closing) return
            closing = true
            if (config.reducedMotion) {
                dialog.dismiss(); after?.invoke(); return
            }
            root.animate().cancel()
            root.animate().scaleX(0.88f).scaleY(0.88f).alpha(0f)
                .setDuration(140L).setInterpolator(SpringPhysics.DISMISS)
                .withEndAction { dialog.dismiss(); after?.invoke() }.start()
        }
        dialog.setOnKeyListener { _, keyCode, ev ->
            if (keyCode == KeyEvent.KEYCODE_BACK && ev.action == KeyEvent.ACTION_UP) { dismissSmooth(); true } else false
        }

        folder.packages.mapNotNull { byPkg[it] }.forEach { app ->
            val sz = (config.iconSizeDp.coerceIn(24, 96) * d).toInt()
            val iv = ImageView(context).apply {
                setImageDrawable(IconPackEngine.resolve(context, app.pkg, app.component.flattenToShortString(), config.iconPackPkg, app.icon))
                IconShapeMask.apply(this, shape)
                IconPackEngine.applyTreatment(this, config.monochromeIcons, config.themedIcons, palette.accent)
            }
            val iconBox = FrameLayout(context).apply {
                addView(iv, FrameLayout.LayoutParams(sz, sz, Gravity.CENTER))
                val unread = if (config.showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
                if (unread > 0) {
                    val b = TextView(context).also { addView(it, FrameLayout.LayoutParams(-2, -2)) }
                    AppBadgeHelper.apply(context, b, unread, config, palette.accent)
                }
            }
            val cell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                val p = (8 * d).toInt()
                setPadding(p, p, p, p)
                setOnTouchListener { _, ev ->
                    when (ev.actionMasked) {
                        MotionEvent.ACTION_DOWN -> SpringPhysics.pressScale(iv, config.reducedMotion)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> SpringPhysics.releaseScale(iv, config.reducedMotion)
                    }
                    false
                }
                setOnClickListener {
                    HapticEngine.tap(this, config.hapticEnabled)
                    SpringPhysics.tapPop(iv, config.reducedMotion) {
                        onLaunch(app, iv)
                        dismissSmooth()
                    }
                }
                setOnLongClickListener {
                    HapticEngine.longPress(this, config.hapticEnabled)
                    val opts = if (onMoveToHome != null) arrayOf("Move to home screen", "Remove from folder") else arrayOf("Remove from folder")
                    AlertDialog.Builder(context).setTitle(app.label).setItems(opts) { _, idx ->
                        val nextPkgs = folder.packages - app.pkg
                        val nextFolder = if (nextPkgs.isEmpty()) null else folder.copy(packages = nextPkgs)
                        if (onMoveToHome != null && idx == 0) dismissSmooth { onMoveToHome(app.pkg, nextFolder) }
                        else dismissSmooth { onUpdate(nextFolder) }
                    }.setNegativeButton("Cancel", null).show()
                    true
                }
            }
            val tv = TextView(context).apply {
                text = config.customLabels[app.pkg] ?: app.label
                textSize = 11f
                setTextColor(palette.textDim)
                maxLines = 1
                gravity = Gravity.CENTER
                setPadding(0, (4 * d).toInt(), 0, 0)
            }
            cell.addView(iconBox, LinearLayout.LayoutParams(sz + (6 * d).toInt(), sz + (6 * d).toInt()))
            cell.addView(tv)
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        val maxScrollH = (context.resources.displayMetrics.heightPixels * 0.52f).toInt().coerceAtLeast((220 * d).toInt())
        root.addView(ScrollView(context).apply { addView(grid) }, LinearLayout.LayoutParams(-1, -2).apply { if (folder.packages.size > 12) height = maxScrollH })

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
                setOnClickListener {
                    HapticEngine.tabSwitch(this, config.hapticEnabled)
                    onClick()
                }
            })
        }
        addAction("+ App", palette.accent) {
            val avail = allApps.filter { it.pkg !in folder.packages }
            if (avail.isEmpty()) { Toast.makeText(context, "All apps are already in this folder", Toast.LENGTH_SHORT).show(); return@addAction }
            val names = avail.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()
            AlertDialog.Builder(context).setTitle("Add app to ${folder.name}").setItems(names) { _, i ->
                dialog.dismiss()
                onUpdate(folder.copy(packages = (folder.packages + avail[i].pkg).take(FolderStore.MAX_FOLDER_ITEMS)))
            }.setNegativeButton("Cancel", null).show()
        }
        addAction("Style", palette.text) {
            val names = arrayOf("Navy Glass", "Plum Glass", "Teal Glass", "Amber Glass", "AMOLED Black", "Slate Solid")
            AlertDialog.Builder(context).setTitle("Folder style").setItems(names) { _, i ->
                val bg = if (i == 4) "AMOLED" else if (i == 5) "SOLID" else "GLASS"
                dialog.dismiss()
                onUpdate(folder.copy(colorHex = FolderStore.PRESET_COLORS[i], bgStyle = bg))
            }.show()
        }
        addAction("Rename", palette.text) {
            val input = EditText(context).apply { setText(folder.name) }
            AlertDialog.Builder(context).setTitle("Rename folder").setView(input)
                .setPositiveButton("Save") { _, _ ->
                    dialog.dismiss()
                    onUpdate(folder.copy(name = input.text.toString().trim().take(24).ifEmpty { "Folder" }))
                }.setNegativeButton("Cancel", null).show()
        }
        addAction("Delete", 0xFFF87171.toInt()) { dialog.dismiss(); onUpdate(null) }
        root.addView(actions)

        if (!config.reducedMotion) {
            root.scaleX = 0.86f; root.scaleY = 0.86f; root.alpha = 0f
            root.animate().scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(config.animDurationMs.coerceIn(150, 280).toLong())
                .setInterpolator(SpringPhysics.BOUNCY)
                .start()
        }
        HapticEngine.tabSwitch(root, config.hapticEnabled)
        dialog.show()
    }
}
