import {
  CrashState,
  GridPreset,
  HealthCheckItem,
  HomeWidgetId,
  IconShape,
  IconSize,
  KeelConfigData,
  LauncherFolder,
  LauncherSimState,
  LauncherThemeMode,
  OemId,
  OemProfile,
  RestrictionFix,
  SearchBarPlacement,
  SecureExecutionCheck,
  ShizukuMode,
  ShizukuPermissionStatus,
  TroubleshootFinding,
} from './keelTypes';
import {
  DEFAULT_DOCK_PKGS,
  DEFAULT_FOLDERS,
  DEFAULT_PAGE0_PKGS,
  DEFAULT_PAGE1_PKGS,
  DEFAULT_WIDGETS,
} from './keelApps';

export const CRASH_LIMIT = 3;
export const CRASH_WINDOW_MS = 5 * 60 * 1000;
export const MAX_DOCK = 5;
export const KEEL_VERSION_NAME = '2.0.0-keel';
export const KEEL_PACKAGE = 'dev.keel.launcher';

export const OEM_PROFILES: Record<OemId, OemProfile> = {
  hyperos: {
    id: 'hyperos',
    name: 'Xiaomi HyperOS 3',
    manufacturer: 'Xiaomi',
    model: 'Redmi Note 13 Pro 4G',
    osVersion: 'HyperOS 3.0.4',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: true,
    needsNavWorkaround: true,
    blockerSummary:
      'HyperOS restricts third-party full-screen gestures to com.miui.home, enforces aggressive PowerKeeper killing, and blocks background pop-up starts.',
    autostartHint: 'Enable Autostart & Display pop-up windows while running in background inside Security Center.',
    powerManagerPackage: 'com.miui.powerkeeper',
  },
  miui: {
    id: 'miui',
    name: 'Xiaomi MIUI 14',
    manufacturer: 'Xiaomi',
    model: 'POCO X5 Pro 5G',
    osVersion: 'MIUI 14.0.8',
    androidRelease: '13',
    sdk: 33,
    xiaomiFamily: true,
    needsNavWorkaround: true,
    blockerSummary:
      'MIUI blocks native gesture pill recents on non-stock launchers and aggressively freezes background services.',
    autostartHint: 'Set Battery saver to No restrictions and enable Autostart.',
    powerManagerPackage: 'com.miui.powerkeeper',
  },
  oneui: {
    id: 'oneui',
    name: 'Samsung One UI 7',
    manufacturer: 'Samsung',
    model: 'Galaxy S24',
    osVersion: 'One UI 7.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: false,
    blockerSummary:
      'One UI supports gestures via QuickStep fallback, though Deep Sleeping Apps and Game Optimizing Service can stall launcher restarts.',
    autostartHint: 'Add Keel to Never sleeping apps under Device Care > Battery > Background usage limits.',
    powerManagerPackage: 'com.samsung.android.lool',
  },
  coloros: {
    id: 'coloros',
    name: 'Oppo ColorOS 15',
    manufacturer: 'Oppo',
    model: 'Find X8',
    osVersion: 'ColorOS 15.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'ColorOS applies a home-button delay after returning from apps and restricts background activity launches by default.',
    autostartHint: 'Enable Auto-launch and Allow background activity in App management > Keel.',
    powerManagerPackage: 'com.oplus.battery',
  },
  originos: {
    id: 'originos',
    name: 'Vivo OriginOS 5',
    manufacturer: 'Vivo',
    model: 'X200 Pro',
    osVersion: 'OriginOS 5',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'OriginOS locks default-launcher switching behind a verification toggle and kills background launchers aggressively.',
    autostartHint: 'Enable Autostart, High background power usage, and disable "Prevent replacing home app".',
    powerManagerPackage: 'com.vivo.abe',
  },
  oxygenos: {
    id: 'oxygenos',
    name: 'OnePlus OxygenOS 15',
    manufacturer: 'OnePlus',
    model: 'OnePlus 13',
    osVersion: 'OxygenOS 15.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'OxygenOS shares ColorOS task-transition latency when a third-party home app is active and enforces phantom process limits.',
    autostartHint: 'Disable battery optimization and enable Allow auto-launch for Keel.',
    powerManagerPackage: 'com.oplus.battery',
  },
  realmeui: {
    id: 'realmeui',
    name: 'Realme UI 6',
    manufacturer: 'Realme',
    model: 'GT 6',
    osVersion: 'Realme UI 6.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'Realme UI resets default launcher preference after updates and freezes idle processes via Athena.',
    autostartHint: 'Allow auto-launch and lock Keel inside the Recents screen.',
    powerManagerPackage: 'com.oplus.athena',
  },
  magicos: {
    id: 'magicos',
    name: 'Honor MagicOS 9',
    manufacturer: 'Honor',
    model: 'Magic7 Pro',
    osVersion: 'MagicOS 9.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'MagicOS Power Genie terminates background home services and requires manual app launch management.',
    autostartHint: 'Switch App launch to Manage manually and enable Auto-launch + Run in background.',
    powerManagerPackage: 'com.hihonor.powergenie',
  },
  harmonyos: {
    id: 'harmonyos',
    name: 'Huawei HarmonyOS 4',
    manufacturer: 'Huawei',
    model: 'P60 Pro',
    osVersion: 'HarmonyOS 4.2',
    androidRelease: '12',
    sdk: 31,
    xiaomiFamily: false,
    needsNavWorkaround: true,
    blockerSummary:
      'EMUI/HarmonyOS 4 enforces strict PowerGenie background limits and restricts system gesture APIs.',
    autostartHint: 'Disable automatic launch management for Keel and allow secondary launch.',
    powerManagerPackage: 'com.huawei.powergenie',
  },
  nothingos: {
    id: 'nothingos',
    name: 'Nothing OS 3',
    manufacturer: 'Nothing',
    model: 'Phone (2a)',
    osVersion: 'Nothing OS 3.0',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: false,
    blockerSummary:
      'Closest to stock Android; minor Recents smoothness benefits from 0.5x animations and Phantom Process disablement.',
    autostartHint: 'Set Keel battery usage to Unrestricted.',
  },
  aosp: {
    id: 'aosp',
    name: 'Google Pixel / AOSP 15',
    manufacturer: 'Google',
    model: 'Pixel 9',
    osVersion: 'Android 15',
    androidRelease: '15',
    sdk: 35,
    xiaomiFamily: false,
    needsNavWorkaround: false,
    blockerSummary:
      'Standard Android 15 supports third-party launchers natively. Shizuku unlocks instant shade expand, screen lock, and phantom process tuning.',
    autostartHint: 'Set Battery usage to Unrestricted for Keel.',
  },
};

