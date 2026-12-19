package dev.keel.launcher.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    @Test fun normalizesValidGithubReposAndRejectsInjection() {
        assertEquals("alice/keel-launcher", UpdateChecker.normalizeRepo("https://github.com/alice/keel-launcher.git"))
        assertEquals("alice/keel-launcher", UpdateChecker.normalizeRepo("alice/keel-launcher/"))
        assertNull(UpdateChecker.normalizeRepo("https://evil.example/alice/keel"))
        assertNull(UpdateChecker.normalizeRepo("alice/../../etc"))
        assertNull(UpdateChecker.normalizeRepo("just-a-name"))
    }

    @Test fun comparesSemanticVersionsSafely() {
        assertTrue(UpdateChecker.isNewerVersion("2.0.0-keel", "v2.1.0-keel"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "2.0.1"))
        assertFalse(UpdateChecker.isNewerVersion("2.0.0-keel", "2.0.0-keel"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.0", "v2.0.9"))
    }

    @Test fun parsesLatestReleaseAndSelectsHttpsApkAsset() {
        val sample = """{
            "tag_name": "v2.1.0-keel",
            "name": "Keel 2.1.0",
            "published_at": "2026-12-20T01:00:00Z",
            "html_url": "https://github.com/alice/keel-launcher/releases/tag/v2.1.0-keel",
            "assets": [
                {"name": "checksum.txt", "browser_download_url": "https://github.com/alice/keel-launcher/releases/download/v2.1.0/checksum.txt"},
                {"name": "app-debug.apk", "browser_download_url": "https://github.com/alice/keel-launcher/releases/download/v2.1.0/app-debug.apk"}
            ]
        }"""
        val res = UpdateChecker.parseReleaseJson(sample, "2.0.0-keel")
        assertTrue(res.ok)
        assertTrue(res.hasUpdate)
        assertEquals("https://github.com/alice/keel-launcher/releases/download/v2.1.0/app-debug.apk", res.apkUrl)
    }
}
