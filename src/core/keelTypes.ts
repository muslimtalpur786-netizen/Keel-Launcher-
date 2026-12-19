export type OemId =
  | 'hyperos'
  | 'miui'
  | 'oneui'
  | 'coloros'
  | 'originos'
  | 'oxygenos'
  | 'realmeui'
  | 'magicos'
  | 'harmonyos'
  | 'nothingos'
  | 'aosp';

export type ShizukuMode =
  | 'not_installed'
  | 'stopped'
  | 'running_ungranted'
  | 'wireless_adb'
  | 'adb_usb'
  | 'root';

export type FixCategory =
  | 'gestures'
  | 'battery'
  | 'background'
  | 'animations'
  | 'notifications'
  | 'permissions'
  | 'performance';

export type FixSupportLevel = 'shizuku_full' | 'shizuku_assisted' | 'oem_manual';

export type FixRiskLevel = 'safe' | 'moderate' | 'careful';

export interface OemProfile {
  id: OemId;
  name: string;
  manufacturer: string;
  model: string;
  osVersion: string;
  androidRelease: string;
  sdk: number;
  xiaomiFamily: boolean;
  needsNavWorkaround: boolean;
  blockerSummary: string;
  autostartHint: string;
  powerManagerPackage?: string;
}

export interface RestrictionFix {
  id: string;
  title: string;
  category: FixCategory;
  oems: OemId[] | 'all';
  support: FixSupportLevel;
  risk: FixRiskLevel;
  problem: string;
  rootCause: string;
  solution: string;
  shizukuCommand: string;
  rollbackCommand: string;
  requiresReboot?: boolean;
  manualFallbackPath: string;
  honestNote?: string;
}

export type HealthStatus = 'OK' | 'WARN' | 'INFO';

export interface HealthCheckItem {
  id: string;
  title: string;
  status: HealthStatus;
  detail: string;
  fixId?: string;
  manualAction?: string;
}

export type IconShape = 'squircle' | 'circle' | 'rounded' | 'teardrop';
export type GridPreset = '4x5' | '5x5' | '5x6';
export type IconSize = 'compact' | 'default' | 'large';
export type SearchBarPlacement = 'below_dock' | 'above_dock' | 'hidden';
export type LauncherThemeMode = 'adaptive' | 'amoled' | 'frosted';
export type DrawerTab = 'All' | 'Communication' | 'Media' | 'Tools' | 'System';
export type HomeWidgetId = 'status' | 'controls' | 'note';

export interface LauncherFolder {
  id: string;
  name: string;
  pkgs: string[];
}

export interface KeelConfigData {
  v: 2;
  dock: string[];
  hiddenPkgs: string[];
  showLabels: boolean;
  swipeDownAction: 'notifications' | 'search' | 'none';
  doubleTapLock: boolean;
  autoHealEnabled: boolean;
  wallpaperId: 'horizon' | 'midnight' | 'slate';
  iconShape?: IconShape;
  gridPreset?: GridPreset;
  iconSize?: IconSize;
  searchBarPlacement?: SearchBarPlacement;
  themeMode?: LauncherThemeMode;
  showAtAGlance?: boolean;
  showSuggestions?: boolean;
  showDockBg?: boolean;
  showBadges?: boolean;
  folders?: LauncherFolder[];
  homePage0Pkgs?: string[];
  homePage1Pkgs?: string[];
  customLabels?: Record<string, string>;
  widgets?: HomeWidgetId[];
  pinnedNote?: string;
  recentPkgs?: string[];
}

export interface CrashState {
  safeMode: boolean;
  crashTimes: number[];
  lastCrash: string | null;
}

export interface AppItem {
  id: string;
  label: string;
  pkg: string;
  category: string;
  color: string;
  iconKey:
    | 'phone'
    | 'message'
    | 'camera'
    | 'chrome'
    | 'music'
    | 'settings'
    | 'shield'
    | 'terminal'
    | 'maps'
    | 'clock'
    | 'photo'
    | 'file'
    | 'mail'
    | 'note'
    | 'calc'
    | 'store';
  system?: boolean;
}

export interface CommandLogEntry {
  id: string;
  timestamp: number;
  action: 'apply' | 'rollback' | 'permission' | 'error';
  fixId?: string;
  command: string;
  output: string;
  ok: boolean;
}

export interface ProjectFile {
  path: string;
  group: 'root' | 'ci' | 'docs' | 'app' | 'kotlin' | 'resources' | 'tests';
  language: 'kotlin' | 'xml' | 'gradle' | 'yaml' | 'markdown' | 'properties' | 'text';
  content: string;
  status: 'new' | 'fixed' | 'updated';
  summary: string;
}

export interface BugAuditItem {
  id: string;
  severity: 'critical' | 'bug' | 'typo' | 'gap';
  file: string;
  issue: string;
  fix: string;
}

export interface ShizukuPermissionStatus {
  mode: ShizukuMode;
  installed: boolean;
  binderAlive: boolean;
  permissionGranted: boolean;
  ready: boolean;
  needsPrompt: boolean;
  headline: string;
  detail: string;
  setupSteps: string[];
}

export interface SecureExecutionCheck {
  allowed: boolean;
  packageValid: boolean;
  commandAllowlisted: boolean;
  binderReady: boolean;
  hasRollback: boolean;
  timeoutSec: number;
  sanitizedCommand: string;
  rollbackCommand: string;
  reason: string;
}

export type TroubleshootArea =
  | 'animations'
  | 'gestures'
  | 'badges'
  | 'recents'
  | 'background';

export interface TroubleshootFinding {
  id: string;
  area: TroubleshootArea;
  title: string;
  oemSource: string;
  impact: string;
  detectionSignal: string;
  detected: boolean;
  resolved: boolean;
  fixId: string;
  fixLabel: string;
  support: FixSupportLevel;
  shizukuCommand: string;
  rollbackCommand: string;
  manualFallback: string;
  honestNote?: string;
}

export interface LauncherSimState {
  oemId: OemId;
  shizukuMode: ShizukuMode;
  isDefaultHome: boolean;
  appliedFixIds: string[];
  uninstalledPkgs: string[];
  config: KeelConfigData;
  lastGoodConfigJson: string;
  crash: CrashState;
  commandLog: CommandLogEntry[];
}

