package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import dev.keel.launcher.R
import dev.keel.launcher.core.anim.SpringPhysics
import dev.keel.launcher.core.haptics.HapticEngine
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shortcuts.AppShortcutEngine
import dev.keel.launcher.core.theme.ThemeEngine

/**
 * Compact floating Liquid Glass quick-action bubble positioned right above or below an app icon.
 * Appears when a user long-presses and lifts without dragging — replaces the giant blocking dialog.
 */
object QuickActionBubble {
    private var active: PopupWindow? = null

    fun dismiss() {
        try {
            active?.dismiss()
        } catch (_: Throwable) { }
        active = null
    }

    fun show(
        activity: Activity,
        anchor: View,
        app: AppEntry,
        config: KeelConfig,
        pageIndex: Int,
        fromDock: Boolean,
        onPickCustomIcon: (String) -> Unit,
        onOpenFullCustomize: (AppEntry, Int) -> Unit,
        onSave: (KeelConfig) -> Unit,
    ) {
        dismiss()
        val d = activity.resources.displayMetrics.density
        val palette = ThemeEngine.resolve(activity, config)
        val inDock = app.pkg in config.dock
        val inHome = config.effectivePages().any { app.pkg in it }

        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val padV = (8 * d).toInt()
            val padH = (6 * d).toInt()
            setPadding(padH, padV, padH, padV)
            background = ThemeEngine.glassSurface(
                ctx = activity,
                palette = palette,
                radiusDp = 22f,
                fillAlpha = if (palette.isGlass) 0xD4 else 0xF0,
                strokeColor = palette.specularRim,
            )
            elevation = 14f * d
            minimumWidth = (204 * d).toInt()
        }

