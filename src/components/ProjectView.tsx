import React, { useMemo, useState } from 'react';
import {
  Check,
  Copy,
  Download,
  FileCode2,
  FolderGit2,
  AlertCircle,
  CheckCircle2,
  Search,
  GitBranch,
  ExternalLink,
} from 'lucide-react';
import { BUG_AUDIT, buildProjectFiles, normalizeGithubRepoSlug } from '../core/androidProject';
import { ProjectFile } from '../core/keelTypes';

interface ProjectViewProps {
  onDownloadZip: () => void;
  zipStatus: string | null;
  githubRepo: string;
  onChangeGithubRepo: (value: string) => void;
}

const GROUP_LABELS: Record<ProjectFile['group'], string> = {
  ci: 'CI & GitHub Actions',
  root: 'Gradle Root',
  docs: 'Docs',
  app: 'App Module & Manifest',
  kotlin: 'Kotlin Source',
  resources: 'Android Resources',
  tests: 'Unit Tests',
};

const GROUP_ORDER: ProjectFile['group'][] = [
  'ci',
  'app',
  'kotlin',
  'resources',
  'tests',
  'docs',
  'root',
];

export const ProjectView: React.FC<ProjectViewProps> = ({
  onDownloadZip,
  zipStatus,
  githubRepo,
  onChangeGithubRepo,
}) => {
  const cleanRepo = useMemo(() => normalizeGithubRepoSlug(githubRepo), [githubRepo]);
  const files = useMemo(() => buildProjectFiles(cleanRepo), [cleanRepo]);
  const [subTab, setSubTab] = useState<'files' | 'audit'>('files');
  const [selectedPath, setSelectedPath] = useState('.github/workflows/build.yml');
  const [fileSearch, setFileSearch] = useState('');
  const [copied, setCopied] = useState(false);
  const [copiedCmd, setCopiedCmd] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = fileSearch.trim().toLowerCase();
    if (!q) return files;
    return files.filter(
      (f) => f.path.toLowerCase().includes(q) || f.summary.toLowerCase().includes(q),
    );
  }, [files, fileSearch]);

  const activeFile =
    files.find((f) => f.path === selectedPath) ?? filteredFiles[0] ?? files[0];

  const grouped = useMemo(() => {
    const map = new Map<ProjectFile['group'], ProjectFile[]>();
    for (const g of GROUP_ORDER) map.set(g, []);
    for (const f of filteredFiles) {
      map.get(f.group)?.push(f);
    }
    return GROUP_ORDER.map((g) => ({ group: g, items: map.get(g) ?? [] })).filter(
      (x) => x.items.length > 0,
    );
  }, [filteredFiles]);

  const copyFile = async () => {
    if (!activeFile) return;
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1600);
    } catch {
      // clipboard blocked
    }
  };

  const counts = useMemo(() => {
    let added = 0;
    let fixed = 0;
    for (const f of files) {
      if (f.status === 'new') added += 1;
      if (f.status === 'fixed') fixed += 1;
    }
    return { total: files.length, added, fixed };
  }, [files]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-4 pb-5 border-b border-slate-800/80">
        <div>
          <h1 className="text-[28px] font-semibold tracking-tight text-white">
            Android project &amp; bug fixes
          </h1>
          <p className="mt-1.5 text-[14px] text-slate-400 max-w-2xl leading-relaxed">
            Ready-to-build Gradle project combining your attached Keel files (with every bug and typo fixed)
            plus the missing manifest, build scripts, Shizuku bridge, and unit tests.
          </p>
          <div className="mt-2 text-[12px] text-slate-400 tabular-nums flex flex-wrap items-center gap-x-2">
            <span>{counts.total} total files</span>
            <span aria-hidden="true">·</span>
            <span className="text-emerald-400">{counts.added} newly added</span>
            <span aria-hidden="true">·</span>
            <span className="text-amber-300">{counts.fixed} bugs/typos fixed</span>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-3 shrink-0">
          <div className="flex items-center gap-1 p-1 rounded-xl bg-[#111728] border border-slate-800/80">
            <button
              type="button"
              onClick={() => setSubTab('files')}
              className={`px-3 py-1.5 rounded-lg text-[12px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                subTab === 'files' ? 'bg-[#172038] text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              Source files
            </button>
            <button
              type="button"
              onClick={() => setSubTab('audit')}
              className={`px-3 py-1.5 rounded-lg text-[12px] font-medium transition-colors whitespace-nowrap shrink-0 ${
                subTab === 'audit' ? 'bg-[#172038] text-white' : 'text-slate-400 hover:text-white'
              }`}
            >
              Bug audit ({BUG_AUDIT.length})
            </button>
          </div>

          <button
            type="button"
            onClick={onDownloadZip}
            className="px-4 py-2 rounded-xl bg-[#FFB84D] text-[#0E1330] text-[13px] font-semibold hover:bg-[#FFC46B] transition-colors flex items-center gap-2 whitespace-nowrap shrink-0"
          >
            <Download className="w-4 h-4" />
            {zipStatus ? zipStatus : 'Download ZIP'}
          </button>
        </div>
      </div>

      {/* Single-repo direct update configuration */}
      <section className="rounded-2xl bg-[#111728] border border-slate-800/80 p-4 sm:p-5 space-y-3">
        <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2 text-[14px] font-semibold text-white">
              <GitBranch className="w-4 h-4 text-[#FFB84D] shrink-0" />
              <span>Direct update in one GitHub repo</span>
            </div>
            <p className="mt-1 text-[12px] text-slate-400 leading-relaxed">
              Enter your single repo (for example <span className="font-mono text-slate-300">owner/keel-launcher</span>).
              Every push to <span className="font-mono text-slate-300">main</span> automatically updates your rolling{' '}
              <span className="text-slate-200">Latest</span> GitHub Release APK, and the exported ZIP pre-fills{' '}
              <span className="font-mono text-slate-300">UpdateChecker.kt</span>.
            </p>
          </div>
          {cleanRepo && (
            <a
              href={`https://github.com/${cleanRepo}/releases/latest`}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-[12px] font-medium text-[#FFB84D] hover:bg-[#1E2A4A] transition-colors whitespace-nowrap shrink-0 self-start md:self-center"
            >
              <span>Latest release</span>
              <ExternalLink className="w-3.5 h-3.5" />
            </a>
          )}
        </div>

        <div className="flex flex-col sm:flex-row gap-2.5">
          <input
            type="text"
            value={githubRepo}
            onChange={(e) => onChangeGithubRepo(e.target.value)}
            placeholder="owner/keel-launcher or https://github.com/owner/keel-launcher"
            aria-label="GitHub repository slug"
            className="flex-1 min-w-0 px-3.5 py-2 rounded-xl bg-[#0B0F1A] border border-slate-800 text-[13px] font-mono text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-[#FFB84D]"
          />
          <button
            type="button"
            disabled={!cleanRepo}
            onClick={async () => {
              if (!cleanRepo) return;
              const cmd = `git init && git remote remove origin 2>/dev/null || true && git remote add origin https://github.com/${cleanRepo}.git && git add . && git commit -m "Update Keel Launcher v2.0.0-keel" && git branch -M main && git push -u origin main`;
              try {
                await navigator.clipboard.writeText(cmd);
                setCopiedCmd(true);
                window.setTimeout(() => setCopiedCmd(false), 1800);
              } catch {
                // clipboard blocked
              }
            }}
            className="px-3.5 py-2 rounded-xl bg-[#172038] border border-slate-700/80 text-[12px] font-medium text-slate-100 hover:bg-[#1E2A4A] disabled:opacity-40 disabled:cursor-not-allowed transition-colors inline-flex items-center justify-center gap-1.5 whitespace-nowrap shrink-0"
          >
            {copiedCmd ? (
              <>
                <Check className="w-3.5 h-3.5 text-emerald-400" />
                Copied push command
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5" />
                Copy git push command
              </>
            )}
          </button>
        </div>

        {githubRepo.trim().length > 0 && !cleanRepo && (
          <p className="text-[12px] text-amber-300">
            Enter a valid GitHub repo in <span className="font-mono">owner/repo</span> format (for example{' '}
            <span className="font-mono">alice/keel-launcher</span>).
          </p>
        )}
      </section>

      {subTab === 'audit' ? (
        <div className="rounded-2xl bg-[#111728] border border-slate-800/80 divide-y divide-slate-800/80">
          {BUG_AUDIT.map((item) => (
            <div key={item.id} className="p-5 flex flex-col md:flex-row md:items-start gap-4">
              <div className="shrink-0 flex items-center gap-2 md:w-32 text-[12px] font-medium">
                {item.severity === 'critical' ? (
                  <AlertCircle className="w-4 h-4 text-red-400 shrink-0" />
                ) : (
                  <CheckCircle2 className="w-4 h-4 text-amber-300 shrink-0" />
                )}
                <span
                  className={
                    item.severity === 'critical'
                      ? 'text-red-400 capitalize'
                      : 'text-amber-300 capitalize'
                  }
                >
                  {item.severity}
                </span>
              </div>

              <div className="min-w-0 flex-1 space-y-1.5">
                <div className="font-mono text-[12px] text-white break-all">{item.file}</div>
                <p className="text-[13px] text-slate-300 leading-relaxed">{item.issue}</p>
                <p className="text-[12px] text-emerald-300/90 leading-relaxed">Fixed: {item.fix}</p>
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
          {/* File tree */}
          <aside className="lg:col-span-4 rounded-2xl bg-[#111728] border border-slate-800/80 p-4 flex flex-col max-h-[680px]">
            <div className="relative mb-3">
              <Search className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
              <input
                type="text"
                value={fileSearch}
                onChange={(e) => setFileSearch(e.target.value)}
                placeholder="Filter project files..."
                aria-label="Filter Android project files"
                className="w-full pl-8 pr-3 py-2 rounded-xl bg-[#0B0F1A] border border-slate-800 text-[12px] text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-[#FFB84D]"
              />
            </div>

            <div className="flex-1 overflow-y-auto keel-scroll space-y-4 pr-1">
              {grouped.map(({ group, items }) => (
                <div key={group}>
                  <div className="px-2 mb-1.5 text-[11px] font-medium text-slate-400 flex items-center gap-1.5">
                    <FolderGit2 className="w-3.5 h-3.5 text-slate-500" />
                    <span>{GROUP_LABELS[group]}</span>
                  </div>
                  <div className="space-y-0.5">
                    {items.map((file) => {
                      const fileName = file.path.split('/').pop() ?? file.path;
                      const active = activeFile?.path === file.path;
                      return (
                        <button
                          key={file.path}
                          type="button"
                          onClick={() => setSelectedPath(file.path)}
                          className={`w-full text-left px-2.5 py-2 rounded-lg text-[12px] transition-colors flex items-center justify-between gap-2 ${
                            active
                              ? 'bg-[#172038] text-[#FFB84D]'
                              : 'text-slate-300 hover:bg-white/5 hover:text-white'
                          }`}
                        >
                          <span className="truncate font-mono text-[11px]">{fileName}</span>
                          {file.status !== 'updated' && (
                            <span
                              className={`text-[10px] shrink-0 ${
                                file.status === 'new' ? 'text-emerald-400' : 'text-amber-300'
                              }`}
                            >
                              {file.status}
                            </span>
                          )}
                        </button>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
          </aside>

          {/* Code Viewer */}
          <div className="lg:col-span-8 rounded-2xl bg-[#111728] border border-slate-800/80 flex flex-col max-h-[680px] overflow-hidden">
            {activeFile && (
              <>
                <div className="px-5 py-3.5 border-b border-slate-800/80 flex flex-wrap items-center justify-between gap-3">
                  <div className="min-w-0">
                    <div className="flex items-center gap-2 font-mono text-[12px] text-white break-all">
                      <FileCode2 className="w-4 h-4 text-[#FFB84D] shrink-0" />
                      <span>{activeFile.path}</span>
                    </div>
                    <p className="mt-0.5 text-[12px] text-slate-400">{activeFile.summary}</p>
                  </div>
                  <button
                    type="button"
                    onClick={copyFile}
                    className="px-3 py-1.5 rounded-lg bg-[#172038] border border-slate-700/80 text-[12px] text-slate-100 hover:bg-[#1E2A4A] transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0"
                  >
                    {copied ? (
                      <>
                        <Check className="w-3.5 h-3.5 text-emerald-400" />
                        Copied
                      </>
                    ) : (
                      <>
                        <Copy className="w-3.5 h-3.5" />
                        Copy file
                      </>
                    )}
                  </button>
                </div>

                <div className="flex-1 overflow-auto keel-scroll bg-[#0B0F1A] p-4">
                  <pre className="font-mono text-[12px] leading-relaxed text-slate-200 whitespace-pre">
                    {activeFile.content.split('\n').map((line, idx) => (
                      <div key={idx} className="table-row">
                        <span className="table-cell pr-4 text-right select-none text-slate-600 tabular-nums w-10">
                          {idx + 1}
                        </span>
                        <span className="table-cell">{line || ' '}</span>
                      </div>
                    ))}
                  </pre>
                </div>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
