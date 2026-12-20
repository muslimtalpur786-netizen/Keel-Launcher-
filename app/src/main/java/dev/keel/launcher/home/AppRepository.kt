package dev.keel.launcher.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserManager
import java.util.concurrent.Executors

/** Loads real launchable apps (including work profiles) + install timestamps off the main thread. */
class AppRepository(private val context: Context) {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun refresh(onDone: (List<AppEntry>) -> Unit) {
        if (io.isShutdown) return
        io.execute {
            val list = try { load() } catch (_: Exception) { emptyList() }
            main.post { onDone(list) }
        }
    }

    fun close() {
        io.shutdownNow()
    }

    private fun load(): List<AppEntry> {
        val fromProfiles = loadFromLauncherApps()
        if (fromProfiles.isNotEmpty()) return fromProfiles
        return loadFromPackageManager()
    }

    private fun loadFromLauncherApps(): List<AppEntry> {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
        val userManager = context.getSystemService(UserManager::class.java) ?: return emptyList()
        val selfHandle = Process.myUserHandle()
        val pm = context.packageManager
        val density = context.resources.displayMetrics.densityDpi
        val profiles = try { userManager.userProfiles } catch (_: Exception) { return emptyList() }
        val result = ArrayList<AppEntry>()
        for (profile in profiles) {
            val isWork = profile != selfHandle
            val activities = try { launcherApps.getActivityList(null, profile) } catch (_: Exception) { emptyList() }
            for (info in activities) {
                val pkg = info.applicationInfo?.packageName ?: continue
                if (!isWork && pkg == context.packageName) continue
                try {
                    val label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    val installTime = if (!isWork) {
                        try { pm.getPackageInfo(pkg, 0).firstInstallTime } catch (_: Exception) { 0L }
                    } else info.firstInstallTime
                    val icon = try { info.getBadgedIcon(density) } catch (_: Exception) { pm.defaultActivityIcon }
                    result.add(AppEntry(label, pkg, info.componentName, icon, installTime, profile, isWork))
                } catch (_: Exception) { }
            }
        }
        return result.distinctBy { it.component to it.user }.sortedBy { it.label.lowercase() }
    }

    private fun loadFromPackageManager(): List<AppEntry> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                try {
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: ai.packageName
                    val installTime = try { pm.getPackageInfo(ai.packageName, 0).firstInstallTime } catch (_: Exception) { 0L }
                    AppEntry(label, ai.packageName, ComponentName(ai.packageName, ai.name), info.loadIcon(pm), installTime)
                } catch (_: Exception) { null }
            }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
    }
}
