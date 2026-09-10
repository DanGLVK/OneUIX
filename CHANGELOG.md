# Changelog

All notable changes to this project will be documented in this file.

## [1.3.0] - 2026-05-15

### Added
- **Android System Enhancements**:
  - Added support for 180° rotation on phones (Allow all rotation angles).
  - Added 'Lift FCM network limit' to bypass regional throttling of GMS/FCM push notifications.
- **System UI Customization**:
  - Added battery level text next to the battery icon (One UI 7.0+).
  - Added workaround for physical eSIM adapters to hide inactive SIM icons.
  - Added option to hide the Data Usage bar in the Quick Settings panel.
  - Added 'Disable notification grouping' to prevent merging icons from the same app.
  - Added 'Hide ongoing activity' for specific media player packages.
  - Added 'Enable notification expansion animation' for forced full animations.
- **System Settings**:
  - Added 'Unlock Outdoor mode' toggle in brightness settings.
  - Added 'Spoof phone status as Official' to bypass system integrity checks.
- **Samsung Browser**:
  - Added 'Redirect Custom Tab' to force links to open in the full Samsung Internet browser.
- **Technical**:
  - Integrated `ONE_UI_VERSION` detection for version-specific hooks.
  - Added `ESIM.kt` and `SMCN.kt` hook logic classes.
  - Added stubs for `SystemProperties` and `Samsung Global Actions API`.

### Updated
- Updated Gradle to 9.5.1.
- Updated Android Gradle Plugin to 9.2.1.
- Updated Kotlin to 2.3.21.
- Updated Compose BOM to 2026.05.00.
- Updated target SDK to 37 and Java version to 25.
- Improved 'Hide Quick Settings Labels' logic.
- Improved 'Set Custom Carrier Name' stability.
- Updated translations for English, Chinese, French, and Portuguese (Brazil).

### Fixed
- Fixed `setCustomCarrierName` field access errors in newer SystemUI versions.
- Fixed `restart_recovery` and `restart_download` failures when no background process is running.
- Fixed layout issues with `QSShortenDate` (Lunar calendar) on One UI 7.0.

---

## [1.2.0] - 2026-04-10

### Added
- Added 'Hide search bar' on the app screen for Launcher.
- Added 'Remove bottom-right shortcut badge' for Launcher icons.
- Added 'Watch pairing' tweaks for regional and connection mode bypass.

### Fixed
- Adapted `SmartViewLargeTileBar` hook for One UI 7.0 compatibility.
- Resolved various lint and string formatting errors.

---

## [1.1.0] - 2026-03-20

### Added
- Added 'Reboot System UI' button in the dashboard.
- Added 'Set custom carrier name' support.
- Added 'Battery icon width and height scaling'.
- Added 'Call & Text on other devices' (CMC) support.
- Added 'S Pen' Google Translate integration.

### Updated
- Optimized performance for various hooks.
- Refactored Health Monitor logic and UI icons.
