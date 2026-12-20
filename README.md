# Keel: Stay steady (`v3.0.0-keel`)

A full-featured, stable, self-healing Android launcher built to handle restricted OEM phones (Xiaomi HyperOS first) with optional Shizuku-powered repairs and rollbacks.

## What's included in `v3.0.0-keel` (Android 16 / API 36)
- **Crisp Wallpaper-Only Blur**: uses Android 12+ `window.setBackgroundBlurRadius` behind the drawer and modals so home screen icons and widgets stay sharp at all times.
- **Material 3 Expressive Settings**: grouped rounded category cards, inset hairline dividers, tinted vector icons, animated spring switches, and human-readable Title Case values (`Top right`, `Below dock`, `App drawer`, `Squircle`, `Material You`).
- **Unified Home, Dock & At a Glance**: matching `28dp` frosted glass dock and search bars with subtle 1dp light borders and soft elevation, plus clean date typography and a Shizuku status chip.
- **Drag-and-Drop Grid & Single-Row Drawer**: move icons across pages, drop one icon onto another to create folders, drop onto folders to add apps, resize/remove native widgets, and browse apps with one scrollable tab bar plus an overflow menu inside the search bar.
- **Spring Physics & Haptics**: analytical damped spring animations across drawer, folders, and icon taps with subtle haptic feedback.
- **Full Core Stack**: icon packs (`appfilter.xml`), custom image imports, 7 themes, monochrome/themed icons, HTTPS web search providers, 7 configurable gestures, Shizuku repairs with rollbacks, and validated v3 SAF backups with restore preview.

## Get the APK (no Android Studio needed)
1. Connect or push this folder to your single GitHub repo (e.g. `username/keel-launcher`).
2. On every push to `main` or `master`, GitHub Actions runs unit tests, builds the APK, and updates the single **Latest** release (`https://github.com/<owner>/<repo>/releases/latest`).
3. Download `KeelLauncher-debug.apk` and install it over your existing Keel app (allow "Install unknown apps").
4. In **Keel > Settings > Updates (GitHub Repo)**, enter `owner/repo` once (pre-filled if configured before export) and tap **Check for updates** anytime.
5. Open **Keel**, tap **Set Keel as home app**, and walk through **Health & help**. Optional: start **Shizuku** (Wireless Debugging or ADB) and tap **Grant Shizuku** for one-tap fixes with rollback support.

## What Shizuku unlocks (no root)
- Assign default HOME role (`cmd role add-role-holder`)
- Grant `WRITE_SECURE_SETTINGS` once so self-healing survives reboots
- Whitelist Keel from Doze and set active standby bucket
- Normalize animation scales to `0.5x` (prevents Recents glitches)
- Lift Android 12–15 phantom process killer cap
- Allow background activity/overlay & Xiaomi custom AppOps (10008/10021)
- Expand notification shade on swipe-down & lock screen via keyevent 223 (keeps biometrics)
- Apply HyperOS/MIUI navigation workaround (immersive nav bar + gesture pill hide)

## Honest OEM note
No non-root app can rewrite proprietary `com.miui.home` SystemUI recents animations on HyperOS 2/3. Shizuku hides the bulky nav bar and enables edge-gesture helpers cleanly; if Xiaomi resets autostart after a reboot, re-open **Health & help** to re-apply or copy the debug report.

## Build locally
```sh
gradle --no-daemon testDebugUnitTest assembleDebug
```
KEEL NEXUS // TITAN FOUNDRY ACTIVE
