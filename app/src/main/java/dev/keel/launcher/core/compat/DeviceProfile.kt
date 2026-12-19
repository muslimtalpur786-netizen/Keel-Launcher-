package dev.keel.launcher.core.compat

import android.os.Build

/** Detects phone family and ROM version to select compatible Shizuku & Intent fixes. */
data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val sdk: Int,
    val release: String,
    val family: OemFamily,
    val romVersion: String?,
) {
    val xiaomiFamily: Boolean get() = family == OemFamily.HYPEROS || family == OemFamily.MIUI
    val needsNavWorkaround: Boolean
        get() = family in setOf(
            OemFamily.HYPEROS,
            OemFamily.MIUI,
            OemFamily.COLOROS,
            OemFamily.ORIGINOS,
            OemFamily.OXYGENOS,
            OemFamily.REALMEUI,
            OemFamily.MAGICOS,
            OemFamily.HARMONYOS,
        )

    fun romLabel(): String = "$family${romVersion?.let { " $it" } ?: ""}"

    fun summary(): String = buildString {
        appendLine("Device: $manufacturer $model")
        appendLine("Android $release (API $sdk)")
        appendLine("ROM: $family${romVersion?.let { " ($it)" } ?: ""}")
        append("Navigation limit: ${if (needsNavWorkaround) "OEM restricted — button mode recommended" else "Standard Android"}")
    }

    companion object {
        fun detect(): DeviceProfile {
            val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
            val hyperOs = sysProp("ro.mi.os.version.name")
            val miui = sysProp("ro.miui.ui.version.name")
            val oneUi = sysProp("ro.build.version.oneui")
            val colorOs = sysProp("ro.build.version.oplusrom")
            val originOs = sysProp("ro.vivo.os.version")
            val magicOs = sysProp("ro.build.version.magic")
            val emui = sysProp("ro.build.version.emui")

            val (family, version) = when {
                hyperOs != null -> OemFamily.HYPEROS to hyperOs
                miui != null || brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") ->
                    OemFamily.MIUI to miui
                oneUi != null || brand.contains("samsung") -> OemFamily.ONEUI to oneUi
                brand.contains("oneplus") -> OemFamily.OXYGENOS to colorOs
                brand.contains("realme") -> OemFamily.REALMEUI to colorOs
                colorOs != null || brand.contains("oppo") -> OemFamily.COLOROS to colorOs
                originOs != null || brand.contains("vivo") || brand.contains("iqoo") ->
                    OemFamily.ORIGINOS to originOs
                magicOs != null || brand.contains("honor") -> OemFamily.MAGICOS to magicOs
                emui != null || brand.contains("huawei") -> OemFamily.HARMONYOS to emui
                brand.contains("nothing") -> OemFamily.NOTHINGOS to null
                else -> OemFamily.AOSP to null
            }

            return DeviceProfile(
                manufacturer = Build.MANUFACTURER,
                model = Build.MODEL,
                sdk = Build.VERSION.SDK_INT,
                release = Build.VERSION.RELEASE,
                family = family,
                romVersion = version,
            )
        }

        private fun sysProp(key: String): String? = try {
            val cls = Class.forName("android.os.SystemProperties")
            (cls.getMethod("get", String::class.java).invoke(null, key) as? String)
                ?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }
}

enum class OemFamily {
    HYPEROS,
    MIUI,
    ONEUI,
    COLOROS,
    ORIGINOS,
    OXYGENOS,
    REALMEUI,
    MAGICOS,
    HARMONYOS,
    NOTHINGOS,
    AOSP,
}