        val header = TextView(activity).apply {
            text = config.customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
            textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.text)
            setPadding((14 * d).toInt(), (4 * d).toInt(), (14 * d).toInt(), (6 * d).toInt())
        }
        card.addView(header)
        card.addView(View(activity).apply {
            setBackgroundColor(ThemeEngine.withAlpha(Color.WHITE, 0x1A))
        }, LinearLayout.LayoutParams(-1, 1).apply {
            marginStart = (10 * d).toInt(); marginEnd = (10 * d).toInt(); bottomMargin = (4 * d).toInt()
        })

        val popup = PopupWindow(card, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
            isOutsideTouchable = true
            elevation = 16f * d
            setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        }
        active = popup

        fun addRow(iconRes: Int, label: String, tint: Int = palette.text, onClick: () -> Unit) {
            val row = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((14 * d).toInt(), (9 * d).toInt(), (14 * d).toInt(), (9 * d).toInt())
                setOnClickListener {
                    HapticEngine.tap(this, config.hapticEnabled)
                    popup.dismiss()
                    onClick()
                }
            }
            row.addView(ImageView(activity).apply {
                setImageResource(iconRes)
                setColorFilter(tint)
            }, LinearLayout.LayoutParams((17 * d).toInt(), (17 * d).toInt()).apply { marginEnd = (12 * d).toInt() })
            row.addView(TextView(activity).apply {
                text = label
                textSize = 13.5f
                setTextColor(tint)
            })
            card.addView(row, LinearLayout.LayoutParams(-1, -2))
        }

        // Real Android app shortcuts (when Keel holds shortcut host permission as default launcher).
        val shortcuts = AppShortcutEngine.loadForPackage(
            activity, app.pkg, app.user ?: android.os.Process.myUserHandle(), maxCount = 4,
        )
        if (shortcuts.isNotEmpty()) {
            shortcuts.forEach { sc ->
                val row = LinearLayout(activity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding((14 * d).toInt(), (8 * d).toInt(), (14 * d).toInt(), (8 * d).toInt())
                    setOnClickListener {
                        HapticEngine.tap(this, config.hapticEnabled)
                        popup.dismiss()
                        if (!AppShortcutEngine.launch(activity, sc, anchor)) {
                            Toast.makeText(activity, "Shortcut unavailable", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                row.addView(ImageView(activity).apply {
                    if (sc.icon != null) setImageDrawable(sc.icon) else setImageResource(R.drawable.ic_sparkle)
                }, LinearLayout.LayoutParams((19 * d).toInt(), (19 * d).toInt()).apply { marginEnd = (12 * d).toInt() })
                row.addView(TextView(activity).apply {
                    text = sc.label; textSize = 13f; maxLines = 1; setTextColor(palette.text)
                })
                card.addView(row, LinearLayout.LayoutParams(-1, -2))
            }
            card.addView(View(activity).apply {
                setBackgroundColor(ThemeEngine.withAlpha(Color.WHITE, 0x1A))
            }, LinearLayout.LayoutParams(-1, 1).apply {
                marginStart = (10 * d).toInt(); marginEnd = (10 * d).toInt(); topMargin = (4 * d).toInt(); bottomMargin = (4 * d).toInt()
            })
        }

        val isFav = app.pkg in config.favoritePkgs
        addRow(R.drawable.ic_sparkle, if (isFav) "Remove from favorites" else "Add to favorites") {
            val nextFavs = if (isFav) config.favoritePkgs - app.pkg else (config.favoritePkgs + app.pkg).distinct()
            onSave(config.copy(favoritePkgs = nextFavs))
        }
        addRow(R.drawable.ic_info, "App info") {
            try {
                if (app.isWorkProfile && app.user != null) {
                    activity.getSystemService(android.content.pm.LauncherApps::class.java)
                        ?.startAppDetailsActivity(app.component, app.user, null, null)
                } else {
                    activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${app.pkg}")))
                }
            } catch (_: Exception) {
                Toast.makeText(activity, "App info unavailable", Toast.LENGTH_SHORT).show()
            }
        }
        addRow(R.drawable.ic_tune, "Edit / Rename") { onOpenFullCustomize(app, pageIndex) }
        addRow(R.drawable.ic_palette, "Custom icon") { onPickCustomIcon(app.pkg) }
        addRow(R.drawable.ic_home, if (inDock) "Unpin from dock" else "Pin to dock") {
            val nextDock = if (inDock) config.dock - app.pkg else (config.dock + app.pkg).takeLast(config.dockCols)
            onSave(config.copy(dock = nextDock))
        }
        if (inHome && !fromDock) {
            addRow(R.drawable.ic_close, "Remove from home") {
                val pages = config.effectivePages().map { it.filterNot { p -> p == app.pkg } }
                onSave(config.copy(pages = pages, homePkgs = pages.flatten().distinct()))
            }
        }
        addRow(R.drawable.ic_shield, "Hide from drawer") {
            onSave(config.copy(
                hiddenPkgs = (config.hiddenPkgs + app.pkg).distinct(),
                dock = config.dock - app.pkg,
                homePkgs = config.homePkgs - app.pkg,
                pages = config.pages.map { it - app.pkg },
            ))
        }
        addRow(R.drawable.ic_close, "Uninstall", tint = 0xFFF87171.toInt()) {
            try {
                activity.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}")))
            } catch (_: Exception) {
                Toast.makeText(activity, "Uninstall unavailable", Toast.LENGTH_SHORT).show()
            }
        }

        card.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        val screenH = activity.resources.displayMetrics.heightPixels
        val screenW = activity.resources.displayMetrics.widthPixels
        val popW = maxOf(card.measuredWidth, (204 * d).toInt())
        val popH = card.measuredHeight
        val showAbove = loc[1] > popH + (48 * d).toInt() || loc[1] + anchor.height + popH > screenH - (32 * d).toInt()
        val x = (loc[0] + anchor.width / 2 - popW / 2).coerceIn((12 * d).toInt(), (screenW - popW - (12 * d).toInt()).coerceAtLeast(12))
        val y = if (showAbove) (loc[1] - popH - (8 * d).toInt()).coerceAtLeast((24 * d).toInt())
        else (loc[1] + anchor.height + (8 * d).toInt()).coerceAtMost(screenH - popH - (20 * d).toInt())

        if (!config.reducedMotion) {
            card.alpha = 0f
            card.scaleX = 0.88f
            card.scaleY = 0.88f
            card.pivotY = if (showAbove) popH.toFloat() else 0f
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190).setInterpolator(SpringPhysics.BOUNCY).start()
        }
        popup.showAtLocation(activity.window.decorView, Gravity.NO_GRAVITY, x, y)
    }
}
