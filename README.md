# Keel: Stay steady (`v5.3.0-omni`)

A stable, self-healing Android launcher built to handle restricted OEM phones (Xiaomi HyperOS first, Android 8–16 / API 26–36) with optional Shizuku-powered repairs and rollbacks.

## What's included in `v5.3.0-omni` (Android 16 / API 36)
- **Stability & Self-Healing**: multi-profile `LauncherApps.Callback` (null-safe for OEM ROMs) with debouncing and generation guards, safe `WidgetHostManager` lifecycle with orphan ID reaping, synchronous `commit()` persistence, and crash-loop safe mode.
- **Crisp Wallpaper-Only Blur**: uses Android 12+ `window.setBackgroundBlurRadius` behind the drawer and modals so home screen icons and widgets stay sharp.
- **Material 3 Expressive Settings**: grouped rounded category cards, spring switches, Fossify Clean preset, independent drawer app labels toggle, and auto-open keyboard in the app drawer.
- **Unified Home, Dock & At a Glance**: frosted glass dock and search bars, clean date/next-alarm typography, and optional Shizuku status chip.
- **Drag-and-Drop Grid & Single-Row Drawer**: move icons across pages with non-destructive swapping, create/edit folders, resize/remove native widgets, and browse apps with a fast scroller and searchable overflow menu.
- **Full Core Stack**: icon packs (`appfilter.xml`), custom image imports, themes, monochrome/themed icons, HTTPS web search providers, gestures, Shizuku repairs with rollbacks, and validated v3 SAF backups.

## Get the APK (no Android Studio needed)
1. Connect or push this folder to your single GitHub repo (e.g. `username/keel-launcher`).
2. On every push to `main` or `master`, GitHub Actions runs unit tests, builds the APK, verifies it with `zipalign`, `apksigner`, and `aapt2`, and updates the single **Latest** release (`https://github.com/<owner>/<repo>/releases/latest`).
3. Download `KeelLauncher-debug.apk` and install it (allow "Install unknown apps").
4. **If Android says "App not installed" or "package conflicts with an existing package"**: uninstall your older Keel build once before installing. Without persistent signing secrets, each CI build uses a fresh ephemeral debug key, so Android blocks in-place upgrades over an older key.
5. **For seamless in-place updates**, add these optional GitHub Actions Secrets in your repo (`Settings > Secrets and variables > Actions`): `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
6. Open **Keel**, tap **Set Keel as home app**, and walk through **Health & help**. Optional: start **Shizuku** (Wireless Debugging or ADB) and tap **Grant Shizuku** for one-tap fixes with rollback support.

## What Shizuku unlocks (no root)
- Assign default HOME role (`cmd role add-role-holder`)
- Grant `WRITE_SECURE_SETTINGS` once so self-healing survives reboots
- Whitelist Keel from Doze and set active standby bucket
- Normalize animation scales to `0.5x` (prevents Recents glitches)
- Lift Android 12–15 phantom process killer cap
- Allow background activity/overlay & Xiaomi custom AppOps (10008/10021)
- Expand notification shade on swipe-down & lock screen via keyevent 223 (keeps biometrics)
- Keep HyperOS/MIUI navigation in safe 3-button mode (never traps you without navigation)

## Honest OEM note
No non-root app can rewrite proprietary `com.miui.home` SystemUI recents animations on HyperOS 2/3. If Xiaomi resets autostart after a reboot, re-open **Health & help** to re-apply or copy the debug report.

## Build locally
```sh
gradle --no-daemon testDebugUnitTest assembleDebug
```
