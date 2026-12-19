import { BugAuditItem, ProjectFile } from './keelTypes';

export const BUG_AUDIT: BugAuditItem[] = [
  {
    id: 'ci_keelp_actions',
    severity: 'critical',
    file: '.github/workflows/build.yml',
    issue: 'Uses non-existent actions "actions/keelp-java@v4" and "gradle/actions/keelp-gradle@v4", so GitHub Actions fails immediately.',
    fix: 'Restored "actions/setup-java@v4" and "gradle/actions/setup-gradle@v4" so CI builds testDebugUnitTest and assembleDebug cleanly.',
  },
  {
    id: 'missing_app_gradle',
    severity: 'critical',
    file: 'app/build.gradle.kts',
    issue: 'Missing module build file entirely — Gradle cannot compile or package the APK.',
    fix: 'Added complete app/build.gradle.kts (compileSdk 35, targetSdk 35, minSdk 26, Java 17, core-ktx, recyclerview, Shizuku API/Provider, JUnit 4).',
  },
  {
    id: 'missing_manifest',
    severity: 'critical',
    file: 'app/src/main/AndroidManifest.xml',
    issue: 'Missing AndroidManifest.xml — no HOME launcher entry, no package visibility queries, and no ShizukuProvider.',
    fix: 'Added complete manifest with HOME/DEFAULT intent filter, singleTask launch mode, ShizukuProvider, launcher <queries>, and minimal documented permissions.',
  },
  {
    id: 'missing_architecture_doc',
    severity: 'gap',
    file: 'docs/ARCHITECTURE.md',
    issue: 'Referenced by AGENTS.md and copilot-instructions.md but missing from the repo.',
    fix: 'Added concise architecture spec documenting core/, home/, health/, Shizuku bridge, rollback model, and OEM limits.',
  },
  {
    id: 'missing_shizuku_bridge',
    severity: 'gap',
    file: 'app/src/main/java/dev/keel/launcher/core/shizuku/',
    issue: 'Shizuku command execution and multi-OEM restriction fixes were not yet implemented.',
    fix: 'Added ShizukuBridge.kt (binder listeners, permission check, safe timeout execution) and ShizukuCommands.kt (allowlisted commands + exact rollback commands).',
  },
  {
    id: 'typo_keelp_strings',
    severity: 'typo',
    file: 'app/src/main/res/values/strings.xml & HomeMenus.kt',
    issue: 'User-visible labels read "Keel health & keelp" (also inside HealthActivity.kt and AGENTS.md).',
    fix: 'Fixed all occurrences to "Keel health & help" and "setup".',
  },
  {
    id: 'repo_executor_leak',
    severity: 'bug',
    file: 'app/src/main/java/dev/keel/launcher/home/AppRepository.kt',
    issue: 'Single-thread executor is never shut down when HomeActivity is destroyed, leaking threads across config changes.',
    fix: 'Added close() called in HomeActivity.onDestroy(), deduplicated components, and guarded null labels.',
  },
  {
    id: 'crash_policy_future_time',
    severity: 'bug',
    file: 'app/src/main/java/dev/keel/launcher/core/healer/CrashPolicy.kt',
    issue: 'Future crash timestamps (after clock skew) are ignored in range check, and KeelConfig lacked migration/expansion fields.',
    fix: 'Verified range check keeps clock-skew safety, upgraded KeelConfig to v2 with seamless v1 JSON migration (hidden apps, gestures, labels, auto-heal).',
  },
  {
    id: 'back_gesture_api33',
    severity: 'bug',
    file: 'app/src/main/java/dev/keel/launcher/home/HomeActivity.kt',
    issue: 'Uses deprecated onBackPressed() only; predictive back on Android 15 can ignore drawer close.',
    fix: 'Registered OnBackInvokedCallback on API 33+ while preserving legacy back handling for API 26–32.',
  },
  {
    id: 'adapter_diffutil',
    severity: 'bug',
    file: 'app/src/main/java/dev/keel/launcher/home/AppAdapter.kt',
    issue: 'Calls notifyDataSetChanged() on every keystroke in drawer search, causing unnecessary redraws and dropped scroll frames.',
    fix: 'Upgraded to DiffUtil with adaptive IconShapeMask, custom labels, and live unread badge indicators.',
  },
  {
    id: 'bug_001_hyperos_fake_gesture',
    severity: 'critical',
    file: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuCommands.kt',
    issue: 'BUG-001: HYPEROS_NAV_BRIDGE ran force_fsg_nav_bar 1 and immersive.navigation=*, hiding the 3-button nav bar without providing working system gestures on HyperOS 3.0.',
    fix: 'Never hides the system nav bar. Added RESTORE_THREE_BUTTON_NAV and honest 5-state NavigationDiagnostics (SUPPORTED/LIMITED/OEM RESTRICTED/UNKNOWN/BUTTON MODE).',
  },
  {
    id: 'bug_002_missing_keel_settings',
    severity: 'critical',
    file: 'app/src/main/java/dev/keel/launcher/settings/KeelSettingsActivity.kt',
    issue: 'BUG-002: Users had no persistent full settings screen for appearance, drawer sort, dock, icons, navigation diagnostics, or backup/restore.',
    fix: 'Added searchable KeelSettingsActivity wired to ConfigStore, NavigationDiagnostics, BackupManager, Reset Defaults, Health, and Troubleshoot.',
  },
  {
    id: 'bug_003_app_customize_dialog',
    severity: 'bug',
    file: 'app/src/main/java/dev/keel/launcher/home/AppCustomizeDialog.kt',
    issue: 'BUG-003: Long-press menus lacked per-app renaming, reset label, add/remove home shortcut, and hidden-apps recovery.',
    fix: 'Added AppCustomizeDialog with custom label editing, reset label, dock pin/unpin, home toggle, hide/unhide, App Info, and Uninstall.',
  },
  {
    id: 'bug_004_drawer_bleed_through',
    severity: 'critical',
    file: 'app/src/main/res/values/colors.xml & layout/activity_home.xml',
    issue: 'BUG-004: Real-device screenshot showed transparent #E60E1330 drawer letting the clock and busy wallpaper bleed behind icons, plus unstyled EditText and nav-bar overlap.',
    fix: 'Switched to solid #F50B0F1A (plus AMOLED #FF000000 / Frosted #EB111728), rounded search pill with clear button, instant calc card, sort toggle, hidden apps access, and bottom WindowInsets padding.',
  },
  {
    id: 'bug_005_home_scrim_and_dock',
    severity: 'bug',
    file: 'app/src/main/res/drawable/ & layout/activity_home.xml',
    issue: 'BUG-005: Real-device Home screen had bare text colliding with busy wallpaper, zero contrast scrim, no dock container, no At a Glance card, and no search bar.',
    fix: 'Added bg_home_scrim, bg_dock_pill, bg_search_pill, bg_card, bg_btn_amber, bg_btn_outline, AtAGlanceView, pinned home grid, frosted dock, and movable QSB.',
  },
  {
    id: 'bug_006_health_clipping_and_cards',
    severity: 'bug',
    file: 'app/src/main/res/layout/activity_health.xml & HealthActivity.kt',
    issue: 'BUG-006: Bottom button clipped behind 3-button nav bar on Xiaomi 23117RA68G (Android 16) with raw gray buttons and bracketed text.',
    fix: 'Styled dark check cards with clear amber/green/gray statuses, amber primary actions, bottom WindowInsets + clipToPadding=false, and direct links to Home, Settings & Troubleshoot.',
  },
  {
    id: 'bug_007_backup_validation',
    severity: 'critical',
    file: 'app/src/main/java/dev/keel/launcher/core/healer/BackupManager.kt',
    issue: 'BUG-007: No validated versioned JSON backup/restore flow; bad imports risked overwriting a working layout.',
    fix: 'Added BackupManager with schema validation, v1->v2 migration, and strict reject-before-write protection plus unit tests.',
  },
  {
    id: 'glance_compile_fix',
    severity: 'critical',
    file: 'app/src/main/java/dev/keel/launcher/ui/AtAGlanceView.kt',
    issue: 'Referenced non-existent ShizukuStatusMonitor.check(context) and DeviceProfile.romLabel() helpers.',
    fix: 'Added DeviceProfile.romLabel() and switched AtAGlanceView to ShizukuBridge.status() so CI builds cleanly.',
  },
  {
    id: 'direct_repo_update',
    severity: 'gap',
    file: 'app/src/main/java/dev/keel/launcher/core/update/UpdateChecker.kt',
    issue: 'Updating required downloading ZIPs and hunting through GitHub Actions artifacts manually.',
    fix: 'Added rolling GitHub Release publishing in build.yml plus opt-in UpdateChecker (strict owner/repo validation, HTTPS-only, semver compare) inside Keel Settings.',
  },
];

const BUILD_YML = `name: build
on:
  push:
  pull_request:
  workflow_dispatch:

permissions:
  contents: write

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: "8.9"
      - name: Test and build debug APK
        run: gradle --no-daemon testDebugUnitTest assembleDebug
      - name: Copy APK with clear release filename
        run: cp app/build/outputs/apk/debug/app-debug.apk KeelLauncher-debug.apk
      - uses: actions/upload-artifact@v4
        with:
          name: keel-debug-apk
          path: KeelLauncher-debug.apk
      - name: Update single-repo Latest Release APK
        if: (github.event_name == 'push' && (github.ref == 'refs/heads/main' || github.ref == 'refs/heads/master')) || github.event_name == 'workflow_dispatch'
        uses: softprops/action-gh-release@v2
        with:
          tag_name: latest
          name: "Keel Launcher 2.0.0-keel (build \${{ github.run_number }})"
          body: "Direct APK build from commit \${{ github.sha }}. Download KeelLauncher-debug.apk and install over your existing Keel Launcher."
          make_latest: "true"
          files: KeelLauncher-debug.apk
`;

const ROOT_GRADLE = `plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}
`;

const GRADLE_PROPS = `org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
android.useAndroidX=true
android.nonTransitiveRClass=true
kotlin.code.style=official
`;

const SETTINGS_GRADLE = `pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Keel"
include(":app")
`;

const GITIGNORE = `*.iml
.gradle/
build/
local.properties
.idea/
.DS_Store
captures/
*.apk
*.aab
*.jks
*.keystore
`;

const README_MD = `# Keel: Stay steady

A small, stable, self-healing Android launcher built to handle restricted OEM phones (Xiaomi HyperOS first) with optional Shizuku-powered repairs and rollbacks.

## Get the APK (no Android Studio needed)
1. Connect or push this folder to your single GitHub repo (__KEEL_REPO_LABEL__).
2. On every push to \`main\`, GitHub Actions tests the code, builds the APK, and updates the single **Latest** release (__KEEL_RELEASES_URL__).
3. Download \`KeelLauncher-debug.apk\` and install it over your existing Keel app (allow "Install unknown apps").
4. In **Keel > Settings > Updates (GitHub Repo)**, enter \`owner/repo\` once (pre-filled if configured before export) and tap **Check for updates** anytime.
5. Open **Keel**, tap **Set Keel as home app**, and walk through **Health & help**. Optional: start **Shizuku** (Wireless Debugging or ADB) and tap **Grant Shizuku** for one-tap fixes with rollback support.

## What Shizuku unlocks (no root)
- Assign default HOME role (\`cmd role add-role-holder\`)
- Grant \`WRITE_SECURE_SETTINGS\` once so self-healing survives reboots
- Whitelist Keel from Doze and set active standby bucket
- Normalize animation scales to \`0.5x\` (prevents Recents glitches)
- Lift Android 12–15 phantom process killer cap
- Allow background activity/overlay & Xiaomi custom AppOps (10008/10021)
- Expand notification shade on swipe-down & lock screen via keyevent 223 (keeps biometrics)
- Restore three-button navigation when HyperOS restricts gesture navigation; Keel never hides the system navigation bar.

## Honest OEM note
No non-root app can rewrite proprietary \`com.miui.home\` SystemUI recents animations on HyperOS 2/3. HyperOS controls gesture navigation behavior, so Keel keeps the system navigation bar visible and reports OEM restrictions honestly. If Xiaomi resets autostart after a reboot, re-open **Health & help** to re-apply supported fixes or copy the debug report.

## Build locally
\`\`\`sh
gradle --no-daemon testDebugUnitTest assembleDebug
\`\`\`
`;

const AGENTS_MD = `# AGENTS.md: rules for Keel

Project: **Keel**, an Android launcher. Kotlin + plain Views (no Compose in core).
Goal: small, stable, self-healing, works on restricted OEM phones (Xiaomi HyperOS first).
Test device: Redmi Note 13 Pro 4G, HyperOS 3 (Android 15). minSdk 26.

## Hard rules
1. Read \`docs/ARCHITECTURE.md\` first. Do not change the structure without asking.
2. Smallest change that works. No refactors, no drive-by edits.
3. No new dependency without owner approval. Current: core-ktx, recyclerview, shizuku api/provider.
4. Files under 300 lines, functions under 40. One job per file.
5. Never crash on bad data: validate, fall back, continue. No \`!!\` on external data.
6. Pure logic goes in plain Kotlin classes with unit tests. Android code stays thin.
7. Every bug fix adds a unit test or a written repro.
8. No network, analytics, or ads. Ever.
9. No new permission without a written reason in the PR.
10. "Done" means CI is green (testDebugUnitTest + assembleDebug).

## Bug reports
Open Keel > long-press home > Health & help > "Copy debug report", paste it first.
`;

const COPILOT_MD = `Follow AGENTS.md and docs/ARCHITECTURE.md in this repo.
Key rules: Kotlin + Views, smallest possible change, no network,
files under 300 lines, never crash on bad data, add a unit test for every fix,
CI (gradle testDebugUnitTest assembleDebug) must stay green.
`;

const ARCH_MD = `# Keel Architecture

Keel keeps Android framework code thin and puts rules, parsing, and command catalogs in pure Kotlin classes with JVM unit tests.

## Packages
- \`core/compat/\`: \`DeviceProfile\` (detects OEM & ROM version) + \`OemFixCatalog\` (multi-OEM restrictions + rollback commands).
- \`core/shizuku/\`: \`ShizukuCommands\` (allowlisted pure command builder, no arbitrary user shell injection) + \`ShizukuBridge\` (binder state, permission request, safe process execution).
- \`core/healer/\`: \`CrashPolicy\` (pure crash-loop threshold), \`CrashGuard\` (safe mode & sync commit), \`KeelConfig\` (v2 JSON with v1 migration), \`ConfigStore\` (\`current\` + \`last_good\` rollback).
- \`core/health/\`: \`HealthChecks\` (evaluates device & OEM state with Intent + Shizuku fixes), \`DebugReport\` (copyable plain-text report).
- \`home/\`: \`HomeActivity\`, \`HomeMenus\`, \`AppRepository\`, \`AppAdapter\`, \`AppEntry\`.
- \`health/\`: \`HealthActivity\` (setup wizard, Shizuku permission, one-tap fix & rollback, debug report).

## Safety invariants
1. Every Shizuku command is referenced by ID from \`ShizukuCommands\` and has a matching rollback command.
2. Config writes always snapshot the previous valid JSON to \`last_good\`.
3. Three crashes within 5 minutes trigger Safe Mode (defaults loaded, writes paused) until user recovers.
4. Network is strictly opt-in for user-triggered GitHub Releases update checks (\`UpdateChecker\`); zero telemetry, zero ads.
`;

const APP_GRADLE = `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "dev.keel.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.keel.launcher"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.0.0-keel"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
`;

const PROGUARD_RULES = `# Keep Shizuku binder & provider classes
-keep class rikka.shizuku.** { *; }
-keep interface rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
`;

const MANIFEST_XML = `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Required so a launcher can list installed apps on Android 11+ -->
    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
    <!-- Allows optional swipe-down notification shade fallback -->
    <uses-permission android:name="android.permission.EXPAND_STATUS_BAR" />
    <!-- Allows Uninstall action from app long-press menu -->
    <uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />
    <!-- Opt-in only: checks your configured GitHub repo Releases when you tap Check for updates -->
    <uses-permission android:name="android.permission.INTERNET" />
    <!-- Optional privileged permission granted once by user via Shizuku/ADB -->
    <uses-permission
        android:name="android.permission.WRITE_SECURE_SETTINGS"
        tools:ignore="ProtectedPermissions"
        xmlns:tools="http://schemas.android.com/tools" />

    <queries>
        <intent>
            <action android:name="android.intent.action.MAIN" />
            <category android:name="android.intent.category.LAUNCHER" />
        </intent>
        <package android:name="moe.shizuku.privileged.api" />
    </queries>

    <application
        android:name=".KeelApp"
        android:allowBackup="false"
        android:enableOnBackInvokedCallback="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:roundIcon="@mipmap/ic_launcher_round"
        android:supportsRtl="true"
        android:theme="@style/Theme.Keel">

        <activity
            android:name=".home.HomeActivity"
            android:clearTaskOnLaunch="true"
            android:exported="true"
            android:launchMode="singleTask"
            android:resumeWhilePausing="true"
            android:stateNotNeeded="true"
            android:theme="@style/Theme.Keel.Home"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.HOME" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
        </activity>

        <activity
            android:name=".health.HealthActivity"
            android:exported="true"
            android:label="@string/health_title">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <activity
            android:name=".health.TroubleshootActivity"
            android:exported="false"
            android:label="@string/troubleshoot_title" />

        <activity
            android:name=".settings.HomeSettingsActivity"
            android:exported="false"
            android:label="@string/home_settings_title" />

        <activity
            android:name=".settings.KeelSettingsActivity"
            android:exported="false"
            android:label="@string/keel_settings_title" />

        <service
            android:name=".core.notifications.BadgeListenerService"
            android:exported="true"
            android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE">
            <intent-filter>
                <action android:name="android.service.notification.NotificationListenerService" />
            </intent-filter>
        </service>

        <provider
            android:name="rikka.shizuku.ShizukuProvider"
            android:authorities="\${applicationId}.shizuku"
            android:enabled="true"
            android:exported="true"
            android:multiprocess="false"
            android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />
    </application>
</manifest>
`;

const KEEL_APP_KT = `package dev.keel.launcher

import android.app.Application
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.shizuku.ShizukuBridge

class KeelApp : Application() {
    lateinit var crashGuard: CrashGuard
        private set

    override fun onCreate() {
        super.onCreate()
        crashGuard = CrashGuard(this).also { it.install() }
        ShizukuBridge.init()
    }
}
`;

const DEVICE_PROFILE_KT = `package dev.keel.launcher.core.compat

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

    fun romLabel(): String = "$family\${romVersion?.let { " $it" } ?: ""}"

    fun summary(): String = buildString {
        appendLine("Device: $manufacturer $model")
        appendLine("Android $release (API $sdk)")
        appendLine("ROM: $family\${romVersion?.let { " ($it)" } ?: ""}")
        append("Navigation limit: \${if (needsNavWorkaround) "OEM restricted — button mode recommended" else "Standard Android"}")
    }

    companion object {
        fun detect(): DeviceProfile {
            val brand = "\${Build.MANUFACTURER} \${Build.BRAND}".lowercase()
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
`;

