import { AppItem, DrawerTab, HomeWidgetId, LauncherFolder } from './keelTypes';

export const DEFAULT_APPS: AppItem[] = [
  { id: 'dialer', label: 'Phone', pkg: 'com.google.android.dialer', category: 'Communication', color: '#16A34A', iconKey: 'phone', system: true },
  { id: 'messages', label: 'Messages', pkg: 'com.google.android.apps.messaging', category: 'Communication', color: '#2563EB', iconKey: 'message', system: true },
  { id: 'camera', label: 'Camera', pkg: 'com.android.camera', category: 'Media', color: '#475569', iconKey: 'camera', system: true },
  { id: 'chrome', label: 'Browser', pkg: 'com.android.chrome', category: 'Web', color: '#0284C7', iconKey: 'chrome' },
  { id: 'shizuku', label: 'Shizuku', pkg: 'moe.shizuku.privileged.api', category: 'System', color: '#FFB84D', iconKey: 'terminal' },
  { id: 'settings', label: 'Settings', pkg: 'com.android.settings', category: 'System', color: '#64748B', iconKey: 'settings', system: true },
  { id: 'security', label: 'Security', pkg: 'com.miui.securitycenter', category: 'System', color: '#0D9488', iconKey: 'shield', system: true },
  { id: 'music', label: 'Music', pkg: 'com.spotify.music', category: 'Media', color: '#15803D', iconKey: 'music' },
  { id: 'maps', label: 'Maps', pkg: 'com.google.android.apps.maps', category: 'Navigation', color: '#EA580C', iconKey: 'maps' },
  { id: 'gallery', label: 'Gallery', pkg: 'com.miui.gallery', category: 'Media', color: '#D97706', iconKey: 'photo', system: true },
  { id: 'files', label: 'Files', pkg: 'com.google.android.apps.nbu.files', category: 'Utilities', color: '#0891B2', iconKey: 'file' },
  { id: 'mail', label: 'Mail', pkg: 'com.google.android.gm', category: 'Communication', color: '#DC2626', iconKey: 'mail' },
  { id: 'clock', label: 'Clock', pkg: 'com.android.deskclock', category: 'Utilities', color: '#334155', iconKey: 'clock', system: true },
  { id: 'notes', label: 'Notes', pkg: 'com.miui.notes', category: 'Productivity', color: '#CA8A04', iconKey: 'note' },
  { id: 'calc', label: 'Calculator', pkg: 'com.google.android.calculator', category: 'Utilities', color: '#4F46E5', iconKey: 'calc', system: true },
  { id: 'store', label: 'Play Store', pkg: 'com.android.vending', category: 'Utilities', color: '#059669', iconKey: 'store', system: true },
];

export const DEFAULT_DOCK_PKGS = [
  'com.google.android.dialer',
  'com.google.android.apps.messaging',
  'com.android.chrome',
  'com.android.camera',
];

export const DEFAULT_FOLDERS: LauncherFolder[] = [
  {
    id: 'folder_system',
    name: 'Keel Tools',
    pkgs: [
      'moe.shizuku.privileged.api',
      'com.android.settings',
      'com.miui.securitycenter',
      'com.google.android.apps.nbu.files',
    ],
  },
  {
    id: 'folder_media',
    name: 'Media',
    pkgs: [
      'com.spotify.music',
      'com.miui.gallery',
      'com.android.camera',
    ],
  },
];

export const DEFAULT_PAGE0_PKGS = [
  'com.google.android.gm',
  'com.google.android.apps.maps',
  'com.android.vending',
  'com.miui.notes',
  'com.android.deskclock',
  'com.google.android.calculator',
];

export const DEFAULT_PAGE1_PKGS = [
  'com.spotify.music',
  'com.miui.gallery',
  'com.google.android.apps.nbu.files',
  'moe.shizuku.privileged.api',
  'com.android.settings',
  'com.miui.securitycenter',
];

export const DEFAULT_WIDGETS: HomeWidgetId[] = ['status'];

export function getDrawerGroup(app: AppItem): Exclude<DrawerTab, 'All'> {
  if (app.category === 'Communication') return 'Communication';
  if (app.category === 'Media') return 'Media';
  if (app.category === 'System') return 'System';
  return 'Tools';
}

