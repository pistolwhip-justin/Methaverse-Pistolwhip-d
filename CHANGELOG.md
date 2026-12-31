# Changelog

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

## [Unreleased documentation baseline]

### ADDED
- Protocol-aligned project documentation under docs/.
- This versioned changelog and WTFPL license metadata.

### REMOVED
- None.

### MODIFIED
- README reorganized to the mandatory eleven-section repository outline; project state is distinguished from planned features.
