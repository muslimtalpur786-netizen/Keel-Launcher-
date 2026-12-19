import React from 'react';
import {
  CheckCircle2,
  AlertTriangle,
  Info,
  RotateCcw,
  Terminal,
  ShieldCheck,
  Zap,
} from 'lucide-react';
import {
  HealthCheckItem,
  LauncherSimState,
  OemId,
  ShizukuMode,
} from '../core/keelTypes';
import {
  OEM_LIST,
  OEM_PROFILES,
  computeHealthCounts,
  isShizukuReady,
} from '../core/keelLogic';

interface CommandDeckProps {
  state: LauncherSimState;
  checks: HealthCheckItem[];
  onChangeOem: (oemId: OemId) => void;
  onChangeShizuku: (mode: ShizukuMode) => void;
  onApplyFix: (fixId: string) => void;
  onRollbackFix: (fixId: string) => void;
  onApplyAllSafeFixes: () => void;
  onResetFixes: () => void;
  onToggleDefaultHome: () => void;
  onToggleSetting: (key: 'showLabels' | 'doubleTapLock') => void;
}

const SHIZUKU_OPTIONS: { value: ShizukuMode; label: string }[] = [
  { value: 'not_installed', label: 'Not installed' },
  { value: 'stopped', label: 'Stopped' },
  { value: 'running_ungranted', label: 'Running (needs permission)' },
  { value: 'wireless_adb', label: 'Active · Wireless Debugging' },
  { value: 'adb_usb', label: 'Active · ADB (USB)' },
  { value: 'root', label: 'Active · Root' },
];

