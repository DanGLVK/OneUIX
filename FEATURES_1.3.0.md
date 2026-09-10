# One UI X - Feature Documentation (v1.3.0)

This document provides a detailed breakdown of the features added or updated in the v1.3.0 release.

---

## 📱 Android System

### 1. Allow All Rotation Angles
*   **Description:** Enables full 360° rotation (including the 180° "upside down" portrait mode) on all devices. Normally, Samsung restricts 180° rotation to tablet-sized screens.
*   **Technical Logic:** Overrides `CoreRune.FW_ALLOW_ALL_ROTATION` and `FW_ORIENTATION_CONTROL`. It also hooks `RotationPolicy.areAllRotationsAllowed` to return `true` at the framework level.

### 2. Lift FCM Network Limit
*   **Description:** Neutralizes regional network restrictions found in China (CHC) and Hong Kong (TGY) firmware that can throttle or block GMS/FCM (Firebase Cloud Messaging) push notifications when the device is on certain networks.
*   **Technical Logic:** Hooks the constructor of `com.android.server.alarm.GmsAlarmManager` to force `isChinaMode` and `isHongKongMode` flags to `false`.

---

## 🎨 System UI

### 3. Battery Level Text (One UI 7.0+)
*   **Description:** Adds a numerical battery percentage text directly next to the battery icon. It includes options to hide the "%" sign or the charging lightning bolt. Useful for a cleaner look without losing precision.
*   **Technical Logic:** Injects a custom `TextView` into the `BatteryMeterView` layout during the `scaleBatteryMeterViewsLegacy` process.

### 4. Physical eSIM Adapter Workaround
*   **Description:** Essential for users of physical eSIM adapters (like 5ber or eSTK). These adapters often leave one SIM slot in a "No Service" or "Emergency Calls Only" state, resulting in a persistent empty signal icon. This feature dynamically hides those specific icons and clears the carrier text for that slot.
*   **Technical Logic:** Intercepts `ModernStatusBarMobileView.constructAndBind` and `CarrierTextManager` to track SIM slot availability and hide visibility states if no valid service is detected.

### 5. Hide Data Usage Bar
*   **Description:** Removes the "Data Usage" information banner that appears at the top or bottom of the Quick Settings panel, providing more vertical space for tiles.
*   **Technical Logic:** Hooks `DataUsageBar.isAvailable` to return `false`. For One UI 8.5+, it intercepts the `BottomBannerViewModel` transformation pipeline.

### 6. Disable Notification Grouping
*   **Description:** Prevents the system from collapsing multiple notifications from the same application into a single "stack." Every notification will appear as its own individual card.
*   **Technical Logic:** Hooks `android.service.notification.StatusBarNotification.isGroup` to always return `false`.

### 7. Hide Ongoing Activity for Media
*   **Description:** Allows you to "silence" specific media apps. It removes the media playback card from the notification shade and hides the active playback "chip" (pill) in the status bar for user-specified packages.
*   **Technical Logic:** Intercepts `LegacyMediaDataManagerImpl.onNotificationAdded` and blocks the creation of media sessions for specific package names.

### 8. Enable Notification Expansion Animation
*   **Description:** Forces the system to play the full expansion animation when tapping on any notification, including "Brief" (edge lighting) notifications which usually just launch the app directly.
*   **Technical Logic:** Overrides `CentralSurfacesImpl.shouldAnimateLaunch` to always return `true`.

---

## ⚙️ System Settings

### 9. Unlock Outdoor Mode
*   **Description:** Restores the "Outdoor Mode" toggle (which boosts brightness beyond the normal maximum for 15 minutes) in the brightness detail panel. This is often hidden on newer devices in favor of "Extra Brightness."
*   **Technical Logic:** Hooks `SecOutDoorModePreferenceController.isAvailable` and modifies the `BrightnessDetailAdapter` to re-inject the UI row.

### 10. Spoof Phone Status as 'Official'
*   **Description:** Changes the device status from "Custom" to "Official" in the "About Phone" menu. It also bypasses root detection in the Samsung SmartManager (China version).
*   **Technical Logic:** Overrides `SecDeviceInfoUtils` integrity checks (`isPhoneStatusUnlocked` and `checkRootingCondition`) to return a clean status.

---

## 🌐 Browser (Samsung Internet)

### 11. Redirect Custom Tab
*   **Description:** Forces links that would normally open in a "Custom Tab" (a limited in-app browser) to open in the full, standalone Samsung Internet app instead, providing access to all tabs and extensions.
*   **Technical Logic:** Intercepts `CustomTabActivity.onCreate`, extracts the URL, strips the Custom Tab intent flags, and restarts the intent as a standard browser task.
