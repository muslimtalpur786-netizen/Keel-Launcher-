import test from 'node:test';
import assert from 'node:assert/strict';
import {
  CRASH_WINDOW_MS,
  OEM_PROFILES,
  RESTRICTION_FIXES,
  buildDebugReport,
  buildShellScript,
  computeHealthCounts,
  createDefaultConfig,
  detectOemRestrictions,
  evaluateHealthChecks,
  getFixesForOem,
  getNavigationCompatibility,
  getShizukuPermissionStatus,
  isShizukuReady,
  loadConfigWithRollback,
  parseKeelConfig,
  recordSimulatedCrash,
  selfHealDock,
  shouldEnterSafeMode,
  validateSecureExecution,
} from './keelLogic';
import { buildProjectFiles, normalizeGithubRepoSlug } from './androidProject';
import { DEFAULT_APPS } from './keelApps';
import {
  addAppToFolder,
  createFolderWithApp,
  evaluateQuickCalc,
  filterAppsByDrawerTab,
  getGridCols,
  getIconShapeRadius,
  getQuickSearchActions,
  removeAppFromFolder,
  renameFolderById,
  selfHealFolders,
} from './keelLauncherFeatures';
import { LauncherSimState } from './keelTypes';

const NOW = 1_700_000_000_000;

test('CrashPolicy triggers safe mode only at 3 recent crashes within window', () => {
  assert.equal(shouldEnterSafeMode([], NOW), false);
  assert.equal(shouldEnterSafeMode([NOW - 2000, NOW - 1000], NOW), false);
  assert.equal(shouldEnterSafeMode([NOW - 3000, NOW - 2000, NOW - 1000], NOW), true);
  const old = NOW - CRASH_WINDOW_MS - 1;
  assert.equal(shouldEnterSafeMode([old, old, old], NOW), false);
  assert.equal(shouldEnterSafeMode([NOW + 1000, NOW + 2000, NOW + 3000], NOW), false);
});

test('KeelConfig parses v2 round-trip, migrates v1, and rejects bad data', () => {
  const cfg = createDefaultConfig();
  cfg.dock = ['a.b', 'c.d'];
  cfg.hiddenPkgs = ['hidden.app'];
  const parsed = parseKeelConfig(JSON.stringify(cfg));
  assert.deepEqual(parsed?.dock, ['a.b', 'c.d']);
  assert.deepEqual(parsed?.hiddenPkgs, ['hidden.app']);

  const migrated = parseKeelConfig('{"v":1,"dock":["a","a","","b","c","d","e","f"]}');
  assert.equal(migrated?.v, 2);
  assert.deepEqual(migrated?.dock, ['a', 'b', 'c', 'd', 'e']);

  assert.equal(parseKeelConfig('{broken'), null);
  assert.equal(parseKeelConfig('{"v":99,"dock":[]}'), null);
  assert.equal(parseKeelConfig(''), null);
});

test('Config rollback falls back to last_good then default', () => {
  const lastGood = JSON.stringify({ ...createDefaultConfig(), dock: ['com.android.camera'] });
  const res = loadConfigWithRollback('{corrupt json', lastGood);
  assert.equal(res.source, 'last_good');
  assert.deepEqual(res.config.dock, ['com.android.camera']);

  const def = loadConfigWithRollback('bad', 'also bad');
  assert.equal(def.source, 'default');
});

test('selfHealDock removes uninstalled apps cleanly', () => {
  const healed = selfHealDock(['a', 'b', 'gone', 'c'], new Set(['a', 'c']));
  assert.deepEqual(healed, ['a', 'c']);
});

test('OEM profiles and Shizuku restriction catalog have non-empty commands and rollbacks', () => {
  assert.ok(Object.keys(OEM_PROFILES).length >= 10);
  for (const fix of RESTRICTION_FIXES) {
    assert.ok(fix.shizukuCommand.trim().length > 0, `Empty command for ${fix.id}`);
    assert.ok(fix.rollbackCommand.trim().length > 0, `Empty rollback for ${fix.id}`);
  }
  const hyperFixes = getFixesForOem('hyperos').map((f) => f.id);
  const aospFixes = getFixesForOem('aosp').map((f) => f.id);
  assert.ok(hyperFixes.includes('hyperos_gesture_mode'));
  assert.ok(!aospFixes.includes('hyperos_gesture_mode'));
  assert.ok(aospFixes.includes('notification_badges_enable'));
});

