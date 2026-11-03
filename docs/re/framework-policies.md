# Samsung framework policies — RE notes

Source: `/home/dan2/Downloads/framework.jar`
- 6 `classes*.dex`, 50.9 MB, dex timestamps 2026-09-21 → One UI 8.5/9 (Android 16).
- Decompiled with jadx 1.5.1 (`/tmp/opencode/decompile/framework`, 13,592 java files); raw dex kept at `/tmp/opencode/decompile/framework_raw`.
- Class/method refs below are from that decompile; line numbers are for this build only.

## TL;DR

`framework.jar` is the **client side** of Samsung's policy stack. There are four
distinct knobs, in increasing order of usefulness for OneUIX:

| Surface | Where it lives | Scope | Hookable |
|---|---|---|---|
| App restriction bundles (`ApplicationRestrictionsManager`) | framework reads a `Bundle` from system_server | per app restriction package | system_server (`EDMProxyService`) or each app process |
| `IEDMProxy` policy queries | framework → binder → `EDMProxyService` in services.jar | every process that asks | system_server (global) |
| `ISystemUIAdapterCallback` policy pushes | system_server → SystemUI | SystemUI only | SystemUI process |
| Samsung feature flags (`SemFloatingFeature`, CSC, runes, properties) | static booleans read at class init | per process | each process |

The important consequence: **only the first two can be changed once for the whole
device** (system_server hook). The last one always requires a hook in every app
process, which is exactly the per-app/tamper-detection trade-off discussed for
the Writing Toolkit.

---

## 1. App restrictions (the Writing Toolkit mechanism)

### API

`android/sec/enterprise/ApplicationRestrictionsManager.java` is deliberately small —
one method:

```java
public Bundle getApplicationRestrictions(String packageName, int userId) {
    IEDMProxy service = EnterpriseDeviceManager.EDMProxyServiceHelper.getService();
    if (service == null) return new Bundle();
    return service.getApplicationRestrictions(packageName, userId);
}
```

The bundle shape is always:

```
<restriction_key> -> Bundle
    <flag_key>    -> boolean / int / String
```

`com.samsung.android.knox.galaxyai` is the restriction package used for Galaxy AI
features, and each feature inside it uses its own key plus a `grayout` boolean.

### Verified chain for Writing Toolkit

1. **Framework view check** — `android/widget/TextView.java:7512`

   ```java
   boolean isWritingToolkitDisallowedByKnox() {
       Bundle r = getApplicationRestrictionsManager()
           .getApplicationRestrictions("com.samsung.android.knox.galaxyai", UserHandle.myUserId());
       return r != null && !r.isEmpty()
           && r.containsKey("key_writing_toolkit")
           && r.getBundle("key_writing_toolkit").getBoolean("grayout");
   }
   ```

2. **IME-side check** — `android/view/inputmethod/SemInputMethodManagerUtils.java:95`
   identical logic, used by `InputMethodManager` / `InputMethodService` for
   Honeyboard toolkit actions.

3. **Where it matters** — `android/widget/Editor.java:4338`:

   ```java
   if (ViewRune.SUPPORT_WRITING_TOOLKIT
           && !mTextView.isDisableWritingToolkit()
           && mShowSoftInputOnFocus
           && mTextView.getContext().canStartActivityForResult()
           && !mTextView.isWritingToolkitDisallowedByKnox()) {
       menu.add(0, R.id.writing_toolkit, 0, R.string.writing_toolkit);
   }
   ```

   So there are **two independent gates**: the public/protected
   `TextView.isDisableWritingToolkit()` (feature/password/IME-type logic) and the
   Knox bundle check. OneUIX intercepts the former per app
   (`Other.disableWritingToolkit()`), or fakes the latter globally by hooking
   `EDMProxyService.getApplicationRestrictions`.

4. **Compile-time gate** — `com/samsung/android/rune/ViewRune.java:166`

   ```java
   SUPPORT_WRITING_TOOLKIT =
       !SemFloatingFeature.getInstance().getBoolean("SEC_FLOATING_FEATURE_COMMON_DISABLE_NATIVE_AI", false)
       && SemFloatingFeature.getInstance().getInt("SEC_FLOATING_FEATURE_COMMON_CONFIG_AI_VERSION", -1) >= 20242;
   SUPPORT_WRITING_TOOLKIT_ACTIVITY =
       SystemProperties.getBoolean("persist.sys.view.support_writing_toolkit_activity", false);
   ```

   Forcing `COMMON_DISABLE_NATIVE_AI` would kill *all* native AI (see
   §4), not just the toolkit, and is still per process — this is why the
   system_server bundle hook is the better global option.

