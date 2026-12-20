package dev.keel.launcher.core.icons

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.LruCache
import android.widget.ImageView
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileOutputStream

data class IconPackInfo(val pkg: String, val label: String)

/** Real icon pack discovery (ADW/Nova/Go), appfilter parser, custom image importer, cache & monochrome filter. */
object IconPackEngine {
    private val cache = LruCache<String, Drawable>(256)
    private var loadedPackPkg: String = ""

    fun invalidateApp(pkg: String) {
        cache.remove("custom:$pkg")
        cache.snapshot().keys.filter { it.startsWith("pack:") && it.contains(":$pkg/") }.forEach { cache.remove(it) }
    }
    private var componentMap: Map<String, String> = emptyMap()
    private var packRes: android.content.res.Resources? = null

    private val PACK_INTENTS = listOf(
        "org.adw.launcher.THEMES",
        "com.novalauncher.THEME",
        "com.gau.go.launcherex.theme",
    )

    fun discoverPacks(ctx: Context): List<IconPackInfo> {
        val pm = ctx.packageManager
        val found = LinkedHashMap<String, String>()
        for (action in PACK_INTENTS) {
            try {
                pm.queryIntentActivities(Intent(action), 0).forEach { info ->
                    val pkg = info.activityInfo?.packageName ?: return@forEach
                    if (pkg != ctx.packageName && !found.containsKey(pkg)) {
                        found[pkg] = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                    }
                }
            } catch (_: Exception) { }
        }
        return found.entries.map { IconPackInfo(it.key, it.value) }.sortedBy { it.label.lowercase() }
    }

    fun clearCache() {
        cache.evictAll()
        loadedPackPkg = ""
        componentMap = emptyMap()
        packRes = null
    }

    fun importCustomIcon(ctx: Context, pkg: String, uri: Uri): Boolean {
        return try {
            val dir = File(ctx.filesDir, "custom_icons").apply { mkdirs() }
            val input = ctx.contentResolver.openInputStream(uri) ?: return false
            val bmp = BitmapFactory.decodeStream(input)
            input.close()
            if (bmp == null) return false
            val scaled = Bitmap.createScaledBitmap(bmp, 192, 192, true)
            FileOutputStream(File(dir, "${safeFileName(pkg)}.png")).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            cache.remove("custom:$pkg")
            true
        } catch (_: Exception) {
            false
        }
    }

    fun removeCustomIcon(ctx: Context, pkg: String) {
        File(ctx.filesDir, "custom_icons/${safeFileName(pkg)}.png").delete()
        cache.remove("custom:$pkg")
    }

    fun resolve(ctx: Context, pkg: String, componentFlat: String, packPkg: String, fallback: Drawable): Drawable {
        val customFile = File(ctx.filesDir, "custom_icons/${safeFileName(pkg)}.png")
        if (customFile.exists()) {
            cache.get("custom:$pkg")?.let { return it }
            BitmapFactory.decodeFile(customFile.absolutePath)?.let { bmp ->
                val d = BitmapDrawable(ctx.resources, bmp)
                cache.put("custom:$pkg", d)
                return d
            }
        }
        if (packPkg.isNotBlank()) {
            ensurePackLoaded(ctx.packageManager, packPkg)
            val key = "pack:$packPkg:$componentFlat"
            cache.get(key)?.let { return it }
            val drawableName = componentMap[componentFlat]
            val res = packRes
            if (drawableName != null && res != null) {
                val id = res.getIdentifier(drawableName, "drawable", packPkg)
                if (id != 0) {
                    try {
                        val d = res.getDrawable(id, null)
                        if (d != null) {
                            cache.put(key, d)
                            return d
                        }
                    } catch (_: Exception) { }
                }
            }
        }
        return fallback
    }

    fun applyTreatment(view: ImageView, monochrome: Boolean, themed: Boolean, accentColor: Int) {
        when {
            monochrome -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                view.colorFilter = ColorMatrixColorFilter(cm)
            }
            themed -> {
                val r = ((accentColor shr 16) and 0xFF) / 255f
                val g = ((accentColor shr 8) and 0xFF) / 255f
                val b = (accentColor and 0xFF) / 255f
                val cm = ColorMatrix(floatArrayOf(
                    0.33f * r + 0.35f, 0.33f * r, 0.33f * r, 0f, 0f,
                    0.33f * g, 0.33f * g + 0.35f, 0.33f * g, 0f, 0f,
                    0.33f * b, 0.33f * b, 0.33f * b + 0.35f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ))
                view.colorFilter = ColorMatrixColorFilter(cm)
            }
            else -> view.clearColorFilter()
        }
    }

    private fun ensurePackLoaded(pm: PackageManager, packPkg: String) {
        if (loadedPackPkg == packPkg) return
        loadedPackPkg = packPkg
        componentMap = emptyMap()
        packRes = try { pm.getResourcesForApplication(packPkg) } catch (_: Exception) { return }
        val res = packRes ?: return
        val xmlId = res.getIdentifier("appfilter", "xml", packPkg)
        if (xmlId == 0) return
        val map = HashMap<String, String>()
        try {
            val parser = res.getXml(xmlId)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component") ?: ""
                    val draw = parser.getAttributeValue(null, "drawable") ?: ""
                    val inner = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                    if (inner.isNotBlank() && draw.isNotBlank()) {
                        map[inner] = draw
                        val parts = inner.split("/")
                        if (parts.size == 2 && parts[1].startsWith("${parts[0]}.")) {
                            map["${parts[0]}/${parts[1].removePrefix(parts[0])}"] = draw
                        }
                    }
                }
                event = parser.next()
            }
            componentMap = map
        } catch (_: Exception) { }
    }

    private fun safeFileName(pkg: String): String = pkg.replace(Regex("[^A-Za-z0-9._-]"), "_")
}
