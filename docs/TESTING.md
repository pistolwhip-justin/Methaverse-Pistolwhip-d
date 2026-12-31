# Testing and Validation

## Automated v0.2.0 verification — passed
GitHub Actions run [52916632987](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/actions/runs/52916632987) completed successfully on commit `a9ad0c3d7329112e83986f6ee439833ba887f9df`.

- `testDebugUnitTest` passed.
- `assembleDebug` passed.
- APK ZIP integrity check passed.
- SHA-256 generated and independently rechecked against the downloaded workflow artifact.
- GitHub Release v0.2.0 was published with APK and SHA256SUMS assets.
- Tag v0.2.0 resolves to the exact build source commit.

APK SHA-256:
`3f24cf5debf2476ff0e723da0673cf2a631e879d7b0aec9ad34d9abebdbad6ab`

## Unit test coverage
The suite includes command-protocol tests and pure session-aggregation tests verifying that one receiver stopping does not stop another and that a session completes only when all receivers stop.

## Regression checks
- Receiver advertises and reports READY only after Android confirms advertising.
- Existing controller discovers, bonds, and writes the encrypted command characteristic.
- Receiver notifies controller of active/stopped alert state.
- Sound, vibration, screen strobe, torch, and wake lock all stop on remote STOP or screen-off.
- Alarm stop restores the previous alarm-stream volume.
- Receiver preference is persisted only after successful advertising.
- Receiver boot restoration occurs only if saved state was enabled; no alarm starts on boot.
- Control disables local advertising and does not automatically re-enable it on stop.
- Only remembered bonded Methaverse devices are auto-alerted.
- One receiver's stop notification does not stop another; Control remains active until all stop confirmations arrive.
- An unconfirmed/disconnected active receiver remains pending and is retried.
- Control tile tap sends STOP to all active connections.
- Local phone-to-phone behavior remains independent of Wi-Fi, mobile data, and internet.

## Physical-device test matrix — pending
Use Samsung A16 and A17 where possible; record Android and One UI versions.

1. Add both QS tiles, remove/re-add them, and verify labels, icons, system tint, and enabled/disabled states.
2. Enable Receiver from the tile, reboot, and verify advertising resumes only if enabled before reboot.
3. Disable Receiver, reboot, and verify it remains off.
4. Enable Control: verify local advertising stops and does not automatically restart when Control is disabled.
5. Pair phones through the app's initial/manual controller workflow; verify both peers are remembered and can swap roles.
6. Test two or more paired receivers in range: all should alert; stopping one by screen-off must leave the others alerting.
7. Verify Control tile remains active while any receiver is active and turns off only after all receivers stop and the discovery grace period completes.
8. Tap Control during an active session and verify STOP is sent to every connected receiver.
9. Test screen strobe over lock screen with full-screen-intent access granted and denied; test overlay fallback.
10. Press the physical power key during strobe; verify screen-off transition stops sound, vibration, torch, and strobe. Test other screen-off causes to identify false-stop behavior.
11. Test flashlight with camera free and camera busy; failure must not break other alert modes.
12. Test Bluetooth disabled, permissions denied/revoked, one receiver out of range, and one GATT connection failing while another succeeds.
13. Test battery optimization, process recreation, reboot, and network fully disabled.
14. Test one paired phone leaving range during an alert; verify Control does not falsely count it stopped.

## Release verification
The published release is [v0.2.0](https://github.com/pistolwhip-justin/Methaverse-Pistolwhip-d/releases/tag/v0.2.0). The exact APK is independently verified; see [RELEASE.md](RELEASE.md) for direct asset URL and checksum. Physical installation and behavior verification must be reported separately. The release is a debug/sideload test build, not a production-signed distribution.

## Platform limitations
Android TileService lifecycle and OEM refresh cadence may constrain tile blinking. Full-screen-intent access can be denied on Android 14+. Overlay permission may not override every lock-screen restriction. Camera torch control may fail due to missing flash hardware or camera resource contention. Simultaneous BLE connections are hardware/stack-dependent. These checks cannot be marked passed by compilation alone.
