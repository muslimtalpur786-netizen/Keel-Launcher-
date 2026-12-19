import React from 'react';
import {
  Bell,
  ChevronUp,
  Image as ImageIcon,
  Lock,
  MoreVertical,
  Search,
  ShieldCheck,
  SlidersHorizontal,
  StickyNote,
  Wrench,
} from 'lucide-react';
import {
  AppItem,
  HomeWidgetId,
  IconShape,
  IconSize,
  LauncherFolder,
  LauncherThemeMode,
  SearchBarPlacement,
} from '../core/keelTypes';
import { MAX_DOCK } from '../core/keelLogic';
import { getAppDisplayLabel, getIconShapeRadius } from '../core/keelLauncherFeatures';
import { AppIcon } from './AppIcon';

interface HomeWorkspaceProps {
  page: 0 | 1;
  onChangePage: (page: 0 | 1) => void;
  timeStr: string;
  dateStr: string;
  osVersion: string;
  shizukuReady: boolean;
  appliedFixCount: number;
  isDefaultHome: boolean;
  showAtAGlance: boolean;
  showLabels: boolean;
  showDockBg: boolean;
  showBadges: boolean;
  badgesEnabledByFix: boolean;
  gridCols: number;
  iconShape: IconShape;
  iconSize: IconSize;
  searchBarPlacement: SearchBarPlacement;
  themeMode: LauncherThemeMode;
  doubleTapLock: boolean;
  widgets: HomeWidgetId[];
  pinnedNote: string;
  onNoteChange: (note: string) => void;
  folders: LauncherFolder[];
  page0Apps: AppItem[];
  page1Apps: AppItem[];
  appsByPkg: Map<string, AppItem>;
  activeDock: AppItem[];
  customLabels?: Record<string, string>;
  onOpenHomeMenu: () => void;
  onOpenFolder: (folderId: string) => void;
  onLaunch: (app: AppItem) => void;
  onOpenAppMenu: (pkg: string) => void;
  onOpenDrawer: (focusSearch?: boolean) => void;
  onShade: () => void;
  onLock: () => void;
  onCycleWallpaper: () => void;
  onOpenSettings: () => void;
  onOpenTroubleshoot: () => void;
}

