import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Bell,
  CheckCircle2,
  Lock,
  RefreshCw,
  RotateCcw,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Terminal,
  Zap,
} from 'lucide-react';
import {
  LauncherSimState,
  OemId,
  ShizukuMode,
  TroubleshootArea,
} from '../core/keelTypes';
import {
  KEEL_PACKAGE,
  OEM_LIST,
  OEM_PROFILES,
  detectOemRestrictions,
  getNavigationCompatibility,
  getShizukuPermissionStatus,
  validateSecureExecution,
} from '../core/keelLogic';

interface TroubleshootViewProps {
  state: LauncherSimState;
  onChangeOem: (oemId: OemId) => void;
  onChangeShizuku: (mode: ShizukuMode) => void;
  onApplyFix: (fixId: string) => void;
  onRollbackFix: (fixId: string) => void;
  onOpenShizukuPrompt: () => void;
  onApplyAllDetected: (fixIds: string[]) => void;
}

const AREAS: { id: 'all' | TroubleshootArea; label: string }[] = [
  { id: 'all', label: 'All detected' },
  { id: 'animations', label: 'Animations' },
  { id: 'gestures', label: 'Gestures' },
  { id: 'badges', label: 'Badges' },
  { id: 'recents', label: 'Recents' },
  { id: 'background', label: 'Background' },
];

function areaIcon(area: TroubleshootArea) {
  switch (area) {
    case 'animations':
      return Sparkles;
    case 'gestures':
      return Smartphone;
    case 'badges':
      return Bell;
    case 'recents':
      return Zap;
    default:
      return ShieldCheck;
  }
}

