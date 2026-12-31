# Testing and Validation

## Automated baseline
Run:

```bash
./gradlew --no-daemon testDebugUnitTest assembleDebug
```

The current unit-test suite covers command protocol logic. The workflow must also verify the APK exists and is a valid ZIP archive, calculate SHA-256, and verify the release tag resolves to the exact build commit.

## Regression checks
- Receiver starts advertising and reports READY only after Android confirms advertising.
- Controller discovers the exact service UUID, connects, bonds if needed, and discovers the encrypted command characteristic.
- START_ALARM and STOP_ALARM continue to work.
- Alarm stop restores the previous alarm-stream volume.
- Existing UI remains usable and permissions are handled with actionable errors.
- Operation remains independent of internet, Wi-Fi, and mobile data.

## Device validation
Physical-device checks are required for Bluetooth behavior, Samsung background/battery restrictions, screen-off behavior, flashlight availability, lock-screen presentation, Quick Settings tile lifecycle, and simultaneous BLE connections. Record phone model, Android/One UI version, app version, steps, expected result, actual result, and evidence.

## Limitations
A successful Gradle task, APK assembly, or emulator run does not prove Bluetooth radio behavior, camera torch access, wake/lock-screen behavior, or OEM-specific Quick Settings presentation. Mark those checks unverified until physically exercised.
