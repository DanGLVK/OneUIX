# EdgeLighting+ (com.samsung.android.edgelightingplus) Reverse Engineering

## APK
- Path: `/home/dan2/AndroidStudioProjects/OneUIX/com.samsung.android.edgelightingplus_8.0.00.1-...apk`
- Decompiled: `/tmp/opencode/decompile/edgelight/src/`
- Version: 8.0.00.1

## Preference Keys → System Settings/Bundle Fields

| Preference Key | Bundle Field / System Setting | Feature |
|---|---|---|
| `popup_single_tab_preference` | `isDisableSingleTap` (bundle) | Double tap to open app |
| `popup_swipe_down_preference` | `isDisableSwipeDown` (bundle) | Disable swipe-down to dismiss |
| `aod_preference` | `isUsedOnlyAOD` (bundle) | Show only on AOD |
| `aod_brightness_preference` | `edge_lighting_aod_brightness` (global setting) | Show bright on when off screen |
| `app_icon_preference` | `isUsedAppIcon` (bundle) | Use app icon |
| `custom_effect_preference` | `isUsingCustomEffect` (bundle) | Custom effect |
| `special_effect_preference` | (bundle) | Special effect |

## SystemUI Consumption

### EdgeLightingScheduler.startNotiEffect (EdgeLightingScheduler.java ~line 860)
```java
Uri uri = Uri.parse("content://com.samsung.android.systemui.edgelighting.plus.provider");
if (acquireContentProviderClient(uri) != null) {
    Bundle bundle = new Bundle();
    // put title, description
    edgeEffectInfo.mPlusEffectBundle = contentResolver.call(uri, "getData()", null, bundle);
}
```

### EdgeLightingDialog.makeEffectType (EdgeLightingDialog.java ~line 220)
```java
Bundle bundle = edgeEffectInfo.mPlusEffectBundle;
if (bundle != null) {
    notificationEffect.mIsHideBriefPopupForEdgeLightingPlus = bundle.getBoolean("isHideBriefPopup", false);
    notificationEffect.mIsSingleTapDisabledForEdgeLightingPlus = bundle.getBoolean("isDisableSingleTap", false);
    notificationEffect.mIsSwipeDownDisabledForEdgeLightingPlus = bundle.getBoolean("isDisableSwipeDown", false);
}
```

### NotificationEffect.onSingleTapConfirmed (NotificationEffect.java ~line 298)
```java
if (powerManager != null && !mIsSingleTapDisabledForEdgeLightingPlus) {
    if (powerManager.isInteractive()) {
        // launchPendingIntent() - opens the app
    }
}
```

## OneUIX Implementation

### Double tap to open app
- Hook: `EdgeLightingDialog.makeEffectType(EdgeEffectInfo, boolean)` (public final)
- Action: Force `mIsSingleTapDisabledForEdgeLightingPlus = true` on returned NotificationEffect
- Location: `hook/systemui/EdgeLighting.kt`

### Show bright on when off screen
- Action: `Settings.Global.putInt(contentResolver, "edge_lighting_aod_brightness", 1/0)`
- Location: `hook/systemui/EdgeLighting.kt` (via afterAttach)