export const TroubleshootView: React.FC<TroubleshootViewProps> = ({
  state,
  onChangeOem,
  onChangeShizuku,
  onApplyFix,
  onRollbackFix,
  onOpenShizukuPrompt,
  onApplyAllDetected,
}) => {
  const [area, setArea] = useState<'all' | TroubleshootArea>('all');
  const [lastCheckedAt, setLastCheckedAt] = useState(() => new Date());
  const [guardPkg, setGuardPkg] = useState(KEEL_PACKAGE);
  const [guardFixId, setGuardFixId] = useState('notification_badges_enable');

  const profile = OEM_PROFILES[state.oemId];
  const shizukuStatus = useMemo(
    () => getShizukuPermissionStatus(state.shizukuMode),
    [state.shizukuMode],
  );
  const findings = useMemo(() => detectOemRestrictions(state), [state]);
  const navDiag = useMemo(
    () =>
      getNavigationCompatibility(
        state.oemId,
        state.appliedFixIds.includes('hyperos_gesture_mode') ? 'buttons' : 'gesture',
      ),
    [state.oemId, state.appliedFixIds],
  );
  const filtered = useMemo(
    () => findings.filter((f) => area === 'all' || f.area === area),
    [findings, area],
  );
  const unresolvedIds = useMemo(
    () => findings.filter((f) => !f.resolved).map((f) => f.fixId),
    [findings],
  );
  const resolvedCount = findings.length - unresolvedIds.length;

  const guardCheck = useMemo(
    () => validateSecureExecution(guardFixId, guardPkg, state.shizukuMode),
    [guardFixId, guardPkg, state.shizukuMode],
  );

  const handleCardFix = (fixId: string) => {
    if (!shizukuStatus.ready) {
      onOpenShizukuPrompt();
      return;
    }
    onApplyFix(fixId);
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-5 border-b border-slate-800/80">
        <div>
          <h1 className="text-[28px] font-semibold tracking-tight text-white">
            OEM troubleshooting dashboard
          </h1>
          <p className="mt-1.5 text-[14px] text-slate-400 max-w-2xl leading-relaxed">
            Automatically checks Shizuku permission status, detects HyperOS and OEM restrictions,
            and runs allowlisted one-click repairs for smooth animations, gestures, and notification badges.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
          <select
            value={state.oemId}
            onChange={(e) => onChangeOem(e.target.value as OemId)}
            aria-label="Target OEM for troubleshooting scan"
            className="px-3 py-2 rounded-xl bg-[#111728] border border-slate-700/80 text-[13px] text-slate-100 focus:outline-none focus:border-[#FFB84D]"
          >
            {OEM_LIST.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>

          <button
            type="button"
            onClick={() => setLastCheckedAt(new Date())}
            className="px-3.5 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-slate-100 text-[13px] font-medium hover:bg-[#1E2A4A] transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Re-scan
          </button>

          {unresolvedIds.length > 0 && (
            <button
              type="button"
              onClick={() => {
                if (!shizukuStatus.ready) {
                  onOpenShizukuPrompt();
                  return;
                }
                onApplyAllDetected(unresolvedIds);
              }}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap shrink-0"
            >
              Fix all ({unresolvedIds.length})
            </button>
          )}
        </div>
      </div>

      {/* Automatic Shizuku Permission Monitor Banner */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div className="flex items-start gap-3.5 min-w-0">
          <div
            className={`w-10 h-10 rounded-xl flex items-center justify-center shrink-0 ${
              shizukuStatus.ready
                ? 'bg-emerald-500/15 text-emerald-400'
                : 'bg-[#FFB84D]/15 text-[#FFB84D]'
            }`}
          >
            {shizukuStatus.ready ? (
              <ShieldCheck className="w-5 h-5" />
            ) : (
              <AlertTriangle className="w-5 h-5" />
            )}
          </div>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-x-2 text-[15px] font-semibold text-white">
              <span>{shizukuStatus.headline}</span>
              <span className="text-[12px] font-normal text-slate-400 tabular-nums">
                · Checked {lastCheckedAt.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
              </span>
            </div>
            <p className="mt-1 text-[13px] text-slate-400 leading-relaxed">
              {shizukuStatus.detail}
            </p>
            <div className="mt-2 text-[12px] text-slate-400 flex flex-wrap items-center gap-x-2 gap-y-1">
              <span>Installed: {shizukuStatus.installed ? 'Yes' : 'No'}</span>
              <span aria-hidden="true">·</span>
              <span>Binder: {shizukuStatus.binderAlive ? 'Alive' : 'Stopped'}</span>
              <span aria-hidden="true">·</span>
              <span>Permission: {shizukuStatus.permissionGranted ? 'Granted' : 'Pending'}</span>
              <span aria-hidden="true">·</span>
              <span
                className={
                  navDiag.status === 'SUPPORTED' || navDiag.status === 'BUTTON MODE'
                    ? 'text-emerald-400 font-medium'
                    : navDiag.status === 'OEM RESTRICTED'
                      ? 'text-amber-300 font-medium'
                      : 'text-slate-300 font-medium'
                }
              >
                Navigation: {navDiag.status}
              </span>
            </div>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
          <select
            value={state.shizukuMode}
            onChange={(e) => onChangeShizuku(e.target.value as ShizukuMode)}
            aria-label="Simulate Shizuku connection state"
            className="px-3 py-2 rounded-xl bg-[#0B0F1A] border border-slate-700/80 text-[12px] text-slate-100 focus:outline-none focus:border-[#FFB84D]"
          >
            <option value="not_installed">Not installed</option>
            <option value="stopped">Stopped</option>
            <option value="running_ungranted">Running (needs permission)</option>
            <option value="wireless_adb">Connected · Wireless ADB</option>
            <option value="adb_usb">Connected · USB ADB</option>
            <option value="root">Connected · Root</option>
          </select>

          <button
            type="button"
            onClick={onOpenShizukuPrompt}
            className={`px-3.5 py-2 rounded-xl text-[12px] font-semibold transition-colors whitespace-nowrap shrink-0 ${
              shizukuStatus.ready
                ? 'bg-[#172038] border border-slate-700 text-slate-200 hover:bg-[#1E2A4A]'
                : 'bg-[#FFB84D] text-[#0E1330] hover:bg-[#FFC46B]'
            }`}
          >
            {shizukuStatus.ready
              ? 'Connection details'
              : shizukuStatus.mode === 'running_ungranted'
                ? 'Grant permission'
                : 'Connect Shizuku'}
          </button>
        </div>
      </section>

      {/* Filter bar + Scan summary */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-[#111728] border border-slate-800/80 w-fit max-w-full">
          {AREAS.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setArea(item.id)}
              className={`px-3 py-1.5 rounded-lg text-[12px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                area === item.id ? 'bg-[#FFB84D] text-[#0E1330]' : 'text-slate-400 hover:text-white'
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>

        <div className="text-[12px] text-slate-400 tabular-nums">
          <span className="text-slate-200 font-medium">{profile.name}</span>
          <span className="mx-2" aria-hidden="true">·</span>
          <span>{resolvedCount} of {findings.length} restrictions resolved</span>
        </div>
      </div>

      {/* One-Click Fix Cards */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        {filtered.map((item) => {
          const Icon = areaIcon(item.area);
          return (
            <article
              key={item.id}
              className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 flex flex-col justify-between gap-4"
            >
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-start gap-3 min-w-0">
                    <div
                      className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${
                        item.resolved
                          ? 'bg-emerald-500/15 text-emerald-400'
                          : 'bg-[#172038] text-[#FFB84D]'
                      }`}
                    >
                      {item.resolved ? <CheckCircle2 className="w-4 h-4" /> : <Icon className="w-4 h-4" />}
                    </div>
                    <div className="min-w-0">
                      <div className="text-[11px] text-slate-400 flex flex-wrap items-center gap-x-2">
                        <span className="capitalize">{item.area}</span>
                        <span aria-hidden="true">·</span>
                        <span className={item.resolved ? 'text-emerald-400' : 'text-amber-300'}>
                          {item.resolved ? 'Resolved' : 'Detected'}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span>{item.oemSource}</span>
                      </div>
                      <h2 className="mt-1 text-[16px] font-semibold text-white">
                        {item.title}
                      </h2>
                    </div>
                  </div>
                </div>

                <p className="mt-3 text-[13px] text-slate-300 leading-relaxed">
                  {item.impact}
                </p>
                <div className="mt-2 font-mono text-[11px] text-slate-500 break-all">
                  Signal: {item.detectionSignal}
                </div>
                {item.honestNote && (
                  <p className="mt-2.5 text-[12px] text-amber-300/90 leading-relaxed">
                    {item.honestNote}
                  </p>
                )}
              </div>

              <div className="pt-3 border-t border-slate-800/70 space-y-3">
                <div className="rounded-xl bg-[#0B0F1A] border border-slate-800/90 p-2.5 font-mono text-[11px] text-slate-300 break-all">
                  {item.shizukuCommand}
                </div>

                <div className="flex flex-wrap items-center justify-between gap-3">
                  <span className="text-[11px] text-slate-500 flex-1 min-w-[180px] leading-snug">
                    Fallback: {item.manualFallback}
                  </span>

                  {item.resolved ? (
                    <button
                      type="button"
                      onClick={() => onRollbackFix(item.fixId)}
                      className="px-3 py-1.5 rounded-lg border border-slate-700 text-[12px] text-slate-200 hover:bg-white/5 transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
                    >
                      <RotateCcw className="w-3.5 h-3.5" />
                      Undo fix
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => handleCardFix(item.fixId)}
                      className="px-3.5 py-1.5 rounded-lg bg-[#FFB84D] text-[#0E1330] text-[12px] font-semibold hover:bg-[#FFC46B] transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
                    >
                      <Terminal className="w-3.5 h-3.5" />
                      {item.fixLabel}
                    </button>
                  )}
                </div>
              </div>
            </article>
          );
        })}
      </div>

      {/* Secure Execution Wrapper Inspector */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6 space-y-4">
        <div className="flex items-start justify-between gap-4">
          <div>
            <h2 className="text-[16px] font-semibold text-white flex items-center gap-2">
              <Lock className="w-4 h-4 text-[#FFB84D]" />
              Secure Shizuku execution wrapper check
            </h2>
            <p className="mt-1 text-[13px] text-slate-400">
              Every system command flows through <code className="font-mono text-slate-200">ShizukuExecutor</code> with
              allowlisted command IDs, strict package regex validation, timeout guard, and mandatory rollback pairing.
            </p>
          </div>
          <span
            className={`text-[12px] font-medium whitespace-nowrap shrink-0 ${
              guardCheck.allowed ? 'text-emerald-400' : 'text-amber-300'
            }`}
          >
            {guardCheck.allowed ? 'Allowed' : 'Blocked'}
          </span>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          <label className="block">
            <span className="block text-[12px] text-slate-300 mb-1">Command ID (allowlist)</span>
            <select
              value={guardFixId}
              onChange={(e) => setGuardFixId(e.target.value)}
              aria-label="Allowlisted command ID to test"
              className="w-full px-3 py-2 rounded-xl bg-[#0B0F1A] border border-slate-700/80 text-[12px] font-mono text-slate-100 focus:outline-none focus:border-[#FFB84D]"
            >
              <option value="notification_badges_enable">ENABLE_NOTIFICATION_BADGES</option>
              <option value="hyperos_gesture_mode">HYPEROS_NAV_BRIDGE</option>
              <option value="animation_scale_half">SET_ANIMATION_HALF</option>
              <option value="smooth_refresh_animations">UNLOCK_PEAK_REFRESH</option>
              <option value="battery_doze_whitelist">EXEMPT_DOZE</option>
              <option value="arbitrary_shell_test">ARBITRARY_SHELL (unlisted test)</option>
            </select>
          </label>

          <label className="block">
            <span className="block text-[12px] text-slate-300 mb-1">Target package name</span>
            <div className="flex gap-2">
              <input
                type="text"
                value={guardPkg}
                onChange={(e) => setGuardPkg(e.target.value)}
                aria-label="Target package name for wrapper validation"
                className="flex-1 px-3 py-2 rounded-xl bg-[#0B0F1A] border border-slate-700/80 text-[12px] font-mono text-slate-100 focus:outline-none focus:border-[#FFB84D]"
              />
              <button
                type="button"
                onClick={() => setGuardPkg('dev.keel; rm -rf /')}
                className="px-3 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-[11px] text-slate-200 hover:bg-[#1E2A4A] whitespace-nowrap shrink-0"
              >
                Test injection
              </button>
            </div>
          </label>
        </div>

        <div className="text-[12px] text-slate-300 flex flex-wrap items-center gap-x-3 gap-y-1">
          <span>Package regex: {guardCheck.packageValid ? 'Pass' : 'Fail'}</span>
          <span aria-hidden="true">·</span>
          <span>Allowlist: {guardCheck.commandAllowlisted ? 'Pass' : 'Fail'}</span>
          <span aria-hidden="true">·</span>
          <span>Rollback paired: {guardCheck.hasRollback ? 'Yes' : 'No'}</span>
          <span aria-hidden="true">·</span>
          <span>Binder: {guardCheck.binderReady ? 'Ready' : 'Offline'}</span>
          <span aria-hidden="true">·</span>
          <span>Timeout: {guardCheck.timeoutSec}s</span>
        </div>

        <p className={`text-[12px] leading-relaxed ${guardCheck.allowed ? 'text-emerald-300' : 'text-amber-300'}`}>
          {guardCheck.reason}
        </p>
      </section>
    </div>
  );
};
