package dev.keel.launcher.core.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsFormatTest {
    @Test fun formatsRawEnumsToHumanTitleCase() {
        assertEquals("Top right", SettingsFormat.title("TOP_RIGHT"))
        assertEquals("Below dock", SettingsFormat.title("BELOW_DOCK"))
        assertEquals("App drawer", SettingsFormat.title("APP_DRAWER"))
        assertEquals("Lock screen", SettingsFormat.title("LOCK_SCREEN"))
        assertEquals("Squircle", SettingsFormat.title("SQUIRCLE"))
        assertEquals("Material You", SettingsFormat.title("MATERIAL_YOU"))
        assertEquals("Liquid Glass", SettingsFormat.title("LIQUID_GLASS"))
        assertEquals("Recently installed", SettingsFormat.title("RECENT_INSTALL"))
        assertEquals("Frosted glass", SettingsFormat.title("FROSTED"))
        assertEquals("Custom Value", SettingsFormat.title("CUSTOM_VALUE"))
    }
}