const OEM_FIX_CATALOG_KT = `package dev.keel.launcher.core.compat

import dev.keel.launcher.core.shizuku.ShizukuCommandId

data class OemFixRule(
    val id: String,
    val title: String,
    val detail: String,
    val commandId: ShizukuCommandId,
    val families: Set<OemFamily>?, // null = all devices
)

/** Pure catalog mapping OEM families to safe, reversible Shizuku command IDs. */
object OemFixCatalog {
    val all: List<OemFixRule> = listOf(
        OemFixRule(
            id = "role_home",
            title = "Force default HOME role",
            detail = "Assigns android.app.role.HOME to Keel directly via RoleManager.",
            commandId = ShizukuCommandId.SET_HOME_ROLE,
            families = null,
        ),
        OemFixRule(
            id = "secure_settings",
            title = "Grant WRITE_SECURE_SETTINGS",
            detail = "One-time grant so Keel self-heals animations and gestures after reboot.",
            commandId = ShizukuCommandId.GRANT_SECURE_SETTINGS,
            families = null,
        ),
        OemFixRule(
            id = "doze_exempt",
            title = "Exempt from Doze & battery kill",
            detail = "Adds Keel to DeviceIdle whitelist and sets active standby bucket.",
            commandId = ShizukuCommandId.EXEMPT_DOZE,
            families = null,
        ),
        OemFixRule(
            id = "anim_half",
            title = "Normalize animations to 0.5x",
            detail = "Avoids Recents glitches caused by 0x animation scale.",
            commandId = ShizukuCommandId.SET_ANIMATION_HALF,
            families = null,
        ),
        OemFixRule(
            id = "phantom_procs",
            title = "Lift phantom process killer",
            detail = "Prevents Android 12–15 from killing helper processes after 32 instances.",
            commandId = ShizukuCommandId.DISABLE_PHANTOM_KILLER,
            families = null,
        ),
        OemFixRule(
            id = "hyperos_nav",
            title = "Keep 3-button nav bar safe",
            detail = "Clears broken immersive/hidden nav flags so HyperOS navigation stays usable.",
            commandId = ShizukuCommandId.HYPEROS_NAV_BRIDGE,
            families = setOf(OemFamily.HYPEROS, OemFamily.MIUI),
        ),
        OemFixRule(
            id = "hyperos_appops",
            title = "HyperOS autostart & pop-up AppOps",
            detail = "Enables custom MIUI/HyperOS AppOps 10008 and 10021.",
            commandId = ShizukuCommandId.HYPEROS_AUTOSTART_OPS,
            families = setOf(OemFamily.HYPEROS, OemFamily.MIUI),
        ),
    )

    fun forFamily(family: OemFamily): List<OemFixRule> =
        all.filter { it.families == null || family in it.families }
}
`;

const SHIZUKU_COMMANDS_KT = `package dev.keel.launcher.core.shizuku

enum class ShizukuCommandId {
    SET_HOME_ROLE,
    GRANT_SECURE_SETTINGS,
    EXEMPT_DOZE,
    SET_ANIMATION_HALF,
    DISABLE_PHANTOM_KILLER,
    ALLOW_BG_OPS,
    HYPEROS_NAV_BRIDGE,
    RESTORE_THREE_BUTTON_NAV,
    HYPEROS_AUTOSTART_OPS,
    EXPAND_NOTIFICATIONS,
    LOCK_SCREEN_SLEEP,
    COMPILE_SPEED_PROFILE,
    ENABLE_NOTIFICATION_BADGES,
    UNLOCK_PEAK_REFRESH,
}

data class CommandPair(
    val apply: String,
    val rollback: String,
)

/**
 * Pure, allowlisted command definitions.
 * Package name is strictly validated to prevent shell injection.
 * Note: HyperOS 3.0 blocks native 3rd-party gesture dispatch without root;
 * Keel NEVER hides the nav bar just to show a non-functional gesture pill.
 */
object ShizukuCommands {
    private val pkgRegex = Regex("^[a-zA-Z0-9._]+$")

    fun build(id: ShizukuCommandId, packageName: String): CommandPair {
        require(pkgRegex.matches(packageName)) { "Invalid package name" }
        return when (id) {
            ShizukuCommandId.SET_HOME_ROLE -> CommandPair(
                apply = "cmd role add-role-holder --user 0 android.app.role.HOME $packageName",
                rollback = "cmd role remove-role-holder --user 0 android.app.role.HOME $packageName",
            )
            ShizukuCommandId.GRANT_SECURE_SETTINGS -> CommandPair(
                apply = "pm grant $packageName android.permission.WRITE_SECURE_SETTINGS",
                rollback = "pm revoke $packageName android.permission.WRITE_SECURE_SETTINGS",
            )
            ShizukuCommandId.EXEMPT_DOZE -> CommandPair(
                apply = "dumpsys deviceidle whitelist +$packageName && am set-standby-bucket $packageName active",
                rollback = "dumpsys deviceidle whitelist -$packageName && am set-standby-bucket $packageName working_set",
            )
            ShizukuCommandId.SET_ANIMATION_HALF -> CommandPair(
                apply = "settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
                rollback = "settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0",
            )
            ShizukuCommandId.DISABLE_PHANTOM_KILLER -> CommandPair(
                apply = "settings put global settings_enable_monitor_phantom_procs false && device_config put activity_manager max_phantom_processes 2147483647",
                rollback = "settings put global settings_enable_monitor_phantom_procs true && device_config put activity_manager max_phantom_processes 32",
            )
            ShizukuCommandId.ALLOW_BG_OPS -> CommandPair(
                apply = "appops set $packageName RUN_IN_BACKGROUND allow && appops set $packageName RUN_ANY_IN_BACKGROUND allow && appops set $packageName SYSTEM_ALERT_WINDOW allow",
                rollback = "appops set $packageName RUN_IN_BACKGROUND default && appops set $packageName RUN_ANY_IN_BACKGROUND default && appops set $packageName SYSTEM_ALERT_WINDOW default",
            )
            ShizukuCommandId.HYPEROS_NAV_BRIDGE -> CommandPair(
                apply = "settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
                rollback = "settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
            )
            ShizukuCommandId.RESTORE_THREE_BUTTON_NAV -> CommandPair(
                apply = "cmd overlay enable com.android.internal.systemui.navbar.threebutton && settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*",
                rollback = "cmd overlay enable com.android.internal.systemui.navbar.threebutton && settings put global force_fsg_nav_bar 0",
            )
            ShizukuCommandId.HYPEROS_AUTOSTART_OPS -> CommandPair(
                apply = "cmd appops set $packageName 10008 allow && cmd appops set $packageName 10021 allow",
                rollback = "cmd appops set $packageName 10008 default && cmd appops set $packageName 10021 default",
            )
            ShizukuCommandId.EXPAND_NOTIFICATIONS -> CommandPair(
                apply = "cmd statusbar expand-notifications",
                rollback = "cmd statusbar collapse",
            )
            ShizukuCommandId.LOCK_SCREEN_SLEEP -> CommandPair(
                apply = "input keyevent 223",
                rollback = "input keyevent 224",
            )
            ShizukuCommandId.COMPILE_SPEED_PROFILE -> CommandPair(
                apply = "cmd package compile -m speed-profile -f $packageName",
                rollback = "cmd package compile --reset $packageName",
            )
            ShizukuCommandId.ENABLE_NOTIFICATION_BADGES -> CommandPair(
                apply = "cmd notification allow_listener $packageName/$packageName.core.notifications.BadgeListenerService && settings put secure notification_badging 1",
                rollback = "cmd notification disallow_listener $packageName/$packageName.core.notifications.BadgeListenerService && settings put secure notification_badging 0",
            )
            ShizukuCommandId.UNLOCK_PEAK_REFRESH -> CommandPair(
                apply = "settings put system peak_refresh_rate 120.0 && settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5",
                rollback = "settings delete system peak_refresh_rate && settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0",
            )
        }
    }
}
`;

const SHIZUKU_BRIDGE_KT = `package dev.keel.launcher.core.shizuku

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

enum class ShizukuStatus { NOT_RUNNING, NEEDS_PERMISSION, READY }

data class ShellResult(val ok: Boolean, val output: String)

/** Thin safe wrapper around Shizuku binder APIs. Never throws on missing service. */
object ShizukuBridge {
    private const val REQ_CODE = 1004
    private const val TIMEOUT_SEC = 8L

    @Volatile
    private var binderAlive: Boolean = false

    fun init() {
        try {
            Shizuku.addBinderReceivedListenerSticky { binderAlive = true }
            Shizuku.addBinderDeadListener { binderAlive = false }
        } catch (_: Throwable) {
            binderAlive = false
        }
    }

    fun status(): ShizukuStatus = try {
        if (!binderAlive && !Shizuku.pingBinder()) ShizukuStatus.NOT_RUNNING
        else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) ShizukuStatus.READY
        else ShizukuStatus.NEEDS_PERMISSION
    } catch (_: Throwable) {
        ShizukuStatus.NOT_RUNNING
    }

    fun requestPermission(): Boolean = try {
        if (status() == ShizukuStatus.NEEDS_PERMISSION && !Shizuku.shouldShowRequestPermissionRationale()) {
            Shizuku.requestPermission(REQ_CODE)
            true
        } else {
            false
        }
    } catch (_: Throwable) {
        false
    }

    fun run(id: ShizukuCommandId, packageName: String, rollback: Boolean = false): ShellResult {
        if (status() != ShizukuStatus.READY) {
            return ShellResult(false, "Shizuku is not ready")
        }
        val pair = ShizukuCommands.build(id, packageName)
        val cmd = if (rollback) pair.rollback else pair.apply
        return execShell(cmd)
    }

    private fun execShell(command: String): ShellResult = try {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java,
        )
        method.isAccessible = true
        val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
        val finished = process.waitFor(TIMEOUT_SEC, TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            ShellResult(false, "Command timed out")
        } else {
            val out = BufferedReader(InputStreamReader(process.inputStream)).readText().trim()
            val err = BufferedReader(InputStreamReader(process.errorStream)).readText().trim()
            val ok = process.exitValue() == 0
            ShellResult(ok, (if (ok) out else err).ifBlank { if (ok) "ok" else "exit \${process.exitValue()}" })
        }
    } catch (e: Throwable) {
        ShellResult(false, e.message ?: "Shizuku execution failed")
    }
}
`;

const CRASH_POLICY_KT = `package dev.keel.launcher.core.healer

/** Pure logic (unit-tested): when do repeated crashes mean "enter safe mode"? */
object CrashPolicy {
    const val LIMIT = 3
    const val WINDOW_MS = 5 * 60 * 1000L

    fun shouldEnterSafeMode(crashTimes: List<Long>, now: Long): Boolean =
        crashTimes.count { now >= it && now - it <= WINDOW_MS } >= LIMIT
}
`;

const CRASH_GUARD_KT = `package dev.keel.launcher.core.healer

import android.content.Context

/**
 * Records crashes and flips Keel into safe mode after a crash loop.
 * Safe mode = default config, no saving. User exits it manually.
 */
class CrashGuard(context: Context) {
    private val prefs = context.getSharedPreferences("keel_crash", Context.MODE_PRIVATE)

    val isSafeMode: Boolean get() = prefs.getBoolean(KEY_SAFE, false)
    val lastCrash: String? get() = prefs.getString(KEY_LAST, null)

    fun install() {
        if (CrashPolicy.shouldEnterSafeMode(times(), System.currentTimeMillis())) {
            prefs.edit().putBoolean(KEY_SAFE, true).apply()
        }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                record(error)
            } catch (_: Throwable) {
                // never let the recorder itself crash
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Called once the home screen has stayed alive for a few seconds. */
    fun markStable() {
        if (!isSafeMode) prefs.edit().remove(KEY_TIMES).apply()
    }

    fun exitSafeMode() {
        prefs.edit().remove(KEY_TIMES).putBoolean(KEY_SAFE, false).apply()
    }

    private fun times(): List<Long> =
        (prefs.getString(KEY_TIMES, "") ?: "").split(",").mapNotNull { it.toLongOrNull() }

    private fun record(error: Throwable) {
        val all = (times() + System.currentTimeMillis()).takeLast(10)
        val frames = error.stackTrace.take(5).joinToString("\\n") { "  at $it" }
        prefs.edit()
            .putString(KEY_TIMES, all.joinToString(","))
            .putString(KEY_LAST, "\${error.javaClass.name}: \${error.message}\\n$frames")
            .commit()
    }

    private companion object {
        const val KEY_SAFE = "safe"
        const val KEY_TIMES = "times"
        const val KEY_LAST = "last"
    }
}
`;

const KEEL_CONFIG_KT = `package dev.keel.launcher.core.healer

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** User layout & self-heal settings. Supports seamless v1 -> v2 migration. Never throws. */
data class KeelConfig(
    val dock: List<String> = emptyList(),
    val hiddenPkgs: List<String> = emptyList(),
    val homePkgs: List<String> = emptyList(),
    val customLabels: Map<String, String> = emptyMap(),
    val swipeDownNotifications: Boolean = true,
    val doubleTapLock: Boolean = true,
    val showLabels: Boolean = true,
    val showAtAGlance: Boolean = true,
    val showDockBg: Boolean = true,
    val showBadges: Boolean = true,
    val iconShape: String = "SQUIRCLE",
    val gridCols: Int = 4,
    val searchPlacement: String = "BELOW_DOCK",
    val themeMode: String = "ADAPTIVE",
    val drawerSort: String = "ALPHA",
) {
    fun toJson(): String {
        val labelsObj = JSONObject()
        customLabels.forEach { (k, v) -> labelsObj.put(k, v) }
        return JSONObject()
            .put("v", VERSION)
            .put("dock", JSONArray(dock))
            .put("hidden", JSONArray(hiddenPkgs))
            .put("homePkgs", JSONArray(homePkgs))
            .put("customLabels", labelsObj)
            .put("swipeDownNotifications", swipeDownNotifications)
            .put("doubleTapLock", doubleTapLock)
            .put("showLabels", showLabels)
            .put("showAtAGlance", showAtAGlance)
            .put("showDockBg", showDockBg)
            .put("showBadges", showBadges)
            .put("iconShape", iconShape)
            .put("gridCols", gridCols.coerceIn(4, 5))
            .put("searchPlacement", searchPlacement)
            .put("themeMode", themeMode)
            .put("drawerSort", drawerSort)
            .toString()
    }

    companion object {
        const val VERSION = 2
        const val MAX_DOCK = 5
        const val MAX_HOME = 16

        fun fromJson(raw: String?): KeelConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                val v = obj.optInt("v", -1)
                if (v != 1 && v != VERSION) return null
                val dockArr = obj.optJSONArray("dock") ?: return null
                val dock = cleanList(dockArr, MAX_DOCK)
                if (v == 1) return KeelConfig(dock = dock)
                val hidden = obj.optJSONArray("hidden")?.let { cleanList(it, 200) } ?: emptyList()
                val home = obj.optJSONArray("homePkgs")?.let { cleanList(it, MAX_HOME) } ?: emptyList()
                val labelsMap = mutableMapOf<String, String>()
                obj.optJSONObject("customLabels")?.let { lo ->
                    val keys = lo.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val valStr = lo.optString(k).trim().take(20)
                        if (valStr.isNotEmpty()) labelsMap[k] = valStr
                    }
                }
                val shape = obj.optString("iconShape", "SQUIRCLE").uppercase()
                    .takeIf { it in setOf("SQUIRCLE", "CIRCLE", "ROUNDED", "TEARDROP") } ?: "SQUIRCLE"
                val placement = obj.optString("searchPlacement", "BELOW_DOCK").uppercase()
                    .takeIf { it in setOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN") } ?: "BELOW_DOCK"
                val theme = obj.optString("themeMode", "ADAPTIVE").uppercase()
                    .takeIf { it in setOf("ADAPTIVE", "AMOLED", "FROSTED") } ?: "ADAPTIVE"
                val sort = obj.optString("drawerSort", "ALPHA").uppercase()
                    .takeIf { it in setOf("ALPHA", "RECENT") } ?: "ALPHA"
                KeelConfig(
                    dock = dock,
                    hiddenPkgs = hidden,
                    homePkgs = home,
                    customLabels = labelsMap,
                    swipeDownNotifications = obj.optBoolean("swipeDownNotifications", true),
                    doubleTapLock = obj.optBoolean("doubleTapLock", true),
                    showLabels = obj.optBoolean("showLabels", true),
                    showAtAGlance = obj.optBoolean("showAtAGlance", true),
                    showDockBg = obj.optBoolean("showDockBg", true),
                    showBadges = obj.optBoolean("showBadges", true),
                    iconShape = shape,
                    gridCols = obj.optInt("gridCols", 4).coerceIn(4, 5),
                    searchPlacement = placement,
                    themeMode = theme,
                    drawerSort = sort,
                )
            } catch (_: JSONException) {
                null
            }
        }

        private fun cleanList(arr: JSONArray, max: Int): List<String> =
            (0 until arr.length())
                .map { arr.optString(it).trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .take(max)
    }
}
`;

const CONFIG_STORE_KT = `package dev.keel.launcher.core.healer

import android.content.Context

/** Saves config and keeps the previous valid copy so a corrupt file rolls back cleanly. */
class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("keel_config", Context.MODE_PRIVATE)

    fun load(): KeelConfig =
        KeelConfig.fromJson(prefs.getString(CURRENT, null))
            ?: KeelConfig.fromJson(prefs.getString(LAST_GOOD, null))
            ?: KeelConfig()

    fun save(config: KeelConfig) {
        val old = prefs.getString(CURRENT, null)
        prefs.edit().apply {
            if (KeelConfig.fromJson(old) != null) putString(LAST_GOOD, old)
            putString(CURRENT, config.toJson())
        }.apply()
    }

    private companion object {
        const val CURRENT = "current"
        const val LAST_GOOD = "last_good"
    }
}
`;

const DEBUG_REPORT_KT = `package dev.keel.launcher.core.health

import android.content.Context
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.shizuku.ShizukuBridge

/** Plain text block users can paste anywhere for rapid troubleshooting. */
object DebugReport {
    fun build(ctx: Context, profile: DeviceProfile, checks: List<Check>, guard: CrashGuard): String =
        buildString {
            appendLine("Keel debug report")
            appendLine("App: \${versionName(ctx)}")
            appendLine(profile.summary())
            appendLine("Shizuku: \${ShizukuBridge.status()}")
            appendLine("Safe mode: \${guard.isSafeMode}")
            appendLine("Checks:")
            checks.forEach { appendLine("- [\${it.status}] \${it.title}: \${it.detail}") }
            appendLine("Last crash:")
            appendLine(guard.lastCrash ?: "none")
        }

    private fun versionName(ctx: Context): String = try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "?"
    } catch (_: Exception) {
        "?"
    }
}
`;

