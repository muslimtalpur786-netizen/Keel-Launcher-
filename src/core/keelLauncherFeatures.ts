import {
  AppItem,
  DrawerTab,
  GridPreset,
  IconShape,
  IconSize,
  LauncherFolder,
} from './keelTypes';
import { getDrawerGroup } from './keelApps';

export interface QuickSearchAction {
  id: string;
  label: string;
  hint: string;
  action: 'troubleshoot' | 'health' | 'shade' | 'lock' | 'wallpaper' | 'settings' | 'widgets';
}

const QUICK_ACTIONS: Array<QuickSearchAction & { keywords: string[] }> = [
  {
    id: 'qa_troubleshoot',
    label: 'Troubleshoot OEM restrictions',
    hint: 'Shizuku fix cards',
    action: 'troubleshoot',
    keywords: ['troubleshoot', 'shizuku', 'fix', 'hyperos', 'gesture', 'badge', 'animation'],
  },
  {
    id: 'qa_settings',
    label: 'Home settings',
    hint: 'Icon shape, grid, QSB',
    action: 'settings',
    keywords: ['home', 'settings', 'icon', 'shape', 'grid', 'lawnchair', 'customize', 'theme'],
  },
  {
    id: 'qa_widgets',
    label: 'Add widgets',
    hint: 'Status, controls, sticky note',
    action: 'widgets',
    keywords: ['widget', 'widgets', 'note', 'status', 'glance'],
  },
  {
    id: 'qa_shade',
    label: 'Pull notification shade',
    hint: 'statusbar expand',
    action: 'shade',
    keywords: ['shade', 'notification', 'notifications', 'panel'],
  },
  {
    id: 'qa_lock',
    label: 'Lock screen',
    hint: 'keyevent 223 · biometric-safe',
    action: 'lock',
    keywords: ['lock', 'sleep', 'screen'],
  },
  {
    id: 'qa_wallpaper',
    label: 'Cycle wallpaper',
    hint: 'Switch backdrop theme',
    action: 'wallpaper',
    keywords: ['wallpaper', 'background', 'theme'],
  },
  {
    id: 'qa_health',
    label: 'Keel health & help',
    hint: 'Crash guard & diagnostics',
    action: 'health',
    keywords: ['health', 'help', 'safe', 'crash', 'diagnostic'],
  },
];

/**
 * Safe recursive-descent arithmetic evaluator (zero eval/Function).
 * Supports +, -, *, /, %, unary +/-, parentheses, and decimal numbers.
 */
export function evaluateQuickCalc(raw: string): string | null {
  const input = raw.trim().replace(/×/g, '*').replace(/÷/g, '/').replace(/\s+/g, '');
  if (!input || input.length > 48) return null;
  // Require at least one operator so plain numbers don't trigger calc cards
  if (!/[+\-*/%()]/.test(input)) return null;
  if (!/^[0-9.+\-*/%()]+$/.test(input)) return null;

  let pos = 0;

  const peek = () => input[pos];
  const consume = () => input[pos++];

  const parseNumber = (): number | null => {
    const start = pos;
    let seenDot = false;
    while (pos < input.length) {
      const ch = input[pos];
      if (ch >= '0' && ch <= '9') {
        pos += 1;
      } else if (ch === '.' && !seenDot) {
        seenDot = true;
        pos += 1;
      } else {
        break;
      }
    }
    if (pos === start || (pos === start + 1 && input[start] === '.')) return null;
    const num = Number(input.slice(start, pos));
    return Number.isFinite(num) ? num : null;
  };

  const parseFactor = (): number | null => {
    if (peek() === '+') {
      consume();
      return parseFactor();
    }
    if (peek() === '-') {
      consume();
      const val = parseFactor();
      return val === null ? null : -val;
    }
    if (peek() === '(') {
      consume();
      const val = parseExpr();
      if (val === null || peek() !== ')') return null;
      consume();
      return val;
    }
    return parseNumber();
  };

  const parseTerm = (): number | null => {
    let left = parseFactor();
    if (left === null) return null;
    while (peek() === '*' || peek() === '/' || peek() === '%') {
      const op = consume();
      const right = parseFactor();
      if (right === null) return null;
      if ((op === '/' || op === '%') && right === 0) return null;
      if (op === '*') left *= right;
      else if (op === '/') left /= right;
      else left %= right;
    }
    return left;
  };

  const parseExpr = (): number | null => {
    let left = parseTerm();
    if (left === null) return null;
    while (peek() === '+' || peek() === '-') {
      const op = consume();
      const right = parseTerm();
      if (right === null) return null;
      left = op === '+' ? left + right : left - right;
    }
    return left;
  };

  const result = parseExpr();
  if (result === null || pos !== input.length || !Number.isFinite(result)) return null;
  const rounded = Math.round(result * 1e6) / 1e6;
  return Number.isInteger(rounded) ? String(rounded) : rounded.toString();
}

