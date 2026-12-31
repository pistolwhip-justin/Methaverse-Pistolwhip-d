# Architecture

## Application identity and toolchain

Methaverse is a Kotlin Android application (namespace/application ID `dev.pistolwhip.methaverse`) with minSdk 26, compileSdk 35, and targetSdk 35. The debug application ID retains the existing `.debug` suffix. The project uses JDK 17, Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, and Kotlin 2.0.21.

## Receiver

`ReceiverService` runs as a foreground service with the connected-device type for BLE advertising and adds media-playback type while the alarm is active. It opens a Bluetooth GATT server, advertises the existing Methaverse primary service, and exposes:
- the existing encrypted-write command characteristic;
- a new encrypted-read/notify alert-state characteristic with a CCCD.

It handles START_ALARM and STOP_ALARM commands, repeating alarm audio, vibration, alarm-volume restoration, and per-client alert-state notifications. Bonded controller addresses are stored in `DeviceRegistry`.

A dynamic `ACTION_SCREEN_OFF` receiver exists only while an alert is active. A screen-off/non-interactive transition stops the local alert stack and notifies connected controllers.

## Alert effects

`AlertEffects` manages the white/black `AlertActivity`, a high-priority full-screen notification, an overlay fallback when full-screen-intent access is unavailable and overlay permission is granted, a bounded screen wake lock, and best-effort flashlight strobing through `CameraManager.setTorchMode`. Sound/vibration remain independent so camera or display presentation failures do not intentionally suppress the original alarm. Torch access can fail due to permission, device capability, camera resource contention, or Android background restrictions.

## Controller

`ControlService` runs as a connected-device foreground service and scans continuously while Control is enabled. It matches advertisements against the remembered paired-device address registry, creates independent GATT clients, enables state notifications, and starts each discovered paired receiver. A per-address active set tracks independent alert sessions. A receiver is removed from the active set only after its STOPPED notification is received. A disconnected receiver remains pending and is retried rather than being counted as stopped.

After all currently active receivers stop, the controller keeps a short five-second discovery grace period to catch other paired advertisers that were already in range but had not completed connection setup. If no additional receiver is found, Control ends. Tapping Control while active stops scanning and sends STOP to connected receivers; pending connections complete into a STOP request rather than starting a new alert.

The existing `MainActivity` controller switch remains as the initial/manual pairing path. After bonding and successful service discovery it remembers the peer address; the receiver remembers its controller when it receives the encrypted command. Either phone can then alternate roles.

## Quick Settings

`ReceiverTileService` reflects persisted receiver advertising state. `ControlTileService` reflects searching, active, stopping, and idle state. The Control tile alternates its search icon while the QS listening lifecycle is active. Android and OEMs control tile binding and refresh cadence, so blinking is best-effort while Quick Settings is visible rather than a guaranteed continuous animation when hidden. System tile state tint and background shape are used.

The current tile icon drawables are app-owned monochrome antenna/search vector approximations. The exact IconScout assets requested by the user could not be retrieved from their supplied pages for file and license verification, so the exact artwork remains an outstanding visual replacement.

## Persistence and reboot recovery

`DeviceRegistry` stores remembered bonded device addresses and the receiver-enabled preference in app-private SharedPreferences. The preference is set only after Android confirms advertising has started and cleared when Receiver is intentionally disabled or Control disables local advertising.

`BootReceiver` starts `ReceiverService` only when the saved receiver-enabled preference is true. The boot-started service declares/uses connected-device foreground-service type only and does not start the alarm. Android 15+ prohibits BOOT_COMPLETED launches of mediaPlayback and camera foreground-service types.

## Connectivity and privacy

There is no internet permission, account, analytics, or cloud dependency. BLE pairing/bonding is managed by Android. The device registry stores Bluetooth addresses locally. The controller only auto-alerts devices already remembered through a successful bonded Methaverse connection.

## Platform constraints and known limitations

- Android 14+ full-screen-intent access is special app access and may be denied. The permission gate directs users to its settings; overlay permission is the allowed fallback. Neither path guarantees every OEM lock-screen presentation.
- CameraManager torch mode can fail if no flash unit exists, CAMERA permission is absent, or camera resources are busy/restricted. Other alert modes continue.
- A screen-off broadcast is not exclusive to the physical power button; other non-interactive transitions can also trigger the requested stop.
- Simultaneous BLE GATT capacity is device-specific. The implementation has no universal fixed receiver cap; practical concurrency and retry behavior require Samsung A16/A17 testing.
- The five-second discovery grace is a compromise to catch additional advertisers while allowing the Control tile to turn off promptly after all current receivers stop.
- IconScout exact asset integration remains pending; current vectors are provisional.
