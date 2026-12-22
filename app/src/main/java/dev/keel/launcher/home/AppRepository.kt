package dev.keel.launcher.home

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import androidx.core.content.ContextCompat
import dev.keel.launcher.core.icons.IconPackEngine
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Loads launchable apps across personal & work profiles off the main thread,
 * guarded by generation IDs so stale loads never overwrite newer data.
 * Observes live package changes via LauncherApps.Callback (Fossify Launcher pattern),
 * with a safe BroadcastReceiver fallback only if LauncherApps is unavailable.
 */
class AppRepository(private val context: Context) {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val generation = AtomicInteger(0)
    private var launcherApps: LauncherApps? = null
    private var callback: LauncherApps.Callback? = null
    private var fallbackReceiver: BroadcastReceiver? = null
    private var observing = false
    private var changeListener: (() -> Unit)? = null

    private val debouncedReload = Runnable { changeListener?.invoke() }

    /** Public accessor for loaded apps - used by Compose repository wrapper. */
    fun currentApps(): List<AppEntry> {
        val la = try { context.getSystemService(LauncherApps::class.java) } catch (_: Throwable) { null }
        if (la != null) return loadFromLauncherApps()
        return loadFromPackageManager()
    }

    /** Starts observing multi-profile app installs, removals, updates, and suspensions. */
    fun startObserving(onChanged: () -> Unit) {
        if (observing) return
        observing = true
        changeListener = onChanged
        val la = try { context.getSystemService(LauncherApps::class.java) } catch (_: Throwable) { null }
        if (la != null) {
            launcherApps = la
            val cb = object : LauncherApps.Callback() {
                override fun onPackageRemoved(packageName: String?, user: UserHandle?) = notifyPkg(packageName)
                override fun onPackageAdded(packageName: String?, user: UserHandle?) = notifyPkg(packageName)
                override fun onPackageChanged(packageName: String?, user: UserHandle?) = notifyPkg(packageName)
                override fun onPackagesAvailable(packageNames: Array<out String?>?, user: UserHandle?, replacing: Boolean) = notifyPkgs(packageNames)
                override fun onPackagesUnavailable(packageNames: Array<out String?>?, user: UserHandle?, replacing: Boolean) = notifyPkgs(packageNames)
                override fun onPackagesSuspended(packageNames: Array<out String?>?, user: UserHandle?) = notifyPkgs(packageNames)
                override fun onPackagesUnsuspended(packageNames: Array<out String?>?, user: UserHandle?) = notifyPkgs(packageNames)
            }
            callback = cb
            try {
                la.registerCallback(cb, main)
            } catch (_: Throwable) {
                registerFallbackReceiver()
            }
        } else {
            registerFallbackReceiver()
        }
    }

    fun stopObserving() {
        if (!observing) return
        observing = false
        changeListener = null
        main.removeCallbacks(debouncedReload)
        callback?.let { cb ->
            try { launcherApps?.unregisterCallback(cb) } catch (_: Throwable) { }
        }
        callback = null
        launcherApps = null
        fallbackReceiver?.let { rx ->
            try { context.unregisterReceiver(rx) } catch (_: IllegalArgumentException) { }
        }
        fallbackReceiver = null
    }

    private fun registerFallbackReceiver() {
        if (fallbackReceiver != null) return
        val rx = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                intent?.data?.schemeSpecificPart?.let { IconPackEngine.invalidateApp(it) }
                scheduleReload()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        try {
            ContextCompat.registerReceiver(context, rx, filter, ContextCompat.RECEIVER_EXPORTED)
            fallbackReceiver = rx
        } catch (_: Throwable) { }
    }

    private fun notifyPkg(pkg: String?) {
        if (!pkg.isNullOrBlank()) IconPackEngine.invalidateApp(pkg)
        scheduleReload()
    }

    private fun notifyPkgs(pkgs: Array<out String?>?) {
        pkgs?.forEach { if (!it.isNullOrBlank()) IconPackEngine.invalidateApp(it) }
        scheduleReload()
    }

    private fun scheduleReload() {
        main.removeCallbacks(debouncedReload)
        main.postDelayed(debouncedReload, DEBOUNCE_MS)
    }

    fun refresh(onDone: (List<AppEntry>) -> Unit) {
        if (io.isShutdown) return
        val reqId = generation.incrementAndGet()
        io.execute {
            val list = try { load() } catch (_: Exception) { emptyList() }
            main.post {
                // Drop stale results superseded by a newer refresh.
                if (reqId == generation.get()) onDone(list)
            }
        }
    }

    fun close() {
        stopObserving()
        io.shutdownNow()
    }

    private fun load(): List<AppEntry> {
        val fromProfiles = loadFromLauncherApps()
        if (fromProfiles.isNotEmpty()) return fromProfiles
        return loadFromPackageManager()
    }

    private fun loadFromLauncherApps(): List<AppEntry> {
        val la = try { context.getSystemService(LauncherApps::class.java) } catch (_: Throwable) { null } ?: return emptyList()
        val um = try { context.getSystemService(UserManager::class.java) } catch (_: Throwable) { null } ?: return emptyList()
        val selfHandle = Process.myUserHandle()
        val pm = context.packageManager
        val density = context.resources.displayMetrics.densityDpi
        val profiles = try { um.userProfiles } catch (_: Exception) { return emptyList() }
        val result = ArrayList<AppEntry>()
        for (profile in profiles) {
            val isWork = profile != selfHandle
            val activities = try { la.getActivityList(null, profile) } catch (_: Exception) { emptyList() }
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

    private companion object {
        const val DEBOUNCE_MS = 180L
    }
}
