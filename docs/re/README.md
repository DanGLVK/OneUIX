# Reverse Engineering Notes for OneUIX

This directory contains reverse engineering findings from decompiling Samsung Good Lock modules and system apps, used to port features to OneUIX.

## Decompiled APKs

| APK | Location | Version | Package |
|-----|----------|---------|---------|
| SystemUI | `/tmp/opencode/decompile/systemui16_src/` | One UI 8.5 (Android 16) | `com.android.systemui` |
| Home (Launcher) | `/tmp/opencode/decompile/launcher/src/` | 17.0.07.13 | `com.sec.android.app.launcher` |
| Home Up | `/tmp/opencode/decompile/homestar/src/` | 17.0.00.54 | `com.samsung.android.app.homestar` |
| EdgeLighting+ | `/tmp/opencode/decompile/edgelight/src/` | 8.0.00.1 | `com.samsung.android.edgelightingplus` |

## Home Up Architecture

Home Up is a **plugin-based** app using Samsung's HoneySpace framework. It does NOT hook the launcher directly. Instead:

1. Home Up stores settings in its SharedPreferences
2. Home Up provides a `HomeUpDataSource` implementation (via ContentProvider or direct binding)
3. The launcher's HoneySpace framework reads `HomeUpDataSource` StateFlows
4. The launcher applies settings to the UI

### HomeUpDataSource Interface
Location: `smali_classes2/com/honeyspace/sdk/source/HomeUpDataSource.smali` (in launcher APK)

The interface provides StateFlows for all settings:
- `getEnabled()` → `StateFlow<HomeUpFeature>` (master toggle)
- `getSettingDialog()` → `StateFlow<SettingDialog>`
- `getWorkspaceGrid()` → `StateFlow<WorkspaceGrid>`
- `getWorkspaceCoverGrid()` → `StateFlow<WorkspaceCoverGrid>`
- `getApplistGrid()` → `StateFlow<ApplistGrid>`
- `getApplistCoverGrid()` → `StateFlow<ApplistCoverGrid>`
- `getApplistScrollDirection()` → `StateFlow<ApplistScrollDirection>`
- `getHomePageLooping()` → `StateFlow<HomePageLoopingData>`
- `getHideHomePageIndicatorData()` → `StateFlow<HideHomePageIndicatorData>`
- `getAppsPageLooping()` → `StateFlow<AppsPageLoopingData>`
- `getBackgroundBlur()` → `StateFlow<BackgroundBlurData>`
- `getTaskbarData()` → `StateFlow<TaskbarData>`
- `getFloatingTaskbarData()` → `StateFlow<FloatingTaskbarData>`
- `getFloatingTaskbarAdvancedTuningData()` → `StateFlow<FloatingTaskbarAdvancedTuningData>`
- `getIconView()` → `StateFlow<IconViewData>`
- `getHomeFinderAccess()` → `StateFlow<HomeFinderAccessData>`
- `getAppsFinderAccess()` → `StateFlow<AppsFinderAccessData>`
- `getPopupFolder()` → `StateFlow<PopupFolderData>`
- `getLargeFolder()` → `StateFlow<LargeFolderData>`
- `getBackupAndRestore()` → `StateFlow<BackupAndRestoreData>`
- `getFolderIconGrid()` → `StateFlow<FolderIconGrid>`
- `getFolderSetting()` → `StateFlow<FolderCommonSetting>`
- `getAppsButton()` → `StateFlow<AppsButton>`
- `getHotseat()` → `StateFlow<Hotseat>`
- `getFreeGrid()` → `StateFlow<FreeGrid>`
- `getGestureSettings()` → `StateFlow<GestureSettingsData>`
- `getAppOpenSettings()` → `StateFlow<AppOpenSettingsData>`
- `getBlurSettings()` → `StateFlow<BlurSettingsData>`
- `getTaskChanger()` → `StateFlow<TaskChangerData>`
- `getEdgePanel()` → `StateFlow<EdgePanelData>`

## Framework policies

See [framework-policies.md](framework-policies.md) for the Android 16 / One UI 8.5
`framework.jar` policy inventory: Knox app-restriction bundles (Writing Toolkit
chain), the `IEDMProxy` system_server contract (109 methods), SystemUI policy
callbacks, Samsung feature flags (`SemFloatingFeature`/CSC/runes) and the
`sem_*` settings keys.

## Feature Porting Approach

For OneUIX to port a Home Up feature, the approach is:
1. Find where the launcher consumes the `HomeUpDataSource` flow (search for `getXXX()` calls)
2. Find the UI code that applies the setting (view visibility, layout params, etc.)
3. Hook that code directly in OneUIX (bypassing the data source)

This is harder than simple hooks because:
- The consumer code is in obfuscated HoneySpace framework classes
- The settings are applied via Kotlin Flow collectors (coroutine-based)
- Multiple consumers may read the same setting

## Hook Points Found

### Hide Page Indicator
- **Consumer**: `H6/G2.smali` (HoneyPot) collects `getHideHomePageIndicatorData()` flow
- **Handler**: `H6/L1.smali` (suspend lambda) receives `HideHomePageIndicatorData`
- **Action**: `L1.invokeSuspend` calls `WorkspacePageIndicatorViewModel.c(enabled, true)` where `enabled = data.getEnabled()` (note: inverted — `r = !enabled` in some paths)
- **Key class**: `com/honeyspace/ui/honeypots/workspace/viewmodel/WorkspacePageIndicatorViewModel`
- **Key method**: `c(ZZ)V` (sets visibility)
- **Key field**: `r:Z` (hidden state)
- **Hook approach**: Hook `WorkspacePageIndicatorViewModel` constructor or `c()` method, force hidden=true

### Hide Page Indicator
- **Consumer**: `H6/G2.smali` (HoneyPot) collects `getHideHomePageIndicatorData()` flow
- **Handler**: `H6/L1.smali` (suspend lambda) receives `HideHomePageIndicatorData`
- **Action**: `L1.invokeSuspend` calls `WorkspacePageIndicatorViewModel.c(enabled, true)` where `enabled = data.getEnabled()` (note: inverted — `r = !enabled` in some paths, actually `r = enabled`)
- **Key class**: `com/honeyspace/ui/honeypots/workspace/viewmodel/WorkspacePageIndicatorViewModel`
- **Key method**: `c(ZZ)V` (first param = visibility (true=show, false=hide), second = force)
- **Key field**: `r:Z` (hidden state, true = hidden)
- **Hook approach**: Hook constructor (6-arg), set `r = true`, call `c(false, true)` to animate hide
- **OneUIX implementation**: `Launcher.hidePageIndicator()` in `Launcher.kt`
- **Status**: IMPLEMENTED

### (More to be added as we RE each feature)
