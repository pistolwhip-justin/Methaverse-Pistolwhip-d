# Development Plan

## Baseline

Latest prior release: v0.1.6. The core BLE discovery/connection/remote alarm path was physically tested by the user on Samsung A16/A17 using the earlier 0.1.5 behavior. The v0.1.6 automated unit-test/build/release workflow passed; its redesigned UI still needed physical validation.

## Phase A — Documentation baseline through v0.1.6
**Status:** completed in documentation scope.
- Added the mandatory README outline, CHANGELOG, license metadata, and required docs reference files.
- Documented v0.1.6 actual behavior and validation status.
- Conversation pointer archive remains outstanding because the current share URL and authorized archive password were unavailable to repository tooling. This is recorded in docs/ARCHIVE/README.md.

## Phase B — Approved v0.2.0 feature design
**Status:** design approved and documented.
- Separate Receiver and Control Quick Settings tiles.
- Persist receiver-enabled state and restore advertising after reboot only when previously enabled.
- Symmetric remembered pairing with multiple devices and role reversal.
- Continuous controller discovery and alerting of all remembered paired advertisers found in range.
- Per-receiver alert-state notification and independent stop tracking.
- White/black screen strobe over the lock screen where Android permits.
- Best-effort flashlight strobe in addition to existing sound/vibration.
- Screen-off/non-interactive transition stops all local alert components.
- Control tile remains active until every receiver in the current session confirms stopped; tapping Control again requests stop from all active receivers.
- Control mode stops local Methaverse advertising; disabling Control does not re-enable advertising.

## Phase C — Implementation and v0.2.0 test release
**Status:** implemented in source; automated CI and release verification pending.
- Added receiver role persistence and conditional boot restoration.
- Added Receiver and Control TileServices, including best-effort search blinking while the tile is listening.
- Added local remembered pairing registry and retained the existing manual UI pairing path as the first-pairing mechanism.
- Added multi-device ControlService, independent GATT clients, status notifications, stop aggregation, and a short discovery grace period.
- Added full-screen alert activity, full-screen notification, overlay fallback, screen-off stop, wake lock, and best-effort flashlight strobe.
- Added protocol/session unit tests and dedicated CI/release workflows.

**Readiness gate:** unit tests pass; debug APK builds; GitHub Actions verifies APK integrity and SHA-256; v0.2.0 release tag resolves to the exact build commit; APK is retrieved and checksum independently verified; physical device tests are listed separately. The feature cannot be declared behavior-verified until reboot recovery, multiple concurrent receivers, Quick Settings lifecycle, lock-screen display, screen-off stop, and flashlight are exercised on target phones.

## Versioning
The feature test release is v0.2.0. Never overwrite v0.1.6.
