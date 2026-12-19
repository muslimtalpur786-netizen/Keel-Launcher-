/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import React, { useEffect, useMemo, useState } from 'react';
import JSZip from 'jszip';
import { Download } from 'lucide-react';
import {
  CommandLogEntry,
  LauncherSimState,
  OemId,
  ShizukuMode,
} from './core/keelTypes';
import { DEFAULT_APPS } from './core/keelApps';
import {
  MAX_DOCK,
  RESTRICTION_FIXES,
  createDefaultConfig,
  evaluateHealthChecks,
  getFixesForOem,
  getShizukuPermissionStatus,
  isShizukuReady,
  loadConfigWithRollback,
  parseKeelConfig,
  recordSimulatedCrash,
} from './core/keelLogic';
import { buildProjectFiles, normalizeGithubRepoSlug } from './core/androidProject';
import { KeelPhoneSimulator } from './components/KeelPhoneSimulator';
import { CommandDeck } from './components/CommandDeck';
import { TroubleshootView } from './components/TroubleshootView';
import { ShizukuPromptModal } from './components/ShizukuPromptModal';
import { FixesView } from './components/FixesView';
import { ProjectView } from './components/ProjectView';
import { HealthView } from './components/HealthView';

type TabId = 'launcher' | 'troubleshoot' | 'fixes' | 'project' | 'health';

const STORAGE_KEY = 'keel_workbench_state_v1';
const REPO_STORAGE_KEY = 'keel_github_repo_v1';

function createInitialState(): LauncherSimState {
  const def = createDefaultConfig();
  return {
    oemId: 'hyperos',
    shizukuMode: 'running_ungranted',
    isDefaultHome: false,
    appliedFixIds: [],
    uninstalledPkgs: [],
    config: def,
    lastGoodConfigJson: JSON.stringify(def),
    crash: {
      safeMode: false,
      crashTimes: [],
      lastCrash: null,
    },
    commandLog: [],
  };
}

function loadState(): LauncherSimState {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return createInitialState();
    const parsed = JSON.parse(raw) as Partial<LauncherSimState>;
    const cfg = loadConfigWithRollback(
      JSON.stringify(parsed.config),
      typeof parsed.lastGoodConfigJson === 'string' ? parsed.lastGoodConfigJson : null,
    ).config;
    return {
      ...createInitialState(),
      ...parsed,
      config: cfg,
      lastGoodConfigJson: JSON.stringify(cfg),
      appliedFixIds: Array.isArray(parsed.appliedFixIds) ? parsed.appliedFixIds : [],
      uninstalledPkgs: Array.isArray(parsed.uninstalledPkgs) ? parsed.uninstalledPkgs : [],
      commandLog: Array.isArray(parsed.commandLog) ? parsed.commandLog.slice(0, 25) : [],
      crash: parsed.crash && typeof parsed.crash === 'object'
        ? {
            safeMode: Boolean(parsed.crash.safeMode),
            crashTimes: Array.isArray(parsed.crash.crashTimes) ? parsed.crash.crashTimes : [],
            lastCrash: typeof parsed.crash.lastCrash === 'string' ? parsed.crash.lastCrash : null,
          }
        : createInitialState().crash,
    };
  } catch {
    return createInitialState();
  }
}

