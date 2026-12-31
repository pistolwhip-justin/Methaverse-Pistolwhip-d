# Testing and Validation

## Existing v0.1.6 baseline
Run:

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The existing unit suite covers command protocol logic. v0.1.6 CI passed unit tests, debug APK assembly, archive integrity, and release tag/source verification. The core v0.1.5 BLE remote alarm flow was physically confirmed by the user on Samsung A16/A17. The v0.1.6 redesigned UI still requires physical validation.

## v0.2.0 automated test requirements
- Receiver preference is persisted only after successful advertising activation.
- Receiver preference is cleared when Receiver is intentionally disabled or Control mode disables local advertising.
- Boot recovery starts advertising only when the saved receiver state is enabled and never starts an alarm.
- Command and receiver-status protocol values are stable and correctly encoded.
- Pairing registry adds/removes devices safely and supports either role.
- Multi-receiver session aggregation remains active until every receiver is confirmed stopped; one receiver stop must not stop another.
- Unknown/unpaired advertisers are ignored.
- Control cancellation sends stop to each active receiver and does not re-enable local advertising.
- State transitions cover no receiver found, connect failure, disconnect before stop confirmation, duplicate notifications, and receiver disappearance.
- Alarm stop restores previous alarm volume and always cancels vibration, screen strobe, torch, and wake locks even when one component fails.

## Physical-device test matrix
Use Samsung A16 and A17 where possible; record Android and One UI versions.

1. Add both QS tiles, remove/re-add them, and verify labels/icons and active/inactive tint.
2. Enable Receiver from the tile, reboot, and verify advertising resumes only if enabled before reboot.
3. Disable Receiver, reboot, and verify it remains off.
4. Enable Control: verify local advertising stops and does not automatically restart when Control is disabled.
5. Pair two phones, swap receiver/controller roles, and verify remembered pairing in both directions.
6. Test multiple paired receivers in range: all should alert; stopping one by screen-off must leave others alerting.
7. Verify Control tile remains on while any receiver is active and turns off only after all stop notifications arrive.
8. Tap Control during an active alert session and verify stop is sent to all active receivers.
9. Test screen strobe over lock screen with full-screen-intent access granted and denied; test overlay fallback where available.
10. Press the physical power key during strobe; verify screen-off transition stops sound, vibration, torch, and strobe. Also test other screen-off causes to document false-stop behavior.
11. Test flashlight on/off with camera free and camera busy; failure must not break other alert modes.
12. Test Bluetooth disabled, permissions denied/revoked, one receiver out of range, and one GATT connection failing while another succeeds.
13. Test battery optimization, app process recreation, reboot, and network fully disabled.

## Release verification
The versioned GitHub Actions workflow must:
- run unit tests and assemble the debug APK;
- validate the APK archive and calculate SHA-256;
- publish APK and checksum as immutable GitHub Release assets;
- verify the release tag resolves to the exact build commit;
- upload the exact APK as a short-lived workflow artifact for in-chat retrieval.

After CI, retrieve the published APK, independently inspect archive integrity and SHA-256, and verify the direct release asset URL. Physical installation and behavior verification must be reported separately.

## Platform limitations
Android TileService lifecycle and OEM refresh cadence may constrain tile blinking. Full-screen-intent access can be denied on Android 14+. Camera torch control may fail due to missing flash hardware or camera resource contention. Simultaneous BLE connections are hardware/stack-dependent. These checks cannot be marked passed by compilation alone.
