import React from 'react';
import {
  Calculator,
  Camera,
  Clock,
  Compass,
  FileText,
  FolderOpen,
  Globe,
  Image as ImageIcon,
  Mail,
  MessageSquare,
  Music,
  Phone,
  Settings,
  ShieldCheck,
  ShoppingBag,
  Terminal,
} from 'lucide-react';
import { AppItem, IconShape, IconSize } from '../core/keelTypes';
import { getIconShapeRadius, getIconSizePx } from '../core/keelLauncherFeatures';

interface AppIconProps {
  app: AppItem;
  size?: 'mini' | 'sm' | 'md' | 'lg';
  shape?: IconShape;
  iconSize?: IconSize;
}

const ICON_MAP: Record<AppItem['iconKey'], React.ComponentType<{ className?: string }>> = {
  phone: Phone,
  message: MessageSquare,
  camera: Camera,
  chrome: Globe,
  music: Music,
  settings: Settings,
  shield: ShieldCheck,
  terminal: Terminal,
  maps: Compass,
  clock: Clock,
  photo: ImageIcon,
  file: FolderOpen,
  mail: Mail,
  note: FileText,
  calc: Calculator,
  store: ShoppingBag,
};

export const AppIcon: React.FC<AppIconProps> = ({
  app,
  size = 'md',
  shape = 'squircle',
  iconSize = 'default',
}) => {
  const Icon = ICON_MAP[app.iconKey];
  const px =
    size === 'mini'
      ? 14
      : size === 'sm'
        ? getIconSizePx(iconSize, 'dock')
        : size === 'lg'
          ? 52
          : getIconSizePx(iconSize, 'grid');
  const iconClass = size === 'mini' ? 'w-2 h-2' : size === 'lg' ? 'w-6 h-6' : 'w-[46%] h-[46%]';
  const radius = getIconShapeRadius(shape);
  const isAmber = app.color.toUpperCase() === '#FFB84D';

  return (
    <div
      className="flex items-center justify-center shrink-0 transition-all duration-150"
      style={{
        width: `${px}px`,
        height: `${px}px`,
        borderRadius: radius,
        backgroundColor: app.color,
        color: isAmber ? '#0E1330' : '#FFFFFF',
        boxShadow:
          size === 'mini'
            ? 'none'
            : 'inset 0 1px 0 rgba(255,255,255,0.24), 0 4px 10px -4px rgba(0,0,0,0.45)',
      }}
      aria-hidden="true"
    >
      <Icon className={iconClass} />
    </div>
  );
};