export function getQuickSearchActions(query: string): QuickSearchAction[] {
  const q = query.trim().toLowerCase();
  if (!q) return [];
  return QUICK_ACTIONS.filter(
    (item) =>
      item.label.toLowerCase().includes(q) ||
      item.keywords.some((kw) => kw.includes(q) || q.includes(kw)),
  )
    .slice(0, 3)
    .map(({ id, label, hint, action }) => ({ id, label, hint, action }));
}

export function getAppDisplayLabel(app: AppItem, customLabels?: Record<string, string>): string {
  const custom = customLabels?.[app.pkg]?.trim();
  return custom ? custom : app.label;
}

export function filterAppsByDrawerTab(
  apps: AppItem[],
  tab: DrawerTab,
  query: string,
  customLabels?: Record<string, string>,
): AppItem[] {
  const q = query.trim().toLowerCase();
  return apps
    .filter((app) => (q || tab === 'All' ? true : getDrawerGroup(app) === tab))
    .filter((app) => {
      if (!q) return true;
      const display = getAppDisplayLabel(app, customLabels).toLowerCase();
      return (
        display.includes(q) ||
        app.label.toLowerCase().includes(q) ||
        app.pkg.toLowerCase().includes(q) ||
        app.category.toLowerCase().includes(q)
      );
    })
    .sort((a, b) =>
      getAppDisplayLabel(a, customLabels).localeCompare(getAppDisplayLabel(b, customLabels)),
    );
}

export function selfHealFolders(
  folders: LauncherFolder[],
  installedPkgs: Set<string>,
): LauncherFolder[] {
  return folders
    .map((folder) => {
      const seen = new Set<string>();
      const validPkgs = folder.pkgs.filter((pkg) => {
        if (!installedPkgs.has(pkg) || seen.has(pkg)) return false;
        seen.add(pkg);
        return true;
      });
      return { ...folder, pkgs: validPkgs };
    })
    .filter((folder) => folder.pkgs.length > 0);
}

export function selfHealHomePages(pkgs: string[], installedPkgs: Set<string>): string[] {
  const seen = new Set<string>();
  return pkgs.filter((pkg) => {
    if (!installedPkgs.has(pkg) || seen.has(pkg)) return false;
    seen.add(pkg);
    return true;
  });
}

export function addAppToFolder(
  folders: LauncherFolder[],
  folderId: string,
  pkg: string,
): LauncherFolder[] {
  return folders.map((f) => {
    if (f.id !== folderId) return f;
    if (f.pkgs.includes(pkg)) return f;
    return { ...f, pkgs: [...f.pkgs, pkg].slice(0, 12) };
  });
}

export function removeAppFromFolder(
  folders: LauncherFolder[],
  folderId: string,
  pkg: string,
): LauncherFolder[] {
  return folders
    .map((f) => (f.id === folderId ? { ...f, pkgs: f.pkgs.filter((p) => p !== pkg) } : f))
    .filter((f) => f.pkgs.length > 0);
}

export function createFolderWithApp(
  folders: LauncherFolder[],
  name: string,
  pkg: string,
  nowMs = Date.now(),
): LauncherFolder[] {
  const cleanName = name.trim().slice(0, 20) || 'Folder';
  const id = `folder_${nowMs.toString(36)}`;
  return [...folders, { id, name: cleanName, pkgs: [pkg] }];
}

export function renameFolderById(
  folders: LauncherFolder[],
  folderId: string,
  name: string,
): LauncherFolder[] {
  const cleanName = name.trim().slice(0, 20) || 'Folder';
  return folders.map((f) => (f.id === folderId ? { ...f, name: cleanName } : f));
}

export function getIconShapeRadius(shape: IconShape = 'squircle'): string {
  if (shape === 'circle') return '9999px';
  if (shape === 'rounded') return '22%';
  if (shape === 'teardrop') return '50% 50% 50% 14%';
  return '30%'; // squircle
}

export function getGridCols(preset: GridPreset = '4x5'): number {
  return preset === '4x5' ? 4 : 5;
}

export function getIconSizePx(size: IconSize = 'default', context: 'dock' | 'grid' | 'mini' = 'grid'): number {
  if (context === 'mini') return 14;
  if (context === 'dock') {
    if (size === 'compact') return 36;
    if (size === 'large') return 42;
    return 40;
  }
  if (size === 'compact') return 38;
  if (size === 'large') return 46;
  return 42;
}
