# 📱 Methaverse Pistolwhip'd

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white) ![Phase](https://img.shields.io/badge/phase-1%20field%20validation-orange) ![Release](https://img.shields.io/badge/release-v0.1.5-success)

An offline-first Android Bluetooth remote designed to make a misplaced phone easy to find. One phone advertises itself as the receiver; the other scans for it and sends an alarm command. The controller does not need cellular service, Wi-Fi, or internet access.

## 🎯 Why this exists

Phones disappear into couch cushions, laundry, bags, and the general chaos of a small home. Calling a phone is useless when the controller has no service. Methaverse uses a direct Bluetooth Low Energy connection instead.

## 🚧 Current phase — Phase 1 field validation

**Current test release:** [Methaverse Pistolwhip'd 0.1.5](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.1.5)

**Physical smoke test confirmed by the user on 2026-12-28:** Samsung A16 as the receiver/phone to find and Samsung A17 as the controller. The A17 discovered the A16, connected to its Methaverse GATT service, and successfully sent alarm start and stop commands. This closes the earlier BLE discovery/callback blocker and verifies the core remote alarm cycle on the two phones.

The project is not yet marked fully complete. See [PROJECT_PLAN.md](PROJECT_PLAN.md) for the original requirements, what is verified, and the remaining Phase 1 acceptance checks.

### 0.1.5 test release

This test APK keeps the OLED-black screen, white text, Android system font, and 30-pixel downward layout shift. It builds on 0.1.4's unfiltered BLE scan and addresses an app-specific callback-delivery failure observed on the Samsung A17 even though nRF Connect receives the A16's exact Methaverse advertisement. The scan now uses Android's system-managed PendingIntent BLE scanning API instead of in-process ScanCallback delivery. A dedicated manifest receiver forwards result batches into the open app, which checks the exact Methaverse service UUID and reports result counts, batches, strongest RSSI, Android API level, and scan failure details. This release is built from the exact source commit named by its release tag; its workflow verifies annotated or lightweight tag resolution before completion.

### Display changes

- Main screen background is pure black (`#000000`) for OLED displays.
- All app text, including button labels, is white.
- Text uses Android's default system typeface; no bundled/custom font overrides the phone's font setting.
- The complete screen content starts 30 physical pixels lower than in 0.1.2.

### BLE implementation

- Receiver startup checks Bluetooth Connect and Bluetooth Advertise permissions before starting the BLE GATT server or advertiser.
- Receiver startup reports its progress in the app, including GATT server opening, service registration, and Android advertising callback results.
- Advertising failures display a human-readable reason and Android error code in the app.
- The receiver reports **READY** only after Android confirms that BLE advertising has started.
- Controller discovery scans without a hardware UUID filter, then locally matches the Methaverse 128-bit service UUID in each BLE advertisement.
- Controller discovery uses Android's system-managed PendingIntent scan API, with an explicit broadcast receiver for scan-result delivery.
- All-match reporting and immediate result delivery are requested; result batches are processed and checked locally.
- Live scan status and timeout diagnostics include received result count, batch count, strongest RSSI, Android API level, and scan failure codes.
- The controller connects over BLE, requests Android bonding when the devices are not already bonded, and discovers the encrypted Methaverse command characteristic.
- The user-facing app name is **Methaverse Pistolwhip'd**.

### Phase 1 functionality

- Receiver role hosts a Bluetooth LE GATT service.
- Controller role discovers that service and connects.
- First connection requests Android Bluetooth bonding.
- Alarm command characteristic requires an encrypted Bluetooth connection.
- Controller sends alarm-start and alarm-stop commands.
- Receiver raises alarm-stream volume, sounds a repeating tone, and vibrates.
- Stopping the alarm stops sound/vibration and restores the previous alarm-stream volume in the implementation.
- The local Bluetooth path does not require internet access on either phone.

**Physical verification confirmed:** A16 receiver advertising, A17 BLE discovery, connection to the Methaverse service, and remote alarm start/stop.

**Still awaiting device validation:** controller operation with all network connectivity disabled; actual alarm-volume restoration; receiver behavior with screen off/in background and under battery restrictions; reconnect after disconnect/app restart; practical room-to-room range; DND/silent-mode behavior. These are separate from the successful core smoke test and are tracked in `PROJECT_PLAN.md`.

**Automated verification:** The 0.1.5 GitHub Actions workflow ran Gradle unit tests, assembled the debug APK, checked APK archive integrity, published the release assets, and verified that the release tag resolves to the exact build commit. The workflow completed successfully.

## 🧭 How to test

1. Install the same 0.1.5 debug APK on both Android phones. If Android refuses to update the previous debug build because its signing key differs, uninstall the previous test version first.
2. On the phone you want to find, open **Methaverse Pistolwhip'd** and tap **MAKE THIS THE PHONE TO FIND**.
3. Grant the requested **Nearby Devices** permissions (Bluetooth Connect and Bluetooth Advertise). If either was previously denied, enable it under Android Settings > Apps > Methaverse Pistolwhip'd > Permissions, then reopen the app and retry.
4. Keep Bluetooth enabled. Wait until the app itself displays **READY — Methaverse is advertising and ready for the controller**.
5. On the controller phone, tap **FIND / CONNECT TO HER PHONE** and grant Nearby Devices permission if requested.
6. The controller scans nearby BLE advertisements for up to 20 seconds using Android's system-managed PendingIntent API. Grant both Nearby Devices and Location permissions when requested; the location permission is required by Android's BLE scan delivery path and the app does not use it to determine or store location.
7. Approve Android's Bluetooth pairing/bonding prompt if shown.
8. When the controller reports that it is paired and connected, tap **SOUND ALARM**.
9. Tap **STOP ALARM** to stop the sound/vibration and restore the previous alarm volume.

Both phones need Bluetooth enabled. The controller can remain completely offline. A VPN should not route or block the local Bluetooth LE connection.

## 🏗️ Repository structure

```
app/src/main/
  AndroidManifest.xml
  java/dev/pistolwhip/methaverse/
    CommandProtocol.kt
    MainActivity.kt
    ReceiverService.kt
app/src/test/
  java/dev/pistolwhip/methaverse/CommandProtocolTest.kt
gradle/wrapper/
  gradle-wrapper.jar
  gradle-wrapper.properties
.github/workflows/
  release-0.1.0.yml through release-0.1.5.yml
  verify-release-build.yml
  retrieve-release-apk*.yml
PROJECT_PLAN.md
README.md
```

## 🛠️ Build

- JDK 17
- Android SDK platform 35
- Gradle Wrapper 8.9
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21

Run the unit tests and assemble the debug APK:

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The debug APK is a sideload/test build, not a production-signed release.

## 🔐 Privacy and security

The app has no account, analytics, cloud service, or internet permission. Android's BLE scan API requires Location permission for scan-result delivery on supported platform versions; Methaverse does not read GPS, calculate location, or store location data. The first connection uses Android Bluetooth bonding; the GATT alarm command requires an encrypted BLE link. Keep the receiver enabled only on devices you trust and use the system pairing flow only with the intended controller.

## 🧪 Validation status

- [x] 0.1.5 Gradle unit tests and APK assembly passed in GitHub Actions.
- [x] 0.1.5 APK archive integrity check passed.
- [x] 0.1.5 release published; tag resolves to the exact build commit.
- [x] A16 receiver reached READY and advertised the Methaverse BLE service.
- [x] A17 received the A16 advertisement in nRF Connect.
- [x] A17 Methaverse controller discovered the A16, connected, and completed alarm start/stop (user-confirmed 2026-12-28).
- [ ] Verify controller operation with Wi-Fi/mobile data disabled.
- [ ] Verify the receiver's previous alarm volume is restored after remote stop.
- [ ] Verify receiver advertising/alarm operation with screen off and app in background.
- [ ] Verify behavior under Samsung battery optimization / power-saving restrictions.
- [ ] Verify reconnect after Bluetooth disconnect and after app restart.
- [ ] Verify practical range in the intended home environment.
- [ ] Verify behavior under DND/silent settings.
- [ ] Verify the app name in installer, Android Settings > Apps, home screen/launcher, and app drawer.

## 🗺️ Future scope

No additional remote-control features or feature expansion have been approved. The project remains focused on finding the phone. Any later phase must be based on an explicit user-approved requirement rather than assistant-proposed extras.

## 🙌 Acknowledgments

Built with Android Bluetooth LE, AudioManager, vibration, and foreground-service APIs.

---

Last updated: 2026-12-28