export const CommandDeck: React.FC<CommandDeckProps> = ({
  state,
  checks,
  onChangeOem,
  onChangeShizuku,
  onApplyFix,
  onRollbackFix,
  onApplyAllSafeFixes,
  onResetFixes,
  onToggleDefaultHome,
  onToggleSetting,
}) => {
  const profile = OEM_PROFILES[state.oemId];
  const counts = computeHealthCounts(checks);
  const shizukuReady = isShizukuReady(state.shizukuMode);
  const recentLog = state.commandLog.slice(0, 4);

  return (
    <div className="space-y-6">
      {/* Device & Shizuku Controls */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6">
        <div className="flex flex-wrap items-start justify-between gap-4 pb-5 border-b border-slate-800/80">
          <div>
            <h2 className="text-[18px] font-semibold text-white tracking-tight">
              Device &amp; Shizuku bridge
            </h2>
            <p className="mt-1 text-[13px] text-slate-400 max-w-xl leading-relaxed">
              {profile.blockerSummary}
            </p>
          </div>
          <div className="flex items-center gap-2 text-[12px] text-slate-300 tabular-nums whitespace-nowrap shrink-0">
            <ShieldCheck className="w-4 h-4 text-[#FFB84D]" />
            <span>
              {counts.ok} of {counts.total} checks OK
            </span>
          </div>
        </div>

        <div className="mt-5 grid grid-cols-1 md:grid-cols-2 gap-4">
          <label className="block">
            <span className="block text-[12px] font-medium text-slate-300 mb-1.5">
              Target phone &amp; OS
            </span>
            <select
              value={state.oemId}
              onChange={(e) => onChangeOem(e.target.value as OemId)}
              aria-label="Target phone and OS profile"
              className="w-full px-3 py-2.5 rounded-xl bg-[#0B0F1A] border border-slate-700/80 text-[13px] text-slate-100 focus:outline-none focus:border-[#FFB84D]"
            >
              {OEM_LIST.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name} — {p.model}
                </option>
              ))}
            </select>
          </label>

          <label className="block">
            <span className="block text-[12px] font-medium text-slate-300 mb-1.5">
              Shizuku service state
            </span>
            <select
              value={state.shizukuMode}
              onChange={(e) => onChangeShizuku(e.target.value as ShizukuMode)}
              aria-label="Shizuku service state"
              className="w-full px-3 py-2.5 rounded-xl bg-[#0B0F1A] border border-slate-700/80 text-[13px] text-slate-100 focus:outline-none focus:border-[#FFB84D]"
            >
              {SHIZUKU_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="mt-4 flex flex-wrap items-center gap-3">
          {state.shizukuMode === 'running_ungranted' ? (
            <button
              type="button"
              onClick={() => onChangeShizuku('wireless_adb')}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap shrink-0 flex items-center gap-2"
            >
              <ShieldCheck className="w-4 h-4" />
              Grant Shizuku permission
            </button>
          ) : (
            <button
              type="button"
              onClick={onApplyAllSafeFixes}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap shrink-0 flex items-center gap-2"
            >
              <Zap className="w-4 h-4" />
              Apply all safe fixes
            </button>
          )}

          <button
            type="button"
            onClick={onToggleDefaultHome}
            className="px-4 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-slate-100 text-[13px] font-medium hover:bg-[#1E2A4A] transition-colors whitespace-nowrap shrink-0"
          >
            {state.isDefaultHome ? 'Default home: Keel' : 'Set Keel as home'}
          </button>

          {state.appliedFixIds.length > 0 && (
            <button
              type="button"
              onClick={onResetFixes}
              className="px-3.5 py-2 rounded-xl text-[13px] text-slate-400 hover:text-white hover:bg-white/5 transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
            >
              <RotateCcw className="w-3.5 h-3.5" />
              Undo all ({state.appliedFixIds.length})
            </button>
          )}
        </div>

        <div className="mt-4 pt-4 border-t border-slate-800/70 flex flex-wrap items-center gap-x-6 gap-y-2 text-[12px] text-slate-400">
          <label className="inline-flex items-center gap-2 cursor-pointer select-none">
            <input
              type="checkbox"
              checked={state.config.showLabels}
              onChange={() => onToggleSetting('showLabels')}
              className="accent-[#FFB84D] w-4 h-4 rounded"
            />
            <span className="text-slate-300">Drawer app labels</span>
          </label>
          <label className="inline-flex items-center gap-2 cursor-pointer select-none">
            <input
              type="checkbox"
              checked={state.config.doubleTapLock}
              onChange={() => onToggleSetting('doubleTapLock')}
              className="accent-[#FFB84D] w-4 h-4 rounded"
            />
            <span className="text-slate-300">Double-tap home to lock</span>
          </label>
          {!shizukuReady && (
            <span className="text-amber-300/90">
              Tip: set Shizuku to Active to run shell repairs live.
            </span>
          )}
        </div>
      </section>

      {/* Health Checks */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 divide-y divide-slate-800/80">
        <div className="px-5 py-4 flex items-center justify-between gap-4">
          <h3 className="text-[15px] font-semibold text-white">Live launcher health checks</h3>
          <span className="text-[12px] text-slate-400 tabular-nums">
            {counts.warn} {counts.warn === 1 ? 'warning' : 'warnings'} · {counts.info} optional
          </span>
        </div>

        {checks.map((check) => {
          const isApplied = check.fixId ? state.appliedFixIds.includes(check.fixId) : false;
          const isShizukuGrantRow = check.id === 'shizuku_bridge' && state.shizukuMode === 'running_ungranted';
          return (
            <div
              key={check.id}
              className="px-5 py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-white/[0.02] transition-colors"
            >
              <div className="flex items-start gap-3 min-w-0">
                <span className="mt-0.5 shrink-0" aria-hidden="true">
                  {check.status === 'OK' ? (
                    <CheckCircle2 className="w-4 h-4 text-emerald-400" />
                  ) : check.status === 'WARN' ? (
                    <AlertTriangle className="w-4 h-4 text-amber-400" />
                  ) : (
                    <Info className="w-4 h-4 text-slate-400" />
                  )}
                </span>
                <div className="min-w-0">
                  <div className="flex items-center gap-2 text-[13px] font-medium text-slate-100">
                    <span>{check.title}</span>
                    <span className="text-[11px] font-normal text-slate-400">
                      ·{' '}
                      <span
                        className={
                          check.status === 'OK'
                            ? 'text-emerald-400'
                            : check.status === 'WARN'
                              ? 'text-amber-400'
                              : 'text-slate-400'
                        }
                      >
                        {check.status === 'OK' ? 'Healthy' : check.status === 'WARN' ? 'Needs fix' : 'Info'}
                      </span>
                    </span>
                  </div>
                  <p className="mt-0.5 text-[12px] text-slate-400 leading-relaxed">{check.detail}</p>
                </div>
              </div>

              {isShizukuGrantRow ? (
                <div className="shrink-0 sm:pl-2">
                  <button
                    type="button"
                    onClick={() => onChangeShizuku('wireless_adb')}
                    className="px-3 py-1.5 rounded-lg text-[12px] font-medium bg-[#172038] text-[#FFB84D] hover:bg-[#1E2A4A] transition-colors whitespace-nowrap"
                  >
                    Grant
                  </button>
                </div>
              ) : check.fixId ? (
                <div className="shrink-0 sm:pl-2">
                  {isApplied ? (
                    <button
                      type="button"
                      onClick={() => onRollbackFix(check.fixId!)}
                      className="px-3 py-1.5 rounded-lg text-[12px] text-slate-300 border border-slate-700 hover:bg-white/5 transition-colors whitespace-nowrap"
                    >
                      Undo
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => onApplyFix(check.fixId!)}
                      className="px-3 py-1.5 rounded-lg text-[12px] font-medium bg-[#172038] text-[#FFB84D] hover:bg-[#1E2A4A] transition-colors whitespace-nowrap"
                    >
                      Fix
                    </button>
                  )}
                </div>
              ) : null}
            </div>
          );
        })}
      </section>

      {/* Recent Shizuku command log */}
      {recentLog.length > 0 && (
        <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5">
          <div className="flex items-center gap-2 text-[13px] font-semibold text-white mb-3">
            <Terminal className="w-4 h-4 text-[#FFB84D]" />
            <span>Recent Shizuku commands</span>
          </div>
          <div className="space-y-2.5 font-mono text-[11px]">
            {recentLog.map((entry) => (
              <div
                key={entry.id}
                className="p-2.5 rounded-xl bg-[#0B0F1A] border border-slate-800/90"
              >
                <div className="flex items-center justify-between gap-2 text-[10px] mb-1">
                  <span className={entry.ok ? 'text-emerald-400' : 'text-red-400'}>
                    {entry.action === 'rollback' ? 'ROLLBACK' : entry.action === 'error' ? 'BLOCKED' : 'EXEC'}
                  </span>
                  <span className="text-slate-500 tabular-nums">
                    {new Date(entry.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
                  </span>
                </div>
                <div className="text-slate-200 break-all">{entry.command}</div>
                <div className="mt-1 text-slate-400">{entry.output}</div>
              </div>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
