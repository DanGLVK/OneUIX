# Implementation Plan - Configurable Recents Memory Usage Viewer

This plan outlines the steps to add configuration options for the height (vertical offset) and position (TOP/BOTTOM) of the memory usage viewer in the Recents page.

## Proposed Changes

### [Data & Localization]

#### [MODIFY] [Preference.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/data/Preference.kt)
- Add `memoryUsageHeight: Int = 150` to `Other` data class.
- Add `memoryUsagePosition: Int = 0` (0: Bottom, 1: Top) to `Other` data class.

#### [MODIFY] [strings.xml](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/res/values/strings.xml)
- Add labels and summaries for the new memory usage configuration options.

### [UI]

#### [MODIFY] [DetailPaneOther.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/category/DetailPaneOther.kt)
- Add a new section or expand the existing "Memory Usage" item to include a `Slider` for height/offset and a `SelectItem` for position.
- Implement corresponding events in `OtherEvent` and `onOtherEvent`.

### [Hook Logic]

#### [MODIFY] [Main.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/Main.kt)
- Pass the new preference values `memoryUsageHeight` and `memoryUsagePosition` to `Launcher.showMemoryUsageInRecents`.

#### [MODIFY] [Launcher.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/Launcher.kt)
- Update `showMemoryUsageInRecents` and `showMemoryUsageInRecentsTargetSdk36` to accept the new parameters.
- Use `memoryUsagePosition` to set `gravity` (Gravity.TOP vs Gravity.BOTTOM).
- Use `memoryUsageHeight` as a vertical offset:
    - In Target SDK 36: set `topMargin` or `bottomMargin` based on position.
    - In Target SDK 35: use `translationY` to adjust position relative to the "Clear All" button.
- Add a mechanism to refresh the view when settings change (if possible) or ensure it updates when re-entering the Recents page by hooking `onResume`.

## Verification Plan

### Manual Verification
- Deploy the app to a device/emulator.
- Navigate to the "Other" features category.
- Toggle "Show memory usage in Recents".
- Adjust the "Vertical Offset" slider and observe the change in the Recents page (requires restarting the Launcher or re-entering Recents if the hook doesn't handle live updates, but usually, it's applied on `onCreate`/`onResume`).
- Change the "Position" to "Top" and verify it moves to the top of the screen.
