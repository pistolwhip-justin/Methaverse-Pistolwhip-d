# Decisions

## Accepted

### DEC-001 — Local BLE transport
Methaverse uses Bluetooth Low Energy directly between Android phones. The controller-to-receiver command path does not depend on Wi-Fi, cellular data, or internet.

### DEC-002 — Preserve existing BLE identity
Keep the existing service UUID, command UUID, application ID, and namespace unless a demonstrated technical requirement and explicit approval justify a change. v0.2.0 adds a separate state-notification characteristic without changing the existing UUIDs.

### DEC-003 — UI direction
Use a Samsung One UI-inspired interface with OLED-black background, system typography, and settings-style controls.

### DEC-004 — Multi-phone and Quick Settings scope (approved 2026-12-31)
Add separate Receiver and Control Quick Settings tiles; receiver advertising resumes after reboot only when previously enabled; Control stops local advertising; advertising is not automatically re-enabled when Control turns off. Pair multiple devices symmetrically so phones can alternate roles. Alert every remembered paired Methaverse advertiser discovered in range. Each receiver stops its own alarm, vibration, flashlight, and screen strobe on screen-off; other receivers continue. The controller tile remains active until every receiver in the current alert session has stopped. The Control tile blinks while searching and is steady when connected/alerting. Tapping Control again requests stop for all active receivers.

### DEC-005 — Lock-screen strobe and stop behavior (approved 2026-12-31)
The screen strobe alternates full-screen white/black and should display over the lock screen. Overlay permission and/or full-screen-notification access may be requested as needed. Screen-off/non-interactive transition is the stop trigger; the app does not claim exclusive detection of the physical power-button event.

### DEC-006 — Multi-device boundary
Only remembered/bonded Methaverse devices are eligible for automatic multi-receiver alerting. Do not connect to arbitrary unpaired advertisers. Use independent per-device states and do not consider a receiver stopped until a stop notification is received. No universal maximum connection count is assumed.

### DEC-007 — Tile artwork limitation
The user supplied IconScout antenna and search icon URLs. The individual pages could not be retrieved to obtain the exact downloadable assets and verify their asset-specific license. v0.2.0 therefore uses original app-owned monochrome antenna/search vector approximations as provisional artwork. Replacing these with the exact IconScout files remains outstanding; this is not represented as exact asset integration.

## Technical constraints and evidence (reviewed 2026-12-31)
- Android Quick Settings tiles are system-bound TileService components. Active tiles can request state updates, but lifecycle and OEM refresh behavior constrain animation. Official docs: https://developer.android.com/develop/ui/views/quicksettings-tiles
- Android 14+ full-screen-intent access is special app access and can be denied. The app directs users to its setting and offers overlay access as a fallback. Official docs: https://source.android.com/docs/core/permissions/fsi-limits
- Android 15+ prohibits BOOT_COMPLETED receivers from launching mediaPlayback and camera foreground-service types. Boot restoration uses connected-device service type only; the alarm/torch starts later on the incoming alert path. Official docs: https://developer.android.com/about/versions/15/behavior-changes-15
- CameraManager torch mode can fail if camera resources are busy or unavailable. Other alert modes continue. Official docs: https://developer.android.com/reference/android/hardware/camera2/CameraManager
- IconScout's Simple License permits integrated digital use under its terms but prohibits standalone redistribution; the exact requested asset pages and asset-specific license were not accessible. License reference: https://iconscout.com/licenses

## Implementation notes
- Device addresses and receiver-enabled state are stored in app-private SharedPreferences.
- Initial bonding remains available through the existing MainActivity controller workflow; both ends remember the peer after a bonded connection/command exchange.
- Control uses a five-second post-stop discovery grace to catch additional paired advertisers already in range before turning off.
- If a receiver disappears without a stop confirmation, it remains pending and the controller retries rather than falsely marking it stopped.

## Pending verification
- Exact IconScout artwork replacement.
- Practical simultaneous BLE connection count and retry behavior on Samsung A16/A17.
- Full-screen intent/overlay behavior and screen-off stop on supported One UI versions.
- Flashlight access under target Android background restrictions.
- Reboot recovery and tile state persistence on target devices.
