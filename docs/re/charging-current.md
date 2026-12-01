# Charging current hook — broken, handoff notes

Status: **not working** after commit `d49b4a7` (TextWatcher rewrite). The mA line no
longer appears under the lockscreen charging percentage or the AOD remaining-time
text. Whether the old implementation worked on this exact build is not recorded;
it used two global `TextView.setText` hooks.

## What the feature does

Appends `\n<n> mA` under the charging text:

```
42%
1423 mA
```

Source of the number is `BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE`
(fallback `CURRENT_NOW`), in microamperes, plus the user-configurable
`chargingCurrentOffsetMa`. Refresh loop re-reads every 4 s while the view exists.

## Current implementation

All of it is in one function: `hook/src/main/java/io/github/soclear/oneuix/hook/systemui/statusbar/StatusBar.kt`

| Line (approx) | Symbol |
|---|---|
| 780 | `fun showChargingCurrent(offsetMa: Int)` |
| 786 | `fun findAodTimeView(anchor: View)` — AOD remaining-time view by id |
| 808 | `fun appendCurrent(view, retriesLeft = 30, force = false)` |
| 888 | `fun watchText(view, requirePercent = true, force = false)` |
| 926 | `fun hookClockRule(loader, tag)` — `ViewTextBatteryRule.onApply(TextView)` |
| 986 | `fun hookBatteryUpdate(...)` — DexKit-resolved AOD battery owner |
| 1046 | hook `KeyguardIndicationTextView.onFinishInflate` → `watchText` |
| 1057 | hook `KeyguardIndicationTextView.switchIndication` → `watchText` + `appendCurrent` |
| 1079 | log `charging current hooks registered` |

Install site: `hook/src/main/java/io/github/soclear/oneuix/hook/Main.kt:438`
(`preference.systemUI.statusBar.showChargingCurrent`).

Toggle + offset UI: `app/src/main/java/io/github/soclear/oneuix/ui/category/DetailPaneSystemUI.kt:469`
(reducer at `:1530`), prefs in `common/.../Preference.kt` (`showChargingCurrent`,
`chargingCurrentOffsetMa`).

### What changed in `d49b4a7`

Before (`showChargingCurrent` at `9d27d3f`):

1. Global hook `android.widget.TextView.setText(CharSequence, BufferType)`:
   `if (viewClass.isInstance(v)) appendCurrent(v)` where `viewClass` is
   `com.android.systemui.statusbar.phone.KeyguardIndicationTextView`.
2. Global hook on the same method: if the screen is off, walk up from *any*
   TextView to the AOD remaining-time view (`findAodTimeView`) and
   `appendCurrent(it, 30, force = true)`.
3. `KeyguardIndicationTextView.switchIndication` → `appendCurrent(view)`.

After (`d49b4a7`, current): both global `setText` hooks were removed for
performance (they deoptimized a method every text set in SystemUI goes through).
Instead a `TextWatcher` is attached:

- on `KeyguardIndicationTextView` instances (`onFinishInflate` hook),
- on the AOD remaining-time view (`setBatteryLevel` / `BatteryData` path and the
  clockpack `ViewTextBatteryRule.onApply` path).

Watcher logic: skip empty text, require `%` unless `requirePercent = false`
(AOD time text does not contain `%`, so it uses `requirePercent = false,
force = true`), skip text that already ends with the `\n<n> mA` suffix, then
`view.post { appendCurrent(view, force) }`.

The AOD resource id (`common_charging_info_remaining_time_text_view`) is now
cached after the first successful lookup.

## Why it can silently do nothing

`switchIndication` calls `appendCurrent` **before** the view receives the new
text (`switchIndication` queues messages; `setNextIndication()` sets the text
later). Previously the global `setText` hook re-appended after the real text
arrived. Now that job belongs to the watcher. If the watcher is not attached or
its filters reject the text, the suffix is overwritten and nothing shows.

Suspected causes, ranked:

1. **`requirePercent` filter** — if the One UI 8 keyguard text has no `%`
   (e.g. "Charging · 1 h 20 min"), `afterTextChanged` returns early and
   `appendCurrent` also bails (`!force && !stripped.contains("%")`). Check the
   actual text first.
2. **Watcher never attached** — `onFinishInflate` hook failed to install or the
   view is created without inflation; `switchIndication` never called on that
   instance. Log inside the hook to confirm.
3. **Watcher fires but the suffix is overwritten** — the indication crossfade
   may set text more than once; the last set wins. Log after the appended text.
