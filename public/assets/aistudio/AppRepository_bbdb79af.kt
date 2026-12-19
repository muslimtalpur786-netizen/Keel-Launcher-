package dev.keel.launcher.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/** Loads launchable apps off the main thread. A bad app never breaks the whole list. */
class AppRepository(private val context: Context) {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun refresh(onDone: (List<AppEntry>) -> Unit) {
        io.execute {
            val list = try {
                load()
            } catch (e: Exception) {
                emptyList()
            }
            main.post { onDone(list) }
        }
    }

    private fun load(): List<AppEntry> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                try {
                    AppEntry(
                        label = info.loadLabel(pm).toString(),
                        pkg = ai.packageName,
                        component = ComponentName(ai.packageName, ai.name),
                        icon = info.loadIcon(pm),
                    )
                } catch (e: Exception) {
                    null
                }
            }
            .sortedBy { it.label.lowercase() }
    }
}
