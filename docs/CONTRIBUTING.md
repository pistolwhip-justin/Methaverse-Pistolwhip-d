# Contributing

## Environment
- JDK 17
- Android SDK platform 35
- Gradle Wrapper 8.9
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21

## Workflow
1. Create a focused branch from the current default branch.
2. Make a small change tied to an approved requirement.
3. Add or update unit tests for protocol logic and other testable behavior.
4. Run:

   ```bash
   ./gradlew --no-daemon testDebugUnitTest assembleDebug
   ```

5. Review the diff for permission, lifecycle, battery, Bluetooth, and security implications.
6. Update README, CHANGELOG, and affected documentation.
7. Open a pull request describing behavior, test results, and remaining physical-device checks.

## Conventions
- Kotlin and Android platform APIs; avoid unnecessary dependencies.
- Preserve existing BLE UUIDs and encrypted command behavior.
- Use explicit runtime permission checks and actionable error messages.
- Keep receiver/controller behavior independent of network access.
- Do not include generated APKs or secrets in source control; APKs belong on versioned GitHub Releases.
