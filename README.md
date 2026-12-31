# 📱 Methaverse Pistolwhip'd

![Android](https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white) ![Kotlin](https://img.shields.io/badge/language-Kotlin-7F52FF?logo=kotlin&logoColor=white) ![Release](https://img.shields.io/badge/test%20release-v0.1.6-blue) ![License](https://img.shields.io/badge/license-WTFPL-brightgreen)

A local-first Android phone finder. Methaverse uses Bluetooth Low Energy so one Android phone can make another phone sound an alarm without cellular service, Wi-Fi, or an internet connection.

## 🎭 Background

Phones have an irritating habit of disappearing into cushions, bags, laundry, and other places where calling them is useless. Methaverse provides a direct phone-to-phone Bluetooth path instead of depending on a phone call, cloud service, or network connection.

- 📡 **Direct BLE:** controller-to-receiver communication stays local.
- 🔒 **Bonded connection:** the alarm command characteristic requires an encrypted Bluetooth connection.
- 🖤 **One UI-inspired interface:** OLED-black screen, system typography, and settings-style controls.
- 🧪 **Test-first releases:** debug APKs are built and published through GitHub Actions.

## 🌌 Roadmap Summary

**Delivered through v0.1.6:** BLE receiver advertising, controller discovery, pairing/bonding, encrypted alarm commands, audible alarm and vibration, and the Samsung One UI-inspired settings screen. The v0.1.5 BLE discovery and remote alarm path was physically tested by the user on Samsung A16/A17 devices. The v0.1.6 build and unit-test workflow passed; its redesigned UI still needs physical validation.

**Approved next development:** restore receiver advertising after reboot only when it was enabled before reboot; add separate Receiver and Control Quick Settings tiles; support remembered, symmetric pairing with multiple devices; alert all paired advertisers discovered by a controller; add screen and flashlight strobing; stop each receiver independently on screen-off; synchronize controller state until every receiver in the active session has stopped.

These next features are planned, not delivered in v0.1.6. See [docs/DEVELOPMENT_PLAN.md](docs/DEVELOPMENT_PLAN.md) and [docs/DECISIONS.md](docs/DECISIONS.md).

## 📂 Repo Structure

```text
/
├── app/                         Android application source and tests
├── gradle/                      Gradle wrapper
├── .github/workflows/           GitHub Actions build/release workflows
├── docs/
│   ├── AGENTS.md
│   ├── ARCHITECTURE.md
│   ├── CONTRIBUTING.md
│   ├── DECISIONS.md
│   ├── DEVELOPMENT_PLAN.md
│   ├── TESTING.md
│   └── ARCHIVE/                 Conversation pointer archive (pending setup)
├── CHANGELOG.md
├── LICENSE
├── LICENSE.svg
└── README.md
```

## ⚙️ How to Use

**Current test release:** [Methaverse Pistolwhip'd 0.1.6](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.1.6)

1. Download the APK asset from the release page and install it using Android's package installer. It is a debug/sideload build, not a production-signed distribution.
2. On the phone to find, enable the receiver setting and grant Nearby Devices permissions.
3. On the controller, enable the controller setting and grant Nearby Devices and, on supported Android versions, Location permission for BLE scan delivery.
4. Approve Android Bluetooth pairing if requested.
5. Start and stop the remote alarm using the alarm switch.

Both phones require Bluetooth. The controller does not require Wi-Fi, mobile data, or internet.

**Build prerequisites:** JDK 17, Android SDK platform 35, Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21.

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

## 📝 Contributing

1. Review [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), and [docs/TESTING.md](docs/TESTING.md).
2. Create a focused branch from the current default branch.
3. Keep changes limited to an approved requirement and add or update tests.
4. Run the documented Gradle checks.
5. Update the README, CHANGELOG, and affected documents in the same change.
6. Open a pull request with the behavior changed, tests run, and device-only checks still needed.

## 💬 Contact Info

No separate public contact channel has been designated for this project. Use the repository's [GitHub Issues](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/issues) for project questions and defect reports.

## 📜 License

Original project material is licensed under the [WTFPL](LICENSE). Third-party components remain subject to their respective licenses and notices.

![WTFPL](LICENSE.svg)

## ⚠️ Disclaimer

Methaverse is experimental Android software distributed as debug test builds. Bluetooth behavior, background execution, lock-screen presentation, flashlight access, and battery restrictions vary by Android version and device manufacturer. A successful build or automated test does not establish physical-device compatibility. Review permissions before enabling features and do not rely on the app as a safety or emergency system.

## 🙏 Acknowledgments

Built on Android Bluetooth LE, Android foreground services, Kotlin, Gradle, and GitHub Actions. Thanks to the Android platform and open-source toolchain maintainers.

## Footer

Last updated: 2026-12-31.
