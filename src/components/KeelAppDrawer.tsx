import React, { useMemo, useState } from 'react';
import {
  Bell,
  Calculator,
  ChevronRight,
  Lock,
  MoreVertical,
  Search,
  Smartphone,
  Wrench,
  X,
} from 'lucide-react';
import { AppItem, DrawerTab, IconShape, IconSize, LauncherThemeMode } from '../core/keelTypes';
import {
  QuickSearchAction,
  evaluateQuickCalc,
  filterAppsByDrawerTab,
  getAppDisplayLabel,
  getQuickSearchActions,
} from '../core/keelLauncherFeatures';
import { AppIcon } from './AppIcon';

interface KeelAppDrawerProps {
  apps: AppItem[];
  recentPkgs: string[];
  dockPkgs: string[];
  customLabels?: Record<string, string>;
  query: string;
  onQueryChange: (q: string) => void;
  showLabels: boolean;
  showSuggestions: boolean;
  gridCols: number;
  iconShape: IconShape;
  iconSize: IconSize;
  themeMode: LauncherThemeMode;
  searchInputRef: React.RefObject<HTMLInputElement | null>;
  onLaunch: (app: AppItem) => void;
  onOpenMenu: (pkg: string) => void;
  onQuickAction: (action: QuickSearchAction['action']) => void;
  onCopyCalc: (result: string) => void;
  onClose: () => void;
}

const DRAWER_TABS: Array<{ id: DrawerTab; label: string }> = [
  { id: 'All', label: 'All' },
  { id: 'Communication', label: 'Chat' },
  { id: 'Media', label: 'Media' },
  { id: 'Tools', label: 'Tools' },
  { id: 'System', label: 'System' },
];