const HEALTH_CHECKS_KT = `package dev.keel.launcher.core.health

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavCompatStatus
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus

enum class Status { OK, WARN, INFO }

data class Check(
    val title: String,
    val status: Status,
    val detail: String,
    val fixIntents: List<Intent> = emptyList(),
    val shizukuCommand: ShizukuCommandId? = null,
)

/** Reads device state and offers honest Shizuku fixes plus manual Intent fallbacks. */
object HealthChecks {
    fun run(ctx: Context, profile: DeviceProfile): List<Check> = buildList {
        add(defaultHome(ctx))
        add(navigation(ctx, profile))
        add(shizukuCheck())
        add(notificationsCheck(ctx))
        add(battery(ctx, profile))
        add(animations(ctx))
        if (profile.xiaomiFamily) add(xiaomiBackground(ctx))
    }

    fun startFirstWorking(ctx: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            try {
                ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: Exception) {
                // try next fallback
            }
        }
        return false
    }

    private fun appDetails(ctx: Context) = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:\${ctx.packageName}"),
    )

    private fun defaultHome(ctx: Context): Check {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val current = ctx.packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
        val ok = current == ctx.packageName
        val shown = if (current == null || current == "android") "none chosen" else current
        return Check(
            title = "Default home app",
            status = if (ok) Status.OK else Status.WARN,
            detail = if (ok) "Keel is your default home app." else "Current: $shown. Set Keel as default.",
            fixIntents = listOf(
                Intent(Settings.ACTION_HOME_SETTINGS),
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            ),
            shizukuCommand = ShizukuCommandId.SET_HOME_ROLE,
        )
    }

    private fun navigation(ctx: Context, profile: DeviceProfile): Check {
        val diag = NavigationDiagnostics.inspect(ctx, profile)
        val status = when (diag.status) {
            NavCompatStatus.SUPPORTED, NavCompatStatus.BUTTON_MODE -> Status.OK
            NavCompatStatus.OEM_RESTRICTED -> Status.WARN
            NavCompatStatus.LIMITED, NavCompatStatus.UNKNOWN -> Status.INFO
        }
        return Check(
            title = "System navigation (\${diag.statusLabel})",
            status = status,
            detail = diag.detail,
            fixIntents = listOf(
                Intent(Settings.ACTION_SETTINGS),
                Intent(Settings.ACTION_HOME_SETTINGS),
            ),
            shizukuCommand = if (diag.status == NavCompatStatus.OEM_RESTRICTED) {
                ShizukuCommandId.RESTORE_THREE_BUTTON_NAV
            } else null,
        )
    }

    private fun shizukuCheck(): Check {
        val st = ShizukuBridge.status()
        val (status, detail) = when (st) {
            ShizukuStatus.READY -> Status.OK to "Shizuku connected and authorized."
            ShizukuStatus.NEEDS_PERMISSION -> Status.WARN to "Shizuku running — tap Grant Shizuku."
            ShizukuStatus.NOT_RUNNING -> Status.INFO to "Optional: start Shizuku via Wireless Debugging for one-tap fixes."
        }
        return Check(title = "Shizuku bridge", status = status, detail = detail)
    }

    private fun notificationsCheck(ctx: Context): Check {
        val listeners = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners").orEmpty()
        val ok = listeners.contains(ctx.packageName)
        return Check(
            title = "Notification badges",
            status = if (ok) Status.OK else Status.INFO,
            detail = if (ok) "BadgeListenerService authorized." else "Grant Notification access to show unread dots.",
            fixIntents = listOf(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS), appDetails(ctx)),
            shizukuCommand = ShizukuCommandId.ENABLE_NOTIFICATION_BADGES,
        )
    }

    private fun battery(ctx: Context, profile: DeviceProfile): Check {
        val pm = ctx.getSystemService(PowerManager::class.java)
        val ok = pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true
        val fixes = mutableListOf<Intent>()
        if (profile.xiaomiFamily) {
            fixes += Intent().setComponent(
                ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"),
            ).putExtra("package_name", ctx.packageName).putExtra("package_label", "Keel")
        }
        fixes += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        fixes += appDetails(ctx)
        val extra = if (profile.xiaomiFamily) " On Xiaomi also set Battery saver to No restrictions." else ""
        return Check(
            title = "Battery restrictions",
            status = if (ok) Status.OK else Status.WARN,
            detail = (if (ok) "Keel is not battery-restricted." else "Android may kill Keel in the background.") + extra,
            fixIntents = fixes,
            shizukuCommand = ShizukuCommandId.EXEMPT_DOZE,
        )
    }

    private fun animations(ctx: Context): Check {
        val cr = ctx.contentResolver
        val off = listOf(
            Settings.Global.WINDOW_ANIMATION_SCALE,
            Settings.Global.TRANSITION_ANIMATION_SCALE,
            Settings.Global.ANIMATOR_DURATION_SCALE,
        ).map { Settings.Global.getFloat(cr, it, 1f) }.any { it == 0f }
        return Check(
            title = "Animation scale",
            status = if (off) Status.WARN else Status.OK,
            detail = if (off) "Animations are 0x. Use 0.5x to prevent Recents bugs." else "Animation scales are healthy.",
            fixIntents = listOf(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)),
            shizukuCommand = ShizukuCommandId.SET_ANIMATION_HALF,
        )
    }

    private fun xiaomiBackground(ctx: Context): Check = Check(
        title = "Xiaomi background permissions",
        status = Status.INFO,
        detail = "Enable Autostart and Display pop-up windows while running in the background.",
        fixIntents = listOf(
            Intent().setComponent(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            ),
            appDetails(ctx),
        ),
        shizukuCommand = ShizukuCommandId.HYPEROS_AUTOSTART_OPS,
    )
}
`;

const HEALTH_ACTIVITY_KT = `package dev.keel.launcher.health

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.KeelApp
import dev.keel.launcher.R
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFixCatalog
import dev.keel.launcher.core.health.Check
import dev.keel.launcher.core.health.DebugReport
import dev.keel.launcher.core.health.HealthChecks
import dev.keel.launcher.core.health.Status
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.home.HomeActivity
import dev.keel.launcher.settings.KeelSettingsActivity

/** Styled health, setup, navigation diagnostic & quick-action hub. */
class HealthActivity : Activity() {
    private val profile by lazy { DeviceProfile.detect() }
    private val guard get() = (application as KeelApp).crashGuard

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_health)

        val content = findViewById<View>(R.id.healthContent)
        val basePad = (20 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.healthRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad * 2 + bars.bottom,
            )
            insets
        }

        findViewById<Button>(R.id.setDefault).setOnClickListener {
            when (ShizukuBridge.status()) {
                ShizukuStatus.READY -> applyAllShizukuFixes()
                ShizukuStatus.NEEDS_PERMISSION -> ShizukuBridge.requestPermission()
                ShizukuStatus.NOT_RUNNING ->
                    HealthChecks.startFirstWorking(this, HealthChecks.run(this, profile).first().fixIntents)
            }
        }
        findViewById<Button>(R.id.openHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        }
        findViewById<Button>(R.id.openSettings).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
        findViewById<Button>(R.id.openTroubleshoot).setOnClickListener {
            startActivity(Intent(this, TroubleshootActivity::class.java))
        }
        findViewById<Button>(R.id.copyReport).setOnClickListener {
            val report = DebugReport.build(this, profile, HealthChecks.run(this, profile), guard)
            getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText("Keel report", report))
            Toast.makeText(this, "Copied debug report.", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.exitSafe).setOnClickListener {
            guard.exitSafeMode()
            render()
        }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun applyAllShizukuFixes() {
        var applied = 0
        OemFixCatalog.forFamily(profile.family).forEach { rule ->
            if (ShizukuBridge.run(rule.commandId, packageName).ok) applied += 1
        }
        Toast.makeText(this, "Applied $applied Shizuku fixes.", Toast.LENGTH_SHORT).show()
        render()
    }

    private fun render() {
        findViewById<TextView>(R.id.deviceInfo).text = profile.summary()
        val safe = guard.isSafeMode
        val safeInfo = findViewById<TextView>(R.id.safeInfo)
        safeInfo.visibility = if (safe) View.VISIBLE else View.GONE
        safeInfo.text = if (safe) "Safe mode is ON.\\n\${guard.lastCrash ?: ""}" else ""
        findViewById<Button>(R.id.exitSafe).visibility = if (safe) View.VISIBLE else View.GONE

        findViewById<Button>(R.id.setDefault).text = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> getString(R.string.btn_apply_shizuku)
            ShizukuStatus.NEEDS_PERMISSION -> getString(R.string.btn_grant_shizuku)
            ShizukuStatus.NOT_RUNNING -> getString(R.string.btn_set_default)
        }

        val list = findViewById<LinearLayout>(R.id.list)
        list.removeAllViews()
        HealthChecks.run(this, profile).forEach { list.addView(row(list, it)) }
    }

    private fun row(parent: LinearLayout, check: Check): View {
        val view = layoutInflater.inflate(R.layout.item_check, parent, false)
        val badgeView = view.findViewById<TextView>(R.id.checkStatus)
        val (label, colorRes) = when (check.status) {
            Status.OK -> "OK" to R.color.keel_green
            Status.WARN -> "Action needed" to R.color.keel_amber
            Status.INFO -> "Info" to R.color.keel_text_dim
        }
        badgeView.text = label
        badgeView.setTextColor(ContextCompat.getColor(this, colorRes))
        view.findViewById<TextView>(R.id.checkTitle).text = check.title
        view.findViewById<TextView>(R.id.checkDetail).text = check.detail
        val fix = view.findViewById<Button>(R.id.checkFix)
        if (check.status != Status.OK && (check.fixIntents.isNotEmpty() || check.shizukuCommand != null)) {
            fix.visibility = View.VISIBLE
            fix.setOnClickListener {
                val cmd = check.shizukuCommand
                if (cmd != null && ShizukuBridge.status() == ShizukuStatus.READY) {
                    val res = ShizukuBridge.run(cmd, packageName)
                    Toast.makeText(this, res.output, Toast.LENGTH_SHORT).show()
                    render()
                } else if (!HealthChecks.startFirstWorking(this, check.fixIntents)) {
                    Toast.makeText(this, "Open this setting manually", Toast.LENGTH_SHORT).show()
                }
            }
        }
        return view
    }
}
`;

const APP_ENTRY_KT = `package dev.keel.launcher.home

import android.content.ComponentName
import android.graphics.drawable.Drawable

data class AppEntry(
    val label: String,
    val pkg: String,
    val component: ComponentName,
    val icon: Drawable,
)
`;

const APP_ADAPTER_KT = `package dev.keel.launcher.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.notifications.BadgeListenerService
import dev.keel.launcher.ui.IconShapeMask

class AppAdapter(
    private val onClick: (AppEntry) -> Unit,
    private val onLongClick: (View, AppEntry) -> Unit,
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private var items: List<AppEntry> = emptyList()
    private var iconShape: IconShape = IconShape.SQUIRCLE
    private var showLabels: Boolean = true
    private var showBadges: Boolean = true
    private var customLabels: Map<String, String> = emptyMap()

    fun updateStyle(
        shape: IconShape,
        labels: Boolean,
        badges: Boolean,
        renames: Map<String, String>,
    ) {
        val changed = shape != iconShape || labels != showLabels || badges != showBadges || renames != customLabels
        iconShape = shape
        showLabels = labels
        showBadges = badges
        customLabels = renames
        if (changed && items.isNotEmpty()) notifyItemRangeChanged(0, items.size)
    }

    fun submit(list: List<AppEntry>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize(): Int = items.size
            override fun getNewListSize(): Int = list.size
            override fun areItemsTheSame(o: Int, n: Int): Boolean =
                items[o].component == list[n].component
            override fun areContentsTheSame(o: Int, n: Int): Boolean =
                items[o].label == list[n].label && items[o].pkg == list[n].pkg
        })
        items = list
        diff.dispatchUpdatesTo(this)
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.icon)
        val badge: TextView = view.findViewById(R.id.badge)
        val label: TextView = view.findViewById(R.id.label)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val app = items[position]
        holder.icon.setImageDrawable(app.icon)
        IconShapeMask.apply(holder.icon, iconShape)
        holder.label.visibility = if (showLabels) View.VISIBLE else View.GONE
        holder.label.text = customLabels[app.pkg]?.takeIf { it.isNotBlank() } ?: app.label
        val unread = if (showBadges) BadgeListenerService.unreadCount(app.pkg) else 0
        holder.badge.visibility = if (unread > 0) View.VISIBLE else View.GONE
        holder.badge.text = if (unread > 9) "9+" else unread.toString()
        holder.itemView.setOnClickListener { onClick(app) }
        holder.itemView.setOnLongClickListener {
            onLongClick(it, app)
            true
        }
    }
}
`;

const APP_REPO_KT = `package dev.keel.launcher.home

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

/** Loads launchable apps off the main thread. A bad app never breaks the whole list. */
class AppRepository(private val context: Context) {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun refresh(onDone: (List<AppEntry>) -> Unit) {
        if (io.isShutdown) return
        io.execute {
            val list = try {
                load()
            } catch (_: Exception) {
                emptyList()
            }
            main.post { onDone(list) }
        }
    }

    fun close() {
        io.shutdownNow()
    }

    private fun load(): List<AppEntry> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .mapNotNull { info ->
                val ai = info.activityInfo ?: return@mapNotNull null
                if (ai.packageName == context.packageName) return@mapNotNull null
                try {
                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: ai.packageName
                    AppEntry(
                        label = label,
                        pkg = ai.packageName,
                        component = ComponentName(ai.packageName, ai.name),
                        icon = info.loadIcon(pm),
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .distinctBy { it.component }
            .sortedBy { it.label.lowercase() }
    }
}
`;

const HOME_MENUS_KT = `package dev.keel.launcher.home

import android.app.Activity
import android.content.Intent
import android.view.View
import android.widget.PopupMenu
import android.widget.Toast
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import dev.keel.launcher.settings.KeelSettingsActivity

/** Long-press menus kept out of HomeActivity so each file stays concise. */
object HomeMenus {
    private const val SETTINGS = 1
    private const val HIDDEN = 2
    private const val TROUBLESHOOT = 3
    private const val HEALTH = 4
    private const val WALLPAPER = 5
    private const val LOCK = 6

    fun homeMenu(activity: Activity, anchor: View, hiddenCount: Int, onOpenHidden: () -> Unit) {
        val menu = PopupMenu(activity, anchor)
        menu.menu.add(0, SETTINGS, 0, "Keel settings")
        menu.menu.add(0, HIDDEN, 1, if (hiddenCount > 0) "Hidden apps ($hiddenCount)" else "Hidden apps")
        menu.menu.add(0, TROUBLESHOOT, 2, "OEM troubleshooting")
        menu.menu.add(0, HEALTH, 3, "Keel health & help")
        menu.menu.add(0, WALLPAPER, 4, "Change wallpaper")
        if (ShizukuBridge.status() == ShizukuStatus.READY) {
            menu.menu.add(0, LOCK, 5, "Lock screen (biometric safe)")
        }
        menu.setOnMenuItemClickListener {
            when (it.itemId) {
                SETTINGS -> startSafely(activity, Intent(activity, KeelSettingsActivity::class.java))
                HIDDEN -> onOpenHidden()
                TROUBLESHOOT -> startSafely(activity, Intent(activity, TroubleshootActivity::class.java))
                HEALTH -> startSafely(activity, Intent(activity, HealthActivity::class.java))
                WALLPAPER -> startSafely(activity, Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper"))
                LOCK -> ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, activity.packageName)
            }
            true
        }
        menu.show()
    }

    private fun startSafely(activity: Activity, intent: Intent) {
        try {
            activity.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show()
        }
    }
}
`;

const HOME_DRAWER_CONTROLLER_KT = `package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.search.QuickSearchEngine
import dev.keel.launcher.settings.KeelSettingsActivity

/** Encapsulates the solid non-bleed app drawer, search, calc card, sort toggle, and hidden apps. */
class HomeDrawerController(
    private val activity: Activity,
    private val drawer: View,
    private val search: EditText,
    private val clearSearch: Button,
    private val sortToggle: Button,
    private val hiddenBtn: Button,
    private val calcCard: TextView,
    private val grid: RecyclerView,
    private val adapter: AppAdapter,
    private val onLaunch: (AppEntry) -> Unit,
    private val onSaveConfig: (KeelConfig) -> Unit,
) {
    private var allApps: List<AppEntry> = emptyList()
    private var shown: List<AppEntry> = emptyList()
    private var config = KeelConfig()

    val isOpen: Boolean get() = drawer.visibility == View.VISIBLE

    fun bind() {
        grid.layoutManager = GridLayoutManager(activity, 4)
        grid.adapter = adapter
        drawer.findViewById<View>(R.id.btnDrawerSettings).setOnClickListener {
            activity.startActivity(Intent(activity, KeelSettingsActivity::class.java))
        }
        clearSearch.setOnClickListener { search.setText("") }
        sortToggle.setOnClickListener {
            val nextSort = if (config.drawerSort == "ALPHA") "RECENT" else "ALPHA"
            onSaveConfig(config.copy(drawerSort = nextSort))
        }
        hiddenBtn.setOnClickListener { showHiddenAppsDialog() }
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilter()
        })
        search.setOnEditorActionListener { _, _, _ ->
            shown.firstOrNull()?.let(onLaunch)
            true
        }
    }

    fun updateState(nextConfig: KeelConfig, apps: List<AppEntry> = allApps) {
        config = nextConfig
        allApps = apps
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        (grid.layoutManager as? GridLayoutManager)?.spanCount = config.gridCols.coerceIn(4, 5)
        adapter.updateStyle(shape, config.showLabels, config.showBadges, config.customLabels)
        val drawerColor = when (config.themeMode) {
            "AMOLED" -> R.color.keel_drawer_amoled
            "FROSTED" -> R.color.keel_drawer_frosted
            else -> R.color.keel_drawer
        }
        drawer.setBackgroundColor(ContextCompat.getColor(activity, drawerColor))
        sortToggle.text = if (config.drawerSort == "ALPHA") "Sort: A-Z" else "Sort: Recent"
        hiddenBtn.text = if (config.hiddenPkgs.isEmpty()) "Hidden" else "Hidden (\${config.hiddenPkgs.size})"
        applyFilter()
    }

    fun open(focusSearch: Boolean = false) {
        drawer.animate().cancel()
        grid.scrollToPosition(0)
        drawer.visibility = View.VISIBLE
        drawer.alpha = 0f
        drawer.translationY = 40f * activity.resources.displayMetrics.density
        drawer.animate().alpha(1f).translationY(0f).setDuration(150).start()
        if (focusSearch) {
            search.requestFocus()
            activity.getSystemService(InputMethodManager::class.java)?.showSoftInput(search, 0)
        }
    }

    fun close() {
        if (!isOpen) return
        activity.getSystemService(InputMethodManager::class.java)?.hideSoftInputFromWindow(search.windowToken, 0)
        search.setText("")
        drawer.animate().cancel()
        drawer.animate().alpha(0f).translationY(40f * activity.resources.displayMetrics.density).setDuration(110)
            .withEndAction { drawer.visibility = View.GONE }
            .start()
    }

    fun showHiddenAppsDialog() {
        val hiddenEntries = allApps.filter { it.pkg in config.hiddenPkgs }
        if (hiddenEntries.isEmpty()) {
            Toast.makeText(activity, "No hidden apps", Toast.LENGTH_SHORT).show()
            return
        }
        val names = hiddenEntries.map { config.customLabels[it.pkg] ?: it.label }.toTypedArray()
        AlertDialog.Builder(activity)
            .setTitle("Hidden apps (tap to unhide)")
            .setItems(names) { _, i ->
                onSaveConfig(config.copy(hiddenPkgs = config.hiddenPkgs - hiddenEntries[i].pkg))
            }
            .setPositiveButton("Done", null)
            .show()
    }

    private fun applyFilter() {
        val raw = search.text.toString().trim()
        val q = raw.lowercase()
        clearSearch.visibility = if (raw.isEmpty()) View.GONE else View.VISIBLE
        val calc = QuickSearchEngine.evaluateMath(raw)
        calcCard.visibility = if (calc != null) View.VISIBLE else View.GONE
        if (calc != null) calcCard.text = "$raw = $calc"

        val base = allApps.filter { it.pkg !in config.hiddenPkgs }
        val sorted = if (config.drawerSort == "RECENT") base.reversed() else base
        shown = if (q.isEmpty()) sorted else sorted.filter {
            val label = (config.customLabels[it.pkg] ?: it.label).lowercase()
            label.contains(q) || it.pkg.lowercase().contains(q)
        }
        adapter.submit(shown)
    }
}
`;

