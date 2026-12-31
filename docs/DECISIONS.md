# Decisions

## Accepted

### DEC-001 — Local BLE transport
Methaverse uses Bluetooth Low Energy directly between Android phones. The controller-to-receiver command path does not depend on Wi-Fi, cellular data, or internet.

### DEC-002 — Preserve existing BLE identity
Keep the existing service UUID, command UUID, application ID, and namespace unless a demonstrated technical requirement and explicit approval justify a change.

### DEC-003 — UI direction
Use a Samsung One UI-inspired interface with OLED-black background, system typography, and settings-style controls.

### DEC-004 — Multi-phone and Quick Settings scope (approved 2026-12-31)
Add separate Receiver and Control Quick Settings tiles; receiver advertising resumes after reboot only when previously enabled; control stops local advertising; advertising is not automatically re-enabled when Control turns off. Pair multiple devices symmetrically so phones can alternate roles. Alert every paired Methaverse advertiser discovered in range. Each receiver stops its own alarm, vibration, flashlight, and screen strobe on screen-off; other receivers continue. The controller tile remains enabled until all receivers in the current alert session have stopped. The Control tile blinks while searching and is steady while connected. Tapping Control again stops active alerts. Both tile icons should use the user-specified IconScout antenna and search icon assets, subject to asset availability/licensing verification.

### DEC-005 — Lock-screen alert presentation (approved 2026-12-31)
The screen strobe alternates full-screen white/black and should display over the lock screen. Request overlay and/or full-screen-notification access as needed. The screen-off/non-interactive event is the stop trigger; this is not represented as exclusive detection of the physical power button.

## Known platform constraints
Android lock-screen/full-screen intent and overlay access are permission- and version-dependent. Camera torch access can fail if the camera is busy or hardware is unavailable. Simultaneous BLE GATT connections are device-dependent. These constraints require defensive handling and physical validation.

## Pending implementation decisions
- Exact simultaneous connection cap and retry policy must be based on observed device constraints; do not hard-code an arbitrary limit.
- IconScout asset bytes and specific asset license have not yet been verified.
- Full-screen intent/overlay permission fallback and Android-version behavior must be tested on target devices.
- A receiver that disappears without a stop notification must remain pending or be retried; it must not be treated as confirmed stopped.
