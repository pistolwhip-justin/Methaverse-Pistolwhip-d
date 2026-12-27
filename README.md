# 📱 Methaverse

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white) ![Phase](https://img.shields.io/badge/phase-1%20test%20build-blue) ![Release](https://img.shields.io/badge/release-v0.1.0-success)

An offline-first Android Bluetooth remote designed to make a misplaced phone easy to find. One phone advertises itself as the receiver; the other scans for it and sends an alarm command. The controller does not need cellular service, Wi-Fi, or internet access.

## 🎯 Why this exists

Phones disappear into couch cushions, laundry, bags, and the general chaos of a small home. Calling a phone is useless when the controller has no service. Methaverse uses a direct Bluetooth Low Energy connection instead.

## 🚧 Current phase — Phase 1 test build

**Release:** [Methaverse 0.1.0](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.1.0)

Implemented:
- Receiver role advertises a Bluetooth LE GATT service.
- Controller role scans for that service and connects.
- First connection requests Android Bluetooth bonding.
- Alarm command characteristic requires an encrypted Bluetooth connection.
- Controller sends alarm-start and alarm-stop commands.
- Receiver raises alarm-stream volume, sounds a repeating tone, and vibrates.
- Stopping the alarm restores the previous alarm-stream volume.
- The local Bluetooth path does not require internet access on either phone.

**CI verification:** GitHub Actions completed successfully; the Gradle build, unit tests, and debug APK assembly passed. The release tag `v0.1.0` was verified to point to the exact source commit used by the build.

**Not yet verified:** Physical-device pairing, reconnection, background survival, screen-off behavior, DND/silent behavior, actual audible volume, and volume restoration on the target Samsung phones. A successful CI build is not proof of these device behaviors.

## 🧭 How to test

1. Install the same debug APK on both Android phones.
2. On the phone you want to find, open Methaverse and tap **MAKE THIS THE PHONE TO FIND**.
3. Keep Bluetooth enabled and leave the receiver's foreground notification active.
4. On the controller phone, tap **FIND / CONNECT TO HER PHONE**.
5. Approve Android's Bluetooth pairing/bonding prompt if shown.
6. When the controller reports that it is paired and connected, tap **SOUND ALARM**.
7. Tap **STOP ALARM** to stop the sound/vibration and restore the previous alarm volume.

Both phones need Bluetooth enabled. The controller can remain completely offline. Grant Nearby Devices and notification permissions when requested.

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
  release-0.1.0.yml
  verify-release-build.yml
  retrieve-release-apk.yml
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

The app has no account, analytics, cloud service, or internet permission. The first connection uses Android Bluetooth bonding; the GATT alarm command requires an encrypted BLE link. Keep the receiver enabled only on devices you trust and use the system pairing flow only with the intended controller.

## 🧪 Validation status

- Source implementation: committed.
- Gradle wrapper: committed.
- Automated unit tests: passed in GitHub Actions.
- Debug APK build: passed in GitHub Actions.
- GitHub Release v0.1.0: published and source-tag mapping verified.
- Physical-device install and behavior: not yet verified.

## 📝 Modifications needed after initial device testing

- [ ] **Fix receiver advertising startup on the phone being found.** During physical testing, starting the receiver failed to start Bluetooth LE advertising. The precise Android error code/cause has not yet been captured; investigate permission handling, GATT server/service registration, and advertiser startup, then expose the actual failure in the app UI rather than relying only on the foreground notification.
- [ ] **Make controller discovery fail visibly instead of searching indefinitely.** After the phones were manually paired, the controller still did not discover a Methaverse receiver and continued scanning without reporting a timeout or actionable failure. Add a bounded scan timeout and clear states for no receiver found, scan failure, and receiver discovery; verify that discovery succeeds only when the receiver's BLE service is actually advertising.
- [ ] **Rename the user-facing app to `Methaverse Pistolwhip'd`** (not just `Methaverse`). Apply the canonical name consistently to the Android app label and relevant in-app branding. Verify the name in the installer, Android Settings > Apps, home screen/launcher, and app drawer. This is a pending modification; it has not been implemented or verified in the current test APK.

## 🗺️ Future possibilities

Potential later additions include proximity feedback, flashlight signaling, configurable alarm patterns, multiple paired controllers/receivers, saved-device management, and other explicitly authorized remote actions. These are future ideas only; they do not expand Phase 1.

## 🙌 Acknowledgments

Built with Android Bluetooth LE, AudioManager, vibration, and foreground-service APIs.

---

Last updated: 2026-12-27