5. **Other toolkit entry points** — same flag is also checked in
   `com/android/internal/widget/floatingtoolbar/FloatingToolbar`, `InputMethodManager`,
   `InputMethodService`, `RemoteInputConnectionImpl`, and at `TextView.java:11345`.

### Recipe for new bundle-based policies

1. Pick a restriction package (`com.samsung.android.knox.<feature>`).
2. Hook `EDMProxyService.getApplicationRestrictions(String, int)` in system_server.
3. Only when `args[0]` matches, copy the returned `Bundle`, add/overwrite the key,
   return the copy (never mutate the original).
4. The consumer app reads it on next binder round-trip; no app restart needed.

Caveats:
- Samsung Cloud/`SemEnterpriseDeviceManager` may interpret a non-empty restriction
  package as "managed device" (this is the known B2B misdetection from the old
  global Writing Toolkit hook).
- `getApplicationRestrictions` is also used for legitimate MDM profiles; scope the
  hook to the exact package name.

---

## 2. `IEDMProxy` — the system_server policy contract

`android/sec/enterprise/IEDMProxy.java` (3,651 lines) is the binder interface that
`EnterpriseDeviceManager.EDMProxyServiceHelper` connects to. Its server-side
implementation is `com.android.server.enterprise.EDMProxyService` in **services.jar**
(not in this jar), so these are the exact method names/descriptors to hook in
system_server. 109 unique methods were found.

### Framework-enforced subset (verified call sites)

| Policy | Framework consumer |
|---|---|
| `RestrictionPolicy.isClipboardAllowed(boolean)` | `android/widget/TextView` (selection clipboard) |
| `RestrictionPolicy.isBackupAllowed(boolean)` | `com/android/internal/pm/parsing/AppInfoUtils` (`android:allowBackup` override) |
| `RestrictionPolicy.isFactoryResetAllowed()` | `android/os/RecoverySystem` |
| `PasswordPolicy.isScreenLockPatternVisibilityEnabled()` / `...AsUser(int)` | `com/android/internal/widget/LockPatternUtils` |

Everything else in `IEDMProxy` is queried by **apps** (Settings, SystemUI, telephony,
MediaProvider, My Knox…) rather than by framework code, but hooking the server side
still affects them all.

### Interesting knobs (curated)

| Area | Methods | What forcing does | Notes |
|---|---|---|---|
| Recording/capture | `isMicrophoneEnabled(boolean)`, `isAudioRecordAllowed(boolean)`, `isVideoRecordAllowed(boolean)`, `isCallingCaptureEnabled()`, `isSMSCaptureEnabled()` | Lifts MDM mutes/recording blocks | Personal devices normally already `true`; useful after a removed MDM profile leaves stale state |
| Clipboard | `isClipboardAllowed(boolean)`, `isClipboardShareAllowed()` | Unblocks copy/paste | Framework-enforced via `TextView` |
| Backup / reset | `isBackupAllowed(boolean)`, `isFactoryResetAllowed()` | Allows local backup, factory reset | |
| Location / NTP | `isMockLocationEnabled()`, `shallForceNtpMdmValues()`, `isNtpSetByMDM()`, `getNtpServer()`, `getNtpTimeout()` | Mock locations on, stop forced NTP | |
| Bluetooth | `isBluetoothEnabled()`, `isBluetoothDeviceAllowed(String)`, `isBluetoothUUIDAllowed(String)`, `isProfileEnabled(int)`, `isDiscoverableEnabled()`, `isPairingEnabled()`, `getAllowBluetoothDataTransfer(boolean)`, `isKnoxBluetoothEnabled()` | Re-enable BT profiles/pairing | |
| Telephony / SMS | `canOutgoingCall/Sms`, `canIncomingCall/Sms`, `isOutgoingSmsAllowed()`, `isIncomingSmsAllowed()`, `isMmsAllowedFromSimSlot(int)`, `isDataAllowedFromSimSlot(int)`, `isBlockSms/MmsWithStorageEnabled()`, `getEmergencyCallOnly(boolean)`, `isWapPushAllowed()`, `isSmsPatternCheckRequired()` | Lifts call/SMS/data restrictions | Some take the phone number as `String` |
| Connectivity | `getWifiState()`, `isRoamingDataEnabled()`, `isRoamingPushEnabled()`, `getUsbNetStateInternal()`, `getUsbNetAddress(int)`, `isPackageAllowedToAccessExternalSdcard(String)` | Force Wi-Fi/roaming/USB tethering state | `getWifiState` returns int |
| UI / device | `getToastEnabledState()`, `getToastGravity*()`, `getToastShowPackageNameState()`, `getVolumePanelEnabledState()`, `getVolumeControlStream()`, `getVolumeButtonRotationState()`, `getKeyboardMode()`, `isTaskManagerAllowed()`, `getSensorDisabled()` | Toasts, volume panel rotation, task manager, sensor state | |
| Kiosk | `getProKioskState()`, `getProKioskHideNotificationMessages()`, `getProKioskNotificationMessagesState()`, `setKeyedAppStatesReport(...)` | Detect/exit pro-kiosk mode | |
| Certificate / UCM | `isCaCertificateTrustedAsUser(...)`, `validateCertificateAtInstallAsUser(...)`, `isRevocationCheckEnabled()`, `isOcspCheckEnabled()`, `ucm*` | Trust/validation overrides | Security-sensitive, avoid |
| Audit / logging | `isAuditLogEnabledAsUser(int)`, `logEventAsUser(...)`, `bluetoothLog(...)`, `isBluetoothLogEnabled()` | Silence MDM audit logging | |