export const OEM_LIST: OemProfile[] = Object.values(OEM_PROFILES);

export const RESTRICTION_FIXES: RestrictionFix[] = [
  {
    id: 'set_default_home_role',
    title: 'Force default HOME role holder',
    category: 'permissions',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'OEM settings reset or hide the third-party default launcher picker after updates.',
    rootCause: 'System role manager favors preinstalled home packages (e.g., com.miui.home or com.bbk.launcher2).',
    solution: 'Assign android.app.role.HOME directly to Keel using Android RoleManager shell command.',
    shizukuCommand: `cmd role add-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
    rollbackCommand: `cmd role remove-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
    manualFallbackPath: 'Settings > Apps > Default apps > Home app > Keel',
  },
  {
    id: 'grant_write_secure_settings',
    title: 'Grant WRITE_SECURE_SETTINGS',
    category: 'permissions',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Keel cannot toggle animation scales, gesture bars, or system settings directly.',
    rootCause: 'Android marks WRITE_SECURE_SETTINGS as a signature|privileged permission unavailable to normal apps.',
    solution: 'Grant it once via Shizuku so Keel keeps self-healing even after Shizuku stops on reboot.',
    shizukuCommand: `pm grant ${KEEL_PACKAGE} android.permission.WRITE_SECURE_SETTINGS`,
    rollbackCommand: `pm revoke ${KEEL_PACKAGE} android.permission.WRITE_SECURE_SETTINGS`,
    manualFallbackPath: 'No manual toggle exists; grant once via ADB or Shizuku.',
  },
  {
    id: 'battery_doze_whitelist',
    title: 'Exempt Keel from Doze & battery kill',
    category: 'battery',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Android kills Keel while idle, causing home-screen reloads and redraw flicker.',
    rootCause: 'App standby buckets and Doze restrict background processes for third-party launchers.',
    solution: 'Add Keel to the system deviceidle whitelist and force ACTIVE standby bucket.',
    shizukuCommand: `dumpsys deviceidle whitelist +${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} active`,
    rollbackCommand: `dumpsys deviceidle whitelist -${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} working_set`,
    manualFallbackPath: 'Settings > Apps > Keel > Battery > Unrestricted',
  },
  {
    id: 'animation_scale_half',
    title: 'Normalize animation scales to 0.5x',
    category: 'animations',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Setting animations to 0x breaks Recents cards and causes black flashes on HyperOS & ColorOS.',
    rootCause: 'OEM QuickStep recents controllers expect a non-zero animation duration callback.',
    solution: 'Set window, transition, and animator scales to 0.5x for snappy transitions with intact Recents.',
    shizukuCommand:
      'settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5',
    rollbackCommand:
      'settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0',
    manualFallbackPath: 'Settings > Developer options > Window/Transition/Animator scale > 0.5x',
  },
  {
    id: 'disable_phantom_killer',
    title: 'Lift Android phantom process killer',
    category: 'background',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Background helper processes and Shizuku tools get terminated with signal 9 after 32 child procs.',
    rootCause: 'Android 12–15 caps total phantom background processes globally at 32.',
    solution: 'Disable the phantom process monitor flag so Keel helpers and Shizuku stay alive.',
    shizukuCommand:
      'settings put global settings_enable_monitor_phantom_procs false && device_config put activity_manager max_phantom_processes 2147483647',
    rollbackCommand:
      'settings put global settings_enable_monitor_phantom_procs true && device_config put activity_manager max_phantom_processes 32',
    manualFallbackPath: 'Settings > Developer options > Disable child process restrictions (Android 14+)',
  },
  {
    id: 'appops_background_start',
    title: 'Allow background activity & overlay',
    category: 'background',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Quick shortcuts, gesture helpers, and widgets fail to launch apps from the background.',
    rootCause: 'Android AppOps blocks RUN_ANY_IN_BACKGROUND and SYSTEM_ALERT_WINDOW by default.',
    solution: 'Allow background execution, wake lock, and overlay AppOps for Keel.',
    shizukuCommand: `appops set ${KEEL_PACKAGE} RUN_IN_BACKGROUND allow && appops set ${KEEL_PACKAGE} RUN_ANY_IN_BACKGROUND allow && appops set ${KEEL_PACKAGE} SYSTEM_ALERT_WINDOW allow`,
    rollbackCommand: `appops set ${KEEL_PACKAGE} RUN_IN_BACKGROUND default && appops set ${KEEL_PACKAGE} RUN_ANY_IN_BACKGROUND default && appops set ${KEEL_PACKAGE} SYSTEM_ALERT_WINDOW default`,
    manualFallbackPath: 'Settings > Apps > Keel > Permissions > Display over other apps',
  },
  {
    id: 'hyperos_gesture_mode',
    title: 'HyperOS safe navigation reset (3-button)',
    category: 'gestures',
    oems: ['hyperos', 'miui'],
    support: 'oem_manual',
    risk: 'safe',
    problem: 'Hiding the nav bar on HyperOS 2/3 leaves users without working swipe gestures or buttons.',
    rootCause: 'Xiaomi couples full-screen gesture recents directly inside com.miui.home SystemUI plugin.',
    solution:
      'Keep the system 3-button nav bar visible and clear broken immersive/hidden flags so navigation stays 100% functional.',
    shizukuCommand:
      'settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*',
    rollbackCommand:
      'settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*',
    manualFallbackPath: 'Settings > Home screen > System navigation > Buttons',
    honestNote:
      'Honest limit: No non-root app can enable native third-party full-screen gestures on HyperOS 2/3. Keel never hides the nav bar just to fake a gesture pill.',
  },
  {
    id: 'hyperos_autostart_appops',
    title: 'HyperOS autostart & popup bypass',
    category: 'background',
    oems: ['hyperos', 'miui'],
    support: 'shizuku_assisted',
    risk: 'safe',
    problem: 'HyperOS stops Keel from re-starting after RAM clearing or opening pop-up windows.',
    rootCause: 'MIUI/HyperOS adds proprietary AppOps codes (10008 autostart, 10021 background start).',
    solution: 'Allow MIUI/HyperOS custom AppOps (10008/10021) and whitelist from PowerKeeper.',
    shizukuCommand: `cmd appops set ${KEEL_PACKAGE} 10008 allow && cmd appops set ${KEEL_PACKAGE} 10021 allow`,
    rollbackCommand: `cmd appops set ${KEEL_PACKAGE} 10008 default && cmd appops set ${KEEL_PACKAGE} 10021 default`,
    manualFallbackPath: 'Security app > Permissions > Autostart & Other permissions > Keel',
    honestNote: 'Some HyperOS 3 builds ignore shell changes for op 10008 until toggled once in Security Center.',
  },
  {
    id: 'hyperos_powerkeeper_ignore',
    title: 'Reduce HyperOS PowerKeeper kills',
    category: 'battery',
    oems: ['hyperos', 'miui'],
    support: 'shizuku_assisted',
    risk: 'moderate',
    problem: 'PowerKeeper clears Keel from memory overnight even with standard Android Doze exempt.',
    rootCause: 'com.miui.powerkeeper enforces its own thermal and RAM killer independent of Doze.',
    solution: 'Set HyperOS miui_optimization battery state and grant unrestricted app standby for Keel.',
    shizukuCommand: `am set-inactive ${KEEL_PACKAGE} false && dumpsys deviceidle whitelist +${KEEL_PACKAGE}`,
    rollbackCommand: `am set-inactive ${KEEL_PACKAGE} false`,
    manualFallbackPath: 'App info > Keel > Battery saver > No restrictions',
  },
  {
    id: 'hyperos_notification_shade',
    title: 'Instant swipe-down notification shade',
    category: 'notifications',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Reaching the top of tall 6.7" displays to pull down notifications hurts one-handed use.',
    rootCause: 'Android blocks third-party apps from expanding the shade reliably on API 31+ without privilege.',
    solution: 'Expand the notification shade immediately via Shizuku statusbar command.',
    shizukuCommand: 'cmd statusbar expand-notifications',
    rollbackCommand: 'cmd statusbar collapse',
    manualFallbackPath: 'Use Accessibility gesture fallback inside Keel settings if Shizuku is off.',
  },
  {
    id: 'screen_lock_keyevent',
    title: 'Double-tap to lock (keeps biometrics)',
    category: 'gestures',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Legacy Device Admin lock disables fingerprint unlock until PIN is entered.',
    rootCause: 'forceLock() triggers strong-auth lock, whereas keyevent SLEEP mimics the power button.',
    solution: 'Send hardware SLEEP keyevent (223) via Shizuku so fingerprint/face unlock keep working.',
    shizukuCommand: 'input keyevent 223',
    rollbackCommand: 'input keyevent 224',
    manualFallbackPath: 'Keel falls back to AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN when Shizuku stops.',
  },
  {
    id: 'reduce_home_delay_oplus',
    title: 'Fix ColorOS/OxygenOS/Realme home delay',
    category: 'gestures',
    oems: ['coloros', 'oxygenos', 'realmeui'],
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Pressing Home or swiping up pauses 1–2 seconds before icons respond.',
    rootCause: 'Oplus launchers retain home-transition priority when system transition scales exceed 0.5x.',
    solution: 'Force 0.5x transitions and mark Keel as active non-stopped package with unrestricted background.',
    shizukuCommand: `settings put global transition_animation_scale 0.5 && am set-standby-bucket ${KEEL_PACKAGE} active`,
    rollbackCommand: `settings put global transition_animation_scale 1.0 && am set-standby-bucket ${KEEL_PACKAGE} working_set`,
    manualFallbackPath: 'Settings > Additional settings > Developer options > Transition animation scale > 0.5x',
  },
  {
    id: 'oneui_sleep_exempt',
    title: 'Samsung One UI Deep Sleep exemption',
    category: 'battery',
    oems: ['oneui'],
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Samsung Device Care puts third-party launchers to sleep after 3 days of low foreground time.',
    rootCause: 'One UI classifies HOME-category apps using standard usage timers if not exempted.',
    solution: 'Set active standby bucket and disable idle restriction in DeviceIdleController.',
    shizukuCommand: `dumpsys deviceidle whitelist +${KEEL_PACKAGE} && cmd appops set ${KEEL_PACKAGE} RUN_ANY_IN_BACKGROUND allow`,
    rollbackCommand: `dumpsys deviceidle whitelist -${KEEL_PACKAGE} && cmd appops set ${KEEL_PACKAGE} RUN_ANY_IN_BACKGROUND default`,
    manualFallbackPath: 'Settings > Device care > Battery > Background usage limits > Never sleeping apps',
  },
  {
    id: 'vivo_origin_home_lock',
    title: 'Vivo OriginOS home protection override',
    category: 'permissions',
    oems: ['originos'],
    support: 'oem_manual',
    risk: 'safe',
    problem: 'OriginOS refuses to swap default launcher unless an anti-hijack toggle is turned off.',
    rootCause: 'Vivo protects com.bbk.launcher2 inside Settings > More settings > Applications.',
    solution: 'Open Default Home settings manually, disable "Prevent replacing home app", then apply HOME role.',
    shizukuCommand: `cmd role add-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
    rollbackCommand: `cmd role remove-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
    manualFallbackPath: 'Settings > Apps > Default apps > Home app > Allow replacing home app',
    honestNote: 'Requires flipping the Vivo anti-replace switch once before Shizuku role assignment sticks.',
  },
  {
    id: 'honor_huawei_powergenie',
    title: 'MagicOS / HarmonyOS launch manager fix',
    category: 'battery',
    oems: ['magicos', 'harmonyos'],
    support: 'shizuku_assisted',
    risk: 'safe',
    problem: 'PowerGenie closes Keel shortly after locking the screen.',
    rootCause: 'Honor/Huawei background policy overrides Doze whitelist unless Manual launch is enabled.',
    solution: 'Whitelist via DeviceIdle and force active bucket; pair with manual Launch settings toggle.',
    shizukuCommand: `dumpsys deviceidle whitelist +${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} active`,
    rollbackCommand: `dumpsys deviceidle whitelist -${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} working_set`,
    manualFallbackPath: 'Settings > Battery > App launch > Keel > Manage manually (enable all 3)',
  },
  {
    id: 'cache_trim_safe',
    title: 'Safe app cache trim & ART speed profile',
    category: 'performance',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'App drawer scroll stutters on budget/midrange phones after OS updates.',
    rootCause: 'Uncompiled bytecode profiles after system OTA slow RecyclerView inflation and cold launches.',
    solution: 'Run ART profile compilation specifically for Keel without touching user data.',
    shizukuCommand: `cmd package compile -m speed-profile -f ${KEEL_PACKAGE}`,
    rollbackCommand: `cmd package compile --reset ${KEEL_PACKAGE}`,
    manualFallbackPath: 'Automatic over time while charging overnight.',
  },
  {
    id: 'notification_badges_enable',
    title: 'Enable notification dots & listener access',
    category: 'notifications',
    oems: 'all',
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Unread notification badges disappear on third-party launchers after HyperOS/ColorOS/One UI updates.',
    rootCause: 'OEM battery managers revoke NotificationListenerService access and disable secure notification_badging.',
    solution: 'Authorize Keel BadgeListenerService via Shizuku and enable system notification_badging.',
    shizukuCommand: `cmd notification allow_listener ${KEEL_PACKAGE}/${KEEL_PACKAGE}.core.notifications.BadgeListenerService && settings put secure notification_badging 1`,
    rollbackCommand: `cmd notification disallow_listener ${KEEL_PACKAGE}/${KEEL_PACKAGE}.core.notifications.BadgeListenerService && settings put secure notification_badging 0`,
    manualFallbackPath: 'Settings > Privacy / Special app access > Notification access > Keel',
  },
  {
    id: 'smooth_refresh_animations',
    title: 'Stabilize 120Hz smooth launcher transitions',
    category: 'animations',
    oems: ['hyperos', 'miui', 'oneui', 'coloros', 'oxygenos', 'realmeui', 'originos', 'nothingos'],
    support: 'shizuku_full',
    risk: 'safe',
    problem: 'Some ROMs throttle third-party launchers down to 60Hz, causing choppy drawer swipes.',
    rootCause: 'Dynamic refresh tables whitelist only stock home packages for peak 120Hz rendering.',
    solution: 'Request peak refresh rate and pair with 0.5x window/transition/animator scales.',
    shizukuCommand:
      'settings put system peak_refresh_rate 120.0 && settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5',
    rollbackCommand:
      'settings delete system peak_refresh_rate && settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0',
    manualFallbackPath: 'Settings > Display > Refresh rate > Custom 120Hz',
  },
];