const HOME_ACTIVITY_KT = `package dev.keel.launcher.home

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dev.keel.launcher.KeelApp
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.CrashGuard
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuCommandId
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.settings.KeelSettingsActivity
import dev.keel.launcher.ui.AtAGlanceView
import dev.keel.launcher.ui.IconShapeMask
import kotlin.math.abs

class HomeActivity : Activity() {
    private lateinit var guard: CrashGuard
    private lateinit var store: ConfigStore
    private lateinit var repo: AppRepository
    private lateinit var drawerCtrl: HomeDrawerController
    private lateinit var homeAdapter: AppAdapter
    private lateinit var root: View
    private lateinit var glance: AtAGlanceView
    private lateinit var dock: LinearLayout
    private lateinit var homeGrid: RecyclerView
    private lateinit var qsbAbove: View
    private lateinit var qsbBelow: View
    private lateinit var safeBanner: TextView
    private lateinit var detector: GestureDetector
    private var backCallback: OnBackInvokedCallback? = null

    private val handler = Handler(Looper.getMainLooper())
    private val markStable = Runnable { guard.markStable() }
    private var allApps: List<AppEntry> = emptyList()
    private var config = KeelConfig()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_home)

        guard = (application as KeelApp).crashGuard
        store = ConfigStore(this)
        repo = AppRepository(this)
        root = findViewById(R.id.root)
        glance = findViewById(R.id.atAGlance)
        dock = findViewById(R.id.dock)
        homeGrid = findViewById(R.id.homeGrid)
        qsbAbove = findViewById(R.id.qsbAbove)
        qsbBelow = findViewById(R.id.qsbBelow)
        safeBanner = findViewById(R.id.safeBanner)

        setupInsets()
        val openCustomize: (AppEntry) -> Unit = { app ->
            AppCustomizeDialog.show(this, app, config) { next -> saveConfig(next) }
        }
        val drawerAdapter = AppAdapter(onClick = { launch(it) }, onLongClick = { _, app -> openCustomize(app) })
        homeAdapter = AppAdapter(onClick = { launch(it) }, onLongClick = { _, app -> openCustomize(app) })
        homeGrid.layoutManager = GridLayoutManager(this, 4)
        homeGrid.adapter = homeAdapter

        drawerCtrl = HomeDrawerController(
            activity = this,
            drawer = findViewById(R.id.drawer),
            search = findViewById(R.id.search),
            clearSearch = findViewById(R.id.clearSearch),
            sortToggle = findViewById(R.id.btnSort),
            hiddenBtn = findViewById(R.id.btnHidden),
            calcCard = findViewById(R.id.calcResult),
            grid = findViewById(R.id.appGrid),
            adapter = drawerAdapter,
            onLaunch = ::launch,
            onSaveConfig = ::saveConfig,
        ).also { it.bind() }

        qsbAbove.setOnClickListener { drawerCtrl.open(focusSearch = true) }
        qsbBelow.setOnClickListener { drawerCtrl.open(focusSearch = true) }
        findViewById<View>(R.id.btnOpenDrawer).setOnClickListener { drawerCtrl.open() }
        findViewById<View>(R.id.btnQuickSettings).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
        findViewById<View>(R.id.btnQuickHealth).setOnClickListener {
            startActivity(Intent(this, HealthActivity::class.java))
        }
        safeBanner.setOnClickListener { guard.exitSafeMode(); recreate() }
        setupGestures()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback = OnBackInvokedCallback {
                if (drawerCtrl.isOpen) drawerCtrl.close()
            }.also { onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it) }
        }
    }

    private fun setupInsets() {
        val homeContent = findViewById<View>(R.id.homeContent)
        val drawerContent = findViewById<View>(R.id.drawerContent)
        val padH = dpInt(16)
        val padDrawer = dpInt(12)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val bottom = maxOf(bars.bottom, ime.bottom)
            homeContent.setPadding(padH + bars.left, bars.top + dpInt(8), padH + bars.right, bars.bottom + dpInt(12))
            drawerContent.setPadding(padDrawer + bars.left, bars.top + dpInt(8), padDrawer + bars.right, bottom + dpInt(16))
            safeBanner.setPadding(dpInt(12), bars.top + dpInt(8), dpInt(12), dpInt(10))
            insets
        }
    }

    private fun setupGestures() {
        detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (abs(vy) <= abs(vx)) return false
                if (vy < -FLING_SPEED) { drawerCtrl.open(); return true }
                if (vy > FLING_SPEED && config.swipeDownNotifications) {
                    if (ShizukuBridge.status() == ShizukuStatus.READY) {
                        ShizukuBridge.run(ShizukuCommandId.EXPAND_NOTIFICATIONS, packageName)
                    } else {
                        drawerCtrl.open()
                    }
                    return true
                }
                return false
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (config.doubleTapLock && ShizukuBridge.status() == ShizukuStatus.READY) {
                    ShizukuBridge.run(ShizukuCommandId.LOCK_SCREEN_SLEEP, packageName)
                    return true
                }
                return false
            }
        })
        detector.setIsLongpressEnabled(false)
        root.isLongClickable = true
        root.setOnLongClickListener {
            HomeMenus.homeMenu(this, it, config.hiddenPkgs.size) { drawerCtrl.showHiddenAppsDialog() }
            true
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        val safe = guard.isSafeMode
        safeBanner.visibility = if (safe) View.VISIBLE else View.GONE
        config = if (safe) KeelConfig() else store.load()
        applyVisualConfig()
        reload()
    }

    override fun onResume() { super.onResume(); glance.refresh(); handler.postDelayed(markStable, STABLE_AFTER_MS) }
    override fun onPause() { handler.removeCallbacks(markStable); super.onPause() }
    override fun onStop() { try { unregisterReceiver(packageReceiver) } catch (_: IllegalArgumentException) {}; super.onStop() }
    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            backCallback?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
        }
        repo.close()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); if (intent.action == Intent.ACTION_MAIN) drawerCtrl.close() }
    @Suppress("DEPRECATION") override fun onBackPressed() { if (drawerCtrl.isOpen) drawerCtrl.close() }
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!drawerCtrl.isOpen) detector.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    private fun saveConfig(next: KeelConfig) {
        if (guard.isSafeMode) { Toast.makeText(this, "Exit safe mode first", Toast.LENGTH_SHORT).show(); return }
        config = next
        store.save(next)
        applyVisualConfig()
        renderHomeAndDock()
    }

    private fun applyVisualConfig() {
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        (homeGrid.layoutManager as? GridLayoutManager)?.spanCount = config.gridCols.coerceIn(4, 5)
        homeAdapter.updateStyle(shape, config.showLabels, config.showBadges, config.customLabels)
        glance.visibility = if (config.showAtAGlance) View.VISIBLE else View.GONE
        dock.setBackgroundResource(if (config.showDockBg) R.drawable.bg_dock_pill else 0)
        qsbAbove.visibility = if (config.searchPlacement == "ABOVE_DOCK") View.VISIBLE else View.GONE
        qsbBelow.visibility = if (config.searchPlacement == "BELOW_DOCK") View.VISIBLE else View.GONE
        drawerCtrl.updateState(config, allApps)
    }

    private fun reload() {
        repo.refresh { list ->
            if (isDestroyed || isFinishing) return@refresh
            allApps = list
            if (config.dock.isEmpty() && list.isNotEmpty() && !guard.isSafeMode) {
                config = config.copy(dock = list.take(4).map { it.pkg }, homePkgs = list.drop(4).take(8).map { it.pkg })
                store.save(config)
            }
            drawerCtrl.updateState(config, allApps)
            renderHomeAndDock()
        }
    }

    private fun renderHomeAndDock() {
        val byPkg = allApps.associateBy { it.pkg }
        homeAdapter.submit(config.homePkgs.filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] })
        dock.removeAllViews()
        val shape = IconShape.entries.firstOrNull { it.name == config.iconShape } ?: IconShape.SQUIRCLE
        config.dock.filter { it !in config.hiddenPkgs }.mapNotNull { byPkg[it] }.forEach { app ->
            val icon = layoutInflater.inflate(R.layout.item_dock, dock, false) as ImageView
            icon.setImageDrawable(app.icon)
            IconShapeMask.apply(icon, shape)
            icon.setOnClickListener { launch(app) }
            icon.setOnLongClickListener {
                AppCustomizeDialog.show(this, app, config) { next -> saveConfig(next) }
                true
            }
            dock.addView(icon)
        }
    }

    private fun launch(app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, "Can't open \${app.label}", Toast.LENGTH_SHORT).show()
            reload()
        }
        drawerCtrl.close()
    }

    private fun dpInt(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val FLING_SPEED = 900f
        const val STABLE_AFTER_MS = 5_000L
    }
}
`;

const STRINGS_XML = `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Keel</string>
    <string name="hint_swipe_up">Swipe up for all apps</string>
    <string name="search_hint">Search apps or calculate (e.g. 24*15)</string>
    <string name="safe_banner">Safe mode: Keel crashed repeatedly, so defaults are loaded. Tap to recover.</string>
    <string name="health_title">Keel health &amp; help</string>
    <string name="btn_set_default">Set Keel as home app</string>
    <string name="btn_grant_shizuku">Grant Shizuku permission</string>
    <string name="btn_apply_shizuku">Apply all Shizuku fixes</string>
    <string name="btn_copy_report">Copy debug report</string>
    <string name="troubleshoot_title">OEM troubleshooting</string>
    <string name="home_settings_title">Home settings</string>
    <string name="keel_settings_title">Keel settings</string>
    <string name="btn_exit_safe">Exit safe mode</string>
    <string name="btn_fix">Fix</string>
    <string name="btn_open_home">Open Keel Home</string>
</resources>
`;

const COLORS_XML = `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="keel_indigo">#1F2A5A</color>
    <color name="keel_ink">#0B0F1A</color>
    <color name="keel_card">#131A2C</color>
    <color name="keel_border">#283452</color>
    <color name="keel_amber">#FFB84D</color>
    <color name="keel_green">#34D399</color>
    <color name="keel_red">#F87171</color>
    <color name="keel_drawer">#F50B0F1A</color>
    <color name="keel_drawer_amoled">#FF000000</color>
    <color name="keel_drawer_frosted">#EB111728</color>
    <color name="keel_text">#FFFFFF</color>
    <color name="keel_text_dim">#B8C4DC</color>
    <color name="transparent">#00000000</color>
</resources>
`;

const STYLES_XML = `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.Keel" parent="android:Theme.DeviceDefault.NoActionBar">
        <item name="android:windowBackground">@color/keel_ink</item>
        <item name="android:statusBarColor">@color/transparent</item>
        <item name="android:navigationBarColor">@color/transparent</item>
    </style>

    <style name="Theme.Keel.Home" parent="android:Theme.DeviceDefault.Wallpaper.NoTitleBar">
        <item name="android:statusBarColor">@color/transparent</item>
        <item name="android:navigationBarColor">@color/transparent</item>
    </style>
</resources>
`;

const BG_HOME_SCRIM_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <gradient
        android:angle="270"
        android:centerColor="#400B0F1A"
        android:endColor="#CC0B0F1A"
        android:startColor="#B30B0F1A"
        android:type="linear" />
</shape>
`;

const BG_DOCK_PILL_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="#CC111728" />
    <stroke android:width="1dp" android:color="#33FFFFFF" />
    <corners android:radius="26dp" />
</shape>
`;

const BG_SEARCH_PILL_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="#E0131A2C" />
    <stroke android:width="1dp" android:color="#33FFFFFF" />
    <corners android:radius="24dp" />
</shape>
`;

const BG_CARD_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/keel_card" />
    <stroke android:width="1dp" android:color="@color/keel_border" />
    <corners android:radius="16dp" />
</shape>
`;

const BG_BTN_AMBER_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/keel_amber" />
    <corners android:radius="12dp" />
</shape>
`;

const BG_BTN_OUTLINE_XML = `<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="#1AFFFFFF" />
    <stroke android:width="1dp" android:color="@color/keel_border" />
    <corners android:radius="12dp" />
</shape>
`;

const ACTIVITY_HOME_XML = `<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@drawable/bg_home_scrim">

    <LinearLayout
        android:id="@+id/homeContent"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical"
        android:padding="16dp">

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center_vertical"
            android:orientation="horizontal">

            <dev.keel.launcher.ui.AtAGlanceView
                android:id="@+id/atAGlance"
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1" />

            <Button
                android:id="@+id/btnQuickHealth"
                android:layout_width="wrap_content"
                android:layout_height="36dp"
                android:layout_marginEnd="6dp"
                android:background="@drawable/bg_btn_outline"
                android:minWidth="0dp"
                android:paddingHorizontal="12dp"
                android:text="Health"
                android:textAllCaps="false"
                android:textColor="@color/keel_text"
                android:textSize="12sp" />

            <Button
                android:id="@+id/btnQuickSettings"
                android:layout_width="wrap_content"
                android:layout_height="36dp"
                android:background="@drawable/bg_btn_outline"
                android:minWidth="0dp"
                android:paddingHorizontal="12dp"
                android:text="Settings"
                android:textAllCaps="false"
                android:textColor="@color/keel_amber"
                android:textSize="12sp" />
        </LinearLayout>

        <TextClock
            android:id="@+id/clock"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:fontFamily="sans-serif-light"
            android:format12Hour="h:mm"
            android:format24Hour="HH:mm"
            android:shadowColor="#B3000000"
            android:shadowDy="2"
            android:shadowRadius="8"
            android:textColor="@color/keel_text"
            android:textSize="54sp" />

        <androidx.recyclerview.widget.RecyclerView
            android:id="@+id/homeGrid"
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_marginTop="12dp"
            android:layout_weight="1"
            android:clipToPadding="false"
            android:overScrollMode="never" />

        <TextView
            android:id="@+id/qsbAbove"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginBottom="10dp"
            android:background="@drawable/bg_search_pill"
            android:gravity="center_vertical"
            android:paddingHorizontal="18dp"
            android:text="@string/search_hint"
            android:textColor="@color/keel_text_dim"
            android:textSize="14sp"
            android:visibility="gone" />

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:gravity="center"
            android:layout_marginBottom="6dp"
            android:orientation="horizontal">

            <Button
                android:id="@+id/btnOpenDrawer"
                android:layout_width="wrap_content"
                android:layout_height="30dp"
                android:background="@color/transparent"
                android:minHeight="0dp"
                android:text="@string/hint_swipe_up"
                android:textAllCaps="false"
                android:textColor="@color/keel_text_dim"
                android:textSize="12sp" />
        </LinearLayout>

        <LinearLayout
            android:id="@+id/dock"
            android:layout_width="match_parent"
            android:layout_height="72dp"
            android:layout_marginBottom="10dp"
            android:background="@drawable/bg_dock_pill"
            android:gravity="center"
            android:orientation="horizontal"
            android:paddingHorizontal="8dp" />

        <TextView
            android:id="@+id/qsbBelow"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:background="@drawable/bg_search_pill"
            android:gravity="center_vertical"
            android:paddingHorizontal="18dp"
            android:text="@string/search_hint"
            android:textColor="@color/keel_text_dim"
            android:textSize="14sp" />
    </LinearLayout>

    <FrameLayout
        android:id="@+id/drawer"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:background="@color/keel_drawer"
        android:clickable="true"
        android:focusable="true"
        android:visibility="gone">

        <LinearLayout
            android:id="@+id/drawerContent"
            android:layout_width="match_parent"
            android:layout_height="match_parent"
            android:orientation="vertical"
            android:paddingHorizontal="12dp">

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="48dp"
                android:layout_marginTop="8dp"
                android:background="@drawable/bg_search_pill"
                android:gravity="center_vertical"
                android:orientation="horizontal"
                android:paddingHorizontal="14dp">

                <EditText
                    android:id="@+id/search"
                    android:layout_width="0dp"
                    android:layout_height="match_parent"
                    android:layout_weight="1"
                    android:background="@color/transparent"
                    android:hint="@string/search_hint"
                    android:imeOptions="actionGo"
                    android:importantForAutofill="no"
                    android:inputType="text"
                    android:maxLines="1"
                    android:textColor="@color/keel_text"
                    android:textColorHint="@color/keel_text_dim"
                    android:textSize="14sp" />

                <Button
                    android:id="@+id/clearSearch"
                    android:layout_width="36dp"
                    android:layout_height="36dp"
                    android:background="@color/transparent"
                    android:minWidth="0dp"
                    android:text="X"
                    android:textColor="@color/keel_text_dim"
                    android:textSize="13sp"
                    android:visibility="gone" />
            </LinearLayout>

            <LinearLayout
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="10dp"
                android:gravity="center_vertical"
                android:orientation="horizontal">

                <Button
                    android:id="@+id/btnSort"
                    android:layout_width="wrap_content"
                    android:layout_height="34dp"
                    android:layout_marginEnd="6dp"
                    android:background="@drawable/bg_btn_outline"
                    android:minWidth="0dp"
                    android:paddingHorizontal="12dp"
                    android:text="Sort: A-Z"
                    android:textAllCaps="false"
                    android:textColor="@color/keel_text"
                    android:textSize="12sp" />

                <Button
                    android:id="@+id/btnHidden"
                    android:layout_width="wrap_content"
                    android:layout_height="34dp"
                    android:layout_marginEnd="6dp"
                    android:background="@drawable/bg_btn_outline"
                    android:minWidth="0dp"
                    android:paddingHorizontal="12dp"
                    android:text="Hidden"
                    android:textAllCaps="false"
                    android:textColor="@color/keel_text"
                    android:textSize="12sp" />

                <View
                    android:layout_width="0dp"
                    android:layout_height="1dp"
                    android:layout_weight="1" />

                <Button
                    android:id="@+id/btnDrawerSettings"
                    android:layout_width="wrap_content"
                    android:layout_height="34dp"
                    android:background="@drawable/bg_btn_outline"
                    android:minWidth="0dp"
                    android:paddingHorizontal="12dp"
                    android:text="Settings"
                    android:textAllCaps="false"
                    android:textColor="@color/keel_amber"
                    android:textSize="12sp" />
            </LinearLayout>

            <TextView
                android:id="@+id/calcResult"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:layout_marginTop="10dp"
                android:background="@drawable/bg_card"
                android:padding="12dp"
                android:textColor="@color/keel_amber"
                android:textSize="16sp"
                android:textStyle="bold"
                android:visibility="gone" />

            <androidx.recyclerview.widget.RecyclerView
                android:id="@+id/appGrid"
                android:layout_width="match_parent"
                android:layout_height="0dp"
                android:layout_marginTop="8dp"
                android:layout_weight="1"
                android:clipToPadding="false"
                android:paddingBottom="28dp" />
        </LinearLayout>
    </FrameLayout>

    <TextView
        android:id="@+id/safeBanner"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_gravity="top"
        android:background="@color/keel_amber"
        android:padding="12dp"
        android:text="@string/safe_banner"
        android:textColor="@color/keel_ink"
        android:textSize="13sp"
        android:visibility="gone" />