export const KeelAppDrawer: React.FC<KeelAppDrawerProps> = ({
  apps,
  recentPkgs,
  dockPkgs,
  customLabels,
  query,
  onQueryChange,
  showLabels,
  showSuggestions,
  gridCols,
  iconShape,
  iconSize,
  themeMode,
  searchInputRef,
  onLaunch,
  onOpenMenu,
  onQuickAction,
  onCopyCalc,
  onClose,
}) => {
  const [activeTab, setActiveTab] = useState<DrawerTab>('All');
  const [activeLetter, setActiveLetter] = useState<string | null>(null);

  const filtered = useMemo(
    () => filterAppsByDrawerTab(apps, activeTab, query, customLabels),
    [apps, activeTab, query, customLabels],
  );

  const calcResult = useMemo(() => evaluateQuickCalc(query), [query]);
  const quickActions = useMemo(() => getQuickSearchActions(query), [query]);

  const suggestedApps = useMemo(() => {
    const byPkg = new Map(apps.map((a) => [a.pkg, a]));
    const picks = recentPkgs.map((p) => byPkg.get(p)).filter((a): a is AppItem => Boolean(a));
    if (picks.length >= 4) return picks.slice(0, 4);
    for (const a of apps) {
      if (!picks.some((p) => p.pkg === a.pkg)) picks.push(a);
      if (picks.length >= 4) break;
    }
    return picks;
  }, [apps, recentPkgs]);

  const availableLetters = useMemo(() => {
    const set = new Set<string>();
    for (const a of filtered) {
      const ch = getAppDisplayLabel(a, customLabels)[0]?.toUpperCase() ?? '#';
      set.add(/[A-Z]/.test(ch) ? ch : '#');
    }
    return Array.from(set).sort();
  }, [filtered, customLabels]);

  const visibleGridApps = useMemo(() => {
    if (query.trim() || !activeLetter) return filtered;
    return filtered.filter((app) => {
      const ch = getAppDisplayLabel(app, customLabels)[0]?.toUpperCase() ?? '#';
      const key = /[A-Z]/.test(ch) ? ch : '#';
      return key === activeLetter;
    });
  }, [filtered, query, customLabels, activeLetter]);

  const drawerBg =
    themeMode === 'amoled'
      ? 'bg-black/97'
      : themeMode === 'frosted'
        ? 'bg-[#121933]/82 backdrop-blur-2xl'
        : 'bg-[#0E1330]/94 backdrop-blur-xl';

  const actionIcon = (action: QuickSearchAction['action']) => {
    if (action === 'troubleshoot' || action === 'health') return Wrench;
    if (action === 'lock') return Lock;
    if (action === 'shade') return Bell;
    return ChevronRight;
  };

  return (
    <div
      className={`absolute inset-0 z-30 ${drawerBg} flex flex-col px-3.5 pt-9 pb-4`}
      data-testid="phone-drawer"
    >
      {/* Search bar */}
      <div className="flex items-center gap-2 mb-2.5">
        <div className="relative flex-1">
          <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            ref={searchInputRef}
            type="text"
            value={query}
            onChange={(e) => {
              onQueryChange(e.target.value);
              setActiveLetter(null);
            }}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                if (calcResult) {
                  onCopyCalc(calcResult);
                } else if (filtered[0]) {
                  onLaunch(filtered[0]);
                }
              } else if (e.key === 'Escape') {
                onClose();
              }
            }}
            placeholder="Search apps, 24*15, lock..."
            aria-label="Search apps in launcher drawer"
            className="w-full pl-8 pr-8 py-2 rounded-2xl bg-white/10 border border-white/10 text-[12px] text-white placeholder:text-slate-400 focus:outline-none focus:border-[#FFB84D]"
          />
          {query && (
            <button
              type="button"
              aria-label="Clear app search"
              onClick={() => onQueryChange('')}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-white p-0.5"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
        <button
          type="button"
          onClick={onClose}
          aria-label="Close app drawer"
          className="px-2 py-1.5 rounded-xl text-[11px] font-medium text-slate-300 hover:text-white hover:bg-white/10 transition-colors"
        >
          Close
        </button>
      </div>

      {/* Lawnchair Category Tabs */}
      {!query.trim() && (
        <div className="flex items-center justify-between border-b border-white/10 mb-2.5 px-0.5">
          {DRAWER_TABS.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => {
                setActiveTab(t.id);
                setActiveLetter(null);
              }}
              className={`relative py-1.5 px-1 text-[11px] font-medium transition-colors whitespace-nowrap ${
                activeTab === t.id ? 'text-white' : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              {t.label}
              {activeTab === t.id && (
                <span className="absolute bottom-0 left-0 right-0 h-[2px] bg-[#FFB84D] rounded-full" />
              )}
            </button>
          ))}
        </div>
      )}

      {/* Instant calculator answer */}
      {calcResult !== null && (
        <button
          type="button"
          onClick={() => onCopyCalc(calcResult)}
          className="mb-2.5 px-3 py-2 rounded-2xl bg-[#FFB84D]/15 border border-[#FFB84D]/45 flex items-center justify-between text-left hover:bg-[#FFB84D]/22 transition-colors"
        >
          <div className="flex items-center gap-2 min-w-0">
            <Calculator className="w-4 h-4 text-[#FFB84D] shrink-0" />
            <div className="min-w-0">
              <div className="text-[14px] font-semibold text-white tabular-nums">= {calcResult}</div>
              <div className="text-[10px] text-amber-200/80">Tap to copy result</div>
            </div>
          </div>
          <span className="text-[10px] text-amber-300 font-medium">Calc</span>
        </button>
      )}

      {/* Instant quick actions */}
      {quickActions.length > 0 && (
        <div className="mb-2.5 space-y-1">
          {quickActions.map((qa) => {
            const Icon = actionIcon(qa.action);
            return (
              <button
                key={qa.id}
                type="button"
                onClick={() => {
                  onClose();
                  onQuickAction(qa.action);
                }}
                className="w-full px-3 py-2 rounded-xl bg-white/8 hover:bg-white/14 flex items-center justify-between gap-2 text-left transition-colors"
              >
                <div className="flex items-center gap-2 min-w-0">
                  <Icon className="w-3.5 h-3.5 text-[#FFB84D] shrink-0" />
                  <span className="text-[11px] font-medium text-white truncate">{qa.label}</span>
                </div>
                <span className="text-[10px] text-slate-400 shrink-0">{qa.hint}</span>
              </button>
            );
          })}
        </div>
      )}

      {/* Suggested Apps row */}
      {showSuggestions && !query.trim() && activeTab === 'All' && !activeLetter && suggestedApps.length > 0 && (
        <div className="mb-2.5 pb-2.5 border-b border-white/10">
          <div className="text-[10px] text-slate-400 mb-1.5 px-1 font-medium">Suggested</div>
          <div className="grid grid-cols-4 gap-1">
            {suggestedApps.map((app) => (
              <button
                key={`sug-${app.pkg}`}
                type="button"
                onClick={() => onLaunch(app)}
                onContextMenu={(e) => {
                  e.preventDefault();
                  onOpenMenu(app.pkg);
                }}
                className="flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors"
              >
                <AppIcon app={app} size="sm" shape={iconShape} iconSize={iconSize} />
                {showLabels && (
                  <span className="text-[9.5px] text-slate-200 truncate w-full text-center">
                    {getAppDisplayLabel(app, customLabels)}
                  </span>
                )}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Header metadata */}
      {(visibleGridApps.length > 0 || (calcResult === null && quickActions.length === 0)) && (
        <div className="text-[10px] text-slate-400 mb-1.5 px-1 flex items-center justify-between">
          <span>
            {visibleGridApps.length} {visibleGridApps.length === 1 ? 'app' : 'apps'}
            {activeLetter ? ` · ${activeLetter}` : ''}
          </span>
          {activeLetter ? (
            <button
              type="button"
              onClick={() => setActiveLetter(null)}
              className="text-[#FFB84D] hover:underline"
            >
              Show all
            </button>
          ) : (
            <span>Right-click or ···</span>
          )}
        </div>
      )}

      {/* Main dense Lawnchair grid + A–Z fast-scroll rail */}
      <div className="flex-1 flex gap-1 min-h-0">
        <div className="flex-1 overflow-y-auto keel-scroll pr-0.5">
          {visibleGridApps.length === 0 ? (
            calcResult === null && quickActions.length === 0 ? (
              <div className="h-32 flex flex-col items-center justify-center text-center text-slate-400 text-[11px] gap-1.5">
                <Smartphone className="w-5 h-5 opacity-50" />
                <span>No apps match “{query}”</span>
              </div>
            ) : null
          ) : (
            <div
              className="grid gap-x-1 gap-y-2.5 pb-2"
              style={{ gridTemplateColumns: `repeat(${gridCols}, minmax(0, 1fr))` }}
            >
              {visibleGridApps.map((app) => {
                const pinned = dockPkgs.includes(app.pkg);
                return (
                  <div key={app.pkg} className="relative group flex flex-col items-center">
                    <button
                      type="button"
                      onClick={() => onLaunch(app)}
                      onContextMenu={(e) => {
                        e.preventDefault();
                        onOpenMenu(app.pkg);
                      }}
                      className="w-full flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FFB84D]"
                    >
                      <AppIcon app={app} size="sm" shape={iconShape} iconSize={iconSize} />
                      {showLabels && (
                        <span className="text-[9.5px] text-slate-100 leading-tight truncate w-full text-center">
                          {getAppDisplayLabel(app, customLabels)}
                        </span>
                      )}
                    </button>
                    <button
                      type="button"
                      aria-label={`More options for ${app.label}`}
                      onClick={(e) => {
                        e.stopPropagation();
                        onOpenMenu(app.pkg);
                      }}
                      className={`absolute top-0 right-0 w-4.5 h-4.5 rounded-full flex items-center justify-center bg-black/60 text-white/80 hover:bg-[#FFB84D] hover:text-[#0E1330] transition-opacity ${
                        pinned ? 'opacity-100' : 'opacity-0 group-hover:opacity-100 focus:opacity-100'
                      }`}
                    >
                      <MoreVertical className="w-2.5 h-2.5" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </div>

        {/* Fast-scroll A–Z rail */}
        {!query.trim() && availableLetters.length > 3 && (
          <div
            className="flex flex-col items-center justify-center gap-0.5 py-1 w-3.5 shrink-0"
            aria-label="Alphabet fast scroll"
          >
            {availableLetters.map((letter) => (
              <button
                key={letter}
                type="button"
                onClick={() => setActiveLetter((prev) => (prev === letter ? null : letter))}
                className={`text-[8.5px] leading-none font-semibold w-3.5 h-3.5 rounded flex items-center justify-center transition-colors ${
                  activeLetter === letter
                    ? 'bg-[#FFB84D] text-[#0E1330]'
                    : 'text-slate-500 hover:text-white'
                }`}
              >
                {letter}
              </button>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