test('HealthChecks and DebugReport reflect Shizuku state and HyperOS rules', () => {
  const state: LauncherSimState = {
    oemId: 'hyperos',
    shizukuMode: 'wireless_adb',
    isDefaultHome: true,
    appliedFixIds: ['battery_doze_whitelist', 'animation_scale_half'],
    uninstalledPkgs: [],
    config: createDefaultConfig(),
    lastGoodConfigJson: JSON.stringify(createDefaultConfig()),
    crash: { safeMode: false, crashTimes: [], lastCrash: null },
    commandLog: [],
  };
  assert.equal(isShizukuReady(state.shizukuMode), true);
  const checks = evaluateHealthChecks(state);
  const counts = computeHealthCounts(checks);
  assert.ok(counts.ok >= 4);
  const report = buildDebugReport(state, checks);
  assert.ok(report.includes('Xiaomi Redmi Note 13 Pro 4G'));
  assert.ok(report.includes('Shizuku state: wireless_adb'));
});

test('Shizuku permission status checker detects every state accurately', () => {
  assert.equal(getShizukuPermissionStatus('not_installed').needsPrompt, true);
  assert.equal(getShizukuPermissionStatus('stopped').installed, true);
  assert.equal(getShizukuPermissionStatus('stopped').binderAlive, false);
  assert.equal(getShizukuPermissionStatus('running_ungranted').binderAlive, true);
  assert.equal(getShizukuPermissionStatus('running_ungranted').permissionGranted, false);
  assert.equal(getShizukuPermissionStatus('wireless_adb').ready, true);
  assert.equal(getShizukuPermissionStatus('wireless_adb').needsPrompt, false);
});

test('Secure execution wrapper rejects injection, unknown commands, and missing Shizuku', () => {
  const badPkg = validateSecureExecution('notification_badges_enable', 'dev.keel;rm -rf /', 'wireless_adb');
  assert.equal(badPkg.allowed, false);
  assert.equal(badPkg.packageValid, false);

  const badCmd = validateSecureExecution('unknown_shell_cmd', 'dev.keel.launcher', 'wireless_adb');
  assert.equal(badCmd.allowed, false);
  assert.equal(badCmd.commandAllowlisted, false);

  const noBinder = validateSecureExecution('notification_badges_enable', 'dev.keel.launcher', 'stopped');
  assert.equal(noBinder.allowed, false);
  assert.equal(noBinder.binderReady, false);

  const valid = validateSecureExecution('notification_badges_enable', 'dev.keel.launcher', 'wireless_adb');
  assert.equal(valid.allowed, true);
  assert.equal(valid.hasRollback, true);
});

test('detectOemRestrictions surfaces HyperOS gestures, animations, badges, and marks resolved', () => {
  const base: LauncherSimState = {
    oemId: 'hyperos',
    shizukuMode: 'wireless_adb',
    isDefaultHome: false,
    appliedFixIds: ['notification_badges_enable'],
    uninstalledPkgs: [],
    config: createDefaultConfig(),
    lastGoodConfigJson: JSON.stringify(createDefaultConfig()),
    crash: { safeMode: false, crashTimes: [], lastCrash: null },
    commandLog: [],
  };
  const findings = detectOemRestrictions(base);
  const badge = findings.find((f) => f.area === 'badges');
  const gesture = findings.find((f) => f.area === 'gestures');
  const anim = findings.find((f) => f.area === 'animations');
  assert.equal(badge?.resolved, true);
  assert.equal(gesture?.resolved, false);
  assert.ok(anim);
});

test('recordSimulatedCrash flips safe mode on 3rd crash', () => {
  let c = { safeMode: false, crashTimes: [] as number[], lastCrash: null as string | null };
  c = recordSimulatedCrash(c, NOW - 2000, 'NullPointerException');
  assert.equal(c.safeMode, false);
  c = recordSimulatedCrash(c, NOW - 1000, 'IllegalStateException');
  assert.equal(c.safeMode, false);
  c = recordSimulatedCrash(c, NOW, 'RuntimeException');
  assert.equal(c.safeMode, true);
});

