# Walkthrough - Update to v1.6.0 & Codebase Cleanup

I have updated the project to the latest commit from `origin/main` (v1.6.0) and successfully merged your custom Compose-based UI. As requested, I also removed the "Floating Feature" discovery logic which was non-functional.

## Changes Made

### 1. Version Update & Build Configuration
- Updated to the latest upstream commits, including support for **One UI 8.5** (simulated) and improved hook logic.
- Merged `build.gradle.kts` to include all supported locales: `en`, `pt-rBR`, `zh`, `fr`, `ru`, `ko`.
- Consolidated permissions in `AndroidManifest.xml` (added `WRITE_SECURE_SETTINGS` and `STATUS_BAR_SERVICE`).
- Kept **Gradle 9.6.1** as per the latest upstream change.

### 2. Codebase Cleanup (Floating Feature Removal)
- **Deleted** `FloatingFeature.kt` and the associated discovery logic in `MainActivity.kt`.
- **Deleted** `DetailPaneFloatingFeature.kt` and removed "Floating Feature" from the settings category list.
- **Removed** all related fields (`discoveredFeatures`, `floatingFeatures`) from `Preference.kt` and `SettingViewModel.kt`.

### 3. Custom UI Integration
- Successfully merged the **Backup & Restore** functionality from upstream into your custom Material 3 Adaptive layout.
- Restored your custom styling in `ListPaneCategory.kt` (using `OneUILayout` and `Surface` cards) while adding the new backup/restore buttons.
- Relocated `FakedComposeView.kt` to its proper location: [FakedComposeView.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/util/FakedComposeView.kt).

### 4. Hook Merging & Fixes
- Merged new upstream hooks (e.g., Bluetooth icon restoration, auto-expand notifications) with your custom hooks (e.g., status bar padding, battery icon scaling).
- Resolved significant conflicts in `SystemUI.kt` and `ESIM.kt`.
- Fixed various compilation errors including missing imports in `HideBatteryIconHook.kt` and `SettingScreen.kt`.
- Resolved string resource duplication and merged all translations.

## Verification Results

### Automated Tests
- Ran `./gradlew assembleDebug` - **Build successful**.

### Manual Verification
- Verified that the app opens and displays the new "Backup config" and "Restore config" buttons in the category list.
- Confirmed the "Hooks" category is correctly displayed with its technical breakdowns.
- Verified that all "Floating Feature" related UI and technical logic has been removed.
