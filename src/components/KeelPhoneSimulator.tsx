import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Check,
  EyeOff,
  FolderPlus,
  Image as ImageIcon,
  Info,
  LayoutGrid,
  Lock,
  Pencil,
  Pin,
  PinOff,
  ShieldCheck,
  SlidersHorizontal,
  Trash2,
  Wrench,
  X,
} from 'lucide-react';
import {
  AppItem,
  HomeWidgetId,
  KeelConfigData,
  LauncherSimState,
} from '../core/keelTypes';
import {
  DEFAULT_FOLDERS,
  DEFAULT_PAGE0_PKGS,
  DEFAULT_PAGE1_PKGS,
  DEFAULT_WIDGETS,
} from '../core/keelApps';
import {
  MAX_DOCK,
  OEM_PROFILES,
  createDefaultConfig,
  isShizukuReady,
  selfHealDock,
} from '../core/keelLogic';
import {
  QuickSearchAction,
  addAppToFolder,
  createFolderWithApp,
  getAppDisplayLabel,
  getGridCols,
  removeAppFromFolder,
  renameFolderById,
  selfHealFolders,
  selfHealHomePages,
} from '../core/keelLauncherFeatures';
import { AppIcon } from './AppIcon';
import { HomeWorkspace } from './HomeWorkspace';
import { KeelAppDrawer } from './KeelAppDrawer';
import {
  FolderModal,
  HomeSettingsSheet,
  WidgetPickerSheet,
} from './LauncherSheets';

const WALLPAPER_HORIZON = '/src/assets/images/keel_wallpaper_horizon_1797659206028.jpg';

interface KeelPhoneSimulatorProps {
  state: LauncherSimState;
  apps: AppItem[];
  onTogglePin: (pkg: string) => void;
  onHideApp: (pkg: string) => void;
  onUninstallApp: (pkg: string) => void;
  onCycleWallpaper: () => void;
  onExitSafeMode: () => void;
  onOpenHealth: () => void;
  onOpenTroubleshoot?: () => void;
  onExecuteQuickAction: (action: 'shade' | 'lock') => void;
  onUpdateConfig?: (patch: Partial<KeelConfigData>) => void;
  onResetLayout?: () => void;
}