test('buildShellScript generates executable apply and rollback scripts', () => {
  const apply = buildShellScript('hyperos', 'apply');
  const undo = buildShellScript('hyperos', 'rollback');
  assert.ok(apply.startsWith('#!/system/bin/sh'));
  assert.ok(apply.includes('force_fsg_nav_bar 0'));
  assert.ok(!apply.includes('force_fsg_nav_bar 1'));
  assert.ok(!apply.includes('immersive.navigation=*'));
  assert.ok(undo.includes('force_fsg_nav_bar 0'));
});

test('getNavigationCompatibility reports honest 5-state PRD statuses', () => {
  assert.equal(getNavigationCompatibility('hyperos', 'gesture').status, 'OEM RESTRICTED');
  assert.equal(getNavigationCompatibility('hyperos', 'buttons').status, 'BUTTON MODE');
  assert.equal(getNavigationCompatibility('coloros', 'gesture').status, 'LIMITED');
  assert.equal(getNavigationCompatibility('aosp', 'gesture').status, 'SUPPORTED');
  assert.equal(getNavigationCompatibility('hyperos', 'unknown').status, 'UNKNOWN');
});

test('generated Android project fixes all uploaded typos and includes Shizuku & Troubleshoot files', () => {
  const files = buildProjectFiles();
  const byPath = new Map(files.map((f) => [f.path, f.content]));

  const buildYml = byPath.get('.github/workflows/build.yml') ?? '';
  assert.ok(buildYml.includes('actions/setup-java@v4'));
  assert.ok(buildYml.includes('gradle/actions/setup-gradle@v4'));
  assert.ok(!buildYml.includes('keelp'));

  const strings = byPath.get('app/src/main/res/values/strings.xml') ?? '';
  assert.ok(strings.includes('Keel health &amp; help'));
  assert.ok(strings.includes('troubleshoot_title'));
  assert.ok(!strings.toLowerCase().includes('keelp'));

  assert.ok(byPath.has('app/build.gradle.kts'));
  assert.ok(byPath.has('app/src/main/AndroidManifest.xml'));
  assert.ok(byPath.has('docs/ARCHITECTURE.md'));
  const homeLayout = byPath.get('app/src/main/res/layout/activity_home.xml') ?? '';
  assert.ok(homeLayout.includes('android:format12Hour="h:mm"'));
  assert.ok(homeLayout.includes('android:format24Hour="HH:mm"'));
  assert.ok(!homeLayout.includes('android:format12Hr='));
  assert.ok(!homeLayout.includes('android:format24Hr='));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuBridge.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuCommands.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuStatusMonitor.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuExecutor.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuConnectionPrompt.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/notifications/BadgeListenerService.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/health/TroubleshootDetector.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/health/TroubleshootActivity.kt'));
  assert.ok(byPath.has('app/src/main/res/layout/activity_troubleshoot.xml'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/healer/LayoutPreset.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/search/QuickSearchEngine.kt'));
  const quickSearch = byPath.get('app/src/main/java/dev/keel/launcher/core/search/QuickSearchEngine.kt') ?? '';
  assert.ok(!quickSearch.includes('?: run { left = null; break }'));
  assert.ok(quickSearch.includes('val leftValue = left ?: break'));
  const shizukuBridge = byPath.get('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuBridge.kt') ?? '';
  assert.ok(!shizukuBridge.includes('return ShellResult(false, "Command timed out")'));
  assert.ok(shizukuBridge.includes('ShellResult(false, "Command timed out")'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/folders/FolderStore.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/settings/HomeSettingsActivity.kt'));
  assert.ok(byPath.has('app/src/main/res/layout/activity_home_settings.xml'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/ui/IconShapeMask.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/ui/AtAGlanceView.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/ui/FolderDialog.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/compat/NavigationDiagnostics.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/healer/BackupManager.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/AppCustomizeDialog.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/settings/KeelSettingsActivity.kt'));
  assert.ok(byPath.has('app/src/main/res/layout/activity_keel_settings.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_home_scrim.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_dock_pill.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_search_pill.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_card.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_btn_amber.xml'));
  assert.ok(byPath.has('app/src/main/res/drawable/bg_btn_outline.xml'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/compat/NavigationDiagnosticsTest.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/healer/BackupManagerTest.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/update/UpdateChecker.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/update/UpdateCheckerTest.kt'));
  assert.ok(buildYml.includes('softprops/action-gh-release@v2'));
  assert.ok(buildYml.includes('contents: write'));
  assert.ok(buildYml.includes('${{ github.run_number }}'));
  assert.ok(buildYml.includes('KeelLauncher-debug.apk'));
  assert.ok(buildYml.includes("refs/heads/master"));
  assert.ok((byPath.get('app/build.gradle.kts') ?? '').includes('org.json:json:20240303'));
  assert.ok(strings.includes('home_settings_title'));
  assert.ok(strings.includes('keel_settings_title'));

  const manifest = byPath.get('app/src/main/AndroidManifest.xml') ?? '';
  assert.ok(manifest.includes('android.permission.INTERNET'));

  const colors = byPath.get('app/src/main/res/values/colors.xml') ?? '';
  assert.ok(colors.includes('#F50B0F1A'), 'Drawer must use solid non-bleed background');
  assert.ok(!colors.includes('#E60E1330'));

  const glance = byPath.get('app/src/main/java/dev/keel/launcher/ui/AtAGlanceView.kt') ?? '';
  assert.ok(glance.includes('ShizukuBridge.status()'));
  assert.ok(!glance.includes('ShizukuStatusMonitor.check'));

  const shizukuCmds = byPath.get('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuCommands.kt') ?? '';
  assert.ok(!shizukuCmds.includes('force_fsg_nav_bar 1'));
  assert.ok(!shizukuCmds.includes('immersive.navigation=*'));
  assert.ok(shizukuCmds.includes('RESTORE_THREE_BUTTON_NAV'));

  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/theme/ThemeEngine.kt'));
  const iconPackEngine = byPath.get('app/src/main/java/dev/keel/launcher/core/icons/IconPackEngine.kt') ?? '';
  assert.ok(iconPackEngine.includes('fun importCustomIcon(ctx: Context, pkg: String, uri: Uri): Boolean {'));
  assert.ok(!iconPackEngine.includes('Boolean = try {'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/apps/AppCategories.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/search/SearchProviders.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/healer/KeelConfigCodec.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/widgets/WidgetPlacement.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/HomePagerAdapter.kt'));
  const pagerAdapter = byPath.get('app/src/main/java/dev/keel/launcher/home/HomePagerAdapter.kt') ?? '';
  assert.ok(pagerAdapter.includes('class PageVH(val container: LinearLayout, itemView: View) : RecyclerView.ViewHolder(itemView)'));
  assert.ok(pagerAdapter.includes('return PageVH(box, scroll)'));
  assert.ok(!pagerAdapter.includes('return PageVH(box)'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/HomeDockRenderer.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/HomeWorkspaceDialogs.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/GestureEngine.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/settings/SettingsSections.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/settings/SettingsDialogs.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/apps/AppCategoriesTest.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/search/SearchProvidersTest.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/anim/SpringPhysics.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/settings/SettingsFormat.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/settings/M3SwitchView.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/HomeDragHelper.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/anim/SpringPhysicsTest.kt'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/settings/SettingsFormatTest.kt'));
  assert.ok((byPath.get('app/build.gradle.kts') ?? '').includes('compileSdk = 36'));
  assert.ok((byPath.get('app/build.gradle.kts') ?? '').includes('targetSdk = 36'));
  assert.ok((byPath.get('app/build.gradle.kts') ?? '').includes('versionName = "5.3.0-omni"'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/mind/OneMind.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/theme/ThemeTokens.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/system/KeelAccessibilityService.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shizuku/ShizukuSnapshotStore.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/HomeCustomizationStudio.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/StudioControls.kt'));
  assert.ok(byPath.has('app/src/main/res/xml/keel_accessibility_service.xml'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/shortcuts/AppShortcutEngine.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/healer/ConfigSelfHealer.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/core/widgets/WidgetLifecyclePolicy.kt'));
  const whm = byPath.get('app/src/main/java/dev/keel/launcher/home/WidgetHostManager.kt') ?? '';
  assert.ok(whm.includes('KeelAppWidgetHost'));
  assert.ok(!whm.includes('host.clearViews()'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/PinItemActivity.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/AppBadgeHelper.kt'));
  assert.ok(byPath.has('app/src/main/java/dev/keel/launcher/home/DrawerFastScroller.kt'));
  const healerTest = byPath.get('app/src/test/java/dev/keel/launcher/core/healer/ConfigSelfHealerTest.kt') ?? '';
  assert.ok(healerTest.includes('pageIndex = 0'));
  assert.ok(!healerTest.includes('listOf("com.gone"), 0)'));
  assert.ok(byPath.has('app/src/test/java/dev/keel/launcher/core/widgets/WidgetLifecyclePolicyTest.kt'));
  assert.ok(manifest.includes('CONFIRM_PIN_SHORTCUT'));
  assert.ok(manifest.includes('CONFIRM_PIN_APPWIDGET'));
  assert.ok(manifest.includes('android:excludeFromRecents="true"'));
  assert.ok(manifest.includes('android:configChanges="orientation|screenSize|screenLayout|smallestScreenSize|keyboardHidden|keyboard|navigation|uiMode"'));
  assert.ok((byPath.get('app/build.gradle.kts') ?? '').includes('versionCode = 10'));
  assert.ok((byPath.get('build.gradle.kts') ?? '').includes('version "8.13.0"'));
  assert.ok(buildYml.includes('gradle-version: "8.13"'));
  assert.ok(buildYml.includes('5.3.0-omni'));
  const badgeSvc = byPath.get('app/src/main/java/dev/keel/launcher/core/notifications/BadgeListenerService.kt') ?? '';
  assert.ok(badgeSvc.includes('FLAG_GROUP_SUMMARY'));
  assert.ok(badgeSvc.includes('onListenerDisconnected'));
  assert.ok(badgeSvc.includes('fun totalUnread('));
  assert.ok(quickSearch.includes('fun scoreMatch('));
  assert.ok(quickSearch.includes('initials.startsWith(q)'));
  const drawerCtrl = byPath.get('app/src/main/java/dev/keel/launcher/home/HomeDrawerController.kt') ?? '';
  assert.ok(drawerCtrl.includes('SCROLL_STATE_DRAGGING'));
  assert.ok(drawerCtrl.includes('DrawerFastScroller.attach'));
  assert.ok(drawerCtrl.includes('autoOpenKeyboardOnDrawer'));
  const presetKt = byPath.get('app/src/main/java/dev/keel/launcher/core/healer/LayoutPreset.kt') ?? '';
  assert.ok(presetKt.includes('fossify_clean'));
  const appAdapter = byPath.get('app/src/main/java/dev/keel/launcher/home/AppAdapter.kt') ?? '';
  assert.ok(appAdapter.includes('showDrawerLabels'));
  assert.ok(glance.includes('nextAlarmClock'));
  const wsDialogs = byPath.get('app/src/main/java/dev/keel/launcher/home/HomeWorkspaceDialogs.kt') ?? '';
  assert.ok(wsDialogs.includes('showReorder'));
  const folderDlg = byPath.get('app/src/main/java/dev/keel/launcher/ui/FolderDialog.kt') ?? '';
  assert.ok(folderDlg.includes('onMoveToHome'));
  const dockRenderer = byPath.get('app/src/main/java/dev/keel/launcher/home/HomeDockRenderer.kt') ?? '';
  assert.ok(dockRenderer.includes('BadgeListenerService.unreadCount'));
  assert.ok(dockRenderer.includes('HomeDragHelper.observeDrag'));
  const appRepo = byPath.get('app/src/main/java/dev/keel/launcher/home/AppRepository.kt') ?? '';
  assert.ok(appRepo.includes('userProfiles'));
  assert.ok(appRepo.includes('LauncherApps.Callback'));
  assert.ok(appRepo.includes('AtomicInteger'));
  const dragHelper = byPath.get('app/src/main/java/dev/keel/launcher/home/HomeDragHelper.kt') ?? '';
  assert.ok(!dragHelper.includes('source.setOnDragListener(null)'));
  assert.ok(dragHelper.includes('fun observeDrag('));
  const freeform = byPath.get('app/src/main/java/dev/keel/launcher/core/workspace/FreeformGrid.kt') ?? '';
  assert.ok(freeform.includes('swapDisplacedOccupant'));
  const cfgStore = byPath.get('app/src/main/java/dev/keel/launcher/core/healer/ConfigStore.kt') ?? '';
  assert.ok(cfgStore.includes('editor.commit()'));
  assert.ok(pagerAdapter.includes('updateAppWidgetSize'));
  assert.ok(pagerAdapter.includes('totalUnread'));
  assert.ok(pagerAdapter.includes('HomeDragHelper.observeDrag'));

  const homeKt = byPath.get('app/src/main/java/dev/keel/launcher/home/HomeActivity.kt') ?? '';
  assert.ok(homeKt.includes('ThemeEngine.clearBlur(homePager)'));
  assert.ok(homeKt.includes('ThemeEngine.applyWallpaperBlur'));
  assert.ok(!homeKt.includes('applyBlurIfSupported(homePager'));
  assert.ok(homeKt.includes('setIntent(intent)'));
  assert.ok(homeKt.includes('CATEGORY_HOME'));
  assert.ok(homeKt.includes('onConfigurationChanged'));
  assert.ok(homeKt.includes('reconcileOrphans'));
  assert.ok(homeKt.includes('pendingWidgetId'));

  const homeXml = byPath.get('app/src/main/res/layout/activity_home.xml') ?? '';
  assert.ok(homeXml.includes('drawerBackdrop'));
  assert.ok(homeXml.includes('btnDrawerOverflow'));
  assert.ok(!homeXml.includes('btnSort'));
  assert.ok(!homeXml.includes('btnDrawerSettings'));

  assert.ok(buildYml.includes('ANDROID_KEYSTORE_BASE64'));
  assert.ok(buildYml.includes('KEYSTORE_PASSWORD'));
  assert.ok(buildYml.includes('KEY_ALIAS'));
  assert.ok(buildYml.includes('KEY_PASSWORD'));
  assert.ok(buildYml.includes('zipalign'));
  assert.ok(buildYml.includes('apksigner'));
  assert.ok(buildYml.includes('aapt2'));
  assert.ok(buildYml.includes('uninstall your older Keel build once'));

  const proguard = byPath.get('app/proguard-rules.pro') ?? '';
  assert.ok(proguard.includes('dev.keel.launcher.KeelApp'));
  assert.ok(proguard.includes('dev.keel.launcher.home.HomeActivity'));
  assert.ok(proguard.includes('dev.keel.launcher.health.HealthActivity'));
  assert.ok(proguard.includes('dev.keel.launcher.core.notifications.BadgeListenerService'));
  assert.ok(proguard.includes('dev.keel.launcher.core.system.KeelAccessibilityService'));
  assert.ok(proguard.includes('dev.keel.launcher.ui.AtAGlanceView'));

  assert.ok(appRepo.includes('override fun onPackageRemoved(packageName: String?, user: UserHandle?)'));
  assert.ok(appRepo.includes('if (!pkg.isNullOrBlank())'));

  const codec = byPath.get('app/src/main/java/dev/keel/launcher/core/healer/KeelConfigCodec.kt') ?? '';
  assert.ok(codec.includes('catch (_: Exception)'));
  assert.ok(!codec.includes('catch (_: JSONException)'));

  const readme = byPath.get('README.md') ?? '';
  assert.ok(readme.includes('v5.3.0-omni'));
  assert.ok(readme.includes('ANDROID_KEYSTORE_BASE64'));
  assert.ok(!readme.includes('immersive nav bar + gesture pill hide'));

  // Regression guards against broken Compose/Hilt rewrites and startup crashes
  assert.ok(manifest.includes('android:name=".home.HomeActivity"'));
  assert.ok(!manifest.includes('ComposeHomeActivity'));
  const keelApp = byPath.get('app/src/main/java/dev/keel/launcher/KeelApp.kt') ?? '';
  assert.ok(keelApp.includes('DeviceAdaptationEngine.detect(this)'));
  assert.ok(keelApp.includes('OneMind.publish('));
  assert.ok(keelApp.includes('ShizukuBridge.init()'));
  assert.ok(!keelApp.includes('@HiltAndroidApp'));
  const appGradle = byPath.get('app/build.gradle.kts') ?? '';
  assert.ok(!appGradle.includes('hilt.android'));
  assert.ok(!appGradle.includes('compose-bom'));
  const healthChecks = byPath.get('app/src/main/java/dev/keel/launcher/core/health/HealthChecks.kt') ?? '';
  assert.ok(healthChecks.includes('catch (_: Exception)'));
  const healthAct = byPath.get('app/src/main/java/dev/keel/launcher/health/HealthActivity.kt') ?? '';
  assert.ok(healthAct.includes('firstOrNull()?.fixIntents.orEmpty()'));
  assert.ok(healthAct.includes('try { HealthChecks.run(this, profile) }'));

  for (const file of files) {
    if (file.language === 'kotlin') {
      const lines = file.content.split('\n').length;
      assert.ok(lines <= 300, `${file.path} exceeded 300 lines (${lines})`);
      assert.ok(!/keelp(?!alette)/i.test(file.content), `Typo found in ${file.path}`);
    }
  }
});

test('normalizeGithubRepoSlug accepts valid GitHub repos and wires UpdateChecker default', () => {
  assert.equal(normalizeGithubRepoSlug('https://github.com/alice/keel-launcher.git'), 'alice/keel-launcher');
  assert.equal(normalizeGithubRepoSlug('alice/keel-launcher/'), 'alice/keel-launcher');
  assert.equal(normalizeGithubRepoSlug('https://evil.example/alice/keel'), '');
  assert.equal(normalizeGithubRepoSlug('alice/../../etc'), '');

  const files = buildProjectFiles('alice/keel-launcher');
  const updater = files.find((f) => f.path.endsWith('UpdateChecker.kt'))?.content ?? '';
  const readme = files.find((f) => f.path === 'README.md')?.content ?? '';
  assert.ok(updater.includes('const val DEFAULT_REPO = "alice/keel-launcher"'));
  assert.ok(readme.includes('https://github.com/alice/keel-launcher/releases/latest'));
});

test('Lawnchair quick calculator evaluates safe math and rejects invalid/unsafe input', () => {
  assert.equal(evaluateQuickCalc('24*15'), '360');
  assert.equal(evaluateQuickCalc('(100-18)/2'), '41');
  assert.equal(evaluateQuickCalc('15÷2'), '7.5');
  assert.equal(evaluateQuickCalc('10/0'), null);
  assert.equal(evaluateQuickCalc('12345'), null);
  assert.equal(evaluateQuickCalc('alert(1)'), null);
  assert.equal(evaluateQuickCalc('2+'), null);
});

test('Folder CRUD, self-healing, drawer tabs, icon shapes, and quick actions work cleanly', () => {
  const created = createFolderWithApp([], '  Daily  ', 'com.a', 1000);
  assert.equal(created[0].name, 'Daily');

  const added = addAppToFolder(created, created[0].id, 'com.b');
  assert.deepEqual(added[0].pkgs, ['com.a', 'com.b']);

  const healed = selfHealFolders(added, new Set(['com.a']));
  assert.deepEqual(healed[0].pkgs, ['com.a']);

  const renamed = renameFolderById(healed, healed[0].id, '  ');
  assert.equal(renamed[0].name, 'Folder');

  const emptied = removeAppFromFolder(renamed, renamed[0].id, 'com.a');
  assert.equal(emptied.length, 0);

  const media = filterAppsByDrawerTab(DEFAULT_APPS, 'Media', '');
  assert.ok(media.length >= 2);
  assert.ok(media.every((a) => a.category === 'Media'));

  assert.equal(getIconShapeRadius('circle'), '9999px');
  assert.equal(getGridCols('5x5'), 5);
  assert.ok(getQuickSearchActions('lock').some((a) => a.action === 'lock'));
});

test('KeelConfig persists Lawnchair layout fields through round-trip safely', () => {
  const cfg = createDefaultConfig();
  cfg.iconShape = 'circle';
  cfg.gridPreset = '5x5';
  cfg.searchBarPlacement = 'above_dock';
  cfg.themeMode = 'amoled';
  cfg.customLabels = { 'com.android.chrome': 'Web' };
  const parsed = parseKeelConfig(JSON.stringify(cfg));
  assert.equal(parsed?.iconShape, 'circle');
  assert.equal(parsed?.gridPreset, '5x5');
  assert.equal(parsed?.searchBarPlacement, 'above_dock');
  assert.equal(parsed?.themeMode, 'amoled');
  assert.equal(parsed?.customLabels?.['com.android.chrome'], 'Web');
});
