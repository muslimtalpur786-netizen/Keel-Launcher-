# Keel: Stay steady

A small, stable, self-healing Android launcher built to handle restricted OEM phones (Xiaomi HyperOS first) with optional Shizuku-powered repairs and rollbacks.

## Get the APK (no Android Studio needed)
1. Connect or push this folder to your single GitHub repo (e.g. `username/keel-launcher`).
2. On every push to `main`, GitHub Actions tests the code, builds the APK, and updates the single **Latest** release (`https://github.com/<owner>/<repo>/releases/latest`).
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