export function isShizukuReady(mode: ShizukuMode): boolean {
  return mode === 'wireless_adb' || mode === 'adb_usb' || mode === 'root';
}

export function getFixesForOem(oemId: OemId): RestrictionFix[] {
  return RESTRICTION_FIXES.filter((fix) => fix.oems === 'all' || fix.oems.includes(oemId));
}

export function shouldEnterSafeMode(crashTimes: number[], now: number): boolean {
  const validCount = crashTimes.filter((t) => now >= t && now - t <= CRASH_WINDOW_MS).length;
  return validCount >= CRASH_LIMIT;
}

export function createDefaultConfig(): KeelConfigData {
  return {
    v: 2,
    dock: [...DEFAULT_DOCK_PKGS],
    hiddenPkgs: [],
    showLabels: true,
    swipeDownAction: 'notifications',
    doubleTapLock: true,
    autoHealEnabled: true,
    wallpaperId: 'horizon',
    iconShape: 'squircle',
    gridPreset: '4x5',
    iconSize: 'default',
    searchBarPlacement: 'below_dock',
    themeMode: 'adaptive',
    showAtAGlance: true,
    showSuggestions: true,
    showDockBg: true,
    showBadges: true,
    folders: DEFAULT_FOLDERS.map((f) => ({ ...f, pkgs: [...f.pkgs] })),
    homePage0Pkgs: [...DEFAULT_PAGE0_PKGS],
    homePage1Pkgs: [...DEFAULT_PAGE1_PKGS],
    customLabels: {},
    widgets: [...DEFAULT_WIDGETS],
    pinnedNote: 'Enable Shizuku once for instant shade, lock & OEM fixes.',
    recentPkgs: [
      'com.google.android.apps.messaging',
      'moe.shizuku.privileged.api',
      'com.android.chrome',
      'com.android.camera',
    ],
  };
}

