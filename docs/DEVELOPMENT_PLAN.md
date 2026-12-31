# Development Plan

## Baseline and release status

The latest existing release is v0.1.6. The core BLE receiver/controller and remote alarm flow has a user-confirmed physical smoke test on Samsung A16/A17 using the prior 0.1.5 behavior. v0.1.6's unit-test/build/release workflow passed, while the redesigned UI still requires physical validation. Do not treat CI as device validation.

## Phase A — Repository documentation baseline through v0.1.6

**Deliverables:** protocol-compliant README, changelog, license metadata, architecture, contributor guide, development plan, testing plan, decisions, and agent instructions.

**Gate:** all required files exist, README has exactly eleven top-level sections, docs match the v0.1.6 delivered state, and no planned feature is described as implemented.

## Phase B — Approved feature design and documentation

**Deliverables:** updated requirements and decisions for reboot restoration, two Quick Settings tiles, symmetric remembered pairing, multi-receiver discovery/alerting, per-receiver stop reporting, screen strobe, flashlight strobe, and lock-screen presentation.

**Gate:** permission/lifecycle design and failure behavior documented; automated tests planned; unsupported Android behaviors clearly marked for device validation.

## Phase C — Implementation and test release

**Deliverables:** reboot recovery; Receiver and Control Quick Settings tiles; remembered multi-device pairing; controller multi-receiver state tracking; receiver status notifications; screen/flashlight alerting; per-receiver screen-off stop; controller tile synchronization; updated UI/status handling.

**Gate:** Gradle unit tests pass; APK builds; workflow publishes immutable versioned release and checksum; tag points to exact source commit; APK archive integrity verified; target device install and behavior checks are explicitly listed. Automated CI cannot prove hardware behavior.

## Versioning

The next feature release is planned as 0.2.0 unless repository history or release constraints require a patch-level adjustment. Do not overwrite v0.1.6.