Full list in [Appendix A](#appendix-a-iedmproxy-methods-109).

### Generic global hook template

```kotlin
context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
fun forcePolicy() {
    val cls = param.classLoader.loadClass("com.android.server.enterprise.EDMProxyService")
    cls.declaredMethods
        .filter { it.name == "isMicrophoneEnabled" }
        .forEach { m ->
            xposedModule.hook(m).intercept { chain ->
                // replace, don't mutate: return fixed result
                true
            }
        }
}
```

Rules that came out of the Writing Toolkit work:
- Match by **name + parameter types**, never name alone (`EDMProxyService` has many
  same-name overloads across policy families).
- Do not mutate arguments or returned bundles in place; return copies.
- Keep the hook scoped to the exact restriction package/method you need.

---

## 3. `ISystemUIAdapterCallback` — policy pushes into SystemUI

`android/sec/enterprise/adapterlayer/ISystemUIAdapterCallback.java` is the reverse
channel: system_server (`registerSystemUICallback`) pushes restriction changes into
SystemUI. This is where camera/Wi-Fi/status-bar policies actually get enforced
visually, and where they can be neutralized without system_server.

29 setters (all `boolean` unless noted):

```
setAdminLock(boolean, boolean)          setAirplaneModeAllowed
setApplicationNameControlEnabled        setBluetoothAllowed
setCameraAllowed                        setCellularDataAllowed
setFaceRecognitionEvenCameraBlockedAllowed
setGPSStateChangeAllowed                setKioskModeEnabled
setLocationProviderAllowed              setLockedIccIds(String[])
setLockscreenInvisibleOverlay           setLockscreenWallpaper
setMaximumFailedPasswordsForDisable(int) setMaximumFailedPasswordsForProfileDisable(int)
setMultifactorAuthEnabled               setNavigationBarHidden
setNFCStateChangeAllowed                setPasswordLockDelay(int)
setPasswordVisibilityEnabled            setPwdChangeRequested(int)
setRoamingAllowed                       setSettingsChangeAllowed
setStatusBarExpansionAllowed            setStatusBarHidden
setWifiAllowed                          setWifiStateChangeAllowed
setWifiTetheringAllowed                 excludeExternalStorageForFailedPasswordsWipe
```

Hook strategy: in the SystemUI process, make the setters no-ops or force the
"allowed" value. This only affects SystemUI's view of the restriction, so it is
cheap, but does not unfreeze behaviour enforced inside Settings/telephony.

---

## 4. Samsung feature/config flags (per-process gates)

These are not enterprise policies, but they are the largest set of "feature
policy" switches in the framework and they gate visible One UI behaviour.

### `SemFloatingFeature` — `/system/etc/floating_feature.xml`

`com/samsung/android/feature/SemFloatingFeature.java` parses
`/system/etc/floating_feature.xml` into a `Hashtable` and exposes
`getBoolean/getInt/getString`. 101 `SEC_FLOATING_FEATURE_*` keys are read inside
`framework.jar` itself. Selected, with verified effects:

| Key | Effect |
|---|---|
| `SEC_FLOATING_FEATURE_COMMON_DISABLE_NATIVE_AI` | Inverted into `ViewRune.SUPPORT_WRITING_TOOLKIT`, `WIDGET_SSS_TRANSLATE_SUPPORTED`, `CoreRune.FW_SUPPORT_NATIVE_AI`, audio VOIP live translate |
| `SEC_FLOATING_FEATURE_COMMON_CONFIG_AI_VERSION` | `>= 20242` required for Writing Toolkit |
| `SEC_FLOATING_FEATURE_COMMON_SUPPORT_AI_AGENT` | `InputRune.PWM_SIDE_SUPPORT_AI_AGENT` (side-key AI agent) |
| `SEC_FLOATING_FEATURE_BATTERY_DISABLE_ECO_BATTERY` | Battery-protection threshold default `85` vs `80` (`Settings.java:3519`) |
| `SEC_FLOATING_FEATURE_FRAMEWORK_CONFIG_AOD_ITEM` | Contains `aodversion` → `CoreRune.FW_AOD_FACE_WIDGET` |
| `SEC_FLOATING_FEATURE_LCD_CONFIG_AOD_FULLSCREEN` | AOD full-screen policy (`com/samsung/android/wallpaper/Rune`) |
| `SEC_FLOATING_FEATURE_FRAMEWORK_CONFIG_NAVIGATION_BAR_THEME` | `ViewRune.NAVIBAR_ENABLED` + light-navbar variant |
| `SEC_FLOATING_FEATURE_COMMON_CONFIG_EDGE` | `SemEdgeManager` edge-panel support string |
| `SEC_FLOATING_FEATURE_COMMON_SUPPORT_ULTRA_POWER_SAVING` | `SemEmergencyManager.mSupport_UPSM` |
| `SEC_FLOATING_FEATURE_FRAMEWORK_CONFIG_SPEN_VERSION` | `ViewRune.WIDGET_PEN_SUPPORTED`, hover/pen widgets |
| `SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_EAGLE_EYE` | `ViewRune.EAGLE_EYE_FEATURE` / `SUPPORT_EAGLE_EYE` |
| `SEC_FLOATING_FEATURE_SIP_SUPPORT_DIRECT_WRITING_ENABLE` | `ViewRune.SUPPORT_DIRECT_WRITING` |

Hook point: `SemFloatingFeature.getBoolean/getInt/getString` (per process). Most
rune classes copy the value into a `static final` at `<clinit>`, so the hook has to
be able to run before (or at) that class's initialization; hooking the getter is
still correct because the getter is called from `<clinit>`.

### `SemCscFeature` / `SemCarrierFeature`

- `SemCscFeature` reads `mdc.system.path` / `mdc.unified` (`SystemProperties`) and
  parses OMC XML; `SemCarrierFeature` adds carrier-id scoped values.
- 33 `CscFeature_*` keys are read in framework. Examples with verified gates:
  - `CscFeature_Common_DisableBixby` → side-key Bixby disabled (`InputRune`)
  - `CscFeature_Common_SupportPrivateMode` → Secure Folder on side-key double press
  - `CscFeature_Setting_ConfigLongPressType` → power-off menu long press
  - `CscFeature_Framework_DisableDoubleTapTextSelection` → text-selection gesture
- These are the right knob when a feature is enabled/disabled by CSC per region.

### `SemGateConfig`

`com/samsung/android/feature/SemGateConfig.java` reads `service.gate.enabled` and
`service.gate.lcdtexton` only in non-`user` builds. Mostly an engineering/debug
channel (`com.sec.android.gate.GATE` broadcast); not interesting for feature
toggling on production devices.

### Rune classes

`com/samsung/android/rune/{ViewRune,CoreRune,InputRune}` plus
`com/samsung/android/{audio,wallpaper}.Rune` hold the derived static booleans used
throughout framework. They are the most direct "feature policy" map:
`ViewRune` covers text/selection/share/pen/AI; `CoreRune` covers windowing,
AOD, native AI, screen modes; `InputRune` covers side key and IME.

---

## 5. Samsung `Settings` keys found in framework

34 `sem_*` keys are declared in `android/provider/Settings.java`. The notable ones:

| Key | Meaning |
|---|---|
| `sem_enhanced_cpu_responsiveness` | Enhanced CPU responsiveness (performance mode) |
| `sem_low_power_brightness_limit` | Brightness cap in low-power mode |
| `sem_mhs_network_performance` / `sem_mhs_network_auto_high_performance` | Hotspot performance |
| `sem_mhs_network_auto_wifi_off` (+`_waiting_time`) | Auto Wi-Fi off when hotspot starts |
| `sem_wifi_switch_to_better_wifi_enabled` (+`_supported`, `_on_screen_enabled`) | "Switch to better Wi-Fi" |
| `sem_wifi_network_rating_enabled`, `sem_wifi_network_rating_scorer_enabled_labs` | Wi-Fi network scoring |
| `sem_wifi_settings_framework_scan_interval` | Framework Wi-Fi scan interval |
| `sem_wifi_disable_scan_for_d2d` | Disable scanning for device-to-device |
| `sem_auto_wifi_control_enabled` + related `sem_auto_wifi_*` | Intelligent Wi-Fi automation |

Full list: [Appendix C](#appendix-c-samsung-sem_-settings-keys-34).

---

## 6. Risk notes

- **System_server hooks are global and invisible to app integrity checks**, but a
  wrong return type or an unconditional intercept can crash system_server. Match by
  exact method and always fall through (`chain.proceed()`) for unrelated inputs.
- **Enterprise-policy fakes can be detected** by Samsung services that read the
  same restriction package (Writing Toolkit → Samsung Cloud B2B flag). Prefer
  read-only policy *queries* over creating fake restriction bundles.
- `IEDMProxy` in this jar is the framework's subset. The full Knox SDK
  (`com.samsung.android.knox.*` policy classes) is not present; methods like
  `isCameraEnabled` / `isScreenCaptureEnabled` live in the push channel
  (`ISystemUIAdapterCallback`) and in services.jar.
- Framework config (`SemFloatingFeature`, CSC) is read at class-init time in each
  process. Hooking it is always per-process and can race class initialization.

---

## Appendix A: `IEDMProxy` methods (109)

```
addCallsCount                         addNumberOfIncomingCalls
addNumberOfIncomingSms                addNumberOfOutgoingCalls
addNumberOfOutgoingSms                bluetoothLog
canIncomingCall                       canIncomingSms
canOutgoingCall                       canOutgoingSms
decreaseNumberOfOutgoingSms           getAddHomeShorcutRequested
getAllowBluetoothDataTransfer         getApplicationIconFromDb
getApplicationNameForComponent        getApplicationNameFromDb
getApplicationRestrictions            getBrowserSettingStatus
getEmergencyCallOnly                  getExtendedCallInfoState
getKeyboardMode                       getNtpServer
getNtpTimeout                         getProKioskHideNotificationMessages
getProKioskNotificationMessagesState  getProKioskState
getSensorDisabled                     getToastEnabledState
getToastGravity                       getToastGravityEnabledState
getToastGravityXOffset                getToastGravityYOffset
getToastShowPackageNameState          getUsbNetAddress
getUsbNetStateInternal                getVolumeButtonRotationState
getVolumeControlStream                getVolumePanelEnabledState
getWifiState                         isAccountRemovalAllowed
isAllowedMamPackage                   isAnyApplicationNameChangedAsUser
isAudioRecordAllowed                  isAuditLogEnabledAsUser
isBackupAllowed                       isBlockMmsWithStorageEnabled
isBlockSmsWithStorageEnabled          isBluetoothDeviceAllowed
isBluetoothEnabled                    isBluetoothLogEnabled
isBluetoothUUIDAllowed                isCaCertificateTrustedAsUser
isCallingCaptureEnabled               isCertificateTrustedUntrustedEnabledAsUser
isCertificateValidationAtInstallEnabledAsUser
isClipboardAllowed                    isClipboardShareAllowed
isCopyContactToSimAllowed             isDataAllowedFromSimSlot
isDiscoverableEnabled                 isFactoryResetAllowed
isGoogleAccountsAutoSyncAllowedAsUser isIncomingCallAllowedFromSimSlot
isIncomingMmsAllowed                  isIncomingSmsAllowed
isIncomingSmsAllowedFromSimSlot       isKnoxBluetoothEnabled
isLimitNumberOfSmsEnabled             isMicrophoneEnabled
isMmsAllowedFromSimSlot               isMockLocationEnabled
isNtpSetByMDM                         isOcspCheckEnabled
isOutgoingCallAllowedFromSimSlot      isOutgoingCallsAllowed
isOutgoingSmsAllowed                  isOutgoingSmsAllowedFromSimSlot
isPackageAllowedToAccessExternalSdcard isPackageInAvrWhitelist
isPairingEnabled                      isProfileEnabled
isRevocationCheckEnabled              isRoamingDataEnabled
isRoamingPushEnabled                  isScreenLockPatternVisibilityEnabled
isScreenLockPatternVisibilityEnabledAsUser
isSMSCaptureEnabled                   isSmsPatternCheckRequired
isTaskManagerAllowed                  isVideoRecordAllowed
isWapPushAllowed                      keyAgreement
logEventAsUser                        logEventForLegacyComponents
notifyCertificateFailureAsUser        notifyCertificateRemovedAsUser
notifyPasswordPolicyOneLockChanged    registerSystemUICallback
setKeyedAppStatesReport               shallForceNtpMdmValues
storeBlockedSmsMms                    storeCalling
storeSMS                              ucmDecrypt
ucmEncrypt                            ucmGetCertificateChain
ucmMac                                ucmSign
validateCertificateAtInstallAsUser
```

## Appendix B: `ISystemUIAdapterCallback` setters (29)

```
excludeExternalStorageForFailedPasswordsWipe
setAdminLock(boolean, boolean)
setAirplaneModeAllowed
setApplicationNameControlEnabled
setBluetoothAllowed
setCameraAllowed
setCellularDataAllowed
setFaceRecognitionEvenCameraBlockedAllowed
setGPSStateChangeAllowed
setKioskModeEnabled
setLocationProviderAllowed
setLockedIccIds
setLockscreenInvisibleOverlay
setLockscreenWallpaper
setMaximumFailedPasswordsForDisable
setMaximumFailedPasswordsForProfileDisable
setMultifactorAuthEnabled
setNavigationBarHidden
setNFCStateChangeAllowed
setPasswordLockDelay
setPasswordVisibilityEnabled
setPwdChangeRequested
setRoamingAllowed
setSettingsChangeAllowed
setStatusBarExpansionAllowed
setStatusBarHidden
setWifiAllowed
setWifiStateChangeAllowed
setWifiTetheringAllowed
```

## Appendix C: Samsung `sem_*` Settings keys (34)

```
sem_auto_wifi_added_removed_list        sem_auto_wifi_average_time_to_favorite_ap
sem_auto_wifi_bubbletip_do_not_show_again sem_auto_wifi_control_enabled
sem_auto_wifi_favorite_ap_count         sem_auto_wifi_last_user_state
sem_auto_wifi_time_become_favorite_ap   sem_auto_wifi_turn_on_time
sem_enhanced_cpu_responsiveness         sem_low_power_brightness_limit
sem_mhs_network_auto_high_performance   sem_mhs_network_auto_wifi_off
sem_mhs_network_auto_wifi_off_waiting_time sem_mhs_network_performance
sem_sp_edition_flipfont_changed         sem_what_hintcard_have_to_be_shown
sem_wifi_abtest_user_activation         sem_wifi_allowed_oauth_provider
sem_wifi_ape_enabled                    sem_wifi_carrier_network_offload_enabled
sem_wifi_developer_option_visible       sem_wifi_disable_scan_for_d2d
sem_wifi_l4s_enabled                    sem_wifi_last_network_rating_scorer
sem_wifi_network_rating_scorer_enabled_labs sem_wifi_recommend_learning_score
sem_wifi_recommend_manual_connect_count sem_wifi_recommend_networks_notification_on
sem_wifi_recommend_network_user_level   sem_wifi_settings_framework_scan_interval
sem_wifi_switch_to_better_wifi_enabled  sem_wifi_switch_to_better_wifi_on_screen_enabled
sem_wifi_switch_to_better_wifi_supported sem_wifi_vi_effect_for_settings
```

## Appendix D: regenerating this data

```bash
# decompile
jadx -d /tmp/opencode/decompile/framework -r -j 6 --no-res \
     /home/dan2/Downloads/framework.jar

# policy proxy method list
awk '/^    [A-Za-z][A-Za-z0-9_.\[\]]* [A-Za-z_][A-Za-z0-9_]*\(/ {print $2}' \
    /tmp/opencode/decompile/framework/sources/android/sec/enterprise/IEDMProxy.java \
  | sed 's/(.*//' | sort -u

# restrictions consumers (framework side)
grep -rn "getApplicationRestrictions(" \
    /tmp/opencode/decompile/framework/sources --include="*.java"

# floating feature keys
grep -rhoE '"SEC_FLOATING_FEATURE_[A-Z0-9_]+"' \
    /tmp/opencode/decompile/framework/sources | tr -d '"' | sort -u
```