export function sanitizePkgList(input: unknown, maxItems?: number): string[] {
  if (!Array.isArray(input)) return [];
  const seen = new Set<string>();
  const result: string[] = [];
  for (const item of input) {
    if (typeof item !== 'string') continue;
    const trimmed = item.trim();
    if (!trimmed || seen.has(trimmed)) continue;
    seen.add(trimmed);
    result.push(trimmed);
    if (maxItems !== undefined && result.length >= maxItems) break;
  }
  return result;
}

/** Strict parser supporting both legacy Keel v1 configs and upgraded v2 configs. Never throws. */
export function parseKeelConfig(raw: string | null | undefined): KeelConfigData | null {
  if (!raw || !raw.trim()) return null;
  try {
    const parsed: unknown = JSON.parse(raw);
    if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) return null;
    const obj = parsed as Record<string, unknown>;
    const version = obj.v;

    if (version === 1) {
      if (!Array.isArray(obj.dock)) return null;
      return {
        ...createDefaultConfig(),
        dock: sanitizePkgList(obj.dock, MAX_DOCK),
      };
    }

    if (version === 2) {
      if (!Array.isArray(obj.dock)) return null;
      const defaults = createDefaultConfig();
      const swipe = obj.swipeDownAction;
      const wallpaper = obj.wallpaperId;
      const iconShape = obj.iconShape as IconShape | undefined;
      const gridPreset = obj.gridPreset as GridPreset | undefined;
      const iconSize = obj.iconSize as IconSize | undefined;
      const searchBarPlacement = obj.searchBarPlacement as SearchBarPlacement | undefined;
      const themeMode = obj.themeMode as LauncherThemeMode | undefined;
      const validFolders: LauncherFolder[] = Array.isArray(obj.folders)
        ? obj.folders
            .filter((f): f is Record<string, unknown> => typeof f === 'object' && f !== null)
            .map((f, idx) => ({
              id: typeof f.id === 'string' && f.id.trim() ? f.id.trim() : `folder_${idx}`,
              name: typeof f.name === 'string' && f.name.trim() ? f.name.trim().slice(0, 20) : 'Folder',
              pkgs: sanitizePkgList(f.pkgs, 12),
            }))
            .filter((f) => f.pkgs.length > 0)
        : (defaults.folders ?? []);
      const validWidgets: HomeWidgetId[] = Array.isArray(obj.widgets)
        ? obj.widgets.filter(
            (w): w is HomeWidgetId => w === 'status' || w === 'controls' || w === 'note',
          )
        : (defaults.widgets ?? []);
      const customLabels: Record<string, string> = {};
      if (typeof obj.customLabels === 'object' && obj.customLabels !== null && !Array.isArray(obj.customLabels)) {
        for (const [k, v] of Object.entries(obj.customLabels as Record<string, unknown>)) {
          if (typeof v === 'string' && v.trim()) {
            customLabels[k] = v.trim().slice(0, 18);
          }
        }
      }

      return {
        v: 2,
        dock: sanitizePkgList(obj.dock, MAX_DOCK),
        hiddenPkgs: sanitizePkgList(obj.hiddenPkgs),
        showLabels: typeof obj.showLabels === 'boolean' ? obj.showLabels : true,
        swipeDownAction:
          swipe === 'notifications' || swipe === 'search' || swipe === 'none'
            ? swipe
            : 'notifications',
        doubleTapLock: typeof obj.doubleTapLock === 'boolean' ? obj.doubleTapLock : true,
        autoHealEnabled: typeof obj.autoHealEnabled === 'boolean' ? obj.autoHealEnabled : true,
        wallpaperId:
          wallpaper === 'horizon' || wallpaper === 'midnight' || wallpaper === 'slate'
            ? wallpaper
            : 'horizon',
        iconShape:
          iconShape === 'squircle' || iconShape === 'circle' || iconShape === 'rounded' || iconShape === 'teardrop'
            ? iconShape
            : 'squircle',
        gridPreset:
          gridPreset === '4x5' || gridPreset === '5x5' || gridPreset === '5x6'
            ? gridPreset
            : '4x5',
        iconSize:
          iconSize === 'compact' || iconSize === 'default' || iconSize === 'large'
            ? iconSize
            : 'default',
        searchBarPlacement:
          searchBarPlacement === 'below_dock' || searchBarPlacement === 'above_dock' || searchBarPlacement === 'hidden'
            ? searchBarPlacement
            : 'below_dock',
        themeMode:
          themeMode === 'adaptive' || themeMode === 'amoled' || themeMode === 'frosted'
            ? themeMode
            : 'adaptive',
        showAtAGlance: typeof obj.showAtAGlance === 'boolean' ? obj.showAtAGlance : true,
        showSuggestions: typeof obj.showSuggestions === 'boolean' ? obj.showSuggestions : true,
        showDockBg: typeof obj.showDockBg === 'boolean' ? obj.showDockBg : true,
        showBadges: typeof obj.showBadges === 'boolean' ? obj.showBadges : true,
        folders: validFolders,
        homePage0Pkgs: Array.isArray(obj.homePage0Pkgs)
          ? sanitizePkgList(obj.homePage0Pkgs, 20)
          : (defaults.homePage0Pkgs ?? []),
        homePage1Pkgs: Array.isArray(obj.homePage1Pkgs)
          ? sanitizePkgList(obj.homePage1Pkgs, 20)
          : (defaults.homePage1Pkgs ?? []),
        customLabels,
        widgets: validWidgets,
        pinnedNote: typeof obj.pinnedNote === 'string' ? obj.pinnedNote.slice(0, 140) : defaults.pinnedNote,
        recentPkgs: Array.isArray(obj.recentPkgs)
          ? sanitizePkgList(obj.recentPkgs, 8)
          : (defaults.recentPkgs ?? []),
      };
    }

    return null;
  } catch {
    return null;
  }
}

