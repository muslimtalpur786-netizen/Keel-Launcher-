package dev.keel.launcher.core.compat

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationDiagnosticsTest {
    @Test fun hyperOsGestureModeIsHonestlyReportedOemRestricted() {
        val report = NavigationDiagnostics.evaluate(OemFamily.HYPEROS, systemNavMode = 2)
        assertEquals(NavCompatStatus.OEM_RESTRICTED, report.status)
    }

    @Test fun threeButtonModeIsAlwaysButtonMode() {
        val report = NavigationDiagnostics.evaluate(OemFamily.HYPEROS, systemNavMode = 0)
        assertEquals(NavCompatStatus.BUTTON_MODE, report.status)
    }

    @Test fun aospGestureModeIsSupported() {
        val report = NavigationDiagnostics.evaluate(OemFamily.AOSP, systemNavMode = 2)
        assertEquals(NavCompatStatus.SUPPORTED, report.status)
    }
}
