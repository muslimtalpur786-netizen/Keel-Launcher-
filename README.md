# Keel: Stay steady

A small, stable, self-healing Android launcher built to handle restricted OEM phones (Xiaomi HyperOS first) with optional Shizuku-powered repairs and rollbacks.

## Install Keel on Android
- Download [`KeelLauncher-debug.apk`](https://github.com/muslimtalpur786-netizen/Keel-Launcher-/releases/latest) from the latest successful `main` build. Pull-request builds are available as the `keel-debug-apk` artifact on their Actions run.
- Install the APK (allow **Install unknown apps**), open **Keel**, then choose it as your default home app.
- GitHub Actions builds and tests each update; successful pushes to `main` publish the APK to the linked Latest release.

## What Shizuku unlocks (no root)
- Assign default HOME role (`cmd role add-role-holder`)
- Grant `WRITE_SECURE_SETTINGS` once so self-healing survives reboots
- Whitelist Keel from Doze and set active standby bucket
- Normalize animation scales to `0.5x` (prevents Recents glitches)
- Lift Android 12–15 phantom process killer cap
- Allow background activity/overlay & Xiaomi custom AppOps (10008/10021)
- Expand notification shade on swipe-down & lock screen via keyevent 223 (keeps biometrics)
- Restore three-button navigation when HyperOS restricts gesture navigation; Keel never hides the system navigation bar.

## Honest OEM note
No non-root app can rewrite proprietary `com.miui.home` SystemUI recents animations on HyperOS 2/3. HyperOS controls gesture navigation behavior, so Keel keeps the system navigation bar visible and reports OEM restrictions honestly. If Xiaomi resets autostart after a reboot, re-open **Health & help** to re-apply supported fixes or copy the debug report.

## Build locally
```sh
gradle --no-daemon testDebugUnitTest assembleDebug
```
