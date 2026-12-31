# 📱 Methaverse Pistolwhip'd

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white) ![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white) ![Test Release](https://img.shields.io/badge/test%20release-v0.2.0-blue) ![License](https://img.shields.io/badge/license-WTFPL-brightgreen)

A local-first Android phone finder. Methaverse uses Bluetooth Low Energy so one Android phone can make another phone sound an alarm without cellular service, Wi-Fi, or an internet connection.

## 🎭 Background

Phones have an irritating habit of disappearing into cushions, bags, laundry, and other places where calling them is useless. Methaverse provides a direct phone-to-phone Bluetooth path instead of depending on a phone call, cloud service, or network connection.

- 📡 **Direct BLE:** controller-to-receiver communication stays local.
- 🔒 **Bonded connection:** alert commands and receiver-state notifications use the encrypted Methaverse GATT service.
- 🖤 **One UI-inspired interface:** OLED-black screen, system typography, and settings-style controls.
- 🧭 **Quick Settings controls:** separate Receiver and Control tiles let either phone switch roles.
- 🧪 **Test-first releases:** debug APKs are built and published through GitHub Actions.

## 🌌 Roadmap Summary

**v0.2.0 test release published:** separate Receiver and Control Quick Settings tiles; persisted receiver enablement with conditional reboot restoration; remembered device registry; multi-receiver controller scanning; independent receiver alert-state notifications; white/black screen strobe; best-effort flashlight strobe; screen-off stop; full-screen notification and overlay fallback; existing sound/vibration alarm retained.

GitHub Actions run **52916632987** passed unit tests, debug APK assembly, APK ZIP integrity validation, SHA-256 generation, release publication, and tag-to-source-commit verification. The APK's SHA-256 was independently rechecked after downloading the workflow artifact. This is automated build verification, not physical-device validation.

**Known deviations/limitations:** the requested IconScout asset pages could not be retrieved for exact artwork/license verification, so the test build uses app-owned monochrome antenna/search vector approximations. Android may restrict full-screen presentation, overlays, camera torch use, and simultaneous BLE connections. The Control tile's blink animation is best-effort while Quick Settings is visible.

## 📂 Repo Structure

```text
/
├── app/                         Android application source and tests
├── gradle/                      Gradle wrapper
├── .github/workflows/           CI and versioned release workflows
├── docs/
│   ├── AGENTS.md
│   ├── ARCHITECTURE.md
│   ├── CONTRIBUTING.md
│   ├── DECISIONS.md
│   ├── DEVELOPMENT_PLAN.md
│   ├── RELEASE.md
│   ├── TESTING.md
│   └── ARCHIVE/                 Conversation pointer archive (pending setup)
├── CHANGELOG.md
├── LICENSE
├── LICENSE.svg
└── README.md
```

## ⚙️ How to Use

**Test release:** [Methaverse Pistolwhip'd 0.2.0](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.2.0)

1. Install the same 0.2.0 debug APK on each Android phone.
2. Add **Methaverse Receiver** and **Methaverse Control** to Quick Settings.
3. On the phone to find, enable Receiver. Grant Nearby Devices, notifications, camera (for flashlight), and the requested lock-screen/overlay special access as applicable.
4. On the controller, use the existing app screen's Controller switch for initial pairing with each phone. After bonding and a command exchange, both phones remember each other.
5. Enable Control in Quick Settings. It searches for remembered paired Methaverse phones and starts the alert on every discovered match.
6. Turn off a receiver's screen to stop that receiver's sound, vibration, flashlight, and screen strobe. Other receivers continue. Control turns off after all receivers confirm stop and the short additional-device discovery window completes.
7. Tap Control while active to request stop from all alerting receivers. Turning Control off does not re-enable advertising on the controller; explicitly enable Receiver again when desired.

Both phones require Bluetooth. The controller does not require Wi-Fi, mobile data, or internet. Exact menu wording and permission availability vary by Android/One UI version.

**Build prerequisites:** JDK 17, Android SDK platform 35, Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21.

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

## 📝 Contributing

1. Review [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), and [docs/TESTING.md](docs/TESTING.md).
2. Create a focused branch from the current default branch.
3. Keep changes limited to an approved requirement and add or update tests.
4. Run the documented Gradle checks.
5. Update the README, CHANGELOG, and affected docs in the same change.
6. Open a pull request with the behavior changed, tests run, and device-only checks still needed.

## 💬 Contact Info

No separate public contact channel has been designated for this project. Use the repository's [GitHub Issues](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/issues) for project questions and defect reports.

## 📜 License

Original project material is licensed under the [WTFPL](LICENSE). Third-party components remain subject to their respective licenses and notices.

![WTFPL](LICENSE.svg)

## ⚠️ Disclaimer

Methaverse is experimental Android software distributed as debug test builds. BLE concurrency, background execution, reboot restoration, lock-screen presentation, flashlight access, and battery restrictions vary by Android version and device manufacturer. A successful build or automated test does not establish physical-device compatibility. Review permissions before enabling features and do not rely on the app as a safety or emergency system.

## 🙏 Acknowledgments

Built on Android Bluetooth LE, Android Quick Settings TileService, CameraManager torch APIs, Kotlin, Gradle, and GitHub Actions. Thanks to the Android platform and open-source toolchain maintainers.

## Footer

Last updated: 2026-12-31.