4. **Battery gate** — `bm.isCharging` false. On this device the battery status
   flaps between 2 and 3 (see `ACTION_BATTERY_CHANGED` logs); the code only
   tolerates `BATTERY_STATUS_FULL`, so a transient status 3 stops the loop.
5. **`readChargingUa` returns null** — `CURRENT_AVERAGE`/`CURRENT_NOW` not
   supported or `Int.MIN_VALUE`; the code logs
   `charging current: no plausible reading (...)`.
6. **AOD only** — `findAodTimeView` returns null (id lookup for package
   `com.samsung.android.app.aodservice` from SystemUI resources) or the DexKit
   search found no `getBatteryTextView` owner (`... candidates=0` in log).
7. **Module not reloaded** — hooks install at `Application.attach`; SystemUI
   must be restarted after installing. Compare `ps -o STIME` for
   `com.android.systemui` with the APK install time.

## Files to inspect

Repo:

- `hook/src/main/java/io/github/soclear/oneuix/hook/systemui/statusbar/StatusBar.kt`
  — `showChargingCurrent` (780–1080)
- `hook/src/main/java/io/github/soclear/oneuix/hook/Main.kt:438` — dispatch
- `app/src/main/java/io/github/soclear/oneuix/ui/category/DetailPaneSystemUI.kt:469`
- `common/src/main/java/io/github/soclear/oneuix/common/Preference.kt`
- `app/src/main/res/values/strings.xml` — `showChargingCurrent_*`,
  `chargingCurrentOffset_*`
- Git history: `d49b4a7` (watcher rewrite), `9d27d3f` (merge that kept the old
  global hooks), `c8dff62`/`e905682`/`4a28a21` (unrelated cutout work)

Device / decompiled (SystemUI must be pulled from the device; the reference
APKs in the repo root are not SystemUI):

- `/system/system_ext/priv-app/SystemUI/SystemUI.apk`
- `/system/framework/framework.jar` (for `android.widget.TextView`,
  `android.view.DisplayCutout`)

```sh
cd /tmp/opencode
adb -s RQ8R500MELL pull /system/system_ext/priv-app/SystemUI/SystemUI.apk
adb -s RQ8R500MELL pull /system/framework/framework.jar
apktool d -f -r -o sysui SystemUI.apk
apktool d -f -r -o fw framework.jar
```

The smali is split across `smali/`, `smali_classes2/`, ... — use
`grep -rn` / `find` across all of them. Keep tooling under `/tmp/opencode`.

- Classes:
  - `com.android.systemui.statusbar.phone.KeyguardIndicationTextView`
    (`onFinishInflate`, `switchIndication`, `setNextIndication`,
    `clearMessages`) — `setNextIndication()` is the only place the text is set
    once per message.
  - Callers of `switchIndication` / `setNextIndication` (grep the smali for
    `KeyguardIndicationTextView;->switchIndication`): the keyguard indication
    controller (`KeyguardIndicationController` / `KeyguardStatusViewController`
    / `KeyguardIndicationArea` area) decides when the charging text is set and
    with which string — this is where the "%"-or-not and the timing question is
    answered.
  - `com.android.systemui.keyguard.KeyguardIndication`,
    the keyguard indication controller that builds the charging text.
  - AOD plugin (loaded into SystemUI via `FaceWidgetContainerWrapper.initPlugin`):
    `com.samsung.android.app.aodservice` layout id
    `common_charging_info_remaining_time_text_view`.
  - `com.samsung.android.sdk.clockface.rule.ViewTextBatteryRule.onApply(TextView)`.
  - `com.android.systemui.battery.BatteryMeterView` (status-bar % text, not the
    keyguard one).
- Decompiled tree used while writing this: `/tmp/opencode/sysui`
  (SystemUI smali, `fw` = framework.jar smali, `svc` = services.jar smali).
  It may be wiped; re-pull with `apktool d -f -r`.

## How to diagnose (no root)

1. Confirm the module is active:
   `adb logcat -d | grep -E "charging current|hideCutout"` — expect
   `charging current hooks registered` after a SystemUI restart.
2. Add temporary one-shot logs in `afterTextChanged` (text received, whether it
   was filtered, whether `onFinishInflate` fired, whether `appendCurrent` wrote).
3. Reproduce: device on charger (`adb shell dumpsys battery` → `status: 2`),
   lock the screen, wait for the indication to settle.
4. Watch for `charging current: <n> mA on '<text>'` and
   `charging current: no plausible reading`.

