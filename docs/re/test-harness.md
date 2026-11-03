# Test Harness for Ported Features

## Purpose
Verify that OneUIX's ported features behave as close as possible to the original Samsung implementation.

## EdgeLighting Plus

### Double tap to open app
**Original behavior:**
- `popup_single_tab_preference` (SharedPreferences in edgelightingplus app) = true
- → `isDisableSingleTap` = true in content provider bundle
- → `NotificationEffect.mIsSingleTapDisabledForEdgeLightingPlus` = true
- → `onSingleTapConfirmed` skips `launchPendingIntent()` (single tap does nothing)
- → User must double-tap to open the app

**OneUIX behavior:**
- `preference.systemUI.aod.edgeLightingDoubleTapToOpenApp` = true
- → `EdgeLighting.setDoubleTapToOpenApp(true)` called in Main.kt
- → Hooks `EdgeLightingDialog.makeEffectType`
- → Forces `mIsSingleTapDisabledForEdgeLightingPlus = true` on returned NotificationEffect

**Verification steps:**
1. Enable "Double tap to open app" in OneUIX
2. Restart SystemUI (`adb shell su -c killall com.android.systemui`)
3. Trigger an edge lighting notification
4. Single-tap the edge lighting → app should NOT open
5. Double-tap the edge lighting → app should open
6. Check logcat: `EdgeLighting: double-tap-to-open-app hooked`

**Logcat verification:**
```
adb logcat -s OneUIX | grep -i "EdgeLighting"
```
Expected: `EdgeLighting: double-tap-to-open-app hooked`

### Show bright on when off screen
**Original behavior:**
- `aod_brightness_preference` (SharedPreferences) = true
- → `Settings.Global.putInt("edge_lighting_aod_brightness", 1)`

**OneUIX behavior:**
- `preference.systemUI.aod.edgeLightingShowBrightWhenOffScreen` = true
- → `EdgeLighting.setShowBrightWhenOffScreen(true)` called in Main.kt
- → `Settings.Global.putInt(contentResolver, "edge_lighting_aod_brightness", 1)` via afterAttach

**Verification steps:**
1. Enable "Show bright on when off screen" in OneUIX
2. Restart SystemUI
3. Turn off screen (AOD mode)
4. Trigger edge lighting → should show at full brightness
5. Check setting: `adb shell settings get global edge_lighting_aod_brightness` → should return `1`

## Home Up - Hide Page Indicator

### Original behavior
- `HomeUpDataSource.getHideHomePageIndicatorData()` returns `StateFlow<HideHomePageIndicatorData>`
- `WorkspacePageIndicatorViewModel.r` (boolean) tracks hidden state
- When flow emits `enabled=true`: sets `r=true`, calls `c(true, true)` → hides indicator
- When flow emits `enabled=false`: sets `r=false`, calls `c(false, true)` → shows indicator

**OneUIX approach (planned):**
- Hook `WorkspacePageIndicatorViewModel` to force `r = true` and call `c(true, true)`

**Verification steps:**
1. Enable "Hide page indicator" in OneUIX
2. Restart launcher (`adb shell su -c killall com.sec.android.app.launcher`)
3. Swipe between home pages → page indicator dots should be invisible
4. Check logcat for hook registration

## General Test Procedure

For each ported feature:
1. Toggle the feature ON in OneUIX app
2. Restart the target process (SystemUI or launcher)
3. Verify the behavior matches the original
4. Toggle OFF, restart, verify behavior reverts
5. Check logcat for hook registration and any errors

## Logcat Commands

```bash
# All OneUIX logs
adb logcat -s OneUIX

# Filter for specific feature
adb logcat -s OneUIX | grep -i "EdgeLighting\|page indicator\|hide badge"

# Check global settings
adb shell settings get global edge_lighting_aod_brightness
```
