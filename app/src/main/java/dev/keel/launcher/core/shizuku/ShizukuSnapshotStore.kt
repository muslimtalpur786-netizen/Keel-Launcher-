package dev.keel.launcher.core.shizuku

import android.content.Context

/**
 * Persists user-initiated Shizuku tweak snapshots so rollbacks remain honest and transparent.
 * Never claims a setting is reversible unless its apply action was recorded or has a known default.
 */
object ShizukuSnapshotStore {
    private const val PREFS = "keel_shizuku_snapshots"
    private const val KEY_APPLIED = "applied_ids"

    fun recordApplied(ctx: Context, id: ShizukuCommandId, note: String = "") {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_APPLIED, emptySet()).orEmpty().toMutableSet()
        set.add(id.name)
        prefs.edit()
            .putStringSet(KEY_APPLIED, set)
            .putLong("ts_${id.name}", System.currentTimeMillis())
            .putString("note_${id.name}", note.take(160))
            .apply()
    }

    fun clearApplied(ctx: Context, id: ShizukuCommandId) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = prefs.getStringSet(KEY_APPLIED, emptySet()).orEmpty().toMutableSet()
        set.remove(id.name)
        prefs.edit()
            .putStringSet(KEY_APPLIED, set)
            .remove("ts_${id.name}")
            .remove("note_${id.name}")
            .apply()
    }

    fun appliedIds(ctx: Context): List<ShizukuCommandId> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_APPLIED, emptySet())
            .orEmpty()
        return raw.mapNotNull { name ->
            ShizukuCommandId.entries.firstOrNull { it.name == name }
        }.sortedBy { it.name }
    }

    fun hasSnapshot(ctx: Context, id: ShizukuCommandId): Boolean =
        id in appliedIds(ctx)
}
