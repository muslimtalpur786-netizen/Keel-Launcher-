package dev.keel.launcher.core.healer

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** User layout/settings. Parsing is strict: bad data returns null, never throws. */
data class KeelConfig(val dock: List<String> = emptyList()) {

    fun toJson(): String =
        JSONObject().put("v", VERSION).put("dock", JSONArray(dock)).toString()

    companion object {
        const val VERSION = 1
        const val MAX_DOCK = 5

        fun fromJson(raw: String?): KeelConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                if (obj.optInt("v", -1) != VERSION) return null
                val arr = obj.optJSONArray("dock") ?: return null
                val dock = (0 until arr.length())
                    .map { arr.optString(it) }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(MAX_DOCK)
                KeelConfig(dock)
            } catch (e: JSONException) {
                null
            }
        }
    }
}
