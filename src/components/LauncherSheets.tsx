import React, { useState } from 'react';
import {
  Check,
  LayoutGrid,
  Plus,
  RotateCcw,
  SlidersHorizontal,
  StickyNote,
  Trash2,
  X,
} from 'lucide-react';
import {
  AppItem,
  GridPreset,
  HomeWidgetId,
  IconShape,
  IconSize,
  KeelConfigData,
  LauncherFolder,
  LauncherThemeMode,
  SearchBarPlacement,
} from '../core/keelTypes';
import { getAppDisplayLabel } from '../core/keelLauncherFeatures';
import { AppIcon } from './AppIcon';

interface FolderModalProps {
  folder: LauncherFolder;
  appsByPkg: Map<string, AppItem>;
  installedApps: AppItem[];
  customLabels?: Record<string, string>;
  iconShape: IconShape;
  iconSize: IconSize;
  onClose: () => void;
  onLaunch: (app: AppItem) => void;
  onRename: (name: string) => void;
  onRemoveApp: (pkg: string) => void;
  onAddApp: (pkg: string) => void;
  onDeleteFolder: () => void;
}

export const FolderModal: React.FC<FolderModalProps> = ({
  folder,
  appsByPkg,
  installedApps,
  customLabels,
  iconShape,
  iconSize,
  onClose,
  onLaunch,
  onRename,
  onRemoveApp,
  onAddApp,
  onDeleteFolder,
}) => {
  const [name, setName] = useState(folder.name);
  const [editing, setEditing] = useState(false);
  const [adding, setAdding] = useState(false);

  const folderApps = folder.pkgs
    .map((pkg) => appsByPkg.get(pkg))
    .filter((a): a is AppItem => Boolean(a));
  const candidates = installedApps.filter((a) => !folder.pkgs.includes(a.pkg));

  return (
    <div
      className="absolute inset-0 z-40 bg-black/60 backdrop-blur-md flex items-center justify-center p-4"
      onClick={onClose}
      role="dialog"
      aria-label={`${folder.name} folder`}
    >
      <div
        className="w-full max-w-[266px] rounded-[26px] bg-[#111728]/92 backdrop-blur-xl border border-white/15 p-4 shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between gap-2 mb-3">
          {editing ? (
            <form
              className="flex-1 flex items-center gap-1"
              onSubmit={(e) => {
                e.preventDefault();
                onRename(name);
                setEditing(false);
              }}
            >
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                autoFocus
                maxLength={20}
                className="flex-1 min-w-0 px-2 py-1 rounded-lg bg-white/10 border border-[#FFB84D]/70 text-[13px] text-white focus:outline-none"
              />
              <button
                type="submit"
                aria-label="Save folder name"
                className="p-1 rounded-lg bg-[#FFB84D] text-[#0E1330]"
              >
                <Check className="w-3.5 h-3.5" />
              </button>
            </form>
          ) : (
            <button
              type="button"
              onClick={() => setEditing(true)}
              className="text-[15px] font-semibold text-white hover:text-[#FFB84D] transition-colors truncate"
              title="Tap to rename folder"
            >
              {folder.name}
            </button>
          )}
          <button
            type="button"
            aria-label="Close folder"
            onClick={onClose}
            className="p-1 rounded-lg text-slate-400 hover:text-white hover:bg-white/10"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {adding ? (
          <div className="space-y-1.5 max-h-[210px] overflow-y-auto keel-scroll pr-0.5">
            <div className="flex items-center justify-between text-[11px] text-slate-400 mb-1">
              <span>Add app to folder</span>
              <button
                type="button"
                onClick={() => setAdding(false)}
                className="text-[#FFB84D] hover:underline"
              >
                Back
              </button>
            </div>
            {candidates.length === 0 ? (
              <div className="py-4 text-center text-[11px] text-slate-400">
                All apps are already in this folder.
              </div>
            ) : (
              candidates.map((app) => (
                <button
                  key={app.pkg}
                  type="button"
                  onClick={() => {
                    onAddApp(app.pkg);
                    setAdding(false);
                  }}
                  className="w-full px-2 py-1.5 rounded-xl hover:bg-white/10 flex items-center gap-2.5 text-left"
                >
                  <AppIcon app={app} size="sm" shape={iconShape} iconSize="compact" />
                  <span className="text-[12px] text-slate-100 truncate">
                    {getAppDisplayLabel(app, customLabels)}
                  </span>
                </button>
              ))
            )}
          </div>
        ) : (
          <>
            <div className="grid grid-cols-3 gap-x-2 gap-y-3">
              {folderApps.map((app) => (
                <div key={app.pkg} className="relative group flex flex-col items-center">
                  <button
                    type="button"
                    onClick={() => onLaunch(app)}
                    className="w-full flex flex-col items-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors"
                  >
                    <AppIcon app={app} size="md" shape={iconShape} iconSize={iconSize} />
                    <span className="text-[10px] text-slate-100 leading-tight truncate w-full text-center">
                      {getAppDisplayLabel(app, customLabels)}
                    </span>
                  </button>
                  <button
                    type="button"
                    aria-label={`Remove ${app.label} from folder`}
                    onClick={() => onRemoveApp(app.pkg)}
                    className="absolute -top-0.5 right-0 w-4 h-4 rounded-full bg-black/75 text-white/80 hover:bg-red-500 hover:text-white flex items-center justify-center opacity-0 group-hover:opacity-100 focus:opacity-100 transition-opacity"
                  >
                    <X className="w-2.5 h-2.5" />
                  </button>
                </div>
              ))}
              <button
                type="button"
                onClick={() => setAdding(true)}
                className="flex flex-col items-center justify-center gap-1 p-1 rounded-xl hover:bg-white/10 transition-colors text-slate-300"
              >
                <div className="w-[42px] h-[42px] rounded-xl border border-dashed border-slate-500/70 flex items-center justify-center">
                  <Plus className="w-4 h-4" />
                </div>
                <span className="text-[10px] text-slate-400">Add</span>
              </button>
            </div>
            <div className="mt-3 pt-2.5 border-t border-white/10 flex items-center justify-between text-[11px]">
              <button
                type="button"
                onClick={() => setEditing(true)}
                className="text-slate-300 hover:text-[#FFB84D]"
              >
                Rename
              </button>
              <button
                type="button"
                onClick={onDeleteFolder}
                className="text-red-400 hover:text-red-300 flex items-center gap-1"
              >
                <Trash2 className="w-3 h-3" />
                Remove folder
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
};

interface HomeSettingsSheetProps {
  config: KeelConfigData;
  onUpdate: (patch: Partial<KeelConfigData>) => void;
  onResetLayout: () => void;
  onClose: () => void;
}

const SHAPES: Array<{ id: IconShape; label: string }> = [
  { id: 'squircle', label: 'Squircle' },
  { id: 'circle', label: 'Circle' },
  { id: 'rounded', label: 'Rounded' },
  { id: 'teardrop', label: 'Teardrop' },
];

const GRIDS: Array<{ id: GridPreset; label: string }> = [
  { id: '4x5', label: '4×5' },
  { id: '5x5', label: '5×5' },
  { id: '5x6', label: '5×6' },
];

const ICON_SIZES: Array<{ id: IconSize; label: string }> = [
  { id: 'compact', label: 'Small' },
  { id: 'default', label: 'Default' },
  { id: 'large', label: 'Large' },
];

const QSB_POS: Array<{ id: SearchBarPlacement; label: string }> = [
  { id: 'below_dock', label: 'Below' },
  { id: 'above_dock', label: 'Above' },
  { id: 'hidden', label: 'Hidden' },
];

const THEMES: Array<{ id: LauncherThemeMode; label: string }> = [
  { id: 'adaptive', label: 'Adaptive' },
  { id: 'amoled', label: 'AMOLED' },
  { id: 'frosted', label: 'Frosted' },
];

export const HomeSettingsSheet: React.FC<HomeSettingsSheetProps> = ({
  config,
  onUpdate,
  onResetLayout,
  onClose,
}) => {
  const iconShape = config.iconShape ?? 'squircle';
  const gridPreset = config.gridPreset ?? '4x5';
  const iconSize = config.iconSize ?? 'default';
  const searchPlacement = config.searchBarPlacement ?? 'below_dock';
  const themeMode = config.themeMode ?? 'adaptive';

  return (
    <div
      className="absolute inset-0 z-40 bg-[#0B0F1A]/95 backdrop-blur-xl flex flex-col px-4 pt-9 pb-4"
      role="dialog"
      aria-label="Home settings"
    >
      <div className="flex items-center justify-between mb-3 pb-2.5 border-b border-slate-800">
        <div className="flex items-center gap-2">
          <SlidersHorizontal className="w-4 h-4 text-[#FFB84D]" />
          <span className="text-[14px] font-semibold text-white">Home settings</span>
        </div>
        <button
          type="button"
          onClick={onClose}
          className="px-2 py-1 rounded-lg text-[11px] font-medium text-[#FFB84D] hover:bg-white/10"
        >
          Done
        </button>
      </div>

      <div className="flex-1 overflow-y-auto keel-scroll space-y-3.5 pr-0.5 text-[11px]">
        <div>
          <div className="text-slate-400 mb-1.5 font-medium">Icon shape</div>
          <div className="grid grid-cols-4 gap-1">
            {SHAPES.map((s) => (
              <button
                key={s.id}
                type="button"
                onClick={() => onUpdate({ iconShape: s.id })}
                className={`py-1.5 rounded-lg font-medium transition-colors ${
                  iconShape === s.id
                    ? 'bg-[#FFB84D] text-[#0E1330]'
                    : 'bg-white/5 text-slate-300 hover:bg-white/10'
                }`}
              >
                {s.label}
              </button>
            ))}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2.5">
          <div>
            <div className="text-slate-400 mb-1.5 font-medium">Grid density</div>
            <div className="grid grid-cols-3 gap-1">
              {GRIDS.map((g) => (
                <button
                  key={g.id}
                  type="button"
                  onClick={() => onUpdate({ gridPreset: g.id })}
                  className={`py-1.5 rounded-lg font-medium transition-colors tabular-nums ${
                    gridPreset === g.id
                      ? 'bg-[#FFB84D] text-[#0E1330]'
                      : 'bg-white/5 text-slate-300 hover:bg-white/10'
                  }`}
                >
                  {g.label}
                </button>
              ))}
            </div>
          </div>

          <div>
            <div className="text-slate-400 mb-1.5 font-medium">Icon size</div>
            <div className="grid grid-cols-3 gap-1">
              {ICON_SIZES.map((s) => (
                <button
                  key={s.id}
                  type="button"
                  onClick={() => onUpdate({ iconSize: s.id })}
                  className={`py-1.5 rounded-lg font-medium transition-colors ${
                    iconSize === s.id
                      ? 'bg-[#FFB84D] text-[#0E1330]'
                      : 'bg-white/5 text-slate-300 hover:bg-white/10'
                  }`}
                >
                  {s.label}
                </button>
              ))}
            </div>
          </div>
        </div>

        <div>
          <div className="text-slate-400 mb-1.5 font-medium">Search bar (QSB)</div>
          <div className="grid grid-cols-3 gap-1">
            {QSB_POS.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => onUpdate({ searchBarPlacement: p.id })}
                className={`py-1.5 rounded-lg font-medium transition-colors ${
                  searchPlacement === p.id
                    ? 'bg-[#FFB84D] text-[#0E1330]'
                    : 'bg-white/5 text-slate-300 hover:bg-white/10'
                }`}
              >
                {p.label}
              </button>
            ))}
          </div>
        </div>

        <div>
          <div className="text-slate-400 mb-1.5 font-medium">Drawer &amp; panel theme</div>
          <div className="grid grid-cols-3 gap-1">
            {THEMES.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => onUpdate({ themeMode: t.id })}
                className={`py-1.5 rounded-lg font-medium transition-colors ${
                  themeMode === t.id
                    ? 'bg-[#FFB84D] text-[#0E1330]'
                    : 'bg-white/5 text-slate-300 hover:bg-white/10'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>

        <div>
          <div className="text-slate-400 mb-1.5 font-medium">Swipe down on home</div>
          <div className="grid grid-cols-3 gap-1">
            {(['notifications', 'search', 'none'] as const).map((act) => (
              <button
                key={act}
                type="button"
                onClick={() => onUpdate({ swipeDownAction: act })}
                className={`py-1.5 rounded-lg font-medium capitalize transition-colors ${
                  config.swipeDownAction === act
                    ? 'bg-[#FFB84D] text-[#0E1330]'
                    : 'bg-white/5 text-slate-300 hover:bg-white/10'
                }`}
              >
                {act}
              </button>
            ))}
          </div>
        </div>

        <div className="pt-2 border-t border-slate-800 space-y-2">
          {(
            [
              ['showAtAGlance', 'At a Glance header'],
              ['showSuggestions', 'Suggested apps in drawer'],
              ['showDockBg', 'Dock glass backdrop'],
              ['showBadges', 'Unread notification badges'],
              ['showLabels', 'Drawer & home labels'],
              ['doubleTapLock', 'Double-tap home to lock'],
            ] as const
          ).map(([key, label]) => {
            const checked = key === 'showLabels' || key === 'doubleTapLock' ? config[key] : (config[key] ?? true);
            return (
              <label key={key} className="flex items-center justify-between gap-2 cursor-pointer py-0.5">
                <span className="text-slate-200">{label}</span>
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={() => onUpdate({ [key]: !checked })}
                  className="accent-[#FFB84D] w-3.5 h-3.5 rounded"
                />
              </label>
            );
          })}
        </div>

        <button
          type="button"
          onClick={onResetLayout}
          className="w-full py-2 rounded-xl border border-slate-700 text-slate-300 hover:bg-white/5 flex items-center justify-center gap-1.5 font-medium"
        >
          <RotateCcw className="w-3.5 h-3.5" />
          Reset default Lawnchair layout
        </button>
      </div>
    </div>
  );
};

interface WidgetPickerSheetProps {
  widgets: HomeWidgetId[];
  onToggleWidget: (id: HomeWidgetId) => void;
  onClose: () => void;
}

const WIDGET_ITEMS: Array<{
  id: HomeWidgetId;
  title: string;
  desc: string;
  icon: React.ComponentType<{ className?: string }>;
}> = [
  {
    id: 'status',
    title: 'Keel Shizuku status',
    desc: 'Live binder state, applied fixes, and one-tap Troubleshoot.',
    icon: LayoutGrid,
  },
  {
    id: 'controls',
    title: 'Quick controls bar',
    desc: 'Shade, biometric-safe Lock, Wallpaper, and Home settings.',
    icon: SlidersHorizontal,
  },
  {
    id: 'note',
    title: 'Sticky note',
    desc: 'Editable personal note saved offline on device.',
    icon: StickyNote,
  },
];

export const WidgetPickerSheet: React.FC<WidgetPickerSheetProps> = ({
  widgets,
  onToggleWidget,
  onClose,
}) => (
  <div
    className="absolute inset-0 z-40 bg-[#0B0F1A]/95 backdrop-blur-xl flex flex-col px-4 pt-9 pb-4"
    role="dialog"
    aria-label="Widget picker"
  >
    <div className="flex items-center justify-between mb-3 pb-2.5 border-b border-slate-800">
      <span className="text-[14px] font-semibold text-white">Home widgets</span>
      <button
        type="button"
        onClick={onClose}
        className="px-2 py-1 rounded-lg text-[11px] font-medium text-[#FFB84D] hover:bg-white/10"
      >
        Done
      </button>
    </div>

    <div className="space-y-2.5 flex-1 overflow-y-auto keel-scroll">
      {WIDGET_ITEMS.map((item) => {
        const Icon = item.icon;
        const active = widgets.includes(item.id);
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => onToggleWidget(item.id)}
            className={`w-full rounded-2xl p-3 text-left border transition-colors flex items-start gap-3 ${
              active
                ? 'bg-[#FFB84D]/12 border-[#FFB84D]/60'
                : 'bg-white/5 border-white/10 hover:bg-white/10'
            }`}
          >
            <div
              className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${
                active ? 'bg-[#FFB84D] text-[#0E1330]' : 'bg-white/10 text-slate-300'
              }`}
            >
              <Icon className="w-4 h-4" />
            </div>
            <div className="flex-1 min-w-0">
              <div className="text-[12px] font-semibold text-white flex items-center justify-between gap-2">
                <span>{item.title}</span>
                <span className={`text-[10px] ${active ? 'text-[#FFB84D]' : 'text-slate-400'}`}>
                  {active ? 'Added' : 'Tap to add'}
                </span>
              </div>
              <p className="mt-0.5 text-[11px] text-slate-400 leading-snug">{item.desc}</p>
            </div>
          </button>
        );
      })}
    </div>
  </div>
);