export function loadConfigWithRollback(
  currentRaw: string | null | undefined,
  lastGoodRaw: string | null | undefined,
): { config: KeelConfigData; source: 'current' | 'last_good' | 'default' } {
  const current = parseKeelConfig(currentRaw);
  if (current) return { config: current, source: 'current' };
  const lastGood = parseKeelConfig(lastGoodRaw);
  if (lastGood) return { config: lastGood, source: 'last_good' };
  return { config: createDefaultConfig(), source: 'default' };
}

export function selfHealDock(dock: string[], installedPkgs: Set<string>): string[] {
  return sanitizePkgList(dock, MAX_DOCK).filter((pkg) => installedPkgs.has(pkg));
}

export function evaluateHealthChecks(state: LauncherSimState): HealthCheckItem[] {
  const profile = OEM_PROFILES[state.oemId];
  const shizukuReady = isShizukuReady(state.shizukuMode);
  const applied = new Set(state.appliedFixIds);

  const checks: HealthCheckItem[] = [
    {
      id: 'default_home',
      title: 'Default home app',
      status: state.isDefaultHome || applied.has('set_default_home_role') ? 'OK' : 'WARN',
      detail:
        state.isDefaultHome || applied.has('set_default_home_role')
          ? 'Keel holds android.app.role.HOME.'
          : 'Stock launcher is still default. Assign via Settings or Shizuku role command.',
      fixId: 'set_default_home_role',
    },
    {
      id: 'shizuku_bridge',
      title: 'Shizuku command bridge',
      status: shizukuReady ? 'OK' : state.shizukuMode === 'running_ungranted' ? 'WARN' : 'INFO',
      detail: shizukuReady
        ? `Connected via ${state.shizukuMode === 'root' ? 'Root' : state.shizukuMode === 'adb_usb' ? 'ADB (USB)' : 'Wireless Debugging'}.`
        : state.shizukuMode === 'running_ungranted'
          ? 'Shizuku is running, waiting for Keel permission approval.'
          : state.shizukuMode === 'stopped'
            ? 'Shizuku is installed but stopped. Start via Wireless Debugging or ADB.'
            : 'Shizuku not active. Keel still works with standard Android settings fallback.',
      manualAction: 'Switch Shizuku mode in Control Deck to grant access.',
    },
    {
      id: 'secure_settings',
      title: 'WRITE_SECURE_SETTINGS',
      status: applied.has('grant_write_secure_settings') ? 'OK' : 'INFO',
      detail: applied.has('grant_write_secure_settings')
        ? 'Granted. Self-healing survives reboots even when Shizuku sleeps.'
        : 'Optional one-time Shizuku grant lets Keel adjust animations & gestures without root.',
      fixId: 'grant_write_secure_settings',
    },
    {
      id: 'battery_opt',
      title: 'Battery & Doze exemption',
      status: applied.has('battery_doze_whitelist') ? 'OK' : 'WARN',
      detail: applied.has('battery_doze_whitelist')
        ? 'Keel is whitelisted from Doze and set to active standby bucket.'
        : `Android may kill Keel in the background. ${profile.autostartHint}`,
      fixId: 'battery_doze_whitelist',
    },
    {
      id: 'animation_scale',
      title: 'Animation scale (0.5x safe)',
      status: applied.has('animation_scale_half') ? 'OK' : 'WARN',
      detail: applied.has('animation_scale_half')
        ? 'Scales normalized to 0.5x so Recents and app switches stay smooth.'
        : '0x animations can break Recents on HyperOS/ColorOS. Normalize to 0.5x.',
      fixId: 'animation_scale_half',
    },
    {
      id: 'phantom_procs',
      title: 'Phantom process killer',
      status: applied.has('disable_phantom_killer') ? 'OK' : 'INFO',
      detail: applied.has('disable_phantom_killer')
        ? 'Phantom process cap lifted so background Shizuku helpers stay alive.'
        : 'Android 12–15 kills child processes after 32 instances during heavy multitasking.',
      fixId: 'disable_phantom_killer',
    },
  ];

  if (profile.xiaomiFamily) {
    const navDiag = getNavigationCompatibility(state.oemId, applied.has('hyperos_gesture_mode') ? 'buttons' : 'gesture');
    checks.push({
      id: 'hyperos_gestures',
      title: `${profile.osVersion} navigation (${navDiag.status})`,
      status: applied.has('hyperos_gesture_mode') ? 'OK' : 'WARN',
      detail: navDiag.detail,
      fixId: 'hyperos_gesture_mode',
    });
    checks.push({
      id: 'hyperos_autostart',
      title: 'Xiaomi autostart & popup windows',
      status: applied.has('hyperos_autostart_appops') ? 'OK' : 'INFO',
      detail: applied.has('hyperos_autostart_appops')
        ? 'Custom MIUI/HyperOS AppOps (10008/10021) allowed.'
        : 'Enable Autostart and Display pop-up windows in Security Center (or apply AppOps).',
      fixId: 'hyperos_autostart_appops',
    });
  }

  checks.push({
    id: 'notification_badges',
    title: 'Notification badges & listener',
    status: applied.has('notification_badges_enable') ? 'OK' : 'WARN',
    detail: applied.has('notification_badges_enable')
      ? 'BadgeListenerService authorized and notification_badging enabled.'
      : 'Notification access is blocked or revoked. Enable via Shizuku to restore unread dots.',
    fixId: 'notification_badges_enable',
  });

  return checks;
}

