import React from 'react';
import { CheckCircle2, ShieldAlert, Terminal, X } from 'lucide-react';
import { ShizukuMode, ShizukuPermissionStatus } from '../core/keelTypes';

interface ShizukuPromptModalProps {
  open: boolean;
  status: ShizukuPermissionStatus;
  onClose: () => void;
  onChangeShizuku: (mode: ShizukuMode) => void;
}

export const ShizukuPromptModal: React.FC<ShizukuPromptModalProps> = ({
  open,
  status,
  onClose,
  onChangeShizuku,
}) => {
  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="shizuku-prompt-title"
    >
      <div className="w-full max-w-md rounded-2xl bg-[#111728] border border-slate-700/80 shadow-2xl p-6 space-y-5">
        <div className="flex items-start justify-between gap-3">
          <div className="flex items-start gap-3">
            <div className="w-10 h-10 rounded-xl bg-[#FFB84D]/15 flex items-center justify-center text-[#FFB84D] shrink-0">
              {status.ready ? (
                <CheckCircle2 className="w-5 h-5 text-emerald-400" />
              ) : (
                <ShieldAlert className="w-5 h-5" />
              )}
            </div>
            <div>
              <h2 id="shizuku-prompt-title" className="text-[17px] font-semibold text-white">
                {status.headline}
              </h2>
              <p className="mt-1 text-[13px] text-slate-400 leading-relaxed">
                {status.detail}
              </p>
            </div>
          </div>
          <button
            type="button"
            aria-label="Close Shizuku prompt"
            onClick={onClose}
            className="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-white/10 transition-colors shrink-0"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="text-[12px] text-slate-300 flex flex-wrap items-center gap-x-2 gap-y-1">
          <span>Installed: {status.installed ? 'Yes' : 'No'}</span>
          <span aria-hidden="true">·</span>
          <span>Binder: {status.binderAlive ? 'Active' : 'Offline'}</span>
          <span aria-hidden="true">·</span>
          <span>Permission: {status.permissionGranted ? 'Granted' : 'Missing'}</span>
        </div>

        {status.setupSteps.length > 0 && (
          <ol className="space-y-2 rounded-xl bg-[#0B0F1A] border border-slate-800 p-4 text-[12px] text-slate-300 list-decimal list-inside leading-relaxed">
            {status.setupSteps.map((step, i) => (
              <li key={i}>{step}</li>
            ))}
          </ol>
        )}

        <div className="flex flex-wrap items-center justify-end gap-2.5 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-2 rounded-xl border border-slate-700 text-[13px] text-slate-200 hover:bg-white/5 transition-colors whitespace-nowrap"
          >
            Later
          </button>

          {status.mode === 'not_installed' && (
            <button
              type="button"
              onClick={() => onChangeShizuku('stopped')}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors flex items-center gap-1.5 whitespace-nowrap"
            >
              <Terminal className="w-4 h-4" />
              Simulate install
            </button>
          )}

          {status.mode === 'stopped' && (
            <button
              type="button"
              onClick={() => onChangeShizuku('running_ungranted')}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors flex items-center gap-1.5 whitespace-nowrap"
            >
              <Terminal className="w-4 h-4" />
              Start Shizuku service
            </button>
          )}

          {status.mode === 'running_ungranted' && (
            <button
              type="button"
              onClick={() => {
                onChangeShizuku('wireless_adb');
                onClose();
              }}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap"
            >
              Allow permission
            </button>
          )}

          {status.ready && (
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors whitespace-nowrap"
            >
              Done
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