export const HomeWorkspace: React.FC<HomeWorkspaceProps> = ({
  page,
  onChangePage,
  timeStr,
  dateStr,
  osVersion,
  shizukuReady,
  appliedFixCount,
  isDefaultHome,
  showAtAGlance,
  showLabels,
  showDockBg,
  showBadges,
  badgesEnabledByFix,
  gridCols,
  iconShape,
  iconSize,
  searchBarPlacement,
  themeMode,
  doubleTapLock,
  widgets,
  pinnedNote,
  onNoteChange,
  folders,
  page0Apps,
  page1Apps,
  appsByPkg,
  activeDock,
  customLabels,
  onOpenHomeMenu,
  onOpenFolder,
  onLaunch,
  onOpenAppMenu,
  onOpenDrawer,
  onShade,
  onLock,
  onCycleWallpaper,
  onOpenSettings,
  onOpenTroubleshoot,
}) => {
  const glassCard =
    themeMode === 'amoled'
      ? 'bg-black/80 border border-white/12'
      : themeMode === 'frosted'
        ? 'bg-white/12 backdrop-blur-xl border border-white/20'
        : 'bg-[#0E1330]/58 backdrop-blur-md border border-white/12';

  const getBadgeCount = (pkg: string) => {
    if (!showBadges || !badgesEnabledByFix) return 0;
    if (pkg === 'com.google.android.apps.messaging') return 3;
    if (pkg === 'com.google.android.dialer') return 1;
    if (pkg === 'com.google.android.gm') return 2;
    return 0;
  };

  const renderQsb = () => {
    if (searchBarPlacement === 'hidden') return null;
    return (
      <button
        type="button"
        onClick={() => onOpenDrawer(true)}
        aria-label="Search apps and quick actions"
        className={`w-full px-3.5 py-2 rounded-full ${glassCard} flex items-center justify-between gap-2 text-left hover:border-[#FFB84D]/50 transition-colors`}
      >
        <div className="flex items-center gap-2 min-w-0">
          <Search className="w-3.5 h-3.5 text-[#FFB84D] shrink-0" />
          <span className="text-[11px] text-white/75 truncate">Search apps, math, fixes...</span>
        </div>
        <span className="text-[9.5px] font-semibold text-white/50 shrink-0">Keel</span>
      </button>
    );
  };

  return (
    <div
      className="relative z-10 flex-1 flex flex-col px-4 pt-2.5 min-h-0"
      onDoubleClick={(e) => {
        if (e.target === e.currentTarget && doubleTapLock) onLock();
      }}
    >
      {/* Top row: At a Glance header (Lawnchair / Pixel signature) + Home menu trigger */}
      <div className="flex items-start justify-between gap-2 mb-2.5">
        {showAtAGlance ? (
          <button
            type="button"
            onClick={onOpenTroubleshoot}
            className="text-left group min-w-0"
            title="Tap to open Troubleshoot dashboard"
          >
            <div className="text-[36px] leading-none font-light tracking-tight text-white tabular-nums drop-shadow-md">
              {timeStr}
            </div>
            <div className="mt-1 text-[12px] font-medium text-white/90 drop-shadow-sm truncate">
              {dateStr}
            </div>
            <div className="mt-0.5 text-[10px] text-white/70 flex items-center gap-1 group-hover:text-[#FFB84D] transition-colors">
              <span>{osVersion}</span>
              <span aria-hidden="true">·</span>
              <span>{shizukuReady ? 'Shizuku ready' : 'Tap to connect Shizuku'}</span>
            </div>
          </button>
        ) : (
          <div className="text-[11px] text-white/60 pt-1">{osVersion}</div>
        )}
        <button
          type="button"
          aria-label="Open home menu"
          onClick={onOpenHomeMenu}
          className="w-8 h-8 rounded-full flex items-center justify-center text-white/85 hover:bg-white/15 transition-colors shrink-0 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FFB84D]"
        >
          <MoreVertical className="w-4 h-4" />
        </button>
      </div>

      {/* Main workspace pages */}
      <div className="flex-1 flex flex-col min-h-0 overflow-hidden">
        {page === 0 ? (
          <div className="flex-1 flex flex-col justify-between gap-2 min-h-0">
            {/* Active Widgets */}
            <div className="space-y-2">
              {widgets.includes('status') && (
                <button
                  type="button"
                  onClick={onOpenTroubleshoot}
                  className={`w-full rounded-2xl px-3 py-2.5 ${glassCard} flex items-center justify-between gap-2 text-left hover:border-[#FFB84D]/50 transition-colors`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div
                      className={`w-8 h-8 rounded-xl flex items-center justify-center shrink-0 ${
                        shizukuReady
                          ? 'bg-emerald-500/20 text-emerald-300'
                          : 'bg-[#FFB84D]/20 text-[#FFB84D]'
                      }`}
                    >
                      <ShieldCheck className="w-4 h-4" />
                    </div>
                    <div className="min-w-0">
                      <div className="text-[11px] font-semibold text-white truncate">
                        {shizukuReady ? 'Keel shield active' : 'Shizuku setup ready'}
                      </div>
                      <div className="text-[9.5px] text-white/65 tabular-nums truncate">
                        {appliedFixCount} fixes · {isDefaultHome ? 'Default HOME' : 'Set HOME'}
                      </div>
                    </div>
                  </div>
                  <Wrench className="w-3.5 h-3.5 text-white/55 shrink-0" />
                </button>
              )}

              {widgets.includes('controls') && (
                <div className={`rounded-2xl p-1.5 ${glassCard} grid grid-cols-4 gap-1`}>
                  <button
                    type="button"
                    onClick={onShade}
                    className="py-1.5 rounded-xl hover:bg-white/10 flex flex-col items-center gap-0.5 text-[9.5px] text-white/85"
                  >
                    <Bell className="w-3.5 h-3.5 text-[#FFB84D]" />
                    Shade
                  </button>
                  <button
                    type="button"
                    onClick={onLock}
                    className="py-1.5 rounded-xl hover:bg-white/10 flex flex-col items-center gap-0.5 text-[9.5px] text-white/85"
                  >
                    <Lock className="w-3.5 h-3.5 text-[#FFB84D]" />
                    Lock
                  </button>
                  <button
                    type="button"
                    onClick={onCycleWallpaper}
                    className="py-1.5 rounded-xl hover:bg-white/10 flex flex-col items-center gap-0.5 text-[9.5px] text-white/85"
                  >
                    <ImageIcon className="w-3.5 h-3.5 text-[#FFB84D]" />
                    Paper
                  </button>
                  <button
                    type="button"
                    onClick={onOpenSettings}
                    className="py-1.5 rounded-xl hover:bg-white/10 flex flex-col items-center gap-0.5 text-[9.5px] text-white/85"
                  >
                    <SlidersHorizontal className="w-3.5 h-3.5 text-[#FFB84D]" />
                    Style
                  </button>
                </div>
              )}

              {widgets.includes('note') && (
                <div className={`rounded-2xl px-3 py-2 ${glassCard}`}>
                  <div className="flex items-center gap-1.5 text-[9.5px] text-[#FFB84D] font-medium mb-1">
                    <StickyNote className="w-3 h-3" />
                    Pinned note
                  </div>
                  <input
                    type="text"
                    value={pinnedNote}
                    onChange={(e) => onNoteChange(e.target.value)}
                    maxLength={80}
                    aria-label="Editable home note"
                    className="w-full bg-transparent text-[11px] text-white/90 placeholder:text-white/40 focus:outline-none"
                    placeholder="Write a quick reminder..."
                  />
                </div>
              )}
            </div>

            {/* Page 1: Interactive Folders + Pinned Workspace Apps */}
            <div
              className="grid gap-x-1 gap-y-2.5 pt-1"
              style={{ gridTemplateColumns: `repeat(${gridCols}, minmax(0, 1fr))` }}
              data-testid="home-grid-page-0"
            >
              {folders.map((folder) => {
                const previews = folder.pkgs
                  .map((p) => appsByPkg.get(p))
                  .filter((a): a is AppItem => Boolean(a))
                  .slice(0, 4);
                return (
                  <button
                    key={folder.id}
                    type="button"
                    onClick={() => onOpenFolder(folder.id)}
                    aria-label={`Open ${folder.name} folder`}
                    className="flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors"
                  >
                    <div
                      className={`w-[42px] h-[42px] p-1.5 ${glassCard} grid grid-cols-2 gap-0.5 place-items-center transition-all duration-150`}
                      style={{ borderRadius: getIconShapeRadius(iconShape) }}
                    >
                      {previews.map((app) => (
                        <AppIcon key={app.pkg} app={app} size="mini" shape={iconShape} />
                      ))}
                    </div>
                    {showLabels && (
                      <span className="text-[9.5px] text-white/90 leading-tight truncate w-full text-center drop-shadow-sm">
                        {folder.name}
                      </span>
                    )}
                  </button>
                );
              })}

              {page0Apps.map((app) => {
                const badgeCount = getBadgeCount(app.pkg);
                return (
                  <button
                    key={`p0-${app.pkg}`}
                    type="button"
                    onClick={() => onLaunch(app)}
                    onContextMenu={(e) => {
                      e.preventDefault();
                      onOpenAppMenu(app.pkg);
                    }}
                    className="relative flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors"
                  >
                    <AppIcon app={app} size="md" shape={iconShape} iconSize={iconSize} />
                    {badgeCount > 0 && (
                      <span
                        aria-label={`${badgeCount} unread ${badgeCount === 1 ? 'notification' : 'notifications'}`}
                        className="absolute top-0.5 right-1 min-w-[15px] h-[15px] px-1 rounded-full bg-[#FFB84D] text-[#0E1330] text-[8.5px] font-bold flex items-center justify-center tabular-nums"
                      >
                        {badgeCount}
                      </span>
                    )}
                    {showLabels && (
                      <span className="text-[9.5px] text-white/90 leading-tight truncate w-full text-center drop-shadow-sm">
                        {getAppDisplayLabel(app, customLabels)}
                      </span>
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        ) : (
          <div className="flex-1 flex flex-col gap-3">
            <div className={`rounded-2xl p-3 ${glassCard} space-y-2`}>
              <div className="text-[11px] font-semibold text-white">Quick actions</div>
              <div className="grid grid-cols-2 gap-1.5">
                <button
                  type="button"
                  onClick={onShade}
                  className="px-2.5 py-2 rounded-xl bg-white/8 hover:bg-white/14 text-[11px] text-white flex items-center gap-1.5"
                >
                  <Bell className="w-3.5 h-3.5 text-[#FFB84D]" />
                  Shade
                </button>
                <button
                  type="button"
                  onClick={onLock}
                  className="px-2.5 py-2 rounded-xl bg-white/8 hover:bg-white/14 text-[11px] text-white flex items-center gap-1.5"
                >
                  <Lock className="w-3.5 h-3.5 text-[#FFB84D]" />
                  Lock
                </button>
                <button
                  type="button"
                  onClick={onOpenSettings}
                  className="px-2.5 py-2 rounded-xl bg-white/8 hover:bg-white/14 text-[11px] text-white flex items-center gap-1.5"
                >
                  <SlidersHorizontal className="w-3.5 h-3.5 text-[#FFB84D]" />
                  Settings
                </button>
                <button
                  type="button"
                  onClick={onOpenTroubleshoot}
                  className="px-2.5 py-2 rounded-xl bg-white/8 hover:bg-white/14 text-[11px] text-white flex items-center gap-1.5"
                >
                  <Wrench className="w-3.5 h-3.5 text-[#FFB84D]" />
                  Repair
                </button>
              </div>
            </div>

            <div
              className="grid gap-x-1 gap-y-3"
              style={{ gridTemplateColumns: `repeat(${gridCols}, minmax(0, 1fr))` }}
              data-testid="home-grid-page-1"
            >
              {page1Apps.map((app) => (
                <button
                  key={`p1-${app.pkg}`}
                  type="button"
                  onClick={() => onLaunch(app)}
                  onContextMenu={(e) => {
                    e.preventDefault();
                    onOpenAppMenu(app.pkg);
                  }}
                  className="flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors"
                >
                  <AppIcon app={app} size="md" shape={iconShape} iconSize={iconSize} />
                  {showLabels && (
                    <span className="text-[9.5px] text-white/90 leading-tight truncate w-full text-center drop-shadow-sm">
                      {getAppDisplayLabel(app, customLabels)}
                    </span>
                  )}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      {/* Page indicator dots + swipe up affordance */}
      <div className="my-1.5 flex items-center justify-between px-1">
        <div className="w-10" aria-hidden="true" />
        <div className="flex items-center gap-2" role="tablist" aria-label="Home screen pages">
          {([0, 1] as const).map((idx) => (
            <button
              key={idx}
              type="button"
              role="tab"
              aria-selected={page === idx}
              aria-label={`Home page ${idx + 1}`}
              onClick={() => onChangePage(idx)}
              className={`h-1.5 rounded-full transition-all ${
                page === idx ? 'w-4 bg-white' : 'w-1.5 bg-white/40 hover:bg-white/70'
              }`}
            />
          ))}
        </div>
        <button
          type="button"
          onClick={() => onOpenDrawer(false)}
          className="text-[10px] text-white/70 hover:text-white flex items-center gap-0.5 whitespace-nowrap"
          aria-label="Open app drawer"
        >
          <ChevronUp className="w-3 h-3" />
          Apps
        </button>
      </div>

      {/* Optional QSB above dock */}
      {searchBarPlacement === 'above_dock' && <div className="mb-2">{renderQsb()}</div>}

      {/* Dock */}
      <div
        className={`mb-2 px-1.5 py-2 rounded-2xl flex items-center justify-around gap-1 min-h-[58px] ${
          showDockBg ? glassCard : ''
        }`}
        data-testid="phone-dock"
      >
        {activeDock.length === 0 ? (
          <span className="text-[10.5px] text-white/60">Pin up to {MAX_DOCK} apps from drawer</span>
        ) : (
          activeDock.map((app) => {
            const badgeCount = getBadgeCount(app.pkg);
            return (
              <button
                key={app.pkg}
                type="button"
                aria-label={`Launch ${app.label} from dock`}
                onClick={() => onLaunch(app)}
                onContextMenu={(e) => {
                  e.preventDefault();
                  onOpenAppMenu(app.pkg);
                }}
                className="relative flex flex-col items-center justify-center p-1 rounded-xl hover:bg-white/10 transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#FFB84D]"
              >
                <AppIcon app={app} size="sm" shape={iconShape} iconSize={iconSize} />
                {badgeCount > 0 && (
                  <span
                    aria-label={`${badgeCount} unread ${badgeCount === 1 ? 'notification' : 'notifications'}`}
                    className="absolute top-0 right-0 min-w-[16px] h-[16px] px-1 rounded-full bg-[#FFB84D] text-[#0E1330] text-[9px] font-bold flex items-center justify-center tabular-nums"
                  >
                    {badgeCount}
                  </span>
                )}
              </button>
            );
          })
        )}
      </div>

      {/* Default Pixel / Lawnchair QSB below dock */}
      {searchBarPlacement === 'below_dock' && <div className="mb-1.5">{renderQsb()}</div>}
    </div>
  );
};
