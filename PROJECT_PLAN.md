# 🧭 Methaverse Pistolwhip'd — Requirements & Phase Plan

**Status reviewed:** 2026-12-28  
**Current test release:** [0.1.6 UI design APK](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.1.6)  
**Repository:** https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d

This document records the project scope and the verified state of the implementation. It separates user-approved requirements from implementation details, physical-device results, and items that remain unverified.

## 🎯 Purpose

Find a misplaced phone in a small home when the controller phone has no cellular service or internet connection. The controller must communicate directly with the phone being found; the solution must not depend on Wi-Fi, mobile data, a hotspot, cloud service, or a phone call.

The original use case is a household phone finder: one phone is misplaced, and the other phone is used to make it produce a loud, persistent alarm that can be stopped remotely.

## 📱 Device roles

The current successful physical test used:

- **Samsung A16:** receiver / phone being found / BLE advertiser and GATT server.
- **Samsung A17:** controller / BLE scanner and GATT client.

These are the roles used for the 0.1.5 test reported on 2026-12-28. They describe that test setup; the product roles are receiver and controller.

## ✅ User-approved Phase 1 requirements

1. **Direct local connection:** Use Bluetooth Low Energy between the two Android phones. The controller must be able to operate with no internet, cellular data, Wi-Fi, or hotspot.
2. **Receiver role:** The phone being found can be armed as the receiver and advertises the Methaverse BLE service while hosting its GATT server.
3. **Controller role:** The other phone scans for the Methaverse service, connects, and can issue the alarm commands.
4. **Pairing/security:** Establish Android Bluetooth bonding for the devices and require an encrypted BLE connection for the alarm command.
5. **Find/alarm action:** The controller can remotely start an audible repeating alarm on the receiver.
6. **Volume handling:** Save the receiver's previous alarm-stream volume, raise it to the maximum for the alarm, and restore the previous value when stopped.
7. **Stop action:** The controller can remotely stop the alarm; the alarm is intended to continue until stopped.
8. **Reliability context:** The receiver may be out of sight and its screen may be off or the phone may be in a power-saving state. These conditions need physical testing; source code or CI alone cannot establish behavior.
9. **UI decisions already made:** Pure OLED-black background, white text, Android system font (so the phone's selected system font is respected), and the screen content shifted downward by 30 physical pixels.
10. **App identity:** User-facing/system-visible name is **Methaverse Pistolwhip'd**.

## 🚫 Scope boundaries and exclusions

- No internet, cloud, account, Wi-Fi, hotspot, or cellular dependency for the controller-to-receiver command path.
- No general-purpose remote-control system. The accepted purpose is finding the phone.
- No extra remote commands or assistant-proposed feature expansion without explicit user approval.
- Flashlight signaling has not been approved as a requirement and is not implemented.
- No new repository, fork, or alternate project identity; continue in the existing repository.
- Do not change the BLE service/command UUIDs, Android application ID, or namespace without a demonstrated technical need and explicit review.

### Vibration note

The current receiver implementation vibrates during the alarm. Earlier discussion treated vibration/flash as optional or deferred rather than a separate required feature. Vibration is present in the code, but it should not be used as a reason to add more alert modes or expand scope. The core acceptance path is the audible alarm and remote stop.

## 🏗️ Current architecture

- Android app written in Kotlin.
- Receiver: foreground service, BLE GATT server, connectable BLE advertiser.
- Controller: BLE scanner using Android's system-managed PendingIntent scan delivery; scans without a hardware UUID filter and locally matches the exact Methaverse service UUID.
- GATT command characteristic is configured with encrypted write permission.
- Commands are a one-byte start/stop protocol.
- Receiver alarm uses the Android alarm audio stream, repeating tone generation, and vibration; the previous alarm-stream volume is saved in memory and restored by the stop handler.
- No internet permission is declared in the Android manifest.

### Reconnection behavior and approved future requirement

Android bonding is requested for a first connection, and an already bonded device can proceed directly to GATT service discovery when found again. In 0.1.6, the controller switch still starts the existing user-initiated BLE scan; it does not automatically reconnect after a disconnect or app restart.

**User decision recorded 2026-12-28:** Automatic reconnection to the previously paired/selected receiver when it returns within Bluetooth range is approved. Its interaction model and user experience are intentionally deferred until the development phase after the immediate UI design phase. Do not implement auto-reconnection or invent its UX in 0.1.6.

## 📊 Phase 1 status

### Implemented and CI-verified

- BLE receiver advertising and GATT service registration.
- BLE controller discovery and exact service UUID matching.
- PendingIntent-based scan result delivery (0.1.5).
- Android bonding flow and encrypted command characteristic.
- Remote alarm start and stop commands.
- Alarm stream volume save/maximize/restore logic.
- Repeating tone and vibration implementation.
- OLED-black / white / system-font UI and 30px vertical offset.
- 0.1.5 Gradle unit-test task, debug APK assembly, APK archive integrity, release publication, and exact source-tag verification all passed in GitHub Actions.

### Physically confirmed by the user

On 2026-12-28, with the A16 as receiver and A17 as controller:

- Receiver advertising reached READY.
- A17's nRF Connect scanner received the A16's Methaverse BLE advertisement and service UUID.
- Methaverse on the A17 discovered the receiver.
- The controller connected to the receiver.
- The user successfully started and stopped the alarm remotely.

This confirms the core discovery → connection → alarm start/stop path on the tested phones. It does not by itself verify every environmental and recovery condition below.

### Remaining Phase 1 acceptance checks

| Check | Current status |
|---|---|
| Controller works with Wi-Fi and mobile data disabled | Not yet confirmed |
| Previous alarm volume is restored to its exact prior level | Code implements it; physical result not separately confirmed |
| Receiver remains available with screen off / app backgrounded | Not yet confirmed |
| Behavior under Samsung power-saving / battery optimization | Not yet confirmed |
| Reconnection after an unexpected disconnect | Manual rescan path exists; field behavior not yet confirmed |
| Reconnection after controller app restart | Not yet confirmed |
| Practical range in the intended home | Not yet confirmed |
| DND / silent-mode behavior | Not yet confirmed |
| Installer, Settings, launcher, and app-drawer label | Source label is set; all surfaces not yet physically checked |

### Phase 1 completion gate

Phase 1 is complete only when the core flow remains reliable under the required operating conditions, and the remaining acceptance checks above are either verified or explicitly dispositioned by the user. Any ambiguity about automatic versus manual remembered reconnection must be resolved before claiming that requirement complete.

## 🧪 Build and release

- JDK 17, Android SDK 35, Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21.
- Run: `./gradlew --no-daemon testDebugUnitTest assembleDebug`
- APKs are debug/sideload test builds, not production-signed releases.
- Each version is published through its dedicated GitHub Actions workflow to a versioned GitHub Release.
- The 0.1.5 release workflow run succeeded: [GitHub Actions run 52253237709](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/actions/runs/52253237709).
- The v0.1.5 tag resolves to the workflow's exact source commit: `e84addf633920acb18a72662461540fdc5a0368b`.
- The current main branch also contains the subsequent README verification commit; that later documentation commit is not the APK's source commit.

## 🎨 Immediate next phase — UI design pass (0.1.6)

**Scope:** UI presentation and control affordances only. Preserve the working BLE discovery, connection, pairing, and alarm command path. Do not implement automatic reconnection in this phase.

### User-approved visual requirements

1. Move the content lower on the screen and use Samsung One UI settings-like margins, line lengths, line spacing, and row spacing.
2. Replace action buttons with settings-style toggles; match Samsung Settings switch sizing and colors as closely as practical.
3. Use system-selected font family and font scaling, with One UI-like text sizes and weights.
4. Main screen should resemble a Samsung One UI 9 Settings page in dark mode, retaining the established OLED-black background.
5. Receiver toggle label: **Allow the Methaverse to be Pistolwhip'd to return this phone**.
6. Controller toggle label: **Permanently connect to ether-traveling phone**. In 0.1.6 this still invokes the existing manual scan/connect behavior; automatic reconnection is not included yet.
7. App title: **Methaverse Pistolwhip'd**, in proper case, positioned and sized like a Samsung Settings page heading.
8. Convert the alarm start/stop controls into a single alarm toggle.

### 0.1.6 design-phase acceptance gate

- [x] App title is proper case and source layout uses a large One UI settings-page heading treatment.
- [x] Receiver, controller, and alarm actions are implemented as native Android switches rather than buttons.
- [x] Tapping a setting row as well as its switch changes its state in the implementation.
- [ ] Toggle size, active/inactive colors, row spacing, margins, and dividers are consistent with the intended One UI settings aesthetic.
- [x] System font selection and Android font scaling are respected through the platform default typeface and sp sizing.
- [ ] Receiver on/off still starts/stops advertising correctly.
- [ ] Controller toggle still discovers/connects using the proven 0.1.5 BLE scan implementation.
- [ ] Alarm toggle still starts/stops the remote alarm.
- [x] No automatic reconnect behavior is introduced in this phase.
- [x] README and release notes describe the delivered UI and deferred automatic-reconnect behavior.

### 0.1.6 automated release verification

- [x] GitHub Actions run [52258720485](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/actions/runs/52258720485) completed successfully.
- [x] `testDebugUnitTest` and `assembleDebug` passed.
- [x] APK archive integrity check passed.
- [x] v0.1.6 tag resolves to the exact build commit `e871bd69b006107256ef17837f2780b666bfcb4e`.
- [x] Published APK was retrieved and SHA-256 matched the release checksum: `f314568b3aabec020bd55d58d5d7963347c18be0e5f44bf58172672f743b28e0`.
- [ ] Install and physically validate the redesigned UI and receiver/controller/alarm switches on the Samsung A16 and A17. CI cannot verify the actual One UI visual match or device interactions.

### Deferred to the development phase after this design phase

Implement the approved automatic reconnection requirement and determine its user experience at that time. The controller should automatically reconnect to the remembered receiver when it returns within Bluetooth range after the initial pairing/selection. The exact UI states, persistence rules, background behavior, and user controls remain intentionally undecided until that later phase.

## 🧱 Later phases

No additional product scope for Phase 2 or beyond is approved in the available project record. Do not invent a feature roadmap. Once Phase 1's acceptance gate is closed, define any later phase from explicit user decisions.

---

Last reviewed: 2026-12-28