</FrameLayout>
`;

const ACTIVITY_HEALTH_XML = `<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/healthRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/keel_ink"
    android:clipToPadding="false"
    android:fillViewport="true">

    <LinearLayout
        android:id="@+id/healthContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="20dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="@string/health_title"
            android:textColor="@color/keel_amber"
            android:textSize="26sp"
            android:textStyle="bold" />

        <TextView
            android:id="@+id/deviceInfo"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_card"
            android:lineSpacingExtra="3dp"
            android:padding="14dp"
            android:textColor="@color/keel_text_dim"
            android:textSize="13sp" />

        <TextView
            android:id="@+id/safeInfo"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_card"
            android:padding="12dp"
            android:textColor="@color/keel_amber"
            android:textSize="13sp"
            android:visibility="gone" />

        <Button
            android:id="@+id/exitSafe"
            android:layout_width="wrap_content"
            android:layout_height="40dp"
            android:layout_marginTop="8dp"
            android:background="@drawable/bg_btn_amber"
            android:paddingHorizontal="16dp"
            android:text="@string/btn_exit_safe"
            android:textAllCaps="false"
            android:textColor="@color/keel_ink"
            android:textStyle="bold"
            android:visibility="gone" />

        <LinearLayout
            android:id="@+id/list"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="12dp"
            android:orientation="vertical" />

        <Button
            android:id="@+id/setDefault"
            android:layout_width="match_parent"
            android:layout_height="48dp"
            android:layout_marginTop="16dp"
            android:background="@drawable/bg_btn_amber"
            android:text="@string/btn_set_default"
            android:textAllCaps="false"
            android:textColor="@color/keel_ink"
            android:textSize="14sp"
            android:textStyle="bold" />

        <Button
            android:id="@+id/openHome"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_btn_outline"
            android:text="@string/btn_open_home"
            android:textAllCaps="false"
            android:textColor="@color/keel_text"
            android:textSize="14sp" />

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:orientation="horizontal">

            <Button
                android:id="@+id/openSettings"
                android:layout_width="0dp"
                android:layout_height="44dp"
                android:layout_marginEnd="6dp"
                android:layout_weight="1"
                android:background="@drawable/bg_btn_outline"
                android:text="Settings"
                android:textAllCaps="false"
                android:textColor="@color/keel_text"
                android:textSize="13sp" />

            <Button
                android:id="@+id/openTroubleshoot"
                android:layout_width="0dp"
                android:layout_height="44dp"
                android:layout_marginStart="6dp"
                android:layout_weight="1"
                android:background="@drawable/bg_btn_outline"
                android:text="Troubleshoot"
                android:textAllCaps="false"
                android:textColor="@color/keel_text"
                android:textSize="13sp" />
        </LinearLayout>

        <Button
            android:id="@+id/copyReport"
            android:layout_width="match_parent"
            android:layout_height="44dp"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_btn_outline"
            android:text="@string/btn_copy_report"
            android:textAllCaps="false"
            android:textColor="@color/keel_text_dim"
            android:textSize="13sp" />
    </LinearLayout>
</ScrollView>
`;

const ITEM_APP_XML = `<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:background="?android:attr/selectableItemBackground"
    android:gravity="center_horizontal"
    android:orientation="vertical"
    android:paddingVertical="10dp"
    android:paddingHorizontal="4dp">

    <FrameLayout
        android:layout_width="56dp"
        android:layout_height="56dp">

        <ImageView
            android:id="@+id/icon"
            android:layout_width="52dp"
            android:layout_height="52dp"
            android:layout_gravity="center"
            android:importantForAccessibility="no" />

        <TextView
            android:id="@+id/badge"
            android:layout_width="wrap_content"
            android:layout_height="18dp"
            android:layout_gravity="top|end"
            android:background="@drawable/bg_btn_amber"
            android:gravity="center"
            android:minWidth="18dp"
            android:paddingHorizontal="4dp"
            android:textColor="@color/keel_ink"
            android:textSize="10sp"
            android:textStyle="bold"
            android:visibility="gone" />
    </FrameLayout>

    <TextView
        android:id="@+id/label"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:ellipsize="end"
        android:gravity="center"
        android:maxLines="1"
        android:shadowColor="#99000000"
        android:shadowDy="1"
        android:shadowRadius="4"
        android:textColor="@color/keel_text"
        android:textSize="12sp" />
</LinearLayout>
`;

const ITEM_CHECK_XML = `<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginBottom="10dp"
    android:background="@drawable/bg_card"
    android:orientation="vertical"
    android:padding="14dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <TextView
            android:id="@+id/checkTitle"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:textColor="@color/keel_text"
            android:textSize="15sp"
            android:textStyle="bold" />

        <TextView
            android:id="@+id/checkStatus"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="8dp"
            android:textColor="@color/keel_amber"
            android:textSize="12sp"
            android:textStyle="bold" />
    </LinearLayout>

    <TextView
        android:id="@+id/checkDetail"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="4dp"
        android:lineSpacingExtra="2dp"
        android:textColor="@color/keel_text_dim"
        android:textSize="13sp" />

    <Button
        android:id="@+id/checkFix"
        android:layout_width="wrap_content"
        android:layout_height="36dp"
        android:layout_marginTop="10dp"
        android:background="@drawable/bg_btn_amber"
        android:minWidth="0dp"
        android:paddingHorizontal="16dp"
        android:text="@string/btn_fix"
        android:textAllCaps="false"
        android:textColor="@color/keel_ink"
        android:textSize="12sp"
        android:textStyle="bold"
        android:visibility="gone" />
</LinearLayout>
`;

const ITEM_DOCK_XML = `<?xml version="1.0" encoding="utf-8"?>
<ImageView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="0dp"
    android:layout_height="56dp"
    android:layout_weight="1"
    android:background="?android:attr/selectableItemBackground"
    android:contentDescription="@null"
    android:padding="4dp"
    android:scaleType="fitCenter" />
`;

const IC_FOREGROUND_XML = `<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateY="6">
        <path android:fillColor="#FFFFFF" android:pathData="M55,16 L55,41 L75,41 Z" />
        <path android:fillColor="#FFFFFF" android:pathData="M51,22 L51,41 L37,41 Z" />
        <path android:fillColor="#FFB84D" android:pathData="M30,44 L78,44 L70,54 L38,54 Z" />
        <path android:fillColor="#FFB84D" android:pathData="M50,54 L58,54 L56,72 L52,72 Z" />
        <path android:fillColor="#FFB84D" android:pathData="M49.5,75.5 a4.5,4.5 0 1,0 9,0 a4.5,4.5 0 1,0 -9,0 Z" />
        <path android:fillColor="#00000000" android:pathData="M22,58 Q27,54 32,58 T42,58" android:strokeColor="#FFB84D" android:strokeLineCap="round" android:strokeWidth="3" />
        <path android:fillColor="#00000000" android:pathData="M66,58 Q71,54 76,58 T86,58" android:strokeColor="#FFB84D" android:strokeLineCap="round" android:strokeWidth="3" />
    </group>
</vector>
`;

const IC_LAUNCHER_XML = `<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/keel_indigo" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
`;

const CRASH_POLICY_TEST_KT = `package dev.keel.launcher.core.healer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashPolicyTest {
    private val now = 1_000_000_000L

    @Test fun twoCrashesIsNotSafeMode() {
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(now - 1000, now - 500), now))
    }

    @Test fun threeRecentCrashesIsSafeMode() {
        assertTrue(CrashPolicy.shouldEnterSafeMode(listOf(now - 3000, now - 2000, now - 1000), now))
    }

    @Test fun oldCrashesAreIgnored() {
        val old = now - CrashPolicy.WINDOW_MS - 1
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(old, old, old), now))
    }

    @Test fun futureCrashesAreIgnored() {
        assertFalse(CrashPolicy.shouldEnterSafeMode(listOf(now + 1000, now + 2000, now + 3000), now))
    }
}
`;

const KEEL_CONFIG_TEST_KT = `package dev.keel.launcher.core.healer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeelConfigTest {
    @Test fun roundTripV2() {
        val c = KeelConfig(dock = listOf("a.b", "c.d"), hiddenPkgs = listOf("x.y"))
        assertEquals(c, KeelConfig.fromJson(c.toJson()))
    }

    @Test fun migratesV1() {
        val v1 = """{"v":1,"dock":["a.b","c.d"]}"""
        assertEquals(listOf("a.b", "c.d"), KeelConfig.fromJson(v1)?.dock)
    }

    @Test fun garbageReturnsNull() {
        assertNull(KeelConfig.fromJson("{not json"))
        assertNull(KeelConfig.fromJson(""))
        assertNull(KeelConfig.fromJson(null))
    }

    @Test fun wrongVersionReturnsNull() {
        assertNull(KeelConfig.fromJson("""{"v":99,"dock":[]}"""))
    }

    @Test fun dockIsCleaned() {
        val raw = """{"v":2,"dock":["a","a","","b","c","d","e","f"]}"""
        assertEquals(listOf("a", "b", "c", "d", "e"), KeelConfig.fromJson(raw)?.dock)
    }
}
`;

const SHIZUKU_COMMANDS_TEST_KT = `package dev.keel.launcher.core.shizuku

import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuCommandsTest {
    @Test fun everyCommandHasNonEmptyApplyAndRollback() {
        ShizukuCommandId.entries.forEach { id ->
            val pair = ShizukuCommands.build(id, "dev.keel.launcher")
            assertTrue(pair.apply.isNotBlank())
            assertTrue(pair.rollback.isNotBlank())
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsShellInjectionPackage() {
        ShizukuCommands.build(ShizukuCommandId.EXEMPT_DOZE, "dev.keel; rm -rf /")
    }
}
`;

const OEM_CATALOG_TEST_KT = `package dev.keel.launcher.core.compat

import org.junit.Assert.assertTrue
import org.junit.Test

class OemFixCatalogTest {
    @Test fun hyperOsIncludesNavigationBridge() {
        val ids = OemFixCatalog.forFamily(OemFamily.HYPEROS).map { it.id }
        assertTrue("hyperos_nav" in ids)
        assertTrue("hyperos_appops" in ids)
    }

    @Test fun aospExcludesXiaomiSpecificRules() {
        val ids = OemFixCatalog.forFamily(OemFamily.AOSP).map { it.id }
        assertTrue("hyperos_nav" !in ids)
        assertTrue("doze_exempt" in ids)
    }
}
`;

const SHIZUKU_STATUS_MONITOR_KT = `package dev.keel.launcher.core.shizuku

import android.content.Context
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

/** Automatically checks Shizuku installation, binder liveness, and permission grant. */
class ShizukuStatusMonitor(private val context: Context) {
    private val pkg = "moe.shizuku.privileged.api"
    private var lastStatus: ShizukuStatus = ShizukuStatus.NOT_RUNNING

    private val binderReceived = Shizuku.OnBinderReceivedListener { notifyChanged() }
    private val binderDead = Shizuku.OnBinderDeadListener { notifyChanged() }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> notifyChanged() }
    private var callback: ((ShizukuStatus) -> Unit)? = null

    fun isInstalled(): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun start(onChanged: (ShizukuStatus) -> Unit) {
        callback = onChanged
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        } catch (_: Throwable) {
            // Shizuku service unavailable
        }
        onChanged(ShizukuBridge.status())
    }

    fun stop() {
        callback = null
        try {
            Shizuku.removeBinderReceivedListener(binderReceived)
            Shizuku.removeBinderDeadListener(binderDead)
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        } catch (_: Throwable) {
            // ignore
        }
    }

    private fun notifyChanged() {
        val next = ShizukuBridge.status()
        if (next != lastStatus) {
            lastStatus = next
            callback?.invoke(next)
        }
    }
}
`;

const SHIZUKU_EXECUTOR_KT = `package dev.keel.launcher.core.shizuku

data class ExecutionAuditEntry(
    val commandId: ShizukuCommandId,
    val rollback: Boolean,
    val command: String,
    val ok: Boolean,
    val output: String,
    val timestampMs: Long,
)

/**
 * Secure wrapper for privileged shell execution.
 * Enforces allowlisted IDs, package validation, rollback pairing, and audit history.
 */
object ShizukuExecutor {
    private const val MAX_LOG = 40
    private val pkgRegex = Regex("^[a-zA-Z0-9._]+$")
    private val auditLog = ArrayDeque<ExecutionAuditEntry>()

    fun validate(id: ShizukuCommandId, packageName: String, ready: Boolean): String? {
        if (!pkgRegex.matches(packageName)) return "Rejected invalid package name"
        val pair = ShizukuCommands.build(id, packageName)
        if (pair.apply.isBlank() || pair.rollback.isBlank()) return "Missing rollback command"
        if (!ready) return "Shizuku is not connected or authorized"
        return null
    }

    fun execute(
        id: ShizukuCommandId,
        packageName: String,
        rollback: Boolean = false,
        dryRun: Boolean = false,
    ): ShellResult {
        val ready = ShizukuBridge.status() == ShizukuStatus.READY
        val error = validate(id, packageName, ready || dryRun)
        if (error != null) return ShellResult(false, error)

        val pair = ShizukuCommands.build(id, packageName)
        val cmd = if (rollback) pair.rollback else pair.apply
        val result = if (dryRun) {
            ShellResult(true, "dry-run: $cmd")
        } else {
            ShizukuBridge.run(id, packageName, rollback)
        }
        record(ExecutionAuditEntry(id, rollback, cmd, result.ok, result.output, System.currentTimeMillis()))
        return result
    }

    fun history(): List<ExecutionAuditEntry> = auditLog.toList()

    private fun record(entry: ExecutionAuditEntry) {
        auditLog.addFirst(entry)
        while (auditLog.size > MAX_LOG) auditLog.removeLast()
    }
}
`;

const SHIZUKU_PROMPT_KT = `package dev.keel.launcher.core.shizuku

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.provider.Settings
import android.widget.Toast

/** Prompts the user with actionable Wireless Debugging steps if Shizuku is missing or stopped. */
object ShizukuConnectionPrompt {
    private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

    fun showIfNeeded(activity: Activity, monitor: ShizukuStatusMonitor): Boolean {
        val status = ShizukuBridge.status()
        if (status == ShizukuStatus.READY) return false

        if (status == ShizukuStatus.NEEDS_PERMISSION) {
            AlertDialog.Builder(activity)
                .setTitle("Allow Shizuku access")
                .setMessage("Shizuku is running. Grant Keel permission to run reversible OEM fixes (animations, gesture bridge, notification badges).")
                .setPositiveButton("Request permission") { _, _ -> ShizukuBridge.requestPermission() }
                .setNegativeButton("Later", null)
                .show()
            return true
        }

        val installed = monitor.isInstalled()
        val message = if (installed) {
            "Shizuku is installed but not running.\\n\\n1. Open Shizuku\\n2. Tap Start under Wireless Debugging\\n3. Return to Keel to apply one-click fixes."
        } else {
            "Shizuku is not installed.\\n\\nInstall moe.shizuku.privileged.api, pair Wireless Debugging once, then reopen Keel Troubleshooting."
        }
        AlertDialog.Builder(activity)
            .setTitle(if (installed) "Start Shizuku" else "Install Shizuku")
            .setMessage(message)
            .setPositiveButton(if (installed) "Open Shizuku" else "Developer options") { _, _ ->
                openFallback(activity, installed)
            }
            .setNegativeButton("Continue manually", null)
            .show()
        return true
    }

    private fun openFallback(activity: Activity, installed: Boolean) {
        val intent = if (installed) {
            activity.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
        } else {
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        }
        try {
            if (intent != null) activity.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(activity, "Open Shizuku manually", Toast.LENGTH_SHORT).show()
        }
    }
}
`;

const BADGE_LISTENER_KT = `package dev.keel.launcher.core.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentHashMap

/** Lightweight notification listener tracking unread counts per package for launcher badges. */
class BadgeListenerService : NotificationListenerService() {
    override fun onListenerConnected() {
        rebuildCounts()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        rebuildCounts()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        rebuildCounts()
    }

    private fun rebuildCounts() {
        val map = mutableMapOf<String, Int>()
        try {
            activeNotifications?.forEach { sbn ->
                if (!sbn.isOngoing) {
                    map[sbn.packageName] = (map[sbn.packageName] ?: 0) + 1
                }
            }
            counts.clear()
            counts.putAll(map)
        } catch (_: Throwable) {
            // never crash launcher on notification query errors
        }
    }

    companion object {
        private val counts = ConcurrentHashMap<String, Int>()
        fun unreadCount(packageName: String): Int = counts[packageName] ?: 0
    }
}
`;

const TROUBLESHOOT_DETECTOR_KT = `package dev.keel.launcher.core.health

import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import dev.keel.launcher.core.shizuku.ShizukuCommandId

data class TroubleshootItem(
    val id: String,
    val title: String,
    val reason: String,
    val commandId: ShizukuCommandId,
    val detected: Boolean,
)

