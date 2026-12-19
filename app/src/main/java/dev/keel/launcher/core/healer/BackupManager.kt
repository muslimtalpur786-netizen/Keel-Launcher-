package dev.keel.launcher.core.healer

import org.json.JSONObject

data class RestoreResult(
    val ok: Boolean,
    val config: KeelConfig?,
    val message: String,
    val summary: String = "",
)

/** Strict versioned backup exporter & validator with restore preview summary. */
object BackupManager {
    const val SCHEMA_VERSION = 3

    fun export(config: KeelConfig, appVersion: String): String =
        JSONObject()
            .put("keelBackupVersion", SCHEMA_VERSION)
            .put("appVersion", appVersion)
            .put("exportedAt", System.currentTimeMillis())
            .put("config", JSONObject(config.toJson()))
            .toString(2)

    fun validateAndParse(raw: String?): RestoreResult {
        if (raw.isNullOrBlank()) {
            return RestoreResult(false, null, "Backup text is empty.")
        }
        return try {
            val root = JSONObject(raw)
            val cfgJson = if (root.has("config")) {
                val schema = root.optInt("keelBackupVersion", -1)
                if (schema !in 1..SCHEMA_VERSION) {
                    return RestoreResult(false, null, "Unsupported backup version: $schema")
                }
                root.optJSONObject("config")?.toString()
            } else {
                raw
            }
            val parsed = KeelConfig.fromJson(cfgJson)
                ?: return RestoreResult(false, null, "Invalid Keel layout data — existing layout kept safe.")
            val pageCount = parsed.effectivePages().size
            val summary = "Theme: ${dev.keel.launcher.core.settings.SettingsFormat.title(parsed.themeMode)} · Grid: ${parsed.gridCols}×${parsed.gridRows} · " +
                "$pageCount pages · ${parsed.folders.size} folders · ${parsed.dock.size} dock · " +
                "${parsed.customLabels.size} renamed · ${parsed.hiddenPkgs.size} hidden"
            RestoreResult(true, parsed, "Backup validated (${parsed.dock.size} dock, ${parsed.hiddenPkgs.size} hidden).", summary)
        } catch (_: Exception) {
            RestoreResult(false, null, "Backup JSON is corrupted — existing layout kept safe.")
        }
    }
}
