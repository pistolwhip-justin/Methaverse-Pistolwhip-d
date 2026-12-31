# Release and Delivery

## Current release

- Version: v0.2.0 (pre-release test build)
- Tag: `v0.2.0`
- Source commit: `a9ad0c3d7329112e83986f6ee439833ba887f9df`
- GitHub Actions run: [52916632987](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/actions/runs/52916632987)
- Release page: https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.2.0
- Direct APK: https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/download/v0.2.0/Methaverse-Pistolwhipd-0.2.0-debug.apk
- Checksum asset: https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/download/v0.2.0/SHA256SUMS.txt

## Verified APK

Filename: `Methaverse-Pistolwhipd-0.2.0-debug.apk`

Size: 866,650 bytes.

SHA-256:

```text
3f24cf5debf2476ff0e723da0673cf2a631e879d7b0aec9ad34d9abebdbad6ab
```

The release workflow ran `testDebugUnitTest assembleDebug`, validated the APK as a ZIP archive, calculated SHA-256, uploaded the APK and checksum, and verified the v0.2.0 tag resolves to the exact source commit. The downloaded workflow artifact was independently checked: APK archive integrity passed and its SHA-256 matched the checksum asset.

## Release process

The version-specific workflow `.github/workflows/release-0.2.0.yml` runs on main-branch pushes and manual dispatch. It refuses to overwrite an existing v0.2.0 release or reuse an existing tag without the expected assets. It publishes the debug APK and checksum as a GitHub pre-release and uploads the exact APK as a short-lived workflow artifact for in-chat delivery.

Never overwrite a published release asset. A fix after v0.2.0 requires a new version and release tag.

## Distribution notes

This is a debug/sideload test APK, not a production-signed build. Install the same version on all phones being tested. Android permission, lock-screen, flashlight, Quick Settings, BLE concurrency, and reboot behavior require physical-device testing. Automated CI does not verify hardware behavior.
