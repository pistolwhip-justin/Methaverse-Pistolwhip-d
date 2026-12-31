# Development Plan

## Baseline and release status

Latest release: v0.1.6. The core BLE discovery/connection/remote alarm path was physically tested by the user on Samsung A16/A17 using the prior 0.1.5 behavior. v0.1.6 automated unit-test/build/release workflow passed; the redesigned UI still requires physical validation. The current repository documentation baseline is recorded in the phase A commit.

## Phase A — Documentation baseline through v0.1.6
**Status:** completed in documentation scope.
- Added mandatory README outline, CHANGELOG, license metadata, and required docs reference files.
- Documented v0.1.6 actual behavior and validation status.
- Conversation pointer archive remains outstanding because the current share URL and authorized archive password were unavailable to repository tooling. This is explicitly recorded in docs/ARCHIVE/README.md.

## Phase B — Approved v0.2.0 feature design
**Status:** design and requirements documented; implementation not yet delivered.
- Receiver and Control Quick Settings tiles.
- Persisted receiver-enabled state and conditional reboot restoration.
- Symmetric remembered pairing with multiple devices and role reversal.
- Continuous controller discovery and alerting of all paired advertisers found in range.
- Per-receiver alert-state notification and independent stop tracking.
- Screen white/black strobe over the lock screen when Android permissions permit.
- Best-effort flashlight strobe in addition to existing sound/vibration.
- Screen-off/non-interactive transition stops all local alert components.
- Control tile remains active until every receiver in the current alert session confirms stopped; tapping Control again requests stop for all active receivers.
- Control tile blinks while searching and is steady when connected/alerting, subject to QS lifecycle/OEM update limits.
- Control mode stops local Methaverse advertising; disabling Control does not re-enable advertising. Receiver must be explicitly enabled again.
- Receiver reboot recovery occurs only if Receiver was enabled before restart.

**Design acceptance:** requirements and decisions are recorded; Android lifecycle, permissions, multi-connection limits, error handling, and device-only tests are explicitly identified in ARCHITECTURE.md, DECISIONS.md, and TESTING.md. IconScout source assets remain a retrieval/license verification item.

## Phase C — Implementation and test release (0.2.0)
**Status:** not started in this documentation commit.
Implementation work is sequenced as:
1. Persistent receiver state, boot recovery, service start modes and status broadcast.
2. GATT status notification characteristic and secure receiver/controller pairing registry.
3. Multi-receiver scan/connect/session coordinator and independent stop aggregation.
4. Receiver/Control Quick Settings TileServices and state refresh/blink behavior.
5. Full-screen lock-screen strobe, screen-off stop handling, wake-lock lifecycle.
6. Flashlight strobe and graceful handling of camera/permission/resource failures.
7. UI permission onboarding, settings/status reconciliation, regression tests and release workflow.

**Readiness gate:** all available unit tests pass; new tests cover role-state persistence, pairing registry, multi-receiver session aggregation, and command/status protocol. GitHub Actions builds the debug APK, verifies APK archive integrity and SHA-256, publishes an immutable versioned release, and verifies tag-to-source commit identity. Install and test on physical Samsung A16/A17 devices. CI alone cannot verify Quick Settings animation, multi-device BLE concurrency, lock-screen presentation, torch behavior, reboot restoration, or screen-off stopping.

## Versioning
The planned feature release is v0.2.0. Never overwrite v0.1.6.
