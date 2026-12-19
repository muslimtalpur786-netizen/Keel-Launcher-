package dev.keel.launcher.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/** Loads real launchable apps + install timestamps off the main thread. */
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
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                try {
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: ai.packageName
                    val installTime = try {
                        pm.getPackageInfo(ai.packageName, 0).firstInstallTime
                    } catch (_: Exception) { 0L }
                    AppEntry(
                        label = label,
                        pkg = ai.packageName,
                        component = ComponentName(ai.packageName, ai.name),
                        icon = info.loadIcon(pm),
                        installTime = installTime,
                    )
                } catch (_: Exception) { null }
            }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
    }
}
