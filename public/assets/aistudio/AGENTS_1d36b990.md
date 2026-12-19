# AGENTS.md: rules for every AI (Copilot, ChatGPT, Gemini, Claude)

Project: **Keel**, an Android launcher. Kotlin + plain Views (no Compose in core).
Goal: small, stable, self-healing, works on restricted OEM phones (Xiaomi HyperOS first).
Test device: Redmi Note 13 Pro 4G, HyperOS 3 (Android 15). minSdk 26.

## Hard rules
1. Read `docs/ARCHITECTURE.md` first. Do not change the structure without asking.
2. Smallest change that works. No refactors, no drive-by edits.
3. No new dependency without owner approval. Current: core-ktx, recyclerview.
4. Files under 300 lines, functions under 40. One job per file.
5. Never crash on bad data: validate, fall back, continue. No `!!` on external data.
6. Pure logic goes in plain Kotlin classes with unit tests. Android code stays thin.
7. Every bug fix adds a unit test or a written repro.
8. No network, analytics, or ads. Ever.
9. No new permission without a written reason in the PR.
10. "Done" means CI is green (unit tests + assembleDebug).

## Saving tokens (free tiers)
- One task per chat. Paste only the files involved.
- Reply format: changed files only, complete file content, no essays.
- For bugs: Keel > long-press home > Health & keelp > "Copy debug report", paste it first.
