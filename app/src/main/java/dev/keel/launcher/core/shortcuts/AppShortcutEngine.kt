package dev.keel.launcher.core.shortcuts

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.view.View

data class AppShortcutItem(
    val id: String,
    val pkg: String,
    val label: String,
    val icon: Drawable?,
    val user: UserHandle,
    val rank: Int,
)

/**
 * Standard Android LauncherApps shortcut loader (dynamic, manifest, and pinned shortcuts).
 * Returns an empty list safely when Keel is not the default launcher or permission is revoked.
 */
object AppShortcutEngine {
    fun loadForPackage(
        ctx: Context,
        pkg: String,
        user: UserHandle = Process.myUserHandle(),
        maxCount: Int = 4,
    ): List<AppShortcutItem> {
        if (pkg.isBlank() || maxCount <= 0) return emptyList()
        val launcherApps = ctx.getSystemService(LauncherApps::class.java) ?: return emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        return try {
            val query = LauncherApps.ShortcutQuery()
                .setPackage(pkg)
                .setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            val density = ctx.resources.displayMetrics.densityDpi
            launcherApps.getShortcuts(query, user)
                .orEmpty()
                .filter { it.isEnabled }
                .sortedWith(compareBy<ShortcutInfo> { !it.isDynamic }.thenBy { it.rank })
                .take(maxCount)
                .map { info ->
                    val label = (info.shortLabel ?: info.longLabel ?: info.id).toString().trim()
                    val icon = try {
                        launcherApps.getShortcutIconDrawable(info, density)
                    } catch (_: Throwable) {
                        null
                    }
                    AppShortcutItem(
                        id = info.id,
                        pkg = info.`package`,
                        label = label.ifEmpty { info.id },
                        icon = icon,
                        user = info.userHandle,
                        rank = info.rank,
                    )
                }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun launch(ctx: Context, item: AppShortcutItem, source: View? = null): Boolean {
        val launcherApps = ctx.getSystemService(LauncherApps::class.java) ?: return false
        return try {
            val bounds = source?.let {
                val loc = IntArray(2)
                it.getLocationOnScreen(loc)
                Rect(loc[0], loc[1], loc[0] + it.width, loc[1] + it.height)
            }
            launcherApps.startShortcut(item.pkg, item.id, bounds, null, item.user)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