const VALID_PKG_REGEX = /^[a-zA-Z0-9._]+$/;

/** Evaluates live Shizuku connection & permission status for auto-checking and prompt UI. */
export function getShizukuPermissionStatus(mode: ShizukuMode): ShizukuPermissionStatus {
  if (mode === 'not_installed') {
    return {
      mode,
      installed: false,
      binderAlive: false,
      permissionGranted: false,
      ready: false,
      needsPrompt: true,
      headline: 'Shizuku is not installed',
      detail: 'Install Shizuku from GitHub or Play Store to enable one-click HyperOS and OEM restriction repairs without root.',
      setupSteps: [
        'Install Shizuku (moe.shizuku.privileged.api).',
        'Enable Developer options & Wireless Debugging on your phone.',
        'Pair Shizuku once via pairing code, then return to Keel.',
      ],
    };
  }
  if (mode === 'stopped') {
    return {
      mode,
      installed: true,
      binderAlive: false,
      permissionGranted: false,
      ready: false,
      needsPrompt: true,
      headline: 'Shizuku service is stopped',
      detail: 'Shizuku needs to be started after every reboot unless you use root. Start it via Wireless Debugging or USB ADB.',
      setupSteps: [
        'Open Shizuku and tap Start under Wireless Debugging.',
        'Keep Wi-Fi on while pairing/starting (you can disable Wireless Debugging afterward on some ROMs).',
        'Keel detects the active binder automatically and requests permission.',
      ],
    };
  }
  if (mode === 'running_ungranted') {
    return {
      mode,
      installed: true,
      binderAlive: true,
      permissionGranted: false,
      ready: false,
      needsPrompt: true,
      headline: 'Permission required for Keel',
      detail: 'Shizuku binder is running, waiting for you to tap Allow so Keel can run allowlisted repair commands.',
      setupSteps: [
        'Tap Request permission below.',
        'Select "Allow all the time" inside the Shizuku prompt.',
        'Run any one-click fix card or undo changes anytime.',
      ],
    };
  }
  const sourceLabel =
    mode === 'root' ? 'Root' : mode === 'adb_usb' ? 'ADB (USB)' : 'Wireless Debugging';
  return {
    mode,
    installed: true,
    binderAlive: true,
    permissionGranted: true,
    ready: true,
    needsPrompt: false,
    headline: `Connected via ${sourceLabel}`,
    detail: 'Automatic status check passed. Secure allowlisted command wrapper is ready.',
    setupSteps: [],
  };
}

/** Pure TypeScript mirror of Kotlin ShizukuExecutor security checks. */
export function validateSecureExecution(
  fixId: string,
  packageName: string,
  mode: ShizukuMode,
): SecureExecutionCheck {
  const packageValid = VALID_PKG_REGEX.test(packageName);
  const fix = RESTRICTION_FIXES.find((f) => f.id === fixId);
  const commandAllowlisted = Boolean(fix);
  const binderReady = isShizukuReady(mode);
  const hasRollback = Boolean(fix && fix.rollbackCommand.trim().length > 0);
  const sanitizedCommand = fix
    ? fix.shizukuCommand.replaceAll(KEEL_PACKAGE, packageName)
    : '';
  const rollbackCommand = fix
    ? fix.rollbackCommand.replaceAll(KEEL_PACKAGE, packageName)
    : '';

  if (!packageValid) {
    return {
      allowed: false,
      packageValid: false,
      commandAllowlisted,
      binderReady,
      hasRollback,
      timeoutSec: 8,
      sanitizedCommand: '',
      rollbackCommand: '',
      reason: 'Blocked: package name failed strict allowlist regex (shell injection guard).',
    };
  }
  if (!commandAllowlisted || !fix) {
    return {
      allowed: false,
      packageValid,
      commandAllowlisted: false,
      binderReady,
      hasRollback: false,
      timeoutSec: 8,
      sanitizedCommand: '',
      rollbackCommand: '',
      reason: `Blocked: command ID "${fixId}" is not in the Shizuku allowlist.`,
    };
  }
  if (!hasRollback) {
    return {
      allowed: false,
      packageValid,
      commandAllowlisted,
      binderReady,
      hasRollback: false,
      timeoutSec: 8,
      sanitizedCommand,
      rollbackCommand: '',
      reason: 'Blocked: every privileged command must define a rollback command.',
    };
  }
  if (!binderReady) {
    return {
      allowed: false,
      packageValid,
      commandAllowlisted,
      binderReady: false,
      hasRollback,
      timeoutSec: 8,
      sanitizedCommand,
      rollbackCommand,
      reason: 'Waiting for Shizuku binder connection and permission grant.',
    };
  }
  return {
    allowed: true,
    packageValid: true,
    commandAllowlisted: true,
    binderReady: true,
    hasRollback: true,
    timeoutSec: 8,
    sanitizedCommand,
    rollbackCommand,
    reason: 'Passed all wrapper guards: allowlist, package regex, rollback pair, and active binder.',
  };
}

