package dev.keel.launcher.repository

import android.content.Context
import javax.inject.Inject
import dev.keel.launcher.home.AppEntry as LegacyAppEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Repository for app data - loads installed apps, manages home pages, dock, folders.
 * Wraps the existing AppRepository with Compose-compatible Flow APIs.
 */
class AppRepository @Inject constructor(private val context: Context) {

    private val legacy = dev.keel.launcher.home.AppRepository(context)

    /** Starts observing app changes and returns a Flow of app lists. */
    fun observeApps(): Flow<List<AppEntry>> = callbackFlow {
        legacy.startObserving {
            val apps = legacy.currentApps().map { toAppEntry(it) }
            launch { trySend(apps) }
        }
    }

    /** Get all apps once (suspend). */
    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        legacy.currentApps().map { toAppEntry(it) }
    }

    /** Get apps for home screen (filtered by hidden packages). */
    fun getHomeApps(hiddenPkgs: Set<String>, allApps: List<AppEntry>): List<AppEntry> =
        allApps.filter { it.packageName !in hiddenPkgs }

    /** Get dock apps. */
    fun getDockApps(dockPkgs: List<String>, allApps: List<AppEntry>): List<AppEntry> =
        dockPkgs.mapNotNull { pkg -> allApps.find { it.packageName == pkg } }

    private fun toAppEntry(legacy: LegacyAppEntry): AppEntry =
        AppEntry(
            packageName = legacy.pkg,
            label = legacy.label,
            componentName = legacy.component.flattenToShortString(),
            icon = legacy.icon,
            installTime = legacy.installTime,
            isWorkProfile = legacy.isWorkProfile
        )

    data class AppEntry(
        val packageName: String,
        val label: String,
        val componentName: String,
        val icon: android.graphics.drawable.Drawable,
        val installTime: Long = 0,
        val isWorkProfile: Boolean = false
    )
}
