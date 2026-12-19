package dev.keel.launcher.core.widgets

import org.json.JSONArray
import org.json.JSONObject

/** Persistent placement metadata for a real Android AppWidgetHost widget. */
data class WidgetPlacement(
    val appWidgetId: Int,
    val pageIndex: Int = 0,
    val heightDp: Int = 140,
    val label: String = "Widget",
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", appWidgetId)
        .put("page", pageIndex.coerceAtLeast(0))
        .put("heightDp", heightDp.coerceIn(72, 420))
        .put("label", label.take(32))

    companion object {
        fun fromJson(obj: JSONObject): WidgetPlacement? {
            val id = obj.optInt("id", -1)
            if (id < 0) return null
            return WidgetPlacement(
                appWidgetId = id,
                pageIndex = obj.optInt("page", 0).coerceAtLeast(0),
                heightDp = obj.optInt("heightDp", 140).coerceIn(72, 420),
                label = obj.optString("label", "Widget").take(32),
            )
        }

        fun toJsonArray(list: List<WidgetPlacement>): JSONArray =
            JSONArray().apply { list.forEach { put(it.toJson()) } }

        fun fromJsonArray(arr: JSONArray?): List<WidgetPlacement> {
            if (arr == null) return emptyList()
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::fromJson) }
        }
    }
}
