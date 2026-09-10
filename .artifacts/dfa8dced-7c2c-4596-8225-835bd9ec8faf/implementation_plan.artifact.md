# Implementation Plan - Update to Latest Commit & Maintain Custom Compose Codebase

Update the project to the latest commit from `origin/main` (v1.6.0) while preserving and integrating the user's custom Compose-based UI and hooks (including `FakedComposeView`).

## User Review Required

> [!IMPORTANT]
> A significant number of merge conflicts occurred during the `git stash pop` process. I will resolve these by merging upstream features (like Backup/Restore and new translations) with your custom modifications (like the FloatingFeature discovery and extended hook options).

> [!NOTE]
> `FakedComposeView.kt` was found in an untracked directory `a/`. I will move it to the proper package location: `app/src/main/java/io/github/soclear/oneuix/hook/util/FakedComposeView.kt` to ensure it is correctly integrated into the build system.

## Proposed Changes

### Core Build & Configuration
- **[MODIFY] [build.gradle.kts](file:///home/dan2/AndroidStudioProjects/OneUIX/app/build.gradle.kts)**: Merge `localeFilters` (add both `ko` from upstream and `pt-rBR` from custom).
- **[MODIFY] [AndroidManifest.xml](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/AndroidManifest.xml)**: Merge permissions (`WRITE_SECURE_SETTINGS` and `STATUS_BAR_SERVICE`).
- **[MODIFY] [libs.versions.toml](file:///home/dan2/AndroidStudioProjects/OneUIX/gradle/libs.versions.toml)**: Ensure latest dependency versions are kept while maintaining any custom additions.

### Data & Preferences
- **[MODIFY] [Preference.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/data/Preference.kt)**: Merge all new preference fields from both upstream (e.g., `restoreBluetoothStatusBarIcon`, `autoExpandNotifications`) and custom code (e.g., status bar padding, clock formats).

### Hooks & Xposed Integration
- **[MODIFY] [Main.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/Main.kt)**: Resolve conflicts in `handleLoadPackage` to include all new hooks from both versions.
- **[MODIFY] [SystemUI.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/SystemUI.kt)**: Merge upstream fixes/features with custom hooks (e.g., outdoor mode, battery level text, padding adjustments).
- **[NEW] [FakedComposeView.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/util/FakedComposeView.kt)**: Relocate from `a/` to the official codebase.

### UI (Custom Compose Codebase)
- **[MODIFY] [SettingScreen.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/SettingScreen.kt)**: Integrate upstream's Backup/Restore functionality into the custom Material 3 Adaptive layout.
- **[MODIFY] [SettingViewModel.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/SettingViewModel.kt)**: Merge upstream backup/restore logic with custom feature discovery logic.
- **[MODIFY] [ListPaneCategory.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/category/ListPaneCategory.kt)**: Add backup/restore buttons to the list pane as implemented upstream.

## Verification Plan

### Automated Tests
- Run `./gradlew assembleDebug` to ensure the project compiles successfully with all merged changes.
- Check for any lint errors or warnings introduced by the merge.

### Manual Verification
- Verify that the Settings UI opens and correctly displays all categories, including the new "Floating Feature" and "Hooks" sections.
- Test the Backup/Restore functionality added from upstream.
- (If device available) Verify that some of the custom hooks (e.g., status bar padding) are still applied correctly.
