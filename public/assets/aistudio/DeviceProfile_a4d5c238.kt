package dev.keel.launcher.core.compat

import android.os.Build

/** What phone are we on? Drives which gesture/compat mode Keel will use (v0.2+). */
data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val sdk: Int,
    val release: String,
    val xiaomiFamily: Boolean,
    val hyperOs: String?,
    val miui: String?,
) {
    /** Xiaomi locks full-screen gestures to its own launcher. */
    val needsNavWorkaround: Boolean get() = xiaomiFamily

    fun summary(): String = buildString {
        append("Device: $manufacturer $model\n")
        append("Android $release (API $sdk)\n")
        if (hyperOs != null) append("HyperOS: $hyperOs\n")
        else if (miui != null) append("MIUI: $miui\n")
        append("Gesture workaround needed: ${if (needsNavWorkaround) "yes (coming in v0.2)" else "no"}")
    }

    companion object {
        fun detect(): DeviceProfile {
            val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
            val xiaomi = listOf("xiaomi", "redmi", "poco").any { brand.contains(it) }
            return DeviceProfile(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                sdk = Build.VERSION.SDK_INT,
                release = Build.VERSION.RELEASE,
                xiaomiFamily = xiaomi,
                hyperOs = sysProp("ro.mi.os.version.name"),
                miui = sysProp("ro.miui.ui.version.name"),
            )
        }

        private fun sysProp(key: String): String? = try {
            val cls = Class.forName("android.os.SystemProperties")
            (cls.getMethod("get", String::class.java).invoke(null, key) as? String)
                ?.takeIf { it.isNotBlank() }
        } catch (e: Throwable) {
            null
        }
    }
}
