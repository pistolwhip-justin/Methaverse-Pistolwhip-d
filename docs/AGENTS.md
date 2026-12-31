# Repository Agent Instructions

## Authoritative context
- Follow the current global standard in `pistolwhip-justin/development-protocols-n-assets/DEVELOPMENT_PROTOCOLS.md`.
- Read this repository's [README](../README.md), [architecture](ARCHITECTURE.md), [development plan](DEVELOPMENT_PLAN.md), [testing plan](TESTING.md), and [decisions](DECISIONS.md) before substantial changes.
- Preserve approved requirements and exclusions. Do not add product features without approval.
- Do not claim a behavior is tested unless the evidence exists. Separate CI, installation, and physical-device results.
- Keep the root README, CHANGELOG, and affected docs synchronized in every phase.
- Never commit credentials, signing keys, passwords, conversation transcripts, or private conversation material.
- Android releases must use a versioned GitHub Release, verify the exact source tag and APK checksum, and attach the actual APK in chat when delivering it.

## Project constraints
- Continue in the existing repository; do not create a replacement repository.
- Preserve the BLE service UUID, command UUID, application ID, and namespace unless a demonstrated need and explicit approval justify a change.
- Keep local phone-to-phone operation independent of internet, Wi-Fi, and mobile data.
- Follow the One UI-inspired OLED-black interface direction.
- Treat unimplemented roadmap items as planned, not delivered.