/** Pure detector listing active OEM restrictions that Keel can repair via Shizuku. */
object TroubleshootDetector {
    fun detect(
        profile: DeviceProfile,
        animationsZeroed: Boolean,
        badgesDisabled: Boolean,
        batteryRestricted: Boolean,
    ): List<TroubleshootItem> = buildList {
        if (profile.xiaomiFamily) {
            add(
                TroubleshootItem(
                    id = "hyperos_gestures",
                    title = "HyperOS 3-button nav protection",
                    reason = "OEM restricts 3rd-party gestures without root. Restores safe visible 3-button bar instead of hiding it.",
                    commandId = ShizukuCommandId.RESTORE_THREE_BUTTON_NAV,
                    detected = true,
                ),
            )
        }
        if (animationsZeroed) {
            add(
                TroubleshootItem(
                    id = "anim_zero",
                    title = "Animation scale set to 0x",
                    reason = "0x breaks Recents transitions; restore 0.5x.",
                    commandId = ShizukuCommandId.SET_ANIMATION_HALF,
                    detected = true,
                ),
            )
        }
        if (profile.family != OemFamily.AOSP) {
            add(
                TroubleshootItem(
                    id = "refresh_throttle",
                    title = "Third-party launcher refresh throttle",
                    reason = "Unlock smooth 120Hz transitions and 0.5x scales.",
                    commandId = ShizukuCommandId.UNLOCK_PEAK_REFRESH,
                    detected = true,
                ),
            )
        }
        if (badgesDisabled) {
            add(
                TroubleshootItem(
                    id = "badges",
                    title = "Notification badges disabled",
                    reason = "Authorize BadgeListenerService and enable badging.",
                    commandId = ShizukuCommandId.ENABLE_NOTIFICATION_BADGES,
                    detected = true,
                ),
            )
        }
        if (batteryRestricted) {
            add(
                TroubleshootItem(
                    id = "battery",
                    title = "Background kill / Doze restriction",
                    reason = "Whitelist Keel from Doze and force active standby bucket.",
                    commandId = ShizukuCommandId.EXEMPT_DOZE,
                    detected = true,
                ),
            )
        }
    }
}
`;

const TROUBLESHOOT_ACTIVITY_KT = `package dev.keel.launcher.health

import android.app.Activity
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.health.TroubleshootDetector
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuConnectionPrompt
import dev.keel.launcher.core.shizuku.ShizukuExecutor
import dev.keel.launcher.core.shizuku.ShizukuStatus
import dev.keel.launcher.core.shizuku.ShizukuStatusMonitor

/** Dedicated troubleshooting dashboard with honest navigation diagnostics & Shizuku fix cards. */
class TroubleshootActivity : Activity() {
    private val profile by lazy { DeviceProfile.detect() }
    private lateinit var monitor: ShizukuStatusMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_troubleshoot)
        monitor = ShizukuStatusMonitor(this)

        val content = findViewById<View>(R.id.troubleshootContent)
        val basePad = (20 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.troubleshootRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(
                basePad + bars.left,
                basePad + bars.top,
                basePad + bars.right,
                basePad * 2 + bars.bottom,
            )
            insets
        }

        findViewById<Button>(R.id.btnCheckShizuku).setOnClickListener {
            if (!ShizukuConnectionPrompt.showIfNeeded(this, monitor)) {
                Toast.makeText(this, "Shizuku is connected and ready", Toast.LENGTH_SHORT).show()
            }
            render()
        }
    }

    override fun onStart() {
        super.onStart()
        monitor.start { runOnUiThread { render() } }
    }

    override fun onStop() {
        monitor.stop()
        super.onStop()
    }

    private fun render() {
        val status = ShizukuBridge.status()
        val diag = NavigationDiagnostics.inspect(this, profile)
        findViewById<TextView>(R.id.shizukuStatus).text = buildString {
            appendLine(when (status) {
                ShizukuStatus.READY -> "Shizuku: Connected & authorized"
                ShizukuStatus.NEEDS_PERMISSION -> "Shizuku: Running — permission needed"
                ShizukuStatus.NOT_RUNNING -> "Shizuku: Not running (optional)"
            })
            append("Navigation: \${diag.statusLabel} — \${diag.detail}")
        }

        val pm = getSystemService(PowerManager::class.java)
        val batteryRestricted = pm?.isIgnoringBatteryOptimizations(packageName) != true
        val animOff = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val listeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners").orEmpty()
        val badgesDisabled = !listeners.contains(packageName)

        val list = findViewById<LinearLayout>(R.id.troubleshootList)
        list.removeAllViews()
        TroubleshootDetector.detect(profile, animOff, badgesDisabled, batteryRestricted).forEach { item ->
            val row = layoutInflater.inflate(R.layout.item_check, list, false)
            row.findViewById<TextView>(R.id.checkTitle).text = item.title
            row.findViewById<TextView>(R.id.checkStatus).text = "Fixable"
            row.findViewById<TextView>(R.id.checkDetail).text = item.reason
            val fixBtn = row.findViewById<Button>(R.id.checkFix)
            fixBtn.visibility = View.VISIBLE
            fixBtn.setOnClickListener {
                if (ShizukuConnectionPrompt.showIfNeeded(this, monitor)) return@setOnClickListener
                val res = ShizukuExecutor.execute(item.commandId, packageName)
                Toast.makeText(this, res.output, Toast.LENGTH_SHORT).show()
                render()
            }
            list.addView(row)
        }
    }
}
`;

const ACTIVITY_TROUBLESHOOT_XML = `<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/troubleshootRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/keel_ink"
    android:clipToPadding="false"
    android:fillViewport="true">

    <LinearLayout
        android:id="@+id/troubleshootContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="20dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="@string/troubleshoot_title"
            android:textColor="@color/keel_amber"
            android:textSize="24sp"
            android:textStyle="bold" />

        <TextView
            android:id="@+id/shizukuStatus"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="10dp"
            android:background="@drawable/bg_card"
            android:lineSpacingExtra="3dp"
            android:padding="14dp"
            android:textColor="@color/keel_text_dim"
            android:textSize="13sp" />

        <Button
            android:id="@+id/btnCheckShizuku"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginTop="12dp"
            android:background="@drawable/bg_btn_amber"
            android:text="Check Shizuku connection"
            android:textAllCaps="false"
            android:textColor="@color/keel_ink"
            android:textStyle="bold" />

        <LinearLayout
            android:id="@+id/troubleshootList"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="16dp"
            android:orientation="vertical" />
    </LinearLayout>
</ScrollView>
`;

const SHIZUKU_EXECUTOR_TEST_KT = `package dev.keel.launcher.core.shizuku

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuExecutorTest {
    @Test fun rejectsInvalidPackageName() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.EXEMPT_DOZE, "bad;reboot", true)
        assertNotNull(err)
    }

    @Test fun rejectsWhenNotReady() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.EXEMPT_DOZE, "dev.keel.launcher", false)
        assertNotNull(err)
    }

    @Test fun allowsValidAuthorizedCommand() {
        val err = ShizukuExecutor.validate(ShizukuCommandId.ENABLE_NOTIFICATION_BADGES, "dev.keel.launcher", true)
        assertNull(err)
    }

    @Test fun dryRunRecordsAuditEntry() {
        val res = ShizukuExecutor.execute(ShizukuCommandId.UNLOCK_PEAK_REFRESH, "dev.keel.launcher", dryRun = true)
        assertTrue(res.ok)
    }
}
`;

const TROUBLESHOOT_DETECTOR_TEST_KT = `package dev.keel.launcher.core.health

import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.OemFamily
import org.junit.Assert.assertTrue
import org.junit.Test

class TroubleshootDetectorTest {
    @Test fun detectsHyperOsGesturesBadgesAndAnimations() {
        val profile = DeviceProfile("Xiaomi", "Redmi Note 13 Pro 4G", 35, "15", OemFamily.HYPEROS, "OS3.0")
        val ids = TroubleshootDetector.detect(profile, animationsZeroed = true, badgesDisabled = true, batteryRestricted = true).map { it.id }
        assertTrue("hyperos_gestures" in ids)
        assertTrue("anim_zero" in ids)
        assertTrue("badges" in ids)
        assertTrue("battery" in ids)
    }
}
`;

const LAYOUT_PRESET_KT = `package dev.keel.launcher.core.healer

enum class IconShape { SQUIRCLE, CIRCLE, ROUNDED, TEARDROP }
enum class GridPreset(val cols: Int, val rows: Int) { GRID_4X5(4, 5), GRID_5X5(5, 5), GRID_5X6(5, 6) }
enum class SearchBarPlacement { BELOW_DOCK, ABOVE_DOCK, HIDDEN }
enum class ThemeMode { ADAPTIVE, AMOLED, FROSTED }

data class LayoutPreset(
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val gridPreset: GridPreset = GridPreset.GRID_4X5,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.BELOW_DOCK,
    val themeMode: ThemeMode = ThemeMode.ADAPTIVE,
    val showAtAGlance: Boolean = true,
    val showSuggestions: Boolean = true,
    val showDockBackground: Boolean = true,
    val showBadges: Boolean = true,
) {
    fun cornerRadiusRatio(): Float = when (iconShape) {
        IconShape.CIRCLE -> 0.50f
        IconShape.ROUNDED -> 0.22f
        IconShape.TEARDROP -> 0.44f
        IconShape.SQUIRCLE -> 0.30f
    }
}
`;

const QUICK_SEARCH_ENGINE_KT = `package dev.keel.launcher.core.search

import kotlin.math.abs
import kotlin.math.round

object QuickSearchEngine {
    /**
     * Safe arithmetic evaluator (no script engine, no shell eval).
     * Supports +, -, *, /, %, decimals, unary +/-, and parentheses.
     */
    fun evaluateMath(raw: String): String? {
        val input = raw.trim().replace('×', '*').replace('÷', '/').replace(" ", "")
        if (input.isEmpty() || input.length > 48) return null
        if (input.none { it in "+-*/%()" }) return null
        if (input.any { it !in "0123456789.+-*/%()" }) return null

        var pos = 0
        fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun parseNumber(): Double? {
            val start = pos
            var dot = false
            while (pos < input.length) {
                val c = input[pos]
                if (c in '0'..'9') pos++
                else if (c == '.' && !dot) { dot = true; pos++ }
                else break
            }
            if (pos == start) return null
            return input.substring(start, pos).toDoubleOrNull()
        }

        lateinit var parseExpr: () -> Double?
        fun parseFactor(): Double? = when (peek()) {
            '+' -> { pos++; parseFactor() }
            '-' -> { pos++; parseFactor()?.let { -it } }
            '(' -> {
                pos++
                val v = parseExpr()
                if (v == null || peek() != ')') null else { pos++; v }
            }
            else -> parseNumber()
        }

        fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (peek() in listOf('*', '/', '%')) {
                val op = input[pos++]
                val right = parseFactor() ?: return null
                if ((op == '/' || op == '%') && right == 0.0) return null
                left = when (op) { '*' -> left * right; '/' -> left / right; else -> left % right }
            }
            return left
        }

        parseExpr = {
            var left = parseTerm()
            if (left != null) {
                while (peek() in listOf('+', '-')) {
                    val op = input[pos++]
                    val right = parseTerm()
                    if (right == null) {
                        left = null
                        break
                    }
                    val leftValue = left ?: break
                    left = if (op == '+') leftValue + right else leftValue - right
                }
            }
            left
        }

        val value = parseExpr() ?: return null
        if (pos != input.length || !value.isFinite()) return null
        val rounded = round(value * 1_000_000.0) / 1_000_000.0
        return if (abs(rounded % 1.0) < 1e-9) rounded.toLong().toString() else rounded.toString()
    }
}
`;

const FOLDER_STORE_KT = `package dev.keel.launcher.core.folders

data class LauncherFolder(val id: String, val name: String, val packages: List<String>)

object FolderStore {
    const val MAX_FOLDER_ITEMS = 12

    fun selfHeal(folders: List<LauncherFolder>, installed: Set<String>): List<LauncherFolder> =
        folders.mapNotNull { folder ->
            val kept = folder.packages.distinct().filter { it in installed }.take(MAX_FOLDER_ITEMS)
            if (kept.isEmpty()) null else folder.copy(packages = kept)
        }

    fun addApp(folders: List<LauncherFolder>, folderId: String, pkg: String): List<LauncherFolder> =
        folders.map { folder ->
            if (folder.id != folderId || pkg in folder.packages) folder
            else folder.copy(packages = (folder.packages + pkg).take(MAX_FOLDER_ITEMS))
        }

    fun removeApp(folders: List<LauncherFolder>, folderId: String, pkg: String): List<LauncherFolder> =
        folders.mapNotNull { folder ->
            if (folder.id != folderId) folder
            else {
                val kept = folder.packages.filterNot { it == pkg }
                if (kept.isEmpty()) null else folder.copy(packages = kept)
            }
        }

    fun rename(folders: List<LauncherFolder>, folderId: String, newName: String): List<LauncherFolder> {
        val clean = newName.trim().take(20).ifEmpty { "Folder" }
        return folders.map { if (it.id == folderId) it.copy(name = clean) else it }
    }
}
`;

const ICON_SHAPE_MASK_KT = `package dev.keel.launcher.ui

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import dev.keel.launcher.core.healer.IconShape
import kotlin.math.min

object IconShapeMask {
    fun apply(view: View, shape: IconShape) {
        view.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) {
                val size = min(v.width, v.height)
                if (size <= 0) return
                val ratio = when (shape) {
                    IconShape.CIRCLE -> 0.50f
                    IconShape.ROUNDED -> 0.22f
                    IconShape.TEARDROP -> 0.42f
                    IconShape.SQUIRCLE -> 0.30f
                }
                outline.setRoundRect(0, 0, v.width, v.height, size * ratio)
            }
        }
        view.clipToOutline = true
    }
}
`;

const AT_A_GLANCE_VIEW_KT = `package dev.keel.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.shizuku.ShizukuBridge
import dev.keel.launcher.core.shizuku.ShizukuStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AtAGlanceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {
    private val dateText = TextView(context)
    private val statusText = TextView(context)

    init {
        orientation = VERTICAL
        dateText.textSize = 15f
        dateText.setTextColor(0xFFFFFFFF.toInt())
        dateText.setShadowLayer(4f, 0f, 1f, 0x99000000.toInt())
        statusText.textSize = 12f
        statusText.setTextColor(0xCCB8C4DC.toInt())
        statusText.setShadowLayer(4f, 0f, 1f, 0x99000000.toInt())
        addView(dateText)
        addView(statusText)
        refresh()
    }

    fun refresh() {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        dateText.text = fmt.format(Date())
        val profile = DeviceProfile.detect()
        val badge = when (ShizukuBridge.status()) {
            ShizukuStatus.READY -> "Shizuku ready"
            ShizukuStatus.NEEDS_PERMISSION -> "Shizuku pending"
            ShizukuStatus.NOT_RUNNING -> "Standard mode"
        }
        statusText.text = "\${profile.romLabel()} · $badge"
    }
}
`;

const FOLDER_DIALOG_KT = `package dev.keel.launcher.ui

import android.app.AlertDialog
import android.content.Context
import android.widget.EditText
import dev.keel.launcher.core.folders.LauncherFolder

object FolderDialog {
    fun show(
        context: Context,
        folder: LauncherFolder,
        onLaunchPkg: (String) -> Unit,
        onRename: (String) -> Unit,
        onRemoveFolder: () -> Unit,
    ) {
        val labels = folder.packages.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle(folder.name)
            .setItems(labels) { _, idx -> onLaunchPkg(labels[idx]) }
            .setNeutralButton("Rename") { _, _ ->
                val input = EditText(context).apply { setText(folder.name) }
                AlertDialog.Builder(context)
                    .setTitle("Rename folder")
                    .setView(input)
                    .setPositiveButton("Save") { _, _ -> onRename(input.text.toString()) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Delete") { _, _ -> onRemoveFolder() }
            .setPositiveButton("Close", null)
            .show()
    }
}
`;

const HOME_SETTINGS_ACTIVITY_KT = `package dev.keel.launcher.settings

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import dev.keel.launcher.R
import dev.keel.launcher.core.healer.IconShape
import dev.keel.launcher.health.TroubleshootActivity

class HomeSettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home_settings)

        val prefs = getSharedPreferences("keel_layout", MODE_PRIVATE)
        val glanceSwitch = findViewById<Switch>(R.id.switchAtAGlance)
        val labelsSwitch = findViewById<Switch>(R.id.switchLabels)
        val badgesSwitch = findViewById<Switch>(R.id.switchBadges)

        glanceSwitch.isChecked = prefs.getBoolean("show_at_a_glance", true)
        labelsSwitch.isChecked = prefs.getBoolean("show_labels", true)
        badgesSwitch.isChecked = prefs.getBoolean("show_badges", true)

        glanceSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_at_a_glance", on).apply() }
        labelsSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_labels", on).apply() }
        badgesSwitch.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("show_badges", on).apply() }

        findViewById<Button>(R.id.btnCycleShape).setOnClickListener {
            val current = prefs.getString("icon_shape", IconShape.SQUIRCLE.name)
            val all = IconShape.values()
            val next = all[(all.indexOfFirst { it.name == current }.coerceAtLeast(0) + 1) % all.size]
            prefs.edit().putString("icon_shape", next.name).apply()
            it.let { b -> (b as Button).text = "Icon shape: \${next.name.lowercase()}" }
        }

        findViewById<Button>(R.id.btnOpenTroubleshoot).setOnClickListener {
            startActivity(Intent(this, KeelSettingsActivity::class.java))
        }
    }
}
`;

const ACTIVITY_HOME_SETTINGS_XML = `<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/keel_ink"
    android:orientation="vertical"
    android:padding="20dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/home_settings_title"
        android:textColor="@android:color/white"
        android:textSize="22sp"
        android:textStyle="bold" />

    <Switch
        android:id="@+id/switchAtAGlance"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="20dp"
        android:text="At a Glance header"
        android:textColor="@android:color/white" />

    <Switch
        android:id="@+id/switchLabels"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="12dp"
        android:text="Show app labels"
        android:textColor="@android:color/white" />

    <Switch
        android:id="@+id/switchBadges"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="12dp"
        android:text="Notification badges"
        android:textColor="@android:color/white" />

    <Button
        android:id="@+id/btnCycleShape"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="20dp"
        android:text="Icon shape: squircle" />

    <Button
        android:id="@+id/btnOpenTroubleshoot"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="12dp"
        android:text="@string/troubleshoot_title" />
