# Keel Architecture

Keel keeps Android framework code thin and puts rules, parsing, and command catalogs in pure Kotlin classes with JVM unit tests.

## Packages
- `core/compat/`: `DeviceProfile` (detects OEM & ROM version) + `OemFixCatalog` (multi-OEM restrictions + rollback commands).
- `core/shizuku/`: `ShizukuCommands` (allowlisted pure command builder, no arbitrary user shell injection) + `ShizukuBridge` (binder state, permission request, safe process execution).
- `core/healer/`: `CrashPolicy` (pure crash-loop threshold), `CrashGuard` (safe mode & sync commit), `KeelConfig` (v2 JSON with v1 migration), `ConfigStore` (`current` + `last_good` rollback).
- `core/health/`: `HealthChecks` (evaluates device & OEM state with Intent + Shizuku fixes), `DebugReport` (copyable plain-text report).
- `home/`: `HomeActivity`, `HomeMenus`, `AppRepository`, `AppAdapter`, `AppEntry`.
- `health/`: `HealthActivity` (setup wizard, Shizuku permission, one-tap fix & rollback, debug report).

## Safety invariants
1. Every Shizuku command is referenced by ID from `ShizukuCommands` and has a matching rollback command.
2. Config writes always snapshot the previous valid JSON to `last_good`.
3. Three crashes within 5 minutes trigger Safe Mode (defaults loaded, writes paused) until user recovers.
4. Network is strictly opt-in for user-triggered GitHub Releases update checks (`UpdateChecker`); zero telemetry, zero ads.
