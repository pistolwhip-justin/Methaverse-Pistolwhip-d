# Decisions

## Accepted

### DEC-001 — Local BLE transport
Methaverse uses Bluetooth Low Energy directly between Android phones. The controller-to-receiver command path does not depend on Wi-Fi, cellular data, or internet.

### DEC-002 — Preserve existing BLE identity
Keep the existing service UUID, command UUID, application ID, and namespace unless a demonstrated technical requirement and explicit approval justify a change.

### DEC-003 — UI direction
Use a Samsung One UI-inspired interface with OLED-black background, system typography, and settings-style controls.

### DEC-004 — Multi-phone and Quick Settings scope (approved 2026-12-31)
Add separate Receiver and Control Quick Settings tiles; receiver advertising resumes after reboot only when previously enabled; Control stops local advertising; advertising is not automatically re-enabled when Control turns off. Pair multiple devices symmetrically so phones can alternate roles. Alert every paired Methaverse advertiser discovered in range. Each receiver stops its own alarm, vibration, flashlight, and screen strobe on screen-off; other receivers continue. The controller tile remains active until every receiver in the current alert session has stopped. The Control tile blinks while searching and is steady while connected. Tapping Control again stops active alerts.

### DEC-005 — Lock-screen strobe and stop behavior (approved 2026-12-31)
The screen strobe alternates full-screen white/black and should display over the lock screen. Overlay permission and/or full-screen-notification access may be requested as needed. Screen-off/non-interactive transition is the stop trigger; the app does not claim exclusive detection of the physical power-button event.

### DEC-006 — Multi-device boundary
Only remembered/bonded Methaverse devices are eligible for automatic multi-receiver alerting. Do not connect to arbitrary unpaired advertisers. Use independent per-device states and do not consider a receiver stopped until a stop notification is received. No universal maximum connection count is assumed.

## Technical constraints and evidence (reviewed 2026-12-31)
- Android Quick Settings tiles are system-bound TileService components. Active tiles can request state updates, but lifecycle and OEM refresh behavior constrain animation. Official docs: https://developer.android.com/develop/ui/views/quicksettings-tiles
- Android 14+ full-screen intent access can be denied; app must check `NotificationManager.canUseFullScreenIntent()` and guide users to special app access. A denial requires a graceful fallback and can prevent guaranteed lock-screen display. Official docs: https://source.android.com/docs/core/permissions/fsi-limits
- Android 15+ prohibits BOOT_COMPLETED receivers from launching mediaPlayback and camera foreground-service types. Boot restoration must be limited to the connected-device receiver service; alarm/torch activity begins only from the user-initiated controller alert path and must respect runtime restrictions. Official docs: https://developer.android.com/about/versions/15/behavior-changes-15
- CameraManager torch mode can fail if camera resources are busy or unavailable. Other alert modes must continue independently. Official docs: https://developer.android.com/reference/android/hardware/camera2/CameraManager
- IconScout's general Simple License allows integrated digital use under its terms but prohibits redistribution as standalone assets; asset-specific license must be verified. The requested individual asset pages were inaccessible during research. License reference: https://iconscout.com/licenses

## Pending implementation decisions
- BLE device identity persistence strategy must account for Android bonded-device identity and any address randomization.
- Exact simultaneous connection cap and retry/backoff must be based on observed target-device behavior; no arbitrary limit is approved.
- Exact IconScout asset downloads and asset-specific license confirmation remain open.
- Full-screen intent/overlay fallback and Android-version behavior require device testing.
- Flashlight permission/foreground execution behavior must be validated on target Android versions.