export default function App() {
  const [tab, setTab] = useState<TabId>('launcher');
  const [state, setState] = useState<LauncherSimState>(loadState);
  const [zipStatus, setZipStatus] = useState<string | null>(null);
  const [shizukuPromptOpen, setShizukuPromptOpen] = useState(false);
  const [githubRepo, setGithubRepo] = useState<string>(() => {
    try {
      return window.localStorage.getItem(REPO_STORAGE_KEY) ?? '';
    } catch {
      return '';
    }
  });

  useEffect(() => {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // ignore storage quota errors
    }
  }, [state]);

  useEffect(() => {
    try {
      window.localStorage.setItem(REPO_STORAGE_KEY, githubRepo);
    } catch {
      // ignore storage quota errors
    }
  }, [githubRepo]);

  const checks = useMemo(() => evaluateHealthChecks(state), [state]);
  const shizukuStatus = useMemo(
    () => getShizukuPermissionStatus(state.shizukuMode),
    [state.shizukuMode],
  );

  const appendLog = (entry: Omit<CommandLogEntry, 'id' | 'timestamp'>): CommandLogEntry => ({
    ...entry,
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    timestamp: Date.now(),
  });

  const handleApplyFix = (fixId: string) => {
    const fix = RESTRICTION_FIXES.find((f) => f.id === fixId);
    if (!fix) return;

    setState((prev) => {
      const ready = isShizukuReady(prev.shizukuMode);
      const nextApplied = prev.appliedFixIds.includes(fixId)
        ? prev.appliedFixIds
        : [...prev.appliedFixIds, fixId];
      const entry = appendLog({
        action: ready ? 'apply' : 'error',
        fixId,
        command: fix.shizukuCommand,
        output: ready
          ? 'exit 0 · applied via Shizuku binder'
          : 'Simulated preview applied (connect Shizuku on device to execute directly)',
        ok: true,
      });
      return {
        ...prev,
        isDefaultHome: fixId === 'set_default_home_role' ? true : prev.isDefaultHome,
        appliedFixIds: nextApplied,
        commandLog: [entry, ...prev.commandLog].slice(0, 25),
      };
    });
  };

  const handleRollbackFix = (fixId: string) => {
    const fix = RESTRICTION_FIXES.find((f) => f.id === fixId);
    if (!fix) return;

    setState((prev) => {
      const entry = appendLog({
        action: 'rollback',
        fixId,
        command: fix.rollbackCommand,
        output: 'exit 0 · reverted cleanly',
        ok: true,
      });
      return {
        ...prev,
        isDefaultHome: fixId === 'set_default_home_role' ? false : prev.isDefaultHome,
        appliedFixIds: prev.appliedFixIds.filter((id) => id !== fixId),
        commandLog: [entry, ...prev.commandLog].slice(0, 25),
      };
    });
  };

  const handleApplyAllSafeFixes = () => {
    setState((prev) => {
      const targetFixes = getFixesForOem(prev.oemId).filter(
        (f) => f.risk === 'safe' && f.category !== 'notifications' && f.id !== 'screen_lock_keyevent',
      );
      const nextIds = Array.from(new Set([...prev.appliedFixIds, ...targetFixes.map((f) => f.id)]));
      const ready = isShizukuReady(prev.shizukuMode);
      const entry = appendLog({
        action: 'apply',
        command: `batch(${targetFixes.length} rules for ${prev.oemId})`,
        output: ready
          ? `exit 0 · ${targetFixes.length} safe fixes applied via Shizuku`
          : `Queued & simulated ${targetFixes.length} safe fixes (switch Shizuku to Active for live run)`,
        ok: true,
      });
      return {
        ...prev,
        shizukuMode: ready ? prev.shizukuMode : 'wireless_adb',
        isDefaultHome: true,
        appliedFixIds: nextIds,
        commandLog: [entry, ...prev.commandLog].slice(0, 25),
      };
    });
  };

  const handleChangeShizuku = (shizukuMode: ShizukuMode) => {
    setState((prev) => ({
      ...prev,
      shizukuMode,
      commandLog: [
        appendLog({
          action: 'permission',
          command: `shizuku.mode=${shizukuMode}`,
          output: isShizukuReady(shizukuMode)
            ? 'Binder alive · permission granted'
            : `Service state updated to ${shizukuMode}`,
          ok: isShizukuReady(shizukuMode),
        }),
        ...prev.commandLog,
      ].slice(0, 25),
    }));
  };

  const handleApplyAllDetected = (fixIds: string[]) => {
    const validIds = fixIds.filter((id) => RESTRICTION_FIXES.some((f) => f.id === id));
    if (validIds.length === 0) return;
    setState((prev) => {
      const nextIds = Array.from(new Set([...prev.appliedFixIds, ...validIds]));
      const ready = isShizukuReady(prev.shizukuMode);
      const entry = appendLog({
        action: ready ? 'apply' : 'error',
        command: `troubleshoot.batch(${validIds.length} rules for ${prev.oemId})`,
        output: ready
          ? `exit 0 · ${validIds.length} detected fixes applied via Shizuku`
          : `Queued ${validIds.length} detected fixes (connect Shizuku to run on device)`,
        ok: ready,
      });
      return {
        ...prev,
        isDefaultHome: validIds.includes('set_default_home_role') ? true : prev.isDefaultHome,
        appliedFixIds: nextIds,
        commandLog: [entry, ...prev.commandLog].slice(0, 25),
      };
    });
  };

  const handleResetFixes = () => {
    setState((prev) => ({
      ...prev,
      appliedFixIds: [],
      isDefaultHome: false,
      commandLog: [
        appendLog({
          action: 'rollback',
          command: 'rollback-all',
          output: 'exit 0 · all applied fixes reverted',
          ok: true,
        }),
        ...prev.commandLog,
      ].slice(0, 25),
    }));
  };

  const handleTogglePin = (pkg: string) => {
    setState((prev) => {
      if (prev.crash.safeMode) return prev;
      const prevJson = JSON.stringify(prev.config);
      const exists = prev.config.dock.includes(pkg);
      const nextDock = exists
        ? prev.config.dock.filter((p) => p !== pkg)
        : [...prev.config.dock, pkg].slice(-MAX_DOCK);
      return {
        ...prev,
        lastGoodConfigJson: prevJson,
        config: { ...prev.config, dock: nextDock },
      };
    });
  };

  const handleHideApp = (pkg: string) => {
    setState((prev) => {
      if (prev.crash.safeMode) return prev;
      const prevJson = JSON.stringify(prev.config);
      return {
        ...prev,
        lastGoodConfigJson: prevJson,
        config: {
          ...prev.config,
          hiddenPkgs: Array.from(new Set([...prev.config.hiddenPkgs, pkg])),
          dock: prev.config.dock.filter((p) => p !== pkg),
        },
      };
    });
  };

  const handleUnhideApp = (pkg: string) => {
    setState((prev) => ({
      ...prev,
      config: {
        ...prev.config,
        hiddenPkgs: prev.config.hiddenPkgs.filter((p) => p !== pkg),
      },
    }));
  };

  const handleUninstallApp = (pkg: string) => {
    setState((prev) => ({
      ...prev,
      uninstalledPkgs: Array.from(new Set([...prev.uninstalledPkgs, pkg])),
      config: {
        ...prev.config,
        dock: prev.config.dock.filter((p) => p !== pkg),
      },
    }));
  };

  const handleCycleWallpaper = () => {
    const order: LauncherSimState['config']['wallpaperId'][] = ['horizon', 'midnight', 'slate'];
    setState((prev) => {
      const idx = order.indexOf(prev.config.wallpaperId);
      const next = order[(idx + 1) % order.length];
      return { ...prev, config: { ...prev.config, wallpaperId: next } };
    });
  };

  const handleSimulateCrash = (count: number) => {
    setState((prev) => {
      let crash = prev.crash;
      const base = Date.now();
      for (let i = 0; i < count; i += 1) {
        crash = recordSimulatedCrash(
          crash,
          base + i,
          i === count - 1
            ? 'java.lang.IllegalStateException: Simulated OEM recents callback failure'
            : 'java.lang.NullPointerException: Simulated view detach error',
        );
      }
      return { ...prev, crash };
    });
  };

  const handleTestImportConfig = (raw: string) => {
    const parsed = parseKeelConfig(raw);
    if (parsed) {
      setState((prev) => ({
        ...prev,
        lastGoodConfigJson: JSON.stringify(prev.config),
        config: parsed,
      }));
      return { ok: true, source: 'current' as const, message: 'Applied config' };
    }
    const rolled = loadConfigWithRollback(raw, state.lastGoodConfigJson);
    setState((prev) => ({ ...prev, config: rolled.config }));
    return { ok: false, source: rolled.source, message: 'Rolled back' };
  };

  const handleExecuteQuickAction = (action: 'shade' | 'lock') => {
    const cmd = action === 'shade' ? 'cmd statusbar expand-notifications' : 'input keyevent 223';
    setState((prev) => ({
      ...prev,
      commandLog: [
        appendLog({
          action: isShizukuReady(prev.shizukuMode) ? 'apply' : 'error',
          command: cmd,
          output: isShizukuReady(prev.shizukuMode)
            ? 'exit 0 · executed via Shizuku'
            : 'Shizuku inactive · fallback preview used',
          ok: isShizukuReady(prev.shizukuMode),
        }),
        ...prev.commandLog,
      ].slice(0, 25),
    }));
  };

  const handleDownloadText = (filename: string, content: string) => {
    const blob = new Blob([content], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  };

  const handleDownloadZip = async () => {
    try {
      setZipStatus('Packing ZIP...');
      const zip = new JSZip();
      for (const file of buildProjectFiles(normalizeGithubRepoSlug(githubRepo))) {
        zip.file(file.path, file.content);
      }
      const blob = await zip.generateAsync({ type: 'blob' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'keel-android-project.zip';
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      setZipStatus('Downloaded!');
      window.setTimeout(() => setZipStatus(null), 2400);
    } catch {
      setZipStatus('Export failed');
      window.setTimeout(() => setZipStatus(null), 2400);
    }
  };

  const navItems: { id: TabId; label: string }[] = [
    { id: 'launcher', label: 'Launcher' },
    { id: 'troubleshoot', label: 'Troubleshoot' },
    { id: 'fixes', label: 'Fixes' },
    { id: 'project', label: 'Project' },
    { id: 'health', label: 'Health' },
  ];

  return (
    <div className="min-h-screen bg-[#0B0F1A] text-[#F1F5F9] flex flex-col">
      {/* Top Bar Contract: Zone 1 Brand — Zone 2 5 Nav Links — Zone 3 1 Primary CTA */}
      <header className="sticky top-0 z-40 bg-[#0B0F1A]/90 backdrop-blur-md border-b border-slate-800/80">
        <div className="max-w-[1360px] mx-auto px-4 sm:px-6 h-14 flex items-center justify-between gap-4 sm:gap-8">
          <a
            href="#launcher"
            onClick={(e) => {
              e.preventDefault();
              setTab('launcher');
            }}
            className="text-[18px] font-bold tracking-tight text-white whitespace-nowrap shrink-0"
          >
            Keel
          </a>

          <nav
            aria-label="Primary sections"
            className="hidden sm:flex items-center gap-7"
          >
            {navItems.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setTab(item.id)}
                className={`relative py-4 text-[13px] font-medium transition-colors whitespace-nowrap shrink-0 focus-visible:outline-none focus-visible:text-[#FFB84D] ${
                  tab === item.id ? 'text-white' : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {item.label}
                {tab === item.id && (
                  <span
                    className="absolute bottom-0 left-0 right-0 h-[2px] bg-[#FFB84D] rounded-full"
                    aria-hidden="true"
                  />
                )}
              </button>
            ))}
          </nav>

          <button
            type="button"
            onClick={handleDownloadZip}
            className="px-3.5 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[12px] font-semibold hover:bg-[#FFC46B] transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
          >
            <Download className="w-3.5 h-3.5" />
            <span>{zipStatus ?? 'Download ZIP'}</span>
          </button>
        </div>

        <nav
          aria-label="Mobile sections"
          className="sm:hidden border-t border-slate-800/70 px-3 flex items-center justify-between gap-1"
        >
          {navItems.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => setTab(item.id)}
              className={`relative py-2.5 px-1 text-[12px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                tab === item.id ? 'text-white' : 'text-slate-400'
              }`}
            >
              {item.label}
              {tab === item.id && (
                <span
                  className="absolute bottom-0 left-0 right-0 h-[2px] bg-[#FFB84D] rounded-full"
                  aria-hidden="true"
                />
              )}
            </button>
          ))}
        </nav>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-[1360px] w-full mx-auto px-4 sm:px-6 py-5 sm:py-6">
        {tab === 'launcher' && (
          <div className="space-y-5">
            <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
              <div>
                <h1 className="text-[26px] sm:text-[32px] font-semibold tracking-tight text-white leading-tight">
                  Self-healing Android launcher for restricted phones
                </h1>
                <p className="mt-1.5 text-[14px] text-slate-400 max-w-2xl leading-relaxed">
                  Test Keel live, apply reversible Shizuku fixes for HyperOS and 10 other ROMs,
                  then download the complete bug-free Android Gradle project.
                </p>
              </div>
              <div className="flex items-center gap-4 text-[12px] text-slate-400 shrink-0">
                <button
                  type="button"
                  onClick={() => setTab('fixes')}
                  className="text-slate-300 hover:text-[#FFB84D] transition-colors whitespace-nowrap"
                >
                  Browse all fixes →
                </button>
                <button
                  type="button"
                  onClick={() => setTab('project')}
                  className="text-slate-300 hover:text-[#FFB84D] transition-colors whitespace-nowrap"
                >
                  View bug audit →
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
              <div className="lg:col-span-5 xl:col-span-4 flex justify-center lg:sticky lg:top-20">
                <KeelPhoneSimulator
                  state={state}
                  apps={DEFAULT_APPS}
                  onTogglePin={handleTogglePin}
                  onHideApp={handleHideApp}
                  onUninstallApp={handleUninstallApp}
                  onCycleWallpaper={handleCycleWallpaper}
                  onExitSafeMode={() =>
                    setState((prev) => ({
                      ...prev,
                      crash: { safeMode: false, crashTimes: [], lastCrash: prev.crash.lastCrash },
                    }))
                  }
                  onOpenHealth={() => setTab('health')}
                  onOpenTroubleshoot={() => setTab('troubleshoot')}
                  onExecuteQuickAction={handleExecuteQuickAction}
                  onUpdateConfig={(patch) =>
                    setState((prev) => {
                      if (prev.crash.safeMode) return prev;
                      const prevJson = JSON.stringify(prev.config);
                      return {
                        ...prev,
                        lastGoodConfigJson: prevJson,
                        config: { ...prev.config, ...patch },
                      };
                    })
                  }
                  onResetLayout={() =>
                    setState((prev) => ({
                      ...prev,
                      lastGoodConfigJson: JSON.stringify(prev.config),
                      config: createDefaultConfig(),
                    }))
                  }
                />
              </div>

              <div className="lg:col-span-7 xl:col-span-8">
                <CommandDeck
                  state={state}
                  checks={checks}
                  onChangeOem={(oemId: OemId) =>
                    setState((prev) => ({ ...prev, oemId }))
                  }
                  onChangeShizuku={handleChangeShizuku}
                  onApplyFix={handleApplyFix}
                  onRollbackFix={handleRollbackFix}
                  onApplyAllSafeFixes={handleApplyAllSafeFixes}
                  onResetFixes={handleResetFixes}
                  onToggleDefaultHome={() =>
                    setState((prev) => ({ ...prev, isDefaultHome: !prev.isDefaultHome }))
                  }
                  onToggleSetting={(key) =>
                    setState((prev) => ({
                      ...prev,
                      config: { ...prev.config, [key]: !prev.config[key] },
                    }))
                  }
                />
              </div>
            </div>
          </div>
        )}

        {tab === 'troubleshoot' && (
          <TroubleshootView
            state={state}
            onChangeOem={(oemId) => setState((prev) => ({ ...prev, oemId }))}
            onChangeShizuku={handleChangeShizuku}
            onApplyFix={handleApplyFix}
            onRollbackFix={handleRollbackFix}
            onOpenShizukuPrompt={() => setShizukuPromptOpen(true)}
            onApplyAllDetected={handleApplyAllDetected}
          />
        )}

        {tab === 'fixes' && (
          <FixesView
            state={state}
            onChangeOem={(oemId) => setState((prev) => ({ ...prev, oemId }))}
            onApplyFix={handleApplyFix}
            onRollbackFix={handleRollbackFix}
            onApplyAllSafeFixes={handleApplyAllSafeFixes}
            onDownloadText={handleDownloadText}
          />
        )}

        {tab === 'project' && (
          <ProjectView
            onDownloadZip={handleDownloadZip}
            zipStatus={zipStatus}
            githubRepo={githubRepo}
            onChangeGithubRepo={setGithubRepo}
          />
        )}

        {tab === 'health' && (
          <HealthView
            state={state}
            checks={checks}
            apps={DEFAULT_APPS}
            onSimulateCrash={handleSimulateCrash}
            onExitSafeMode={() =>
              setState((prev) => ({
                ...prev,
                crash: { safeMode: false, crashTimes: [], lastCrash: prev.crash.lastCrash },
              }))
            }
            onMarkStable={() =>
              setState((prev) => ({
                ...prev,
                crash: { ...prev.crash, crashTimes: [] },
              }))
            }
            onUnhideApp={handleUnhideApp}
            onRestoreUninstalled={() =>
              setState((prev) => ({ ...prev, uninstalledPkgs: [] }))
            }
            onTestImportConfig={handleTestImportConfig}
          />
        )}
      </main>

      <footer className="border-t border-slate-800/80 py-5 px-4 sm:px-6 text-[12px] text-slate-500">
        <div className="max-w-[1360px] mx-auto flex flex-wrap items-center justify-between gap-2">
          <span>Keel Launcher · Kotlin + Android Views · Optional Shizuku bridge &amp; GitHub Release updates · Zero ads</span>
          <span>Offline-safe local state</span>
        </div>
      </footer>

      <ShizukuPromptModal
        open={shizukuPromptOpen}
        status={shizukuStatus}
        onClose={() => setShizukuPromptOpen(false)}
        onChangeShizuku={handleChangeShizuku}
      />
    </div>
  );
}