/** Detects active OEM restrictions for the dedicated Troubleshoot dashboard UI. */
export function detectOemRestrictions(state: LauncherSimState): TroubleshootFinding[] {
  const profile = OEM_PROFILES[state.oemId];
  const applied = new Set(state.appliedFixIds);

  const findings: TroubleshootFinding[] = [];

  // 1. Default gestures / Recents lock
  if (profile.xiaomiFamily) {
    findings.push({
      id: 'detect_hyperos_recents_gestures',
      area: 'gestures',
      title: `${profile.osVersion} gesture & recents lock (OEM RESTRICTED)`,
      oemSource: 'com.miui.home / SystemUI plugin',
      impact: 'Native full-screen gestures are blocked on third-party launchers without root; hiding the nav bar breaks navigation.',
      detectionSignal: 'ro.mi.os.version.name detected · force_fsg_nav_bar kept 0 (safe)',
      detected: true,
      resolved: applied.has('hyperos_gesture_mode'),
      fixId: 'hyperos_gesture_mode',
      fixLabel: 'Ensure safe 3-button nav',
      support: 'oem_manual',
      shizukuCommand:
        'settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*',
      rollbackCommand:
        'settings put global force_fsg_nav_bar 0 && settings put secure hide_gesture_line 0 && settings put global policy_control null*',
      manualFallback: 'Settings > Home screen > System navigation > Buttons',
      honestNote:
        'Honest limit: Without root, no app can restore native com.miui.home swipe gestures on HyperOS 2/3. Keel keeps your system buttons safe and never fakes a gesture pill.',
    });
  } else if (profile.needsNavWorkaround) {
    findings.push({
      id: 'detect_oem_home_delay',
      area: 'recents',
      title: `${profile.name} home & recents transition delay`,
      oemSource: `${profile.manufacturer} QuickStep wrapper`,
      impact: '1–2 second pause after pressing Home before icons respond.',
      detectionSignal: 'OEM home-transition priority mismatch · transition_animation_scale>=1.0',
      detected: true,
      resolved: applied.has('reduce_home_delay_oplus') || applied.has('set_default_home_role'),
      fixId:
        state.oemId === 'coloros' || state.oemId === 'oxygenos' || state.oemId === 'realmeui'
          ? 'reduce_home_delay_oplus'
          : 'set_default_home_role',
      fixLabel: 'Speed up home switch',
      support: state.oemId === 'originos' ? 'oem_manual' : 'shizuku_full',
      shizukuCommand: `settings put global transition_animation_scale 0.5 && am set-standby-bucket ${KEEL_PACKAGE} active`,
      rollbackCommand: `settings put global transition_animation_scale 1.0 && am set-standby-bucket ${KEEL_PACKAGE} working_set`,
      manualFallback: 'Settings > Default apps > Home app > Keel',
    });
  } else {
    findings.push({
      id: 'detect_home_role',
      area: 'gestures',
      title: 'Default HOME role verification',
      oemSource: 'Android RoleManager',
      impact: 'Ensures swipe-home gestures always route straight to Keel.',
      detectionSignal: state.isDefaultHome ? 'HOME role held by dev.keel.launcher' : 'HOME role unassigned',
      detected: true,
      resolved: state.isDefaultHome || applied.has('set_default_home_role'),
      fixId: 'set_default_home_role',
      fixLabel: 'Assign HOME role',
      support: 'shizuku_full',
      shizukuCommand: `cmd role add-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
      rollbackCommand: `cmd role remove-role-holder --user 0 android.app.role.HOME ${KEEL_PACKAGE}`,
      manualFallback: 'Settings > Apps > Default apps > Home app',
    });
  }

  // 2. Smooth animations & 0x Recents bug
  findings.push({
    id: 'detect_animation_limit',
    area: 'animations',
    title: 'Animation scale limit (0x Recents bug)',
    oemSource: 'Settings.Global animation scales',
    impact: 'Animations set to 0x break Recents card transitions; uncompiled profiles cause frame drops.',
    detectionSignal: 'window/transition/animator scale check · expected 0.5x',
    detected: true,
    resolved: applied.has('animation_scale_half'),
    fixId: 'animation_scale_half',
    fixLabel: 'Restore 0.5x animations',
    support: 'shizuku_full',
    shizukuCommand:
      'settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5',
    rollbackCommand:
      'settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0',
    manualFallback: 'Developer options > Window/Transition/Animator scale > 0.5x',
  });

  // 3. Peak refresh rate throttling
  if (state.oemId !== 'aosp' && state.oemId !== 'harmonyos') {
    findings.push({
      id: 'detect_refresh_throttle',
      area: 'animations',
      title: '60Hz throttle on third-party launchers',
      oemSource: `${profile.manufacturer} dynamic refresh policy`,
      impact: 'Drawer scrolling feels choppy compared to stock launcher.',
      detectionSignal: 'peak_refresh_rate unset for non-stock HOME package',
      detected: true,
      resolved: applied.has('smooth_refresh_animations'),
      fixId: 'smooth_refresh_animations',
      fixLabel: 'Unlock smooth 120Hz',
      support: 'shizuku_full',
      shizukuCommand:
        'settings put system peak_refresh_rate 120.0 && settings put global window_animation_scale 0.5 && settings put global transition_animation_scale 0.5 && settings put global animator_duration_scale 0.5',
      rollbackCommand:
        'settings delete system peak_refresh_rate && settings put global window_animation_scale 1.0 && settings put global transition_animation_scale 1.0 && settings put global animator_duration_scale 1.0',
      manualFallback: 'Settings > Display > Refresh rate > High / 120Hz',
    });
  }

  // 4. Notification badges & listener
  findings.push({
    id: 'detect_notification_badges',
    area: 'badges',
    title: 'Notification badges & listener revoked',
    oemSource: 'NotificationManager / OEM app ops',
    impact: 'Unread notification dots fail to appear on dock and drawer icons.',
    detectionSignal: 'BadgeListenerService not in enabled_notification_listeners',
    detected: true,
    resolved: applied.has('notification_badges_enable'),
    fixId: 'notification_badges_enable',
    fixLabel: 'Restore notification badges',
    support: 'shizuku_full',
    shizukuCommand: `cmd notification allow_listener ${KEEL_PACKAGE}/${KEEL_PACKAGE}.core.notifications.BadgeListenerService && settings put secure notification_badging 1`,
    rollbackCommand: `cmd notification disallow_listener ${KEEL_PACKAGE}/${KEEL_PACKAGE}.core.notifications.BadgeListenerService && settings put secure notification_badging 0`,
    manualFallback: 'Settings > Special app access > Notification access > Keel',
  });

  // 5. Background / PowerKeeper / Doze kill
  findings.push({
    id: 'detect_background_kill',
    area: 'background',
    title: profile.xiaomiFamily
      ? 'PowerKeeper & Doze background killing'
      : `${profile.manufacturer} background freeze & Doze`,
    oemSource: profile.powerManagerPackage ?? 'Android DeviceIdleController',
    impact: 'System terminates Keel in the background, causing slow reloads and lost widget state.',
    detectionSignal: 'deviceidle whitelist missing · standby bucket != active',
    detected: true,
    resolved: applied.has('battery_doze_whitelist'),
    fixId: 'battery_doze_whitelist',
    fixLabel: 'Whitelist background',
    support: 'shizuku_full',
    shizukuCommand: `dumpsys deviceidle whitelist +${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} active`,
    rollbackCommand: `dumpsys deviceidle whitelist -${KEEL_PACKAGE} && am set-standby-bucket ${KEEL_PACKAGE} working_set`,
    manualFallback: profile.autostartHint,
  });

  // 6. Phantom process killer
  findings.push({
    id: 'detect_phantom_killer',
    area: 'recents',
    title: 'Android phantom process cap (32 procs)',
    oemSource: 'ActivityManager phantom process monitor',
    impact: 'Background helper processes get terminated with signal 9 under heavy multitasking.',
    detectionSignal: 'settings_enable_monitor_phantom_procs=true · max_phantom_processes=32',
    detected: true,
    resolved: applied.has('disable_phantom_killer'),
    fixId: 'disable_phantom_killer',
    fixLabel: 'Lift process limit',
    support: 'shizuku_full',
    shizukuCommand:
      'settings put global settings_enable_monitor_phantom_procs false && device_config put activity_manager max_phantom_processes 2147483647',
    rollbackCommand:
      'settings put global settings_enable_monitor_phantom_procs true && device_config put activity_manager max_phantom_processes 32',
    manualFallback: 'Developer options > Disable child process restrictions',
  });

  return findings;
}

export function computeHealthCounts(checks: HealthCheckItem[]): {
  ok: number;
  warn: number;
  info: number;
  total: number;
} {
  let ok = 0;
  let warn = 0;
  let info = 0;
  for (const c of checks) {
    if (c.status === 'OK') ok += 1;
    else if (c.status === 'WARN') warn += 1;
    else info += 1;
  }
  return { ok, warn, info, total: checks.length };
}

export function buildDebugReport(
  state: LauncherSimState,
  checks: HealthCheckItem[],
): string {
  const profile = OEM_PROFILES[state.oemId];
  const lines = [
    'Keel debug report',
    `App: ${KEEL_VERSION_NAME}`,
    `Device: ${profile.manufacturer} ${profile.model}`,
    `Android ${profile.androidRelease} (API ${profile.sdk})`,
    `ROM: ${profile.osVersion}`,
    `Gesture workaround needed: ${profile.needsNavWorkaround ? 'yes' : 'no'}`,
    `Shizuku state: ${state.shizukuMode}`,
    `Safe mode: ${state.crash.safeMode}`,
    `Applied fixes: ${state.appliedFixIds.length > 0 ? state.appliedFixIds.join(', ') : 'none'}`,
    'Checks:',
    ...checks.map((c) => `- [${c.status}] ${c.title}: ${c.detail}`),
    'Last crash:',
    state.crash.lastCrash || 'none',
  ];
  return lines.join('\n');
}

export function buildShellScript(oemId: OemId, mode: 'apply' | 'rollback'): string {
  const profile = OEM_PROFILES[oemId];
  const fixes = getFixesForOem(oemId).filter((f) => f.category !== 'notifications' && f.id !== 'screen_lock_keyevent');
  const header = [
    '#!/system/bin/sh',
    `# Keel Launcher ${mode === 'apply' ? 'Fix' : 'Rollback'} Script`,
    `# Target profile: ${profile.name} (${profile.manufacturer} ${profile.model})`,
    '# Run via Shizuku terminal or: adb shell sh ' + (mode === 'apply' ? 'keel-fix-all.sh' : 'keel-undo-all.sh'),
    '',
    `echo "Starting Keel ${mode} script for ${profile.name}..."`,
    '',
  ];

  const body = fixes.flatMap((fix) => {
    const cmd = mode === 'apply' ? fix.shizukuCommand : fix.rollbackCommand;
    return [
      `echo "[${fix.category}] ${fix.title}"`,
      `${cmd} || echo "  (skipped or restricted on this firmware)"`,
      '',
    ];
  });

  body.push(`echo "Done. Open Keel > Health & help to verify."`);
  return [...header, ...body].join('\n');
}

export type NavCompatStatusLabel =
  | 'SUPPORTED'
  | 'LIMITED'
  | 'OEM RESTRICTED'
  | 'UNKNOWN'
  | 'BUTTON MODE';

export interface NavCompatibilityReport {
  status: NavCompatStatusLabel;
  detail: string;
  recommendation: string;
}

/** Honest 5-state navigation compatibility check aligned with Android NavigationDiagnostics.kt. */
export function getNavigationCompatibility(
  oemId: OemId,
  navMode: 'gesture' | 'buttons' | 'unknown' = 'gesture',
): NavCompatibilityReport {
  if (navMode === 'unknown') {
    return {
      status: 'UNKNOWN',
      detail: 'System navigation mode could not be read on this firmware.',
      recommendation: 'Check Settings > System navigation manually.',
    };
  }
  if (navMode === 'buttons') {
    return {
      status: 'BUTTON MODE',
      detail: '3-button system navigation is active and reliable with Keel.',
      recommendation: 'Recommended on HyperOS/MIUI. Keep system buttons visible.',
    };
  }
  if (oemId === 'hyperos' || oemId === 'miui') {
    return {
      status: 'OEM RESTRICTED',
      detail: 'Xiaomi locks full-screen gesture recents to com.miui.home. Keel never hides the nav bar to fake gestures.',
      recommendation: 'Use 3-button navigation with Keel, or stock launcher for native gestures.',
    };
  }
  if (oemId === 'aosp' || oemId === 'nothingos' || oemId === 'oneui') {
    return {
      status: 'SUPPORTED',
      detail: 'Native Android gesture navigation works with Keel.',
      recommendation: 'Keep Keel assigned as default Home role.',
    };
  }
  return {
    status: 'LIMITED',
    detail: 'Third-party gesture navigation works with occasional QuickStep transition lag.',
    recommendation: 'Set animation scales to 0.5x or switch to 3-button mode for zero delay.',
  };
}

export function recordSimulatedCrash(crash: CrashState, now: number, reason: string): CrashState {
  const nextTimes = [...crash.crashTimes, now].slice(-10);
  const safeMode = shouldEnterSafeMode(nextTimes, now);
  return {
    safeMode,
    crashTimes: nextTimes,
    lastCrash: `${reason}\n  at dev.keel.launcher.home.HomeActivity.onResume(HomeActivity.kt:134)\n  at android.app.Activity.performResume(Activity.java:8912)`,
  };
}
