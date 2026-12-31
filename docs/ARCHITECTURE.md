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

## Constraints and current gaps
- Receiver enablement is not yet persisted for reboot recovery.
- There is no boot-completed receiver.
- The GATT command characteristic is write-only; receiver-to-controller alert-state notifications are not implemented.
- The controller currently handles a single discovered receiver connection.
- No Quick Settings TileService components exist.
- No screen-strobe activity or flashlight control exists.
- Current receiver alarm stop is command-driven; screen-off stop is not implemented.
- Android 14+ full-screen-intent permission, lock-screen display, and Android foreground-service restrictions require explicit handling and device validation before those capabilities can be claimed.