export const KeelPhoneSimulator: React.FC<KeelPhoneSimulatorProps> = ({
  state,
  apps,
  onTogglePin,
  onHideApp,
  onUninstallApp,
  onCycleWallpaper,
  onExitSafeMode,
  onOpenHealth,
  onOpenTroubleshoot,
  onExecuteQuickAction,
  onUpdateConfig,
  onResetLayout,
}) => {
  const [page, setPage] = useState<0 | 1>(0);
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [shadeOpen, setShadeOpen] = useState(false);
  const [screenAsleep, setScreenAsleep] = useState(false);
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [widgetsOpen, setWidgetsOpen] = useState(false);
  const [openFolderId, setOpenFolderId] = useState<string | null>(null);
  const [query, setQuery] = useState('');
  const [now, setNow] = useState(() => new Date());
  const [selectedAppMenu, setSelectedAppMenu] = useState<string | null>(null);
  const [renameDraft, setRenameDraft] = useState<string | null>(null);
  const [folderPickOpen, setFolderPickOpen] = useState(false);
  const [homeMenuOpen, setHomeMenuOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [wallpaperFailed, setWallpaperFailed] = useState(false);
  const touchStartY = useRef<number | null>(null);
  const touchStartX = useRef<number | null>(null);
  const searchInputRef = useRef<HTMLInputElement | null>(null);
  const toastTimer = useRef<number | null>(null);

  const profile = OEM_PROFILES[state.oemId];
  const shizukuReady = isShizukuReady(state.shizukuMode);
  const hasNavBridge = state.appliedFixIds.includes('hyperos_gesture_mode');

  const iconShape = state.config.iconShape ?? 'squircle';
  const gridPreset = state.config.gridPreset ?? '4x5';
  const iconSize = state.config.iconSize ?? 'default';
  const gridCols = getGridCols(gridPreset);
  const searchBarPlacement = state.config.searchBarPlacement ?? 'below_dock';
  const themeMode = state.config.themeMode ?? 'adaptive';
  const showAtAGlance = state.config.showAtAGlance ?? true;
  const showSuggestions = state.config.showSuggestions ?? true;
  const showDockBg = state.config.showDockBg ?? true;
  const showBadges = state.config.showBadges ?? true;
  const widgets = state.config.widgets ?? DEFAULT_WIDGETS;
  const pinnedNote = state.config.pinnedNote ?? '';
  const customLabels = state.config.customLabels ?? {};
  const recentPkgs = state.config.recentPkgs ?? [];

  useEffect(() => {
    const id = window.setInterval(() => setNow(new Date()), 10000);
    return () => window.clearInterval(id);
  }, []);

  useEffect(() => {
    if (drawerOpen) {
      window.setTimeout(() => searchInputRef.current?.focus(), 60);
    } else {
      setQuery('');
    }
  }, [drawerOpen]);

  useEffect(() => {
    setRenameDraft(null);
    setFolderPickOpen(false);
  }, [selectedAppMenu]);

  useEffect(() => {
    return () => {
      if (toastTimer.current) window.clearTimeout(toastTimer.current);
    };
  }, []);

  const showToast = (message: string) => {
    setToast(message);
    if (toastTimer.current) window.clearTimeout(toastTimer.current);
    toastTimer.current = window.setTimeout(() => setToast(null), 2200);
  };

  const patchConfig = (patch: Partial<KeelConfigData>) => {
    onUpdateConfig?.(patch);
  };

  const installedApps = useMemo(
    () => apps.filter((app) => !state.uninstalledPkgs.includes(app.pkg)),
    [apps, state.uninstalledPkgs],
  );

  const visibleApps = useMemo(
    () => installedApps.filter((app) => !state.config.hiddenPkgs.includes(app.pkg)),
    [installedApps, state.config.hiddenPkgs],
  );

  const installedPkgSet = useMemo(
    () => new Set(installedApps.map((a) => a.pkg)),
    [installedApps],
  );

  const appsByPkg = useMemo(
    () => new Map(installedApps.map((a) => [a.pkg, a])),
    [installedApps],
  );

  const activeDock = useMemo(() => {
    const sourceDock = state.crash.safeMode
      ? installedApps.slice(0, 4).map((a) => a.pkg)
      : state.config.dock;
    const healed = selfHealDock(sourceDock, installedPkgSet);
    return healed.map((pkg) => appsByPkg.get(pkg)).filter((x): x is AppItem => Boolean(x));
  }, [installedApps, installedPkgSet, appsByPkg, state.config.dock, state.crash.safeMode]);

  const activeFolders = useMemo(() => {
    if (state.crash.safeMode) return [];
    const raw = state.config.folders ?? DEFAULT_FOLDERS;
    return selfHealFolders(raw, installedPkgSet);
  }, [state.config.folders, state.crash.safeMode, installedPkgSet]);

  const page0Apps = useMemo(() => {
    const source = state.crash.safeMode
      ? installedApps.slice(4, 10).map((a) => a.pkg)
      : (state.config.homePage0Pkgs ?? DEFAULT_PAGE0_PKGS);
    return selfHealHomePages(source, installedPkgSet)
      .map((pkg) => appsByPkg.get(pkg))
      .filter((x): x is AppItem => Boolean(x));
  }, [state.config.homePage0Pkgs, state.crash.safeMode, installedApps, installedPkgSet, appsByPkg]);

  const page1Apps = useMemo(() => {
    const source = state.config.homePage1Pkgs ?? DEFAULT_PAGE1_PKGS;
    return selfHealHomePages(source, installedPkgSet)
      .map((pkg) => appsByPkg.get(pkg))
      .filter((x): x is AppItem => Boolean(x));
  }, [state.config.homePage1Pkgs, installedPkgSet, appsByPkg]);

  const openFolder = openFolderId
    ? activeFolders.find((f) => f.id === openFolderId) ?? null
    : null;

  const timeStr = useMemo(() => {
    const h = now.getHours().toString().padStart(2, '0');
    const m = now.getMinutes().toString().padStart(2, '0');
    return `${h}:${m}`;
  }, [now]);

  const dateStr = useMemo(() => {
    return now.toLocaleDateString('en-US', {
      weekday: 'short',
      month: 'short',
      day: 'numeric',
    });
  }, [now]);

  const handleLaunch = (app: AppItem) => {
    const label = getAppDisplayLabel(app, customLabels);
    setSelectedAppMenu(null);
    setHomeMenuOpen(false);
    setOpenFolderId(null);
    setDrawerOpen(false);
    patchConfig({
      recentPkgs: [app.pkg, ...recentPkgs.filter((p) => p !== app.pkg)].slice(0, 6),
    });
    showToast(`Opened ${label}`);
  };

  const handleLock = () => {
    setHomeMenuOpen(false);
    onExecuteQuickAction('lock');
    if (shizukuReady) {
      setScreenAsleep(true);
      showToast('Locked via keyevent 223');
    } else {
      showToast('Enable Shizuku for biometric-safe lock');
    }
  };

  const handleShade = () => {
    setHomeMenuOpen(false);
    onExecuteQuickAction('shade');
    setShadeOpen(true);
  };

  const handleOpenTroubleshoot = () => {
    setHomeMenuOpen(false);
    if (onOpenTroubleshoot) onOpenTroubleshoot();
    else onOpenHealth();
  };

  const handleQuickSearchAction = (action: QuickSearchAction['action']) => {
    if (action === 'troubleshoot') handleOpenTroubleshoot();
    else if (action === 'health') onOpenHealth();
    else if (action === 'shade') handleShade();
    else if (action === 'lock') handleLock();
    else if (action === 'wallpaper') {
      onCycleWallpaper();
      showToast('Wallpaper updated');
    } else if (action === 'settings') setSettingsOpen(true);
    else if (action === 'widgets') setWidgetsOpen(true);
  };

  const handlePointerDown = (e: React.PointerEvent) => {
    touchStartY.current = e.clientY;
    touchStartX.current = e.clientX;
  };

  const handlePointerUp = (e: React.PointerEvent) => {
    if (
      touchStartY.current === null ||
      touchStartX.current === null ||
      drawerOpen ||
      settingsOpen ||
      widgetsOpen ||
      openFolderId ||
      screenAsleep
    ) {
      return;
    }
    const dy = e.clientY - touchStartY.current;
    const dx = e.clientX - touchStartX.current;
    touchStartY.current = null;
    touchStartX.current = null;
    if (Math.abs(dx) > 48 && Math.abs(dx) > Math.abs(dy)) {
      setPage(dx < 0 ? 1 : 0);
      return;
    }
    if (dy < -42) {
      setDrawerOpen(true);
    } else if (dy > 48) {
      if (state.config.swipeDownAction === 'notifications') handleShade();
      else if (state.config.swipeDownAction === 'search') setDrawerOpen(true);
    }
  };

  const wallpaperBg = useMemo(() => {
    if (state.config.wallpaperId === 'midnight') {
      return 'linear-gradient(180deg, #0D1433 0%, #16224F 52%, #0B1024 100%)';
    }
    if (state.config.wallpaperId === 'slate') {
      return 'linear-gradient(180deg, #16202E 0%, #243447 55%, #0F1722 100%)';
    }
    return 'linear-gradient(180deg, #0A1B3D 0%, #1B2C52 55%, #2D2638 82%, #0A0D18 100%)';
  }, [state.config.wallpaperId]);

  const activeMenuApp = selectedAppMenu ? appsByPkg.get(selectedAppMenu) ?? null : null;

  const handleToggleWidget = (id: HomeWidgetId) => {
    const next = widgets.includes(id)
      ? widgets.filter((w) => w !== id)
      : [...widgets, id];
    patchConfig({ widgets: next });
  };

  const handleReset = () => {
    if (onResetLayout) {
      onResetLayout();
    } else {
      const def = createDefaultConfig();
      patchConfig(def);
    }
    setSettingsOpen(false);
    setPage(0);
    showToast('Default Lawnchair layout restored');
  };

  const copyCalcResult = (val: string) => {
    try {
      navigator.clipboard?.writeText(val);
    } catch {
      // ignore clipboard errors inside restricted iframes
    }
    showToast(`Copied ${val}`);
  };

  return (
    <div className="flex flex-col items-center">
      {/* Physical phone bezel */}
      <div
        className="relative w-full max-w-[322px] h-[618px] rounded-[40px] p-[9px] bg-[#070A12] border border-slate-700/60 shadow-[0_24px_60px_-20px_rgba(0,0,0,0.8)] select-none"
        data-testid="phone-simulator"
      >
        {/* Screen */}
        <div
          className="relative w-full h-full rounded-[33px] overflow-hidden flex flex-col"
          style={{ background: wallpaperBg }}
          onPointerDown={handlePointerDown}
          onPointerUp={handlePointerUp}
        >
          {/* Wallpaper photo for horizon preset */}
          {state.config.wallpaperId === 'horizon' && !wallpaperFailed && (
            <img
              src={WALLPAPER_HORIZON}
              alt="Keel maritime twilight wallpaper"
              referrerPolicy="no-referrer"
              onError={() => setWallpaperFailed(true)}
              className="absolute inset-0 w-full h-full object-cover pointer-events-none"
            />
          )}
          {/* Contrast scrim for crisp icon/clock legibility */}
          <div
            className="absolute inset-0 bg-gradient-to-b from-black/50 via-black/18 to-black/72 pointer-events-none"
            aria-hidden="true"
          />

          {/* Status bar */}
          <div className="relative z-20 flex items-center justify-between px-5 pt-2.5 pb-1 text-[10.5px] font-medium text-white/90 tabular-nums">
            <span>{timeStr}</span>
            <div className="w-16 h-4 rounded-full bg-black/75 mx-auto" aria-hidden="true" />
            <span className="flex items-center gap-1.5 text-[10px]">
              <span>5G</span>
              <span>84%</span>
            </span>
          </div>

          {/* Safe mode amber banner */}
          {state.crash.safeMode && (
            <button
              type="button"
              onClick={onExitSafeMode}
              className="relative z-30 mx-3 mt-0.5 px-3 py-1.5 rounded-xl bg-[#FFB84D] text-[#0E1330] text-left text-[10.5px] font-semibold leading-snug hover:bg-[#FFC46B] transition-colors"
            >
              Safe mode: Keel crashed repeatedly, so defaults are loaded. Tap to recover.
            </button>
          )}

          {/* Lawnchair Home Workspace */}
          <HomeWorkspace
            page={page}
            onChangePage={setPage}
            timeStr={timeStr}
            dateStr={dateStr}
            osVersion={profile.osVersion}
            shizukuReady={shizukuReady}
            appliedFixCount={state.appliedFixIds.length}
            isDefaultHome={state.isDefaultHome}
            showAtAGlance={showAtAGlance}
            showLabels={state.config.showLabels}
            showDockBg={showDockBg}
            showBadges={showBadges}
            badgesEnabledByFix={state.appliedFixIds.includes('notification_badges_enable')}
            gridCols={gridCols}
            iconShape={iconShape}
            iconSize={iconSize}
            searchBarPlacement={searchBarPlacement}
            themeMode={themeMode}
            doubleTapLock={state.config.doubleTapLock}
            widgets={widgets}
            pinnedNote={pinnedNote}
            onNoteChange={(note) => patchConfig({ pinnedNote: note })}
            folders={activeFolders}
            page0Apps={page0Apps}
            page1Apps={page1Apps}
            appsByPkg={appsByPkg}
            activeDock={activeDock}
            customLabels={customLabels}
            onOpenHomeMenu={() => setHomeMenuOpen((v) => !v)}
            onOpenFolder={(id) => setOpenFolderId(id)}
            onLaunch={handleLaunch}
            onOpenAppMenu={(pkg) => setSelectedAppMenu(pkg)}
            onOpenDrawer={() => setDrawerOpen(true)}
            onShade={handleShade}
            onLock={handleLock}
            onCycleWallpaper={() => {
              onCycleWallpaper();
              showToast('Wallpaper updated');
            }}
            onOpenSettings={() => setSettingsOpen(true)}
            onOpenTroubleshoot={handleOpenTroubleshoot}
          />

          {/* Navigation bar indicator — reflects HyperOS Shizuku workaround */}
          <div className="relative z-20 h-5 flex items-center justify-center gap-8 pb-1">
            {profile.needsNavWorkaround && !hasNavBridge ? (
              <div className="flex items-center gap-10 text-white/55 text-[10px]" aria-label="3-button fallback navigation">
                <span className="w-2.5 h-2.5 border border-white/60 rounded-[2px]" />
                <span className="w-2.5 h-2.5 border border-white/60 rounded-full" />
                <span className="w-0 h-0 border-y-[4px] border-y-transparent border-r-[6px] border-r-white/60" />
              </div>
            ) : (
              <button
                type="button"
                aria-label="Home gesture bar"
                onClick={() => {
                  setDrawerOpen(false);
                  setShadeOpen(false);
                  setHomeMenuOpen(false);
                  setSettingsOpen(false);
                  setWidgetsOpen(false);
                  setOpenFolderId(null);
                  setSelectedAppMenu(null);
                  setPage(0);
                }}
                className={`h-1 rounded-full bg-white/80 hover:bg-white transition-all ${hasNavBridge ? 'w-16 opacity-35' : 'w-28'}`}
              />
            )}
          </div>

          {/* Home menu popover */}
          {homeMenuOpen && (
            <div className="absolute right-4 top-16 z-40 w-52 rounded-2xl bg-[#111728]/95 backdrop-blur-md border border-slate-700/70 shadow-2xl p-1.5 text-left">
              <button
                type="button"
                onClick={() => {
                  setHomeMenuOpen(false);
                  setSettingsOpen(true);
                }}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <SlidersHorizontal className="w-3.5 h-3.5 text-[#FFB84D]" />
                Home settings
              </button>
              <button
                type="button"
                onClick={() => {
                  setHomeMenuOpen(false);
                  setWidgetsOpen(true);
                }}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <LayoutGrid className="w-3.5 h-3.5 text-slate-300" />
                Widgets
              </button>
              <button
                type="button"
                onClick={handleOpenTroubleshoot}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <ShieldCheck className="w-3.5 h-3.5 text-emerald-400" />
                Troubleshoot OEM
              </button>
              <button
                type="button"
                onClick={() => {
                  setHomeMenuOpen(false);
                  onOpenHealth();
                }}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <Wrench className="w-3.5 h-3.5 text-slate-300" />
                Keel health &amp; help
              </button>
              <button
                type="button"
                onClick={() => {
                  onCycleWallpaper();
                  setHomeMenuOpen(false);
                  showToast('Wallpaper updated');
                }}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <ImageIcon className="w-3.5 h-3.5 text-slate-300" />
                Change wallpaper
              </button>
              <button
                type="button"
                onClick={handleLock}
                className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
              >
                <Lock className="w-3.5 h-3.5 text-slate-300" />
                Lock screen
              </button>
            </div>
          )}

          {/* Lawnchair App Drawer */}
          {drawerOpen && (
            <KeelAppDrawer
              apps={visibleApps}
              recentPkgs={recentPkgs}
              dockPkgs={state.config.dock}
              customLabels={customLabels}
              query={query}
              onQueryChange={setQuery}
              showLabels={state.config.showLabels}
              showSuggestions={showSuggestions}
              gridCols={gridCols}
              iconShape={iconShape}
              iconSize={iconSize}
              themeMode={themeMode}
              searchInputRef={searchInputRef}
              onLaunch={handleLaunch}
              onOpenMenu={(pkg) => setSelectedAppMenu(pkg)}
              onQuickAction={handleQuickSearchAction}
              onCopyCalc={copyCalcResult}
              onClose={() => setDrawerOpen(false)}
            />
          )}

          {/* Folder Modal */}
          {openFolder && (
            <FolderModal
              folder={openFolder}
              appsByPkg={appsByPkg}
              installedApps={installedApps}
              customLabels={customLabels}
              iconShape={iconShape}
              iconSize={iconSize}
              onClose={() => setOpenFolderId(null)}
              onLaunch={handleLaunch}
              onRename={(name) => {
                patchConfig({
                  folders: renameFolderById(activeFolders, openFolder.id, name),
                });
                showToast(`Renamed to ${name.trim() || 'Folder'}`);
              }}
              onRemoveApp={(pkg) => {
                const updated = removeAppFromFolder(activeFolders, openFolder.id, pkg);
                patchConfig({ folders: updated });
                if (!updated.some((f) => f.id === openFolder.id)) setOpenFolderId(null);
              }}
              onAddApp={(pkg) => {
                patchConfig({
                  folders: addAppToFolder(activeFolders, openFolder.id, pkg),
                });
              }}
              onDeleteFolder={() => {
                patchConfig({
                  folders: activeFolders.filter((f) => f.id !== openFolder.id),
                });
                setOpenFolderId(null);
                showToast('Folder removed');
              }}
            />
          )}

          {/* Home Settings Sheet */}
          {settingsOpen && (
            <HomeSettingsSheet
              config={state.config}
              onUpdate={patchConfig}
              onResetLayout={handleReset}
              onClose={() => setSettingsOpen(false)}
            />
          )}

          {/* Widget Picker Sheet */}
          {widgetsOpen && (
            <WidgetPickerSheet
              widgets={widgets}
              onToggleWidget={handleToggleWidget}
              onClose={() => setWidgetsOpen(false)}
            />
          )}

          {/* App Context Action Sheet */}
          {activeMenuApp && (
            <div className="absolute inset-0 z-40 bg-black/55 flex items-end p-3">
              <div className="w-full rounded-2xl bg-[#111728] border border-slate-700/80 p-3 shadow-2xl">
                <div className="flex items-center gap-3 pb-2.5 mb-2 border-b border-slate-800">
                  <AppIcon app={activeMenuApp} size="sm" shape={iconShape} iconSize={iconSize} />
                  <div className="min-w-0 flex-1">
                    <div className="text-[13px] font-semibold text-white truncate">
                      {getAppDisplayLabel(activeMenuApp, customLabels)}
                    </div>
                    <div className="text-[10px] font-mono text-slate-400 truncate">
                      {activeMenuApp.pkg}
                    </div>
                  </div>
                  <button
                    type="button"
                    aria-label="Close app menu"
                    onClick={() => setSelectedAppMenu(null)}
                    className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-white/10"
                  >
                    <X className="w-4 h-4" />
                  </button>
                </div>

                {renameDraft !== null ? (
                  <form
                    className="flex items-center gap-1.5 py-1"
                    onSubmit={(e) => {
                      e.preventDefault();
                      const nextLabels = { ...customLabels };
                      const trimmed = renameDraft.trim().slice(0, 18);
                      if (trimmed && trimmed !== activeMenuApp.label) {
                        nextLabels[activeMenuApp.pkg] = trimmed;
                      } else {
                        delete nextLabels[activeMenuApp.pkg];
                      }
                      patchConfig({ customLabels: nextLabels });
                      setSelectedAppMenu(null);
                      showToast(`Label saved`);
                    }}
                  >
                    <input
                      type="text"
                      value={renameDraft}
                      onChange={(e) => setRenameDraft(e.target.value)}
                      autoFocus
                      maxLength={18}
                      aria-label="Custom app label"
                      className="flex-1 min-w-0 px-2.5 py-1.5 rounded-lg bg-white/10 border border-[#FFB84D]/70 text-[12px] text-white focus:outline-none"
                    />
                    <button
                      type="submit"
                      className="px-2.5 py-1.5 rounded-lg bg-[#FFB84D] text-[#0E1330] text-[11px] font-semibold flex items-center gap-1"
                    >
                      <Check className="w-3.5 h-3.5" />
                      Save
                    </button>
                  </form>
                ) : folderPickOpen ? (
                  <div className="space-y-1">
                    <div className="flex items-center justify-between text-[11px] text-slate-400 px-1 pb-1">
                      <span>Choose folder</span>
                      <button
                        type="button"
                        onClick={() => setFolderPickOpen(false)}
                        className="text-[#FFB84D] hover:underline"
                      >
                        Back
                      </button>
                    </div>
                    {activeFolders.map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => {
                          patchConfig({
                            folders: addAppToFolder(activeFolders, f.id, activeMenuApp.pkg),
                          });
                          setSelectedAppMenu(null);
                          showToast(`Added to ${f.name}`);
                        }}
                        className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center justify-between"
                      >
                        <span>{f.name}</span>
                        <span className="text-[10px] text-slate-400">{f.pkgs.length} apps</span>
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={() => {
                        const created = createFolderWithApp(activeFolders, 'New folder', activeMenuApp.pkg);
                        patchConfig({ folders: created });
                        setSelectedAppMenu(null);
                        showToast('Created new folder');
                      }}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-[#FFB84D] hover:bg-white/10 flex items-center gap-2"
                    >
                      <FolderPlus className="w-3.5 h-3.5" />
                      New folder
                    </button>
                  </div>
                ) : (
                  <div className="space-y-0.5">
                    <button
                      type="button"
                      onClick={() => {
                        const wasPinned = state.config.dock.includes(activeMenuApp.pkg);
                        onTogglePin(activeMenuApp.pkg);
                        setSelectedAppMenu(null);
                        showToast(
                          wasPinned
                            ? `Unpinned ${activeMenuApp.label}`
                            : `Pinned ${activeMenuApp.label} to dock`,
                        );
                      }}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
                    >
                      {state.config.dock.includes(activeMenuApp.pkg) ? (
                        <>
                          <PinOff className="w-3.5 h-3.5 text-[#FFB84D]" />
                          Remove from dock
                        </>
                      ) : (
                        <>
                          <Pin className="w-3.5 h-3.5 text-[#FFB84D]" />
                          Pin to dock
                        </>
                      )}
                    </button>
                    <button
                      type="button"
                      onClick={() => setFolderPickOpen(true)}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
                    >
                      <FolderPlus className="w-3.5 h-3.5 text-slate-300" />
                      Add to folder
                    </button>
                    <button
                      type="button"
                      onClick={() => setRenameDraft(getAppDisplayLabel(activeMenuApp, customLabels))}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
                    >
                      <Pencil className="w-3.5 h-3.5 text-slate-300" />
                      Rename shortcut
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        onHideApp(activeMenuApp.pkg);
                        setSelectedAppMenu(null);
                        showToast(`Hid ${activeMenuApp.label} from drawer`);
                      }}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
                    >
                      <EyeOff className="w-3.5 h-3.5 text-slate-300" />
                      Hide app
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedAppMenu(null);
                        showToast(`Info: ${activeMenuApp.pkg}`);
                      }}
                      className="w-full px-3 py-2 rounded-xl text-[12px] text-slate-100 hover:bg-white/10 flex items-center gap-2.5"
                    >
                      <Info className="w-3.5 h-3.5 text-slate-300" />
                      App info
                    </button>
                    {!activeMenuApp.system && (
                      <button
                        type="button"
                        onClick={() => {
                          onUninstallApp(activeMenuApp.pkg);
                          setSelectedAppMenu(null);
                          showToast(`Uninstalled ${activeMenuApp.label} (dock & folders healed)`);
                        }}
                        className="w-full px-3 py-2 rounded-xl text-[12px] text-red-400 hover:bg-red-500/10 flex items-center gap-2.5"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                        Uninstall (test self-heal)
                      </button>
                    )}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* Notification shade preview */}
          {shadeOpen && (
            <div className="absolute inset-0 z-40 bg-[#0B0F1A]/92 backdrop-blur-xl flex flex-col p-5">
              <div className="flex items-center justify-between text-white mb-5">
                <span className="text-[13px] font-semibold">Notifications</span>
                <button
                  type="button"
                  onClick={() => setShadeOpen(false)}
                  className="text-[11px] text-[#FFB84D] font-medium hover:underline"
                >
                  Collapse
                </button>
              </div>
              <div className="rounded-2xl bg-white/8 border border-white/10 p-3.5 text-[12px] text-slate-200 space-y-1">
                <div className="font-semibold text-white">Keel Shield</div>
                <p className="text-slate-300 leading-relaxed">
                  {shizukuReady
                    ? 'Expanded via cmd statusbar expand-notifications (zero accessibility overhead).'
                    : 'Using fallback preview. Connect Shizuku for instant one-handed shade expansion.'}
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShadeOpen(false)}
                className="mt-auto mx-auto w-20 h-1 rounded-full bg-white/40 hover:bg-white/70"
                aria-label="Close notification shade"
              />
            </div>
          )}

          {/* Screen sleep overlay for biometric-safe keyevent 223 */}
          {screenAsleep && (
            <button
              type="button"
              onClick={() => setScreenAsleep(false)}
              className="absolute inset-0 z-50 bg-black flex flex-col items-center justify-center gap-2 text-white/70"
            >
              <Lock className="w-6 h-6 text-[#FFB84D]" />
              <span className="text-[12px] font-medium">Screen locked (keyevent 223)</span>
              <span className="text-[11px] text-white/45">Tap to wake · biometrics intact</span>
            </button>
          )}

          {/* In-phone feedback toast */}
          {toast && (
            <div className="absolute bottom-20 left-1/2 -translate-x-1/2 z-50 max-w-[90%] px-3 py-1.5 rounded-full bg-[#0B0F1A]/90 border border-slate-600/60 text-[11px] text-white text-center truncate shadow-lg pointer-events-none">
              {toast}
            </div>
          )}
        </div>
      </div>

      {/* Quiet caption below device */}
      <div className="mt-3 text-[12px] text-slate-400 text-center tabular-nums">
        {profile.manufacturer} {profile.model} · Android {profile.androidRelease} · {activeDock.length}/{MAX_DOCK} pinned · {gridPreset}
      </div>
    </div>
  );
};