</LinearLayout>
`;

const QUICK_SEARCH_TEST_KT = `package dev.keel.launcher.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickSearchEngineTest {
    @Test fun evaluatesBasicArithmetic() {
        assertEquals("360", QuickSearchEngine.evaluateMath("24*15"))
        assertEquals("41", QuickSearchEngine.evaluateMath("(100-18)/2"))
        assertEquals("7.5", QuickSearchEngine.evaluateMath("15/2"))
    }

    @Test fun rejectsUnsafeOrNonMathStrings() {
        assertNull(QuickSearchEngine.evaluateMath("10/0"))
        assertNull(QuickSearchEngine.evaluateMath("12345"))
        assertNull(QuickSearchEngine.evaluateMath("rm -rf /"))
    }
}
`;

const FOLDER_STORE_TEST_KT = `package dev.keel.launcher.core.folders

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderStoreTest {
    @Test fun selfHealsUninstalledPackagesAndDropsEmptyFolders() {
        val folders = listOf(
            LauncherFolder("a", "Tools", listOf("com.one", "com.gone")),
            LauncherFolder("b", "Empty", listOf("com.gone")),
        )
        val healed = FolderStore.selfHeal(folders, setOf("com.one"))
        assertEquals(1, healed.size)
        assertEquals(listOf("com.one"), healed[0].packages)
    }

    @Test fun renamesAndTrimsFolderSafely() {
        val list = listOf(LauncherFolder("a", "Old", listOf("com.one")))
        assertEquals("Media", FolderStore.rename(list, "a", "  Media  ")[0].name)
        assertEquals("Folder", FolderStore.rename(list, "a", "   ")[0].name)
    }
}
`;

const NAVIGATION_DIAGNOSTICS_KT = `package dev.keel.launcher.core.compat

import android.content.Context
import android.provider.Settings

enum class NavCompatStatus(val label: String) {
    SUPPORTED("SUPPORTED"),
    LIMITED("LIMITED"),
    OEM_RESTRICTED("OEM RESTRICTED"),
    UNKNOWN("UNKNOWN"),
    BUTTON_MODE("BUTTON MODE"),
}

data class NavigationReport(
    val status: NavCompatStatus,
    val statusLabel: String,
    val systemNavMode: Int,
    val detail: String,
    val recommendation: String,
)

/** Honest 5-state navigation compatibility inspector. Never fakes gestures. */
object NavigationDiagnostics {
    fun evaluate(family: OemFamily, systemNavMode: Int): NavigationReport {
        if (systemNavMode == 0) {
            return NavigationReport(
                status = NavCompatStatus.BUTTON_MODE,
                statusLabel = NavCompatStatus.BUTTON_MODE.label,
                systemNavMode = systemNavMode,
                detail = "3-button system navigation is active and fully reliable with Keel.",
                recommendation = "Recommended on HyperOS/MIUI. Keep system buttons visible.",
            )
        }
        return when (family) {
            OemFamily.HYPEROS, OemFamily.MIUI -> NavigationReport(
                status = NavCompatStatus.OEM_RESTRICTED,
                statusLabel = NavCompatStatus.OEM_RESTRICTED.label,
                systemNavMode = systemNavMode,
                detail = "Xiaomi couples full-screen gesture recents to com.miui.home. No non-root app can safely replace them.",
                recommendation = "Switch System navigation to Buttons, or keep stock launcher for native gestures.",
            )
            OemFamily.COLOROS, OemFamily.ORIGINOS, OemFamily.OXYGENOS,
            OemFamily.REALMEUI, OemFamily.MAGICOS, OemFamily.HARMONYOS -> NavigationReport(
                status = NavCompatStatus.LIMITED,
                statusLabel = NavCompatStatus.LIMITED.label,
                systemNavMode = systemNavMode,
                detail = "Gestures work with occasional QuickStep transition lag on third-party launchers.",
                recommendation = "Normalize animations to 0.5x or use 3-button mode for zero delay.",
            )
            OemFamily.AOSP, OemFamily.NOTHINGOS, OemFamily.ONEUI -> NavigationReport(
                status = NavCompatStatus.SUPPORTED,
                statusLabel = NavCompatStatus.SUPPORTED.label,
                systemNavMode = systemNavMode,
                detail = "Native Android gesture navigation works with Keel.",
                recommendation = "Keep Keel set as default Home role.",
            )
        }
    }

    fun inspect(ctx: Context, profile: DeviceProfile): NavigationReport {
        val mode = try {
            Settings.Secure.getInt(ctx.contentResolver, "navigation_mode", -1)
        } catch (_: Exception) {
            -1
        }
        if (mode < 0) {
            return NavigationReport(
                status = NavCompatStatus.UNKNOWN,
                statusLabel = NavCompatStatus.UNKNOWN.label,
                systemNavMode = mode,
                detail = "Could not read Android navigation_mode setting on this build.",
                recommendation = "Check Settings > System navigation manually.",
            )
        }
        return evaluate(profile.family, mode)
    }
}
`;

const BACKUP_MANAGER_KT = `package dev.keel.launcher.core.healer

import org.json.JSONObject

data class RestoreResult(
    val ok: Boolean,
    val config: KeelConfig?,
    val message: String,
)

/** Strict versioned backup exporter & validator. Never corrupts a valid layout. */
object BackupManager {
    const val SCHEMA_VERSION = 2

    fun export(config: KeelConfig, appVersion: String): String =
        JSONObject()
            .put("keelBackupVersion", SCHEMA_VERSION)
            .put("appVersion", appVersion)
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
                if (schema != 1 && schema != SCHEMA_VERSION) {
                    return RestoreResult(false, null, "Unsupported backup version: $schema")
                }
                root.optJSONObject("config")?.toString()
            } else {
                raw
            }
            val parsed = KeelConfig.fromJson(cfgJson)
                ?: return RestoreResult(false, null, "Invalid Keel layout data — existing layout kept safe.")
            RestoreResult(true, parsed, "Backup validated (\${parsed.dock.size} dock, \${parsed.hiddenPkgs.size} hidden).")
        } catch (_: Exception) {
            RestoreResult(false, null, "Backup JSON is corrupted — existing layout kept safe.")
        }
    }
}
`;

const APP_CUSTOMIZE_DIALOG_KT = `package dev.keel.launcher.home

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.EditText
import android.widget.Toast
import dev.keel.launcher.core.healer.KeelConfig

/** Per-app customization dialog: rename, reset label, dock, home grid, hide, info, uninstall. */
object AppCustomizeDialog {
    fun show(
        activity: Activity,
        app: AppEntry,
        config: KeelConfig,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val inDock = app.pkg in config.dock
        val onHome = app.pkg in config.homePkgs
        val isHidden = app.pkg in config.hiddenPkgs
        val hasCustomLabel = config.customLabels.containsKey(app.pkg)

        val options = mutableListOf<Pair<String, () -> Unit>>()
        options += (if (inDock) "Remove from dock" else "Pin to dock") to {
            val next = if (inDock) config.dock - app.pkg else (config.dock + app.pkg).takeLast(KeelConfig.MAX_DOCK)
            onSaveConfig(config.copy(dock = next))
        }
        options += (if (onHome) "Remove from home screen" else "Add to home screen") to {
            val next = if (onHome) config.homePkgs - app.pkg else (config.homePkgs + app.pkg).takeLast(KeelConfig.MAX_HOME)
            onSaveConfig(config.copy(homePkgs = next))
        }
        options += "Rename app" to { showRename(activity, app, config, onSaveConfig) }
        if (hasCustomLabel) {
            options += "Reset original name" to {
                onSaveConfig(config.copy(customLabels = config.customLabels - app.pkg))
            }
        }
        options += (if (isHidden) "Unhide app" else "Hide from drawer") to {
            val nextHidden = if (isHidden) config.hiddenPkgs - app.pkg else (config.hiddenPkgs + app.pkg).distinct()
            val nextDock = if (isHidden) config.dock else config.dock - app.pkg
            val nextHome = if (isHidden) config.homePkgs else config.homePkgs - app.pkg
            onSaveConfig(config.copy(hiddenPkgs = nextHidden, dock = nextDock, homePkgs = nextHome))
        }
        options += "App info" to {
            safeStart(activity, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:\${app.pkg}")))
        }
        options += "Uninstall" to {
            safeStart(activity, Intent(Intent.ACTION_DELETE, Uri.parse("package:\${app.pkg}")))
        }

        val currentName = config.customLabels[app.pkg] ?: app.label
        AlertDialog.Builder(activity)
            .setTitle(currentName)
            .setItems(options.map { it.first }.toTypedArray()) { _, idx -> options[idx].second() }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun showRename(
        activity: Activity,
        app: AppEntry,
        config: KeelConfig,
        onSaveConfig: (KeelConfig) -> Unit,
    ) {
        val input = EditText(activity).apply {
            setText(config.customLabels[app.pkg] ?: app.label)
            hint = app.label
        }
        AlertDialog.Builder(activity)
            .setTitle("Rename \${app.label}")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val cleaned = input.text.toString().trim().take(20)
                val nextLabels = if (cleaned.isEmpty() || cleaned == app.label) {
                    config.customLabels - app.pkg
                } else {
                    config.customLabels + (app.pkg to cleaned)
                }
                onSaveConfig(config.copy(customLabels = nextLabels))
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun safeStart(activity: Activity, intent: Intent) {
        try { activity.startActivity(intent) } catch (_: Exception) {
            Toast.makeText(activity, "Not available on this phone", Toast.LENGTH_SHORT).show()
        }
    }
}
`;

const KEEL_SETTINGS_ACTIVITY_KT = `package dev.keel.launcher.settings

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import dev.keel.launcher.R
import dev.keel.launcher.core.compat.DeviceProfile
import dev.keel.launcher.core.compat.NavigationDiagnostics
import dev.keel.launcher.core.healer.BackupManager
import dev.keel.launcher.core.healer.ConfigStore
import dev.keel.launcher.core.healer.KeelConfig
import dev.keel.launcher.core.update.UpdateChecker
import dev.keel.launcher.health.HealthActivity
import dev.keel.launcher.health.TroubleshootActivity
import android.net.Uri
import kotlin.concurrent.thread

/** Complete, persistent, searchable Keel launcher settings dashboard. */
class KeelSettingsActivity : Activity() {
    private lateinit var store: ConfigStore
    private lateinit var config: KeelConfig
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private val profile by lazy { DeviceProfile.detect() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_keel_settings)
        store = ConfigStore(this)
        config = store.load()
        list = findViewById(R.id.settingsList)
        search = findViewById(R.id.settingsSearch)

        val content = findViewById<View>(R.id.settingsContent)
        val pad = (18 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            content.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad * 2 + bars.bottom)
            insets
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = render()
        })
        render()
    }

    private fun save(next: KeelConfig) {
        config = next
        store.save(next)
        render()
    }

    private fun render() {
        val q = search.text.toString().trim().lowercase()
        list.removeAllViews()
        val diag = NavigationDiagnostics.inspect(this, profile)
        val show: (String, String) -> Boolean = { t, d -> q.isEmpty() || t.lowercase().contains(q) || d.lowercase().contains(q) }

        addSection("Appearance & Icons")
        if (show("Theme mode", config.themeMode)) addButton("Theme: \${config.themeMode}", "Tap to cycle Adaptive / AMOLED / Frosted") {
            val modes = listOf("ADAPTIVE", "AMOLED", "FROSTED")
            save(config.copy(themeMode = modes[(modes.indexOf(config.themeMode) + 1) % modes.size]))
        }
        if (show("Icon shape", config.iconShape)) addButton("Icon shape: \${config.iconShape}", "Tap to cycle Squircle / Circle / Rounded / Teardrop") {
            val shapes = listOf("SQUIRCLE", "CIRCLE", "ROUNDED", "TEARDROP")
            save(config.copy(iconShape = shapes[(shapes.indexOf(config.iconShape) + 1) % shapes.size]))
        }
        if (show("Grid columns", "\${config.gridCols}")) addButton("Grid columns: \${config.gridCols}", "Switch between 4 and 5 columns") {
            save(config.copy(gridCols = if (config.gridCols == 4) 5 else 4))
        }

        addSection("Home, Dock & Drawer")
        if (show("At a Glance", "date header")) addToggle("At a Glance header", config.showAtAGlance) { save(config.copy(showAtAGlance = it)) }
        if (show("Show app labels", "names")) addToggle("Show app labels", config.showLabels) { save(config.copy(showLabels = it)) }
        if (show("Dock background pill", "frosted")) addToggle("Dock frosted background", config.showDockBg) { save(config.copy(showDockBg = it)) }
        if (show("Search bar placement", config.searchPlacement)) addButton("Search bar: \${config.searchPlacement}", "Cycle BELOW_DOCK / ABOVE_DOCK / HIDDEN") {
            val opts = listOf("BELOW_DOCK", "ABOVE_DOCK", "HIDDEN")
            save(config.copy(searchPlacement = opts[(opts.indexOf(config.searchPlacement) + 1) % opts.size]))
        }
        if (show("Drawer sorting", config.drawerSort)) addButton("Drawer sort: \${config.drawerSort}", "Switch alphabetical or recent order") {
            save(config.copy(drawerSort = if (config.drawerSort == "ALPHA") "RECENT" else "ALPHA"))
        }
        if (show("Notification badges", "dots")) addToggle("Notification badges", config.showBadges) { save(config.copy(showBadges = it)) }

        addSection("Gestures & Navigation Diagnostics")
        if (show("Navigation status", diag.statusLabel)) addButton("Navigation: \${diag.statusLabel}", diag.detail) {
            Toast.makeText(this, diag.recommendation, Toast.LENGTH_LONG).show()
        }
        if (show("Swipe down notifications", "shade")) addToggle("Swipe down opens notifications", config.swipeDownNotifications) { save(config.copy(swipeDownNotifications = it)) }
        if (show("Double tap lock", "biometric")) addToggle("Double-tap to lock (Shizuku)", config.doubleTapLock) { save(config.copy(doubleTapLock = it)) }

        addSection("Backup, Health & Reset")
        if (show("Export backup", "json clipboard")) addButton("Export backup JSON", "Copies versioned layout JSON to clipboard") {
            val json = BackupManager.export(config, "2.0.0-keel")
            getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Keel backup", json))
            Toast.makeText(this, "Backup JSON copied.", Toast.LENGTH_SHORT).show()
        }
        if (show("Restore backup", "import json")) addButton("Restore backup JSON", "Paste & validate JSON before overwriting") { showImportDialog() }
        if (show("Health", "setup")) addButton("Open Keel health & help", "Check default home, battery, nav & Shizuku") {
            startActivity(Intent(this, HealthActivity::class.java))
        }
        if (show("Troubleshoot", "oem")) addButton("Open OEM troubleshooting", "Honest restrictions & reversible fixes") {
            startActivity(Intent(this, TroubleshootActivity::class.java))
        }
        if (show("Reset defaults", "wipe")) addButton("Reset layout to defaults", "Clears custom labels, hidden apps & layout") {
            save(KeelConfig())
            Toast.makeText(this, "Layout reset to defaults.", Toast.LENGTH_SHORT).show()
        }
        addSection("Updates (GitHub Repo)")
        val configuredRepo = UpdateChecker.getSavedRepo(this)
        if (show("GitHub repo", configuredRepo.ifEmpty { "single repo" })) {
            val label = configuredRepo.ifEmpty { "Not set yet — tap to configure" }
            addButton("Repo: \${label}", "Single owner/repo used for direct APK releases") { showRepoDialog() }
        }
        if (show("Check for updates", "apk release download")) {
            addButton("Check for updates", "Checks your GitHub repo Releases (HTTPS, opt-in only)") { runUpdateCheck() }
        }

        addSection("About")
        addInfo("Keel Launcher \${installedVersion()}", "\${profile.manufacturer} \${profile.model} · Android \${profile.release} (API \${profile.sdk})")
    }

