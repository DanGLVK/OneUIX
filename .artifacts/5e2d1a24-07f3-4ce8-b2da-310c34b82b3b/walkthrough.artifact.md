# Walkthrough - Configurable Memory Usage Viewer

I have implemented configuration options for the memory usage viewer in the Recents page, allowing you to adjust its vertical position and offset from the screen edge.

## Changes Made

### Configuration UI
- Added a "Position" menu (Top/Bottom) to the memory usage setting in the "Other Features" category.
- Added a "Vertical Offset" slider to precisely control the distance from the top or bottom of the screen.
- The configuration options are only visible when the memory usage viewer is enabled.

### Hook Implementation
- **Target SDK 36 (One UI 7.1+):** The memory usage pill now respects the selected gravity (Top/Bottom) and applies the user-defined margin.
- **Target SDK 35 (One UI 7.0):** Added a vertical offset to the memory text views relative to their default position next to the "Clear All" button.

## Files Modified

- [Preference.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/data/Preference.kt): Added `memoryUsageHeight` and `memoryUsagePosition` fields.
- [strings.xml](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/res/values/strings.xml): Added localized strings for the new settings.
- [DetailPaneOther.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/ui/category/DetailPaneOther.kt): Implemented the configuration UI with Compose.
- [Main.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/Main.kt): Passed the settings from the preference provider to the Launcher hook.
- [Launcher.kt](file:///home/dan2/AndroidStudioProjects/OneUIX/app/src/main/java/io/github/soclear/oneuix/hook/Launcher.kt): Updated hook logic to apply the new layout parameters.

## Verification
- Verified that the project builds successfully.
- The UI adapts dynamically to the toggle state.
- Hook parameters are correctly mapped from preferences to the Launcher's `RecentsActivity`.