## Constraints for the next agent

- **Do not use `su`/root, do not kill or restart SystemUI or any system process
  without explicit user approval.** The user was explicit about this.
- Keep the performance goal: do not reintroduce a global
  `TextView.setText(CharSequence, BufferType)` hook. A per-view
  `TextWatcher` (or a narrower class-specific hook) is the intended design.
- Build: `./gradlew :app:assembleRelease -x lint --no-daemon`
- Install: `adb -s RQ8R500MELL install -r app/build/outputs/apk/release/app-release.apk`
  (the device drops off USB frequently; retry with `adb wait-for-device`).
- The three reference APKs in the repo root are untracked; leave them alone.
- Device: SM-S901E, One UI 80000 (`ro.build.version.oneui`), Android 16 /
  SDK 36.

## Handoff prompt

Paste this to the next agent:

```text
You're taking over a broken feature in the OneUIX repo.

Repo: /home/dan2/AndroidStudioProjects/OneUIX (branch main)
Device: SM-S901E, One UI 80000, Android 16 (SDK 36), adb serial RQ8R500MELL
(USB drops frequently; use `adb wait-for-device`).
Read first: docs/re/charging-current.md

Task: fix the "Show charging current" SystemUI hook. It appends "<n> mA" under
the lockscreen charging percentage and the AOD remaining-time text. Nothing
appears anymore (broken since commit d49b4a7).

Background: the old version hooked android.widget.TextView.setText(CharSequence,
BufferType) globally, twice. d49b4a7 removed both for performance and attached
per-view TextWatchers on KeyguardIndicationTextView (via an onFinishInflate hook)
and on the AOD remaining-time view. switchIndication appends BEFORE the real text
is set, so the watcher is the only thing that re-appends after the text arrives;
if it does not fire, or its filters reject the text, the suffix is overwritten.

What to do:
0. Read the SystemUI code itself, not just the repo. Pull and decompile from the
   device:

     cd /tmp/opencode
     adb -s RQ8R500MELL pull /system/system_ext/priv-app/SystemUI/SystemUI.apk
     adb -s RQ8R500MELL pull /system/framework/framework.jar
     apktool d -f -r -o sysui SystemUI.apk
     apktool d -f -r -o fw framework.jar

   Smali is split across sysui/smali, sysui/smali_classes2, ... Then read:
   - com.android.systemui.statusbar.phone.KeyguardIndicationTextView
     (onFinishInflate, switchIndication, setNextIndication, clearMessages)
   - the callers of switchIndication (grep for
     KeyguardIndicationTextView;->switchIndication) to see when and with what
     string the charging text is set
   - com.samsung.android.sdk.clockface.rule.ViewTextBatteryRule.onApply
   - the AOD plugin class that owns getBatteryTextView, plus the layout id
     common_charging_info_remaining_time_text_view in
     com.samsung.android.app.aodservice
   - com.android.systemui.battery.BatteryMeterView (status bar, not keyguard)
1. Reproduce with logging. Add one-shot logs to the watcher (did it fire, what
   text, which filter rejected it, did appendCurrent write) and to the install
   hooks. Confirm "charging current hooks registered" in logcat after the module
   is loaded.
2. Confirm the actual keyguard text. The watcher requires "%" for the keyguard
   path; the AOD remaining-time path deliberately does not. If the One UI 8 text
   has no "%", that is the bug.
3. Check the battery gate: bm.isCharging and BATTERY_PROPERTY_STATUS flap on this
   device (the code only tolerates BATTERY_STATUS_FULL), and check
   readChargingUa (CURRENT_AVERAGE/CURRENT_NOW may return Int.MIN_VALUE) for the
   "no plausible reading" path.
4. Fix it WITHOUT reintroducing a global TextView.setText hook. Keep a per-view
   TextWatcher or a narrower class-specific hook. Keep the AOD path working
   (findAodTimeView + the DexKit setBatteryLevel hook).
5. Verify on-device while charging, with the screen locked, and on AOD.

Constraints:
- Do NOT use su/root. Do NOT kill or restart SystemUI or any system process
  without explicit user approval.
- Build: ./gradlew :app:assembleRelease -x lint --no-daemon
- Install: adb -s RQ8R500MELL install -r app/build/outputs/apk/release/app-release.apk
- The three reference APKs in the repo root are untracked; leave them alone.

Deliverable: a verified working fix with no global setText hook, and update
docs/re/charging-current.md with what was actually wrong.
```