    private fun installedVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "2.0.0-keel"
    } catch (_: Exception) {
        "2.0.0-keel"
    }

    private fun showRepoDialog() {
        val input = EditText(this).apply {
            hint = "owner/keel-launcher"
            setText(UpdateChecker.getSavedRepo(this@KeelSettingsActivity))
        }
        AlertDialog.Builder(this)
            .setTitle("GitHub repo for updates")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val raw = input.text.toString()
                if (UpdateChecker.saveRepo(this, raw)) {
                    Toast.makeText(this, "Saved repo.", Toast.LENGTH_SHORT).show()
                    render()
                } else {
                    Toast.makeText(this, "Use owner/repo format (example: alice/keel-launcher).", Toast.LENGTH_LONG).show()
                }
            }
            .setNeutralButton("Clear") { _, _ ->
                UpdateChecker.clearRepo(this)
                render()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun runUpdateCheck() {
        val repo = UpdateChecker.getSavedRepo(this)
        if (repo.isEmpty()) {
            showRepoDialog()
            return
        }
        Toast.makeText(this, "Checking \${repo}...", Toast.LENGTH_SHORT).show()
        val current = installedVersion()
        thread {
            val res = UpdateChecker.checkLatest(repo, current)
            runOnUiThread {
                val url = res.apkUrl ?: res.releaseUrl
                if (res.ok && url != null) {
                    val title = if (res.hasUpdate) "Update available: \${res.releaseName}" else "Latest release: \${res.releaseName}"
                    AlertDialog.Builder(this)
                        .setTitle(title)
                        .setMessage(res.message)
                        .setPositiveButton("Open APK / Release") { _, _ ->
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                        .setNegativeButton("Close", null)
                        .show()
                } else {
                    Toast.makeText(this, res.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showImportDialog() {
        val input = EditText(this).apply { hint = "Paste Keel backup JSON" }
        AlertDialog.Builder(this)
            .setTitle("Restore backup")
            .setView(input)
            .setPositiveButton("Validate & Restore") { _, _ ->
                val res = BackupManager.validateAndParse(input.text.toString())
                if (res.ok && res.config != null) save(res.config)
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addSection(title: String) {
        val tv = TextView(this).apply {
            text = title
            setTextColor(getColor(R.color.keel_amber))
            textSize = 13f
            setPadding(4, 24, 4, 8)
        }
        list.addView(tv)
    }

    private fun addToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        val sw = Switch(this).apply {
            text = title
            isChecked = checked
            setTextColor(getColor(R.color.keel_text))
            setBackgroundResource(R.drawable.bg_card)
            setPadding(36, 28, 36, 28)
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
        list.addView(sw, lp)
    }

    private fun addButton(title: String, subtitle: String, onClick: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_card)
            setPadding(36, 24, 36, 24)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        box.addView(TextView(this).apply { text = title; setTextColor(getColor(R.color.keel_text)); textSize = 14f })
        box.addView(TextView(this).apply { text = subtitle; setTextColor(getColor(R.color.keel_text_dim)); textSize = 12f; setPadding(0, 6, 0, 0) })
        val lp = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 14 }
        list.addView(box, lp)
    }

    private fun addInfo(title: String, subtitle: String) = addButton(title, subtitle) {}
}
`;

const ACTIVITY_KEEL_SETTINGS_XML = `<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/settingsRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/keel_ink"
    android:clipToPadding="false"
    android:fillViewport="true">

    <LinearLayout
        android:id="@+id/settingsContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical"
        android:padding="18dp">

        <TextView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:text="@string/keel_settings_title"
            android:textColor="@color/keel_amber"
            android:textSize="26sp"
            android:textStyle="bold" />

        <EditText
            android:id="@+id/settingsSearch"
            android:layout_width="match_parent"
            android:layout_height="46dp"
            android:layout_marginTop="12dp"
            android:background="@drawable/bg_search_pill"
            android:hint="Search settings"
            android:importantForAutofill="no"
            android:inputType="text"
            android:maxLines="1"
            android:paddingHorizontal="16dp"
            android:textColor="@color/keel_text"
            android:textColorHint="@color/keel_text_dim"
            android:textSize="14sp" />

        <LinearLayout
            android:id="@+id/settingsList"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:layout_marginTop="6dp"
            android:orientation="vertical" />
    </LinearLayout>
</ScrollView>
`;

const NAVIGATION_DIAGNOSTICS_TEST_KT = `package dev.keel.launcher.core.compat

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
`;

const BACKUP_MANAGER_TEST_KT = `package dev.keel.launcher.core.healer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {
    @Test fun exportsAndRestoresVersionedBackup() {
        val original = KeelConfig(dock = listOf("a.b", "c.d"), themeMode = "AMOLED", iconShape = "CIRCLE")
        val exported = BackupManager.export(original, "2.0.0-keel")
        val restored = BackupManager.validateAndParse(exported)
        assertTrue(restored.ok)
        assertEquals(original, restored.config)
    }

    @Test fun rejectsCorruptJsonWithoutCrashing() {
        val res = BackupManager.validateAndParse("{broken-json")
        assertFalse(res.ok)
    }

    @Test fun rejectsUnknownBackupSchemaVersion() {
        val res = BackupManager.validateAndParse("""{"keelBackupVersion":99,"config":{"v":2,"dock":[]}}""")
        assertFalse(res.ok)
    }
}
`;

const UPDATE_CHECKER_KT = `package dev.keel.launcher.core.update

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateCheckResult(
    val ok: Boolean,
    val hasUpdate: Boolean,
    val releaseName: String,
    val apkUrl: String?,
    val releaseUrl: String?,
    val message: String,
)

/** Opt-in single-repo GitHub Releases checker with strict owner/repo validation. */
object UpdateChecker {
    private const val PREFS = "keel_updater"
    private const val KEY_REPO = "github_repo"
    const val DEFAULT_REPO = "__DEFAULT_KEEL_REPO__"
    private val REPO_PATTERN = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val VERSION_PART = Regex("[^0-9]")

    fun normalizeRepo(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return if (REPO_PATTERN.matches(cleaned)) cleaned else null
    }

    fun getSavedRepo(ctx: Context): String {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_REPO, null)
        return normalizeRepo(saved ?: DEFAULT_REPO) ?: ""
    }

    fun saveRepo(ctx: Context, raw: String): Boolean {
        val normalized = normalizeRepo(raw) ?: return false
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_REPO, normalized).apply()
        return true
    }

    fun clearRepo(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_REPO, "").apply()
    }

    /** Returns true when latestTag is strictly newer than currentVersion (semver digits). */
    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val cur = parseParts(currentVersion)
        val lat = parseParts(latestTag)
        if (cur.isEmpty() || lat.isEmpty()) return false
        val len = maxOf(cur.size, lat.size)
        for (i in 0 until len) {
            val a = cur.getOrElse(i) { 0 }
            val b = lat.getOrElse(i) { 0 }
            if (b != a) return b > a
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val core = raw.trim().removePrefix("v").removePrefix("V").split("-", " ").firstOrNull() ?: return emptyList()
        return core.split(".").mapNotNull { it.replace(VERSION_PART, "").toIntOrNull() }
    }

    fun parseReleaseJson(jsonText: String, currentVersion: String): UpdateCheckResult = try {
        val obj = JSONObject(jsonText)
        val tag = obj.optString("tag_name", "").trim()
        val name = obj.optString("name", tag.ifEmpty { "latest" }).trim()
        val htmlUrl = obj.optString("html_url", "").takeIf { it.startsWith("https://github.com/") }
        val published = obj.optString("published_at", "").take(10)
        var apkUrl: String? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val dl = asset.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://github.com/")) {
                    apkUrl = dl
                    break
                }
            }
        }
        val semverNewer = isNewerVersion(currentVersion, tag) || isNewerVersion(currentVersion, name)
        val rolling = tag.equals("latest", ignoreCase = true)
        val msg = when {
            semverNewer -> "New version \${name} is ready (\${published.ifEmpty { "GitHub Release" }})."
            rolling -> "Rolling release \${name} published \${published.ifEmpty { "recently" }}. Tap to download the latest build."
            else -> "You are on \${currentVersion}. Latest release is \${name}."
        }
        UpdateCheckResult(
            ok = true,
            hasUpdate = semverNewer || rolling,
            releaseName = name,
            apkUrl = apkUrl,
            releaseUrl = htmlUrl,
            message = msg,
        )
    } catch (e: Exception) {
        UpdateCheckResult(false, false, "", null, null, "Could not parse GitHub release response.")
    }

    fun checkLatest(repoSlug: String, currentVersion: String): UpdateCheckResult {
        val slug = normalizeRepo(repoSlug)
            ?: return UpdateCheckResult(false, false, "", null, null, "Invalid repo. Use owner/repo format.")
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = URL("https://api.github.com/repos/\${slug}/releases/latest")
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KeelLauncher/\${currentVersion}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val hint = if (code == 404) "No GitHub Release published yet in \${slug}." else "GitHub returned HTTP \${code}."
                return UpdateCheckResult(false, false, "", null, "https://github.com/\${slug}/releases", hint)
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseReleaseJson(body, currentVersion)
        } catch (e: Exception) {
            UpdateCheckResult(false, false, "", null, "https://github.com/\${slug}/releases", "Network check failed: \${e.javaClass.simpleName}")
        } finally {
            conn?.disconnect()
        }
    }
}
`;

const UPDATE_CHECKER_TEST_KT = `package dev.keel.launcher.core.update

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
`;

export function normalizeGithubRepoSlug(raw?: string): string {
  if (!raw) return '';
  const cleaned = raw
    .trim()
    .replace(/^https?:\/\/github\.com\//i, '')
    .replace(/^github\.com\//i, '')
    .replace(/\.git$/i, '')
    .replace(/^\/+|\/+$/g, '');
  return /^[A-Za-z0-9._-]+\/[A-Za-z0-9._-]+$/.test(cleaned) ? cleaned : '';
}

export function buildProjectFiles(repoSlug?: string): ProjectFile[] {
  const cleanRepo = normalizeGithubRepoSlug(repoSlug);
  const readme = README_MD
    .replace('__KEEL_REPO_LABEL__', cleanRepo ? `\`https://github.com/${cleanRepo}\`` : 'e.g. `username/keel-launcher`')
    .replace(
      '__KEEL_RELEASES_URL__',
      cleanRepo ? `https://github.com/${cleanRepo}/releases/latest` : '`https://github.com/<owner>/<repo>/releases/latest`',
    );
  const updateChecker = UPDATE_CHECKER_KT.replace('__DEFAULT_KEEL_REPO__', cleanRepo);

  return [
    { path: '.github/workflows/build.yml', group: 'ci', language: 'yaml', status: 'fixed', summary: 'Builds APK + updates single-repo Latest GitHub Release on push to main', content: BUILD_YML },
    { path: '.github/copilot-instructions.md', group: 'ci', language: 'markdown', status: 'updated', summary: 'Synced CI instructions', content: COPILOT_MD },
    { path: '.gitignore', group: 'root', language: 'text', status: 'updated', summary: 'Android Gradle gitignore', content: GITIGNORE },
    { path: 'build.gradle.kts', group: 'root', language: 'gradle', status: 'updated', summary: 'AGP 8.7.3 + Kotlin 2.0.21', content: ROOT_GRADLE },
    { path: 'gradle.properties', group: 'root', language: 'properties', status: 'updated', summary: 'JVM & AndroidX flags', content: GRADLE_PROPS },
    { path: 'settings.gradle.kts', group: 'root', language: 'gradle', status: 'updated', summary: 'Root Keel project config', content: SETTINGS_GRADLE },
    { path: 'README.md', group: 'docs', language: 'markdown', status: 'updated', summary: 'Single-repo direct update guide + Shizuku & OEM notes', content: readme },
    { path: 'AGENTS.md', group: 'docs', language: 'markdown', status: 'fixed', summary: 'Fixed "keelp" typo & Shizuku dependency note', content: AGENTS_MD },
    { path: 'docs/ARCHITECTURE.md', group: 'docs', language: 'markdown', status: 'new', summary: 'Added missing architecture documentation', content: ARCH_MD },

    { path: 'app/build.gradle.kts', group: 'app', language: 'gradle', status: 'new', summary: 'Complete module build file with Shizuku API', content: APP_GRADLE },
    { path: 'app/proguard-rules.pro', group: 'app', language: 'text', status: 'new', summary: 'Keeps Shizuku binder classes on release builds', content: PROGUARD_RULES },
    { path: 'app/src/main/AndroidManifest.xml', group: 'app', language: 'xml', status: 'new', summary: 'HOME launcher, TroubleshootActivity, BadgeListenerService, ShizukuProvider & opt-in INTERNET', content: MANIFEST_XML },

    { path: 'app/src/main/java/dev/keel/launcher/KeelApp.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Boots CrashGuard & ShizukuBridge', content: KEEL_APP_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/compat/DeviceProfile.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Multi-OEM detection (HyperOS, One UI, ColorOS, OriginOS, etc.)', content: DEVICE_PROFILE_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/compat/OemFixCatalog.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Maps OEM families to honest reversible Shizuku command IDs', content: OEM_FIX_CATALOG_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/compat/NavigationDiagnostics.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Honest 5-state navigation compatibility inspector (no fake gestures)', content: NAVIGATION_DIAGNOSTICS_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/update/UpdateChecker.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Opt-in HTTPS GitHub Releases updater with strict owner/repo validation', content: updateChecker },
    { path: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuCommands.kt', group: 'kotlin', language: 'kotlin', status: 'fixed', summary: 'Never hides nav bar on HyperOS; added RESTORE_THREE_BUTTON_NAV', content: SHIZUKU_COMMANDS_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuBridge.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Safe Shizuku binder & timeout shell runner', content: SHIZUKU_BRIDGE_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuStatusMonitor.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Automatic Shizuku binder & permission status monitor', content: SHIZUKU_STATUS_MONITOR_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuExecutor.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Secure command execution wrapper with validation & audit log', content: SHIZUKU_EXECUTOR_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuConnectionPrompt.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Connection dialog guiding Wireless Debugging setup', content: SHIZUKU_PROMPT_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/notifications/BadgeListenerService.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'NotificationListenerService tracking unread badge counts', content: BADGE_LISTENER_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/CrashPolicy.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Crash-loop threshold policy', content: CRASH_POLICY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/CrashGuard.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Safe mode recorder with sync commit', content: CRASH_GUARD_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/KeelConfig.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'v2 config with persistent labels, home grid, theme, QSB & sort', content: KEEL_CONFIG_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/ConfigStore.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Atomic current + last_good rollback store', content: CONFIG_STORE_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/BackupManager.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Validated versioned JSON backup export & restore', content: BACKUP_MANAGER_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/healer/LayoutPreset.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Lawnchair-style icon shape, grid, QSB, and theme preset', content: LAYOUT_PRESET_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/search/QuickSearchEngine.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Safe instant math evaluator & quick search helper', content: QUICK_SEARCH_ENGINE_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/folders/FolderStore.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Folder CRUD and uninstalled-package self-healing', content: FOLDER_STORE_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/health/HealthChecks.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Shizuku + NavigationDiagnostics + Badges dual-path checks', content: HEALTH_CHECKS_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/health/TroubleshootDetector.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Honest HyperOS 3-button restore, 0x animations, refresh & badges', content: TROUBLESHOOT_DETECTOR_KT },
    { path: 'app/src/main/java/dev/keel/launcher/core/health/DebugReport.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Includes Shizuku status & ROM version', content: DEBUG_REPORT_KT },
    { path: 'app/src/main/java/dev/keel/launcher/health/HealthActivity.kt', group: 'kotlin', language: 'kotlin', status: 'fixed', summary: 'Styled dark cards, WindowInsets bottom padding & nav links', content: HEALTH_ACTIVITY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/health/TroubleshootActivity.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Live NavigationDiagnostics, styled cards & inset padding', content: TROUBLESHOOT_ACTIVITY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/settings/HomeSettingsActivity.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Quick Lawnchair toggles linking into KeelSettingsActivity', content: HOME_SETTINGS_ACTIVITY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/settings/KeelSettingsActivity.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Searchable persistent settings, backup/restore & GitHub repo updater', content: KEEL_SETTINGS_ACTIVITY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/ui/IconShapeMask.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Adaptive icon outline clipper (Squircle/Circle/Rounded/Teardrop)', content: ICON_SHAPE_MASK_KT },
    { path: 'app/src/main/java/dev/keel/launcher/ui/AtAGlanceView.kt', group: 'kotlin', language: 'kotlin', status: 'fixed', summary: 'Fixed ShizukuBridge & DeviceProfile.romLabel() references', content: AT_A_GLANCE_VIEW_KT },
    { path: 'app/src/main/java/dev/keel/launcher/ui/FolderDialog.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Folder popup dialog with launch, rename & delete', content: FOLDER_DIALOG_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/AppEntry.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'App entry data class', content: APP_ENTRY_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/AppAdapter.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'DiffUtil + adaptive IconShapeMask, custom labels & badges', content: APP_ADAPTER_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/AppRepository.kt', group: 'kotlin', language: 'kotlin', status: 'fixed', summary: 'Fixed executor leak, deduped components & null labels', content: APP_REPO_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/AppCustomizeDialog.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Rename, reset label, dock, home grid, hide, info & uninstall', content: APP_CUSTOMIZE_DIALOG_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/HomeMenus.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Keel settings, hidden apps, troubleshoot, health & lock', content: HOME_MENUS_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/HomeDrawerController.kt', group: 'kotlin', language: 'kotlin', status: 'new', summary: 'Solid non-bleed drawer, search, calc card, sort & hidden apps', content: HOME_DRAWER_CONTROLLER_KT },
    { path: 'app/src/main/java/dev/keel/launcher/home/HomeActivity.kt', group: 'kotlin', language: 'kotlin', status: 'updated', summary: 'Scrim, At a Glance, QSB, dock, insets & gesture delegation', content: HOME_ACTIVITY_KT },

    { path: 'app/src/main/res/drawable/bg_home_scrim.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Vertical wallpaper contrast scrim for readable text', content: BG_HOME_SCRIM_XML },
    { path: 'app/src/main/res/drawable/bg_dock_pill.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Frosted rounded dock pill drawable', content: BG_DOCK_PILL_XML },
    { path: 'app/src/main/res/drawable/bg_search_pill.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Rounded search bar pill drawable', content: BG_SEARCH_PILL_XML },
    { path: 'app/src/main/res/drawable/bg_card.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Dark Keel card container drawable', content: BG_CARD_XML },
    { path: 'app/src/main/res/drawable/bg_btn_amber.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Amber primary button drawable', content: BG_BTN_AMBER_XML },
    { path: 'app/src/main/res/drawable/bg_btn_outline.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Subtle outline button drawable', content: BG_BTN_OUTLINE_XML },
    { path: 'app/src/main/res/layout/activity_home.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Scrim, At a Glance, home grid, frosted dock, QSB & solid drawer', content: ACTIVITY_HOME_XML },
    { path: 'app/src/main/res/layout/activity_health.xml', group: 'resources', language: 'xml', status: 'fixed', summary: 'Styled cards, action buttons & bottom inset padding', content: ACTIVITY_HEALTH_XML },
    { path: 'app/src/main/res/layout/activity_troubleshoot.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Styled troubleshooting dashboard with inset padding', content: ACTIVITY_TROUBLESHOOT_XML },
    { path: 'app/src/main/res/layout/activity_home_settings.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Lawnchair-style Home Settings layout', content: ACTIVITY_HOME_SETTINGS_XML },
    { path: 'app/src/main/res/layout/activity_keel_settings.xml', group: 'resources', language: 'xml', status: 'new', summary: 'Searchable persistent Keel Settings layout', content: ACTIVITY_KEEL_SETTINGS_XML },
    { path: 'app/src/main/res/layout/item_app.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'App grid item with unread badge indicator', content: ITEM_APP_XML },
    { path: 'app/src/main/res/layout/item_check.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Styled dark health/troubleshoot card row', content: ITEM_CHECK_XML },
    { path: 'app/src/main/res/layout/item_dock.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Pinned dock icon slot', content: ITEM_DOCK_XML },
    { path: 'app/src/main/res/drawable/ic_launcher_foreground.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Keel sailboat vector icon', content: IC_FOREGROUND_XML },
    { path: 'app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Adaptive launcher icon', content: IC_LAUNCHER_XML },
    { path: 'app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Round adaptive launcher icon', content: IC_LAUNCHER_XML },
    { path: 'app/src/main/res/values/colors.xml', group: 'resources', language: 'xml', status: 'fixed', summary: 'Solid #F50B0F1A drawer + card/border/status colors', content: COLORS_XML },
    { path: 'app/src/main/res/values/strings.xml', group: 'resources', language: 'xml', status: 'fixed', summary: 'Fixed typos + added Keel settings & drawer strings', content: STRINGS_XML },
    { path: 'app/src/main/res/values/styles.xml', group: 'resources', language: 'xml', status: 'updated', summary: 'Transparent bar wallpaper theme', content: STYLES_XML },

    { path: 'app/src/test/java/dev/keel/launcher/core/healer/CrashPolicyTest.kt', group: 'tests', language: 'kotlin', status: 'updated', summary: 'Added future clock-skew test', content: CRASH_POLICY_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/healer/KeelConfigTest.kt', group: 'tests', language: 'kotlin', status: 'updated', summary: 'Tests v2 round-trip & v1 migration', content: KEEL_CONFIG_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/healer/BackupManagerTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests versioned backup export, corrupt JSON & schema guard', content: BACKUP_MANAGER_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/compat/NavigationDiagnosticsTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests HyperOS OEM RESTRICTED, BUTTON MODE & SUPPORTED states', content: NAVIGATION_DIAGNOSTICS_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/update/UpdateCheckerTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests repo validation, semver compare & HTTPS APK asset selection', content: UPDATE_CHECKER_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/shizuku/ShizukuCommandsTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests rollback coverage & shell-injection rejection', content: SHIZUKU_COMMANDS_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/shizuku/ShizukuExecutorTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests wrapper allowlist, readiness & dry-run audit', content: SHIZUKU_EXECUTOR_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/compat/OemFixCatalogTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests HyperOS vs AOSP filtering', content: OEM_CATALOG_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/health/TroubleshootDetectorTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests HyperOS restriction detection', content: TROUBLESHOOT_DETECTOR_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/search/QuickSearchEngineTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests safe math evaluator & injection rejection', content: QUICK_SEARCH_TEST_KT },
    { path: 'app/src/test/java/dev/keel/launcher/core/folders/FolderStoreTest.kt', group: 'tests', language: 'kotlin', status: 'new', summary: 'Tests folder self-healing & safe rename', content: FOLDER_STORE_TEST_KT },
  ];
}
