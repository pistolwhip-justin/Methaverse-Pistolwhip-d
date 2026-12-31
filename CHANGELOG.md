# Changelog

## [0.2.0] — 2026-12-31

### ADDED
- Receiver and Control Quick Settings tiles with enabled/searching/active state handling.
- Persisted receiver role state and conditional advertising restoration after device reboot.
- Remembered paired-device registry with symmetric role reuse.
- Multi-receiver controller scanning, GATT connections, alert-state notifications, and per-receiver stop aggregation.
- White/black lock-screen strobe activity, screen-off stop handling, high-priority full-screen notification, overlay fallback, and best-effort flashlight strobe.
- Automated test coverage for independent receiver session aggregation.
- Dedicated feature verification and immutable v0.2.0 release workflows.
- Release verification record and delivery instructions.

### REMOVED
- None.

### MODIFIED
- Extends the existing Methaverse GATT service with a receiver alert-state notification characteristic while preserving the existing service and command UUIDs.
- Control mode disables local receiver advertising and does not automatically re-enable it when Control ends.
- README, architecture, development plan, testing, decisions, and release documentation updated to describe the v0.2.0 implementation and its validation status.

## [0.1.6] — 2026-12-28

### ADDED
- One UI-inspired settings screen and native receiver, controller, and alarm switches.
- README release/build and validation information.

### REMOVED
- None.

### MODIFIED
- Replaced the prior main-screen action-button presentation with settings-style switches while retaining the existing BLE command path.

## [0.1.5] — 2026-12-27

### ADDED
- System-managed PendingIntent BLE scan result delivery and scan diagnostics.

### REMOVED
- None.

### MODIFIED
- Controller discovery uses Android-managed scan broadcasts and locally matches the Methaverse service UUID.

## [0.1.4 and earlier]

### ADDED
- Initial Android BLE phone-finder implementation, receiver advertising, controller discovery/connection, pairing, encrypted alarm commands, repeating alarm, and vibration.

### REMOVED
- None recorded in the available project history.

### MODIFIED
- Earlier BLE scan and callback implementations were iterated to resolve Samsung device scan-result delivery.
