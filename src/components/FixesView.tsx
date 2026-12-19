import React, { useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Download,
  RotateCcw,
  Search,
  Terminal,
} from 'lucide-react';
import {
  FixCategory,
  LauncherSimState,
  OemId,
} from '../core/keelTypes';
import {
  OEM_LIST,
  OEM_PROFILES,
  buildShellScript,
  getFixesForOem,
  isShizukuReady,
} from '../core/keelLogic';

interface FixesViewProps {
  state: LauncherSimState;
  onChangeOem: (oemId: OemId) => void;
  onApplyFix: (fixId: string) => void;
  onRollbackFix: (fixId: string) => void;
  onApplyAllSafeFixes: () => void;
  onDownloadText: (filename: string, content: string) => void;
}

const CATEGORIES: { id: 'all' | FixCategory; label: string }[] = [
  { id: 'all', label: 'All' },
  { id: 'gestures', label: 'Gestures' },
  { id: 'battery', label: 'Battery' },
  { id: 'background', label: 'Background' },
  { id: 'animations', label: 'Animations' },
  { id: 'permissions', label: 'Permissions' },
  { id: 'notifications', label: 'Notifications' },
  { id: 'performance', label: 'Performance' },
];

export const FixesView: React.FC<FixesViewProps> = ({
  state,
  onChangeOem,
  onApplyFix,
  onRollbackFix,
  onApplyAllSafeFixes,
  onDownloadText,
}) => {
  const [category, setCategory] = useState<'all' | FixCategory>('all');
  const [search, setSearch] = useState('');
  const [copiedId, setCopiedId] = useState<string | null>(null);

  const profile = OEM_PROFILES[state.oemId];
  const shizukuReady = isShizukuReady(state.shizukuMode);

  const allOemFixes = useMemo(() => getFixesForOem(state.oemId), [state.oemId]);

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return allOemFixes.filter((fix) => {
      if (category !== 'all' && fix.category !== category) return false;
      if (!q) return true;
      return (
        fix.title.toLowerCase().includes(q) ||
        fix.problem.toLowerCase().includes(q) ||
        fix.shizukuCommand.toLowerCase().includes(q) ||
        fix.category.toLowerCase().includes(q)
      );
    });
  }, [allOemFixes, category, search]);

  const copyCommand = async (id: string, cmd: string) => {
    try {
      await navigator.clipboard.writeText(cmd);
      setCopiedId(id);
      window.setTimeout(() => setCopiedId((prev) => (prev === id ? null : prev)), 1600);
    } catch {
      // clipboard blocked in headless mode
    }
  };

  return (
    <div className="space-y-6">
      {/* Header bar */}
      <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-5 border-b border-slate-800/80">
        <div>
          <h1 className="text-[28px] font-semibold tracking-tight text-white">
            Multi-OEM restriction solver
          </h1>
          <p className="mt-1.5 text-[14px] text-slate-400 max-w-2xl leading-relaxed">
            Every Shizuku command below pairs an exact apply rule with a reversible rollback command.
            Export a ready-to-run shell script for ADB or Shizuku Terminal.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
          <button
            type="button"
            onClick={() => onDownloadText(`keel-fix-${state.oemId}.sh`, buildShellScript(state.oemId, 'apply'))}
            className="px-3.5 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-slate-100 text-[13px] font-medium hover:bg-[#1E2A4A] transition-colors flex items-center gap-2 whitespace-nowrap shrink-0"
          >
            <Download className="w-4 h-4" />
            Export fix script (.sh)
          </button>
          <button
            type="button"
            onClick={() => onDownloadText(`keel-undo-${state.oemId}.sh`, buildShellScript(state.oemId, 'rollback'))}
            className="px-3.5 py-2 rounded-xl border border-slate-700/80 text-slate-300 text-[13px] font-medium hover:bg-white/5 transition-colors flex items-center gap-2 whitespace-nowrap shrink-0"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Rollback script
          </button>
          <button
            type="button"
            onClick={onApplyAllSafeFixes}
            className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap shrink-0"
          >
            Apply safe fixes
          </button>
        </div>
      </div>

      {/* Filters toolbar */}
      <div className="flex flex-col xl:flex-row xl:items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-1 p-1 rounded-xl bg-[#111728] border border-slate-800/80 w-fit max-w-full overflow-x-auto">
          {CATEGORIES.map((cat) => (
            <button
              key={cat.id}
              type="button"
              onClick={() => setCategory(cat.id)}
              className={`px-3 py-1.5 rounded-lg text-[12px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                category === cat.id
                  ? 'bg-[#FFB84D] text-[#0E1330]'
                  : 'text-slate-400 hover:text-white'
              }`}
            >
              {cat.label}
            </button>
          ))}
        </div>

        <div className="flex flex-col sm:flex-row items-stretch sm:items-center gap-3">
          <select
            value={state.oemId}
            onChange={(e) => onChangeOem(e.target.value as OemId)}
            aria-label="Filter fixes by phone OEM"
            className="px-3 py-2 rounded-xl bg-[#111728] border border-slate-700/80 text-[13px] text-slate-100 focus:outline-none focus:border-[#FFB84D]"
          >
            {OEM_LIST.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>

          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search fixes or commands..."
              aria-label="Search OEM fixes and commands"
              className="w-full sm:w-64 pl-9 pr-3 py-2 rounded-xl bg-[#111728] border border-slate-700/80 text-[13px] text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-[#FFB84D]"
            />
          </div>
        </div>
      </div>

      {/* Summary line (zero pills) */}
      <div className="text-[12px] text-slate-400 flex flex-wrap items-center gap-x-2 gap-y-1 tabular-nums">
        <span className="text-slate-200 font-medium">{profile.name}</span>
        <span aria-hidden="true">·</span>
        <span>{filtered.length} {filtered.length === 1 ? 'matching fix' : 'matching fixes'}</span>
        <span aria-hidden="true">·</span>
        <span>{state.appliedFixIds.length} applied in simulator</span>
        <span aria-hidden="true">·</span>
        <span>
          Shizuku:{' '}
          {shizukuReady
            ? 'Active'
            : state.shizukuMode === 'running_ungranted'
              ? 'Needs permission'
              : state.shizukuMode === 'stopped'
                ? 'Stopped'
                : 'Not installed'}
        </span>
      </div>

      {/* Fix list */}
      {filtered.length === 0 ? (
        <div className="rounded-2xl bg-[#111728] border border-slate-800/80 p-12 text-center">
          <Terminal className="w-6 h-6 text-slate-500 mx-auto mb-3" />
          <p className="text-[14px] text-slate-300">No restriction fixes match your filter.</p>
          <button
            type="button"
            onClick={() => {
              setCategory('all');
              setSearch('');
            }}
            className="mt-4 px-4 py-2 rounded-xl bg-[#172038] text-[#FFB84D] text-[13px] font-medium hover:bg-[#1E2A4A] transition-colors"
          >
            Reset filters
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 xl:grid-cols-2 gap-4">
          {filtered.map((fix) => {
            const isApplied = state.appliedFixIds.includes(fix.id);
            const supportLabel =
              fix.support === 'shizuku_full'
                ? 'Solved by Shizuku'
                : fix.support === 'shizuku_assisted'
                  ? 'Shizuku + OEM toggle'
                  : 'Manual OEM toggle';

            return (
              <article
                key={fix.id}
                className="rounded-2xl bg-[#111728] border border-slate-800/80 p-5 flex flex-col justify-between gap-4"
              >
                <div>
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <div className="text-[11px] text-slate-400 flex flex-wrap items-center gap-x-2">
                        <span className="capitalize">{fix.category}</span>
                        <span aria-hidden="true">·</span>
                        <span className={fix.support === 'shizuku_full' ? 'text-emerald-400' : 'text-amber-300'}>
                          {supportLabel}
                        </span>
                        <span aria-hidden="true">·</span>
                        <span className="capitalize">{fix.risk} risk</span>
                      </div>
                      <h2 className="mt-1 text-[16px] font-semibold text-white">
                        {fix.title}
                      </h2>
                    </div>

                    {isApplied ? (
                      <button
                        type="button"
                        onClick={() => onRollbackFix(fix.id)}
                        className="px-3 py-1.5 rounded-lg border border-slate-700 text-[12px] text-slate-200 hover:bg-white/5 transition-colors whitespace-nowrap shrink-0"
                      >
                        Undo
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => onApplyFix(fix.id)}
                        className="px-3 py-1.5 rounded-lg bg-[#172038] text-[#FFB84D] text-[12px] font-medium hover:bg-[#1E2A4A] transition-colors whitespace-nowrap shrink-0"
                      >
                        Apply
                      </button>
                    )}
                  </div>

                  <p className="mt-2.5 text-[13px] text-slate-300 leading-relaxed">
                    {fix.problem}
                  </p>
                  <p className="mt-1.5 text-[12px] text-slate-400 leading-relaxed">
                    {fix.solution}
                  </p>

                  {fix.honestNote && (
                    <p className="mt-2.5 text-[12px] text-amber-300/90 leading-relaxed">
                      Note: {fix.honestNote}
                    </p>
                  )}
                </div>

                <div className="space-y-2 pt-3 border-t border-slate-800/70">
                  <div className="rounded-xl bg-[#0B0F1A] border border-slate-800/90 p-3 flex items-start justify-between gap-3">
                    <code className="font-mono text-[11px] text-slate-200 break-all leading-relaxed">
                      {fix.shizukuCommand}
                    </code>
                    <button
                      type="button"
                      aria-label={`Copy command for ${fix.title}`}
                      onClick={() => copyCommand(fix.id, fix.shizukuCommand)}
                      className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-white/10 shrink-0 transition-colors"
                    >
                      {copiedId === fix.id ? (
                        <Check className="w-3.5 h-3.5 text-emerald-400" />
                      ) : (
                        <Copy className="w-3.5 h-3.5" />
                      )}
                    </button>
                  </div>
                  <div className="text-[11px] text-slate-500">
                    Manual path: {fix.manualFallbackPath}
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );
};
