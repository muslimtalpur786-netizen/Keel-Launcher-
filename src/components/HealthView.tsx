import React, { useState } from 'react';
import {
  AlertTriangle,
  Check,
  Copy,
  Eye,
  RotateCcw,
  ShieldAlert,
  ShieldCheck,
} from 'lucide-react';
import { AppItem, HealthCheckItem, LauncherSimState } from '../core/keelTypes';
import {
  CRASH_LIMIT,
  buildDebugReport,
  loadConfigWithRollback,
} from '../core/keelLogic';

interface HealthViewProps {
  state: LauncherSimState;
  checks: HealthCheckItem[];
  apps: AppItem[];
  onSimulateCrash: (count: number) => void;
  onExitSafeMode: () => void;
  onMarkStable: () => void;
  onUnhideApp: (pkg: string) => void;
  onRestoreUninstalled: () => void;
  onTestImportConfig: (raw: string) => { ok: boolean; source: 'current' | 'last_good' | 'default'; message: string };
}

export const HealthView: React.FC<HealthViewProps> = ({
  state,
  checks,
  apps,
  onSimulateCrash,
  onExitSafeMode,
  onMarkStable,
  onUnhideApp,
  onRestoreUninstalled,
  onTestImportConfig,
}) => {
  const [copied, setCopied] = useState(false);
  const [rawJson, setRawJson] = useState(() => JSON.stringify(state.config, null, 2));
  const [configFeedback, setConfigFeedback] = useState<string | null>(null);

  const report = buildDebugReport(state, checks);

  const copyReport = async () => {
    try {
      await navigator.clipboard.writeText(report);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      // clipboard blocked in headless mode
    }
  };

  const handleValidateConfig = () => {
    const res = loadConfigWithRollback(rawJson, state.lastGoodConfigJson);
    const applied = onTestImportConfig(rawJson);
    if (applied.ok && res.source === 'current') {
      setConfigFeedback('Valid Keel config saved. Previous copy archived as last_good.');
    } else if (res.source === 'last_good') {
      setConfigFeedback('Corrupt JSON rejected cleanly. Rolled back to last_good without crashing.');
    } else {
      setConfigFeedback('No valid config found; loaded safe defaults.');
    }
  };

  const hiddenApps = apps.filter((a) => state.config.hiddenPkgs.includes(a.pkg));

  return (
    <div className="space-y-6">
      <div className="pb-5 border-b border-slate-800/80">
        <h1 className="text-[28px] font-semibold tracking-tight text-white">
          Health, CrashGuard &amp; recovery
        </h1>
        <p className="mt-1.5 text-[14px] text-slate-400 max-w-2xl leading-relaxed">
          Test Keel’s self-healing safeguards: 3-crash safe mode protection, atomic config rollback,
          hidden/uninstalled app healing, and copyable debug reports.
        </p>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* CrashGuard simulator */}
        <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6 space-y-4">
          <div className="flex items-start justify-between gap-3">
            <div>
              <h2 className="text-[17px] font-semibold text-white">CrashGuard safe mode</h2>
              <p className="mt-1 text-[13px] text-slate-400">
                After {CRASH_LIMIT} crashes within 5 minutes, Keel boots into default safe mode and pauses config writes.
              </p>
            </div>
            <span
              className={`inline-flex items-center gap-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 ${
                state.crash.safeMode ? 'text-amber-300' : 'text-emerald-400'
              }`}
            >
              {state.crash.safeMode ? (
                <>
                  <ShieldAlert className="w-4 h-4" />
                  Safe mode
                </>
              ) : (
                <>
                  <ShieldCheck className="w-4 h-4" />
                  Normal
                </>
              )}
            </span>
          </div>

          <div className="text-[12px] text-slate-300 tabular-nums">
            Recorded recent crashes: <strong className="text-white">{state.crash.crashTimes.length}</strong> / {CRASH_LIMIT}
          </div>

          <div className="flex flex-wrap gap-2.5">
            <button
              type="button"
              onClick={() => onSimulateCrash(1)}
              className="px-3.5 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-slate-100 text-[12px] font-medium hover:bg-[#1E2A4A] transition-colors flex items-center gap-1.5 whitespace-nowrap"
            >
              <AlertTriangle className="w-3.5 h-3.5 text-amber-300" />
              Simulate 1 crash
            </button>
            <button
              type="button"
              onClick={() => onSimulateCrash(3)}
              className="px-3.5 py-2 rounded-xl bg-amber-500/15 border border-amber-500/40 text-amber-200 text-[12px] font-medium hover:bg-amber-500/25 transition-colors whitespace-nowrap"
            >
              Trigger 3-crash loop
            </button>
            {state.crash.safeMode ? (
              <button
                type="button"
                onClick={onExitSafeMode}
                className="px-3.5 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[12px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap"
              >
                Exit safe mode
              </button>
            ) : (
              state.crash.crashTimes.length > 0 && (
                <button
                  type="button"
                  onClick={onMarkStable}
                  className="px-3.5 py-2 rounded-xl border border-slate-700 text-slate-300 text-[12px] hover:bg-white/5 transition-colors whitespace-nowrap"
                >
                  Mark stable (clear count)
                </button>
              )
            )}
          </div>

          {state.crash.lastCrash && (
            <pre className="p-3 rounded-xl bg-[#0B0F1A] border border-slate-800 font-mono text-[11px] text-amber-200/90 overflow-x-auto leading-relaxed">
              {state.crash.lastCrash}
            </pre>
          )}
        </section>

        {/* Atomic Config Rollback tester */}
        <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6 space-y-4">
          <div>
            <h2 className="text-[17px] font-semibold text-white">ConfigStore rollback tester</h2>
            <p className="mt-1 text-[13px] text-slate-400">
              Try corrupting the JSON below or pasting a v1 Keel config (<code className="font-mono text-slate-200">{"{\"v\":1,\"dock\":[...]}"}</code>).
            </p>
          </div>

          <textarea
            value={rawJson}
            onChange={(e) => setRawJson(e.target.value)}
            rows={5}
            aria-label="Keel config JSON editor"
            className="w-full p-3 rounded-xl bg-[#0B0F1A] border border-slate-700/80 font-mono text-[11px] text-slate-200 focus:outline-none focus:border-[#FFB84D]"
          />

          <div className="flex flex-wrap items-center gap-2.5">
            <button
              type="button"
              onClick={handleValidateConfig}
              className="px-3.5 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[12px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap"
            >
              Validate &amp; apply config
            </button>
            <button
              type="button"
              onClick={() => setRawJson('{corrupt json :::')}
              className="px-3.5 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-slate-200 text-[12px] hover:bg-[#1E2A4A] transition-colors whitespace-nowrap"
            >
              Inject corrupt JSON
            </button>
            <button
              type="button"
              onClick={() => setRawJson(JSON.stringify(state.config, null, 2))}
              className="px-3 py-2 rounded-xl text-slate-400 hover:text-white text-[12px] whitespace-nowrap"
            >
              Sync current
            </button>
          </div>

          {configFeedback && (
            <p className="text-[12px] text-emerald-300 leading-relaxed">{configFeedback}</p>
          )}
        </section>
      </div>

      {/* Hidden & Uninstalled apps recovery */}
      {(hiddenApps.length > 0 || state.uninstalledPkgs.length > 0) && (
        <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6 space-y-4">
          <h2 className="text-[16px] font-semibold text-white">App drawer self-healing</h2>

          {hiddenApps.length > 0 && (
            <div className="space-y-2">
              <div className="text-[12px] text-slate-400">Hidden apps</div>
              <div className="flex flex-wrap gap-2">
                {hiddenApps.map((app) => (
                  <button
                    key={app.pkg}
                    type="button"
                    onClick={() => onUnhideApp(app.pkg)}
                    className="px-3 py-1.5 rounded-lg bg-[#172038] border border-slate-700 text-[12px] text-slate-200 hover:bg-[#1E2A4A] flex items-center gap-1.5"
                  >
                    <Eye className="w-3.5 h-3.5 text-[#FFB84D]" />
                    Unhide {app.label}
                  </button>
                ))}
              </div>
            </div>
          )}

          {state.uninstalledPkgs.length > 0 && (
            <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-slate-800/70">
              <span className="text-[12px] text-slate-400">
                {state.uninstalledPkgs.length} app(s) removed — dock healed automatically.
              </span>
              <button
                type="button"
                onClick={onRestoreUninstalled}
                className="px-3 py-1.5 rounded-lg border border-slate-700 text-[12px] text-slate-200 hover:bg-white/5 flex items-center gap-1.5"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Reinstall all demo apps
              </button>
            </div>
          )}
        </section>
      )}

      {/* Copyable debug report */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 sm:p-6 space-y-3">
        <div className="flex items-center justify-between gap-3">
          <h2 className="text-[16px] font-semibold text-white">Copyable debug report</h2>
          <button
            type="button"
            onClick={copyReport}
            className="px-3.5 py-1.5 rounded-xl bg-[#172038] border border-slate-700/80 text-[12px] text-slate-100 hover:bg-[#1E2A4A] flex items-center gap-1.5 whitespace-nowrap"
          >
            {copied ? (
              <>
                <Check className="w-3.5 h-3.5 text-emerald-400" />
                Copied report
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5" />
                Copy report
              </>
            )}
          </button>
        </div>
        <pre className="p-4 rounded-xl bg-[#0B0F1A] border border-slate-800 font-mono text-[12px] leading-relaxed text-slate-300 overflow-x-auto">
          {report}
        </pre>
      </section>
    </div>
  );
};
