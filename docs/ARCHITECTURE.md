# Architecture

## Current implementation through v0.1.6

Methaverse is a Kotlin Android application (namespace/application ID `dev.pistolwhip.methaverse`) with minSdk 26, compileSdk 35, and targetSdk 35.

### Receiver
`ReceiverService` runs as a foreground service, opens a Bluetooth GATT server, registers the Methaverse primary service, and starts connectable BLE advertising. The service exposes an encrypted-write command characteristic. It handles START_ALARM and STOP_ALARM commands, repeating alarm audio, vibration, and restoration of the previous alarm-stream volume.

### Controller
`MainActivity` starts a system-managed PendingIntent BLE scan. Scan results are forwarded through `BleScanBroadcastReceiver`; the activity checks the exact Methaverse service UUID, connects as a GATT client, requests Android bonding when needed, discovers the command characteristic, and writes the one-byte alarm command.

### UI
The main activity uses native Android views and switches, a black page surface, system typography, and One UI-inspired spacing.

### Data and connectivity
There is no internet permission, account, analytics, or cloud dependency. BLE pairing/bonding is managed by Android. The current app does not maintain its own persistent multi-device registry.

## Approved v0.2.0 target architecture

### Persistent role state and reboot recovery
Persist receiver-enabled state only after receiver activation succeeds, and clear it when the user disables Receiver or Control mode intentionally stops local advertising. A boot-completed receiver may restore BLE advertising only when that persisted state is true. The boot path must start the receiver foreground service with the connected-device type only; Android 15+ disallows launching mediaPlayback and camera foreground-service types from BOOT_COMPLETED receivers. The service must not begin an alarm on boot.

### Quick Settings
Declare separate exported-to-System `TileService` components for Receiver and Control with appropriate QS intent filters and labels. Use active-tile mode and request state refreshes from the running coordinator. The Receiver tile reflects persisted advertising state. The Control tile is inactive when off, active while searching/connected/alerting, and unavailable only for a genuine temporary inability to operate. Searching animation is a best-effort periodic icon/state update while the tile is visible; Android controls TileService binding and OEM refresh cadence, so tile animation must be validated on Samsung One UI.

The tile artwork must use the user's requested IconScout antenna and search assets if the exact downloadable assets and applicable license can be verified. The linked asset pages were inaccessible to the research tool at design time. Do not silently replace those assets with unrelated art; use clearly matching monochrome vector fallbacks only if the source assets cannot be obtained and the implementation documents that deviation.

### Symmetric remembered pairing
Maintain a local registry of paired Methaverse device addresses and display names. A successful secure bond/connection should register the peer on both sides so either phone can become receiver or controller. Do not treat arbitrary unpaired advertisers as eligible alert targets. Preserve the existing BLE service and command UUIDs and encrypted writes.

### Multi-receiver controller
Scan continuously while Control is enabled. Match advertisements against the remembered paired-device registry, then create an independent GATT client/session record per matching receiver. Do not assume a universal simultaneous connection limit. Connect with bounded retry/backoff and preserve separate states: discovered, connecting, connected, alerting, stop-confirmed, and temporarily unreachable. Alert every paired receiver discovered during the active session, not only the first. A receiver that disappears without a stop confirmation remains unresolved and must not be counted as stopped.

Extend the GATT service with a receiver-to-controller alert-state notification characteristic and CCCD. Keep command writes and state notifications independently addressable. The receiver sends an alert-active notification after all local alert components start and an alert-stopped notification only after local sound, vibration, flashlight, and screen strobe are stopped. The controller turns Control off only when every receiver in that session is stop-confirmed. A tap on Control while active sends STOP to all active sessions and stops scanning; each receiver can independently stop itself on screen-off.

### Receiver alert stack
The existing sound/vibration alert remains. Add a full-screen activity that alternates white and black while keeping the display awake and presenting over the lock screen when Android permits. Launch it through a high-priority full-screen notification after checking full-screen-intent access; guide the user to the special-access setting when appropriate. Overlay permission is an explicitly allowed fallback, but it does not bypass Android's background activity-start or display-wakeup restrictions. Keep the limitation visible when neither presentation path can show the strobe over a locked/off display.

Add best-effort flashlight strobing using CameraManager torch APIs after CAMERA permission is granted and a flash-capable camera is found. Torch failure must not stop sound, vibration, or screen strobe. Camera resource contention and Android while-in-use/foreground-service restrictions require defensive failure handling. Do not launch a camera foreground service from the boot receiver.

Register a dynamic screen-off/non-interactive receiver while the alert is active. Treat that event as the stop trigger requested by the user. This is not a reliable hardware-key-specific event: Android can send screen-off for other transitions too. Stop all alert components, release wake locks, restore prior alarm volume, and send the per-receiver stop notification.

## Constraints and unresolved platform behavior
- Android TileService is system-bound and may be unbound outside its listening lifecycle; periodic tile animation cannot be assumed to run continuously while hidden.
- Android 14+ full-screen-intent access is a special app access that can be denied. If denied, lock-screen strobe availability is reduced.
- Flashlight mode may fail when camera hardware is unavailable or busy.
- Simultaneous BLE GATT capacity is device-specific; do not claim unlimited receiver capacity. Test multiple connections on the A16/A17 hardware.
- Android 15+ blocks BOOT_COMPLETED launches of mediaPlayback and camera foreground services. Boot recovery is limited to receiver advertising under the connected-device foreground-service type.
- BLE random/private address behavior and bonding identity must be tested before using device address as the sole persistent key.
