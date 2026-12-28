package io.github.soclear.oneuix.hook

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.launcher.Launcher
import io.github.soclear.oneuix.hook.launcher.MediaPage
import io.github.soclear.oneuix.hook.systemui.AOD
import io.github.soclear.oneuix.hook.systemui.EdgeLighting
import io.github.soclear.oneuix.hook.systemui.SystemLeaks
import io.github.soclear.oneuix.hook.systemui.statusbar.ESIM
import io.github.soclear.oneuix.hook.systemui.statusbar.HideBatteryIcon
import io.github.soclear.oneuix.hook.systemui.Notification
import io.github.soclear.oneuix.hook.systemui.QS
import io.github.soclear.oneuix.hook.systemui.statusbar.StatusBar
import io.github.soclear.oneuix.hook.systemui.statusbar.NetWorkSpeed
import io.github.soclear.oneuix.hook.systemui.PowerMenu
import io.github.soclear.oneuix.hook.util.PreferenceProvider
import io.github.soclear.oneuix.hook.util.setSimOperator
import io.github.soclear.oneuix.hook.systemui.Other as SystemUIOther

class Main : XposedModule() {
    private var processName = ""

    // The framework can dispatch PackageReady more than once for the same package
    // in one process (e.g. from createOrUpdateClassLoaderLocked). Hooks are not
    // idempotent, so only the first dispatch is handled; a later one would
    // double-hook everything that still resolves and fail on a transitional
    // classloader for the rest.
    private val readyPackages = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        processName = param.processName
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) = with(param) {
        // Silent on purpose: system_server dispatches this for every package it
        // loads, so logging it here floods the module log.
        if (!readyPackages.add("$processName:$packageName")) return@with
        // if (!isFirstPackage) return@with
        val preference = PreferenceProvider.loadPreference() ?: return@with

        if (preference.other.disableWritingToolkit &&
            packageName in preference.other.disableWritingToolkitPackages
        ) {
            Other.disableWritingToolkit()
        }

        if (preference.other.hideScreenshotDetection &&
            packageName in preference.other.hideScreenshotDetectionPackages
        ) {
            Other.hideScreenshotDetection()
        }

        when (packageName) {
            Package.BIXBY_AGENT, Package.BIXBY_WAKEUP -> {
                if (packageName == Package.BIXBY_AGENT && preference.other.unlockBixbyOfflineProcessing) {
                    Bixby.unlockOfflineProcessing()
                }
                Bixby.customWakeup(
                    support = preference.other.supportBixbyCustomWakeup,
                    bypassRestrictions = preference.other.bypassBixbyWakeWordRestrictions,
                )
            }

            Package.BLUETOOTH -> {
                if (preference.bluetooth.dismissBatteryNotificationOnDisconnect) {
                    Bluetooth.dismissBatteryNotificationOnDisconnect()
                }
            }

            Package.BROWSER -> {
                if (preference.other.showMorePlaybackSpeeds) {
                    Browser.showMorePlaybackSpeeds()
                }

                if (preference.other.spoofBrowserCountryCodeToUS) {
                    Browser.setCountryIsoCode("US")
                }

                if (preference.other.redirectCustomTab) {
                    Browser.redirectCustomTab()
                }
            }

            Package.BREEZY_WEATHER -> {
                // Same toggle as the SystemUI side: Breezy pushes the weather data,
                // SystemUI feeds it into the lockscreen clock (needs both scopes).
                if (preference.systemUI.other.useBreezyWeather) {
                    Breezy.pushWeatherOnUpdate()
                }
            }

            Package.CALENDAR -> {
                if (preference.other.enableChineseHolidayDisplay) {
                    Calendar.enableChineseHolidayDisplay()
                }
            }

            Package.CAMERA -> {
                Camera.setBooleanFeature(
                    supportAllMenu = preference.camera.supportAllCameraMenu,
                    disableTemperatureCheck = preference.camera.disableCameraTemperatureCheck
                )
            }

            Package.DIALER -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }

                if (preference.call.showGeocodedLocationInRecentCall) {
                    Call.showGeocodedLocationInRecentCall()
                }

                if (preference.call.isOpStyleCHN) {
                    Call.isOpStyleCHN()
                }
            }

            Package.DUAL_APP -> {
                if (preference.other.makeAllUserAppsAvailable) {
                    DualApp.makeAllUserAppsAvailable()
                }
            }

            Package.GALLERY -> {
                if (preference.other.supportAllGallerySettings) {
                    Gallery.supportAllSettings()
                }

                if (preference.other.supportSharedAlbumsInHide) {
                    Gallery.supportSharedAlbumsInHide()
                }

                if (preference.other.hideVideoEditorStudio) {
                    Gallery.hideVideoEditorStudio()
                }
            }

            Package.HEALTH -> {
                if (preference.other.hideSamsungHealthDiscover) {
                    SamsungHealth.hideDiscover()
                }
            }

            Package.HEALTH_MONITOR -> {
                if (preference.other.bypassHealthMonitorCountryCheck) {
                    HealthMonitor.bypassCountryCheck()
                }
            }

            Package.INCALLUI -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }
            }

            Package.LAUNCHER -> {
                if (preference.other.embedAppInMediaPage) {
                    MediaPage.embedAppInMediaPage()
                }

                if (preference.other.modifyDockBottomPadding) {
                    Launcher.setDockBottomPadding(preference.other.dockBottomPaddingDp)
                }

                if (preference.other.showMemoryUsageInRecents) {
                    Launcher.showMemoryUsageInRecents(
                        preference.other.memoryUsageHeight,
                        preference.other.memoryUsagePosition,
                        preference.other.memoryUsageLandscapeHeight
                    )
                }

                if (preference.other.recentsGridThreeRows) {
                    Launcher.enableThreeRowsRecentsGrid()
                }

                if (preference.other.recentsGridVerticalScroll) {
                    Launcher.setRecentsGridVerticalScroll()
                }

                if (preference.other.hideRecentsCloseAllButton) {
                    Launcher.hideRecentsCloseAllButton()
                }

                if (preference.other.hideAppsSearchBar) {
                    Launcher.hideAppsSearchBar()
                }

                if (preference.other.hidePageIndicator) {
                    Launcher.hidePageIndicator()
                }

                if (preference.other.removeShortcutBadge) {
                    Launcher.removeShortcutBadge()
                }

                if (preference.other.widgetTopOffsetDp > 0) {
                    Launcher.liftHomeWidgets(preference.other.widgetTopOffsetDp)
                }

                if (preference.other.cellTopInsetDp > 0) {
                    Launcher.reduceCellTopInset(preference.other.cellTopInsetDp)
                }

                if (preference.other.allowLandscapeInDiyMode) {
                    Launcher.allowLandscapeInDiyMode()
                }
            }

            Package.MDEC_SERVICE -> {
                if (preference.call.supportCallAndTextOnOtherDevices) {
                    MdecService.supportCallAndTextOnOtherDevices()
                }
            }

            Package.MESSAGING -> {
                if (preference.other.supportBlockMessage) {
                    Messaging.isSupportBlock()
                }
                if (preference.other.unlockRcs) {
                    Messaging.unlockRcs()
                }
            }

            Package.MY_FILES -> {
                if (preference.other.fixMyFilesNetworkStorage) {
                    MyFiles.fixNetworkStorageUpdateCheck()
                }
            }

            Package.NFC -> NFC.filterNfcCards()

            Package.NOTES -> {
                if (preference.other.supportAllNotesFeatures) {
                    Notes.supportAllFeatures()
                }
            }

            Package.PHOTO_RETOUCHING -> {
                if (preference.other.noAIWatermark) {
                    PhotoRetouching.noAIWatermark()
                }
            }

            Package.SETTINGS -> {
                if (preference.android.setBlockableNotificationChannel) {
                    Android.setBlockableNotificationChannel()
                }

                if (preference.settings.showForcePeakRefreshRatePreference) {
                    Settings.showForcePeakRefreshRatePreference()
                }

                if (preference.settings.supportOutdoorMode) {
                    Settings.supportOutdoorMode()
                }

                if (preference.settings.showMoreBatteryInfo) {
                    Settings.showMoreBatteryInfo()
                }

                if (preference.settings.showPackageInfo) {
                    Settings.showPackageInfo()
                }

                if (preference.settings.showWiFiLinkSpeed) {
                    Settings.showWiFiLinkSpeed()
                }

                if (preference.settings.supportAnyFont) {
                    Settings.supportAnyFont()
                }

                if (preference.android.supportAppJumpBlock) {
                    CoreRune.supportAppJumpBlockSettings()
                }

                if (preference.settings.supportAutoPowerOnOff) {
                    Settings.supportAutoPowerOnOff()
                }

                if (preference.settings.spoofPhoneStatusAsOfficial) {
                    Settings.spoofPhoneStatusAsOfficial()
                }
            }

            Package.SKETCH_BOOK -> {
                if (preference.other.noAIWatermark) {
                    SketchBook.noAIWatermark()
                }
            }

            Package.SM_CN -> {
                if (preference.settings.spoofPhoneStatusAsOfficial) {
                    SMCN.spoofPhoneStatusAsOfficial()
                }
            }

            Package.STORE -> {
                GalaxyStore.hideTabs(
                    preference.other.hideGalaxyStoreDiscover,
                    preference.other.hideGalaxyStoreBenefits,
                )
                if (preference.other.setGalaxyStoreSimOperator) {
                    setSimOperator(preference.other.galaxyStoreSimOperator)
                }
                if (preference.other.blockGalaxyStoreAds) {
                    GalaxyStore.blockGalaxyStoreAds()
                }
            }

            Package.SYSTEMUI if (processName == Package.SYSTEMUI) -> {
                // VolumeFix disabled: the volume-panel classes it targets no longer
                // exist on this SystemUI build (every class logged MISSING), so it is
                // a no-op that only costs hook resolution. Kept as a source file.
                // Always-on SystemUI leak fixes (separate hook, no toggle).
                SystemLeaks.apply()

                if (preference.android.setBlockableNotificationChannel) {
                    Android.setBlockableNotificationChannel()
                }

                if (preference.systemUI.other.allowLowBatteryFlashlight) {
                    SystemUIOther.allowLowBatteryFlashlight()
                }

                if (preference.systemUI.notification.autoExpandNotifications) {
                    Notification.autoExpandNotifications()
                }

                run {
                    val leftPaddingDp =
                        if (preference.systemUI.statusBar.modifyStatusBarLeftPadding) {
                            preference.systemUI.statusBar.statusBarLeftPaddingDp
                        } else null
                    val rightPaddingDp =
                        if (preference.systemUI.statusBar.modifyStatusBarRightPadding) {
                            preference.systemUI.statusBar.statusBarRightPaddingDp
                        } else null
                    StatusBar.setStatusBarPaddingDp(leftPaddingDp, rightPaddingDp)
                }

                run {
                    val widthScale = if (preference.systemUI.statusBar.setBatteryIconWidthScale) {
                        preference.systemUI.statusBar.batteryIconWidthScale
                    } else null
                    val heightScale = if (preference.systemUI.statusBar.setBatteryIconHeightScale) {
                        preference.systemUI.statusBar.batteryIconHeightScale
                    } else null
                    StatusBar.setBatteryIconScale(widthScale, heightScale)
                }

                if (preference.systemUI.statusBar.alignStatusBarContentToTop) {
                    StatusBar.alignContentToTop()
                }

                if (preference.systemUI.statusBar.reverseStatusBarLayout) {
                    StatusBar.reverseLayout()
                }

                if (preference.systemUI.other.hideLockscreenEmergencyButton) {
                    SystemUIOther.hideLockscreenEmergencyButton()
                }

                if (preference.systemUI.other.deferFaceUnlockUntilSwipe) {
                    SystemUIOther.deferFaceUnlockUntilSwipe()
                }

                if (preference.systemUI.statusBar.hideBatteryPercentageSign) {
                    StatusBar.hideBatteryPercentageSign()
                }

                if (preference.systemUI.statusBar.hideBatteryIcon) {
                    HideBatteryIcon.apply()
                }

                if (preference.systemUI.statusBar.addBatteryLevelText) {
                    StatusBar.addBatteryLevelText(
                        hidePercentSign = preference.systemUI.statusBar.hideBatteryLevelTextPercentageSign,
                        hideChargingIcon = preference.systemUI.statusBar.hideBatteryLevelTextChargingIcon,
                    )
                }

                with(preference.systemUI.statusBar.networkSpeed) {
                    if (supportRealTime) {
                        NetWorkSpeed.supportRealTime()
                        NetWorkSpeed.configure(this)
                    }
                }

                if (preference.systemUI.statusBar.setStatusBarClockFormat) {
                    val format = preference.systemUI.statusBar.statusBarClockFormat
                    StatusBar.setStatusBarClockFormat(format)
                }

                if (preference.systemUI.statusBar.setStatusBarClockTextScale) {
                    val scale = preference.systemUI.statusBar.statusBarClockTextScale
                    StatusBar.setStatusBarClockTextScale(scale)
                }

                if (preference.systemUI.statusBar.updateStatusBarClockEverySecond) {
                    StatusBar.updateStatusBarClockEverySecond()
                }

                if (preference.systemUI.statusBar.hideSecureFolderStatusBarIcon) {
                    StatusBar.hideSecureFolderStatusBarIcon()
                }

                if (preference.systemUI.statusBar.restoreBluetoothStatusBarIcon) {
                    StatusBar.restoreBluetoothStatusBarIcon()
                }

                if (preference.systemUI.statusBar.physicalEsimAdapterWorkaround) {
                    ESIM.workaroundPhysicalEsimAdapter(
                        preference.systemUI.statusBar.physicalEsimAdapterSimSlot
                    )
                }

                if (preference.systemUI.statusBar.doubleTapStatusBarToSleep) {
                    StatusBar.doubleTapStatusBarToSleep()
                }

                if (preference.systemUI.statusBar.modifyStatusBarMaxNotificationIcons) {
                    val max = preference.systemUI.statusBar.statusBarMaxNotificationIcons
                    StatusBar.setStatusBarMaxNotificationIcons(max)
                }

                if (preference.systemUI.statusBar.showColoredNotificationIcons) {
                    StatusBar.showColoredNotificationIcons()
                }

                if (preference.systemUI.statusBar.setCustomCarrierName) {
                    StatusBar.setCustomCarrierName(preference.systemUI.statusBar.customCarrierName)
                    QS.hookQSCarrierText(preference.systemUI.statusBar.customCarrierName)
                }

                if (preference.systemUI.statusBar.showBluetoothConnectedIcon) {
                    StatusBar.showBluetoothConnectedIcon()
                }

                if (preference.systemUI.statusBar.showChargingCurrent) {
                    StatusBar.showChargingCurrent(preference.systemUI.statusBar.chargingCurrentOffsetMa)
                }

                if (preference.systemUI.statusBar.suppressSlowCharging) {
                    StatusBar.suppressSlowChargingText()
                }

                if (preference.systemUI.statusBar.hideLockscreenStatusBar) {
                    StatusBar.hideLockscreenStatusBar()
                }

                if (preference.settings.supportOutdoorMode) {
                    QS.supportOutdoorMode()
                }

                run {
                    val monospaced = preference.systemUI.qs.setQsClockMonospaced
                    val modifyTextSize = preference.systemUI.qs.modifyQSClockTextSize
                    val textSize = preference.systemUI.qs.qsClockTextSize
                    QS.setQsClockStyle(monospaced, modifyTextSize, textSize)
                }

                if (preference.systemUI.qs.quickQsTileCount != 0) {
                    QS.setQuickQsTileCount(preference.systemUI.qs.quickQsTileCount)
                }

                if (preference.systemUI.qs.hideQuickQsTiles) {
                    QS.hideQuickQsTiles()
                }

                if (preference.systemUI.qs.hideDeviceControlQsTile) {
                    QS.hideDeviceControlQsTile()
                }

                if (preference.systemUI.qs.disableDeviceControlUiOverride) {
                    QS.disableDeviceControlUiOverride()
                }

                if (preference.systemUI.qs.enableExtraBrightnessOutdoorMode) {
                    QS.enableExtraBrightnessOutdoorMode()
                }

                if (preference.systemUI.qs.hideQsLabels) {
                    QS.hideQsLabels()
                }

                if (preference.systemUI.qs.hideSmartViewQsTile) {
                    QS.hideSmartViewQsTile()
                }

                if (preference.systemUI.qs.hideAudioEraserBanner) {
                    QS.hideAudioEraserBanner()
                }

                if (preference.systemUI.qs.turnOn5gQsTile) {
                    QS.turnOn5gQsTile()
                }

                run {
                    val qsBarSet = buildSet {
                        if (preference.systemUI.qs.hideQsBarMediaPlayer) {
                            add(QS.QsBar.MediaPlayer)
                        }
                        if (preference.systemUI.qs.hideQsBarNearbyDevicesAndDeviceControl) {
                            add(QS.QsBar.NearbyDevicesAndDeviceControl)
                        }
                        if (preference.systemUI.qs.hideQsBarSecurityFooter) {
                            add(QS.QsBar.SecurityFooter)
                        }
                        if (preference.systemUI.qs.hideQsBarDataUsage) {
                            add(QS.QsBar.DataUsage)
                        }
                        if (preference.systemUI.qs.hideQsBarSmartViewAndModes) {
                            add(QS.QsBar.SmartViewAndModes)
                        }
                    }

                    QS.hideQsBar(qsBarSet)
                }

                if (preference.systemUI.qs.expandQsSlidersInLandscape) {
                    QS.expandQsSlidersInLandscape()
                }

                if (preference.systemUI.qs.alwaysExpandQsTileChunk) {
                    QS.alwaysExpandQsTileChunk()
                }

                if (preference.systemUI.qs.alwaysShowTimeDateOnQs) {
                    QS.alwaysShowTimeDateOnQs()
                }

                if (preference.systemUI.qs.disableHighBrightnessDialog) {
                    QS.disableHighBrightnessDialog()
                }

                if (preference.systemUI.qs.addBrightnessProgressToQsBar) {
                    QS.addBrightnessProgressToQsBar()
                }

                if (preference.systemUI.qs.addVolumeProgressToQsBar) {
                    QS.addVolumeProgressToQsBar()
                }

                if (preference.systemUI.qs.showTraditionalChineseDateOnQS) {
                    QS.showTraditionalChineseDateOnQS()
                }

                run {
                    QS.openCalendarAndClockWhenTappingDateAndTime(
                        openCalendar = preference.systemUI.qs.openCalendarWhenTappingDate,
                        openClock = preference.systemUI.qs.openClockWhenTappingTime,
                    )
                }

                if (preference.systemUI.aod.wallpaperOnly) {
                    AOD.wallpaperOnly()
                }

                if (preference.systemUI.aod.hideAODChargingInfo) {
                    AOD.hideAODChargingInfo()
                }

                if (preference.systemUI.aod.hideAODStatusBar) {
                    AOD.hideAODStatusBar()
                }

                if (preference.systemUI.aod.disableLockscreenWidgetBlur) {
                    SystemUIOther.disableLockscreenWidgetBlur()
                }

                if (preference.systemUI.aod.removeWidgetBackgrounds) {
                    SystemUIOther.removeWidgetBackgrounds()
                }

                if (preference.systemUI.aod.removeAODBrightnessLimit) {
                    AOD.removeAODBrightnessLimit()
                }

                if (preference.systemUI.aod.aodLockSupportLunar) {
                    AOD.aodLockSupportLunar()
                }

                if (preference.systemUI.aod.edgeLightingDoubleTapToOpenApp) {
                    EdgeLighting.setDoubleTapToOpenApp(true)
                }

                if (preference.systemUI.aod.edgeLightingShowBrightWhenOffScreen) {
                    EdgeLighting.setShowBrightWhenOffScreen(true)
                }

                if (preference.systemUI.other.hideCutoutInReversePortrait) {
                    SystemUIOther.hideCutoutInReversePortrait()
                }
                if (preference.systemUI.other.disableMediaPlayerMarquee) {
                    SystemUIOther.disableMediaPlayerMarquee()
                }
                if (preference.systemUI.other.disableProgressBarOutline) {
                    SystemUIOther.disableProgressBarOutline()
                }
                if (preference.systemUI.other.enable5BarSignalStrength) {
                    SystemUIOther.enable5BarSignalStrength()
                }
                if (preference.systemUI.other.useBreezyWeather) {
                    SystemUIOther.useBreezyWeather()
                }
                if (preference.systemUI.other.disableNotificationShadows) {
                    Notification.disableNotificationShadows()
                }
                if (preference.systemUI.other.enableNotificationExpansionAnimation) {
                    Notification.enableNotificationExpansionAnimation()
                }
                if (preference.systemUI.musicWaves.customizeMusicWaves) {
                    val w = preference.systemUI.musicWaves
                    SystemUIOther.setMusicWaves(w.numWaves, w.cycleCount, w.phaseShift, w.stepX)
                }

                if (preference.systemUI.musicWaves.seekbarFpsCap > 0) {
                    SystemUIOther.setMediaSeekbarFps(preference.systemUI.musicWaves.seekbarFpsCap)
                }

                if (preference.systemUI.notification.disableNotificationGrouping) {
                    Notification.disableNotificationGrouping()
                }
                if (preference.systemUI.notification.hideOngoingActivityMedia) {
                    Notification.hideOngoingActivityMedia(
                        preference.systemUI.notification.hideOngoingActivityMediaPackages
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .toSet()
                    )
                }
                if (preference.systemUI.other.customPowerMenu) {
                    PowerMenu.hookPowerMenuActions(
                        preference.systemUI.other.powerMenuActions,
                    )
                }

                if (preference.android.disableFlagSecure) {
                    DisableFlagSecure.hookSystemUI(classLoader)
                }
            }

            // Edge lighting (brief popups) runs in its own :edgelighting process,
            // so the main-process branch above never fires there.
            Package.SYSTEMUI if (processName == "${Package.SYSTEMUI}:edgelighting") -> {
                if (preference.systemUI.other.enableNotificationExpansionAnimation) {
                    Notification.enableNotificationExpansionAnimation()
                }
            }

            Package.SYSTEMUI if (processName == "${Package.SYSTEMUI}:screenshot") -> {
                if (preference.android.disableFlagSecure) {
                    DisableFlagSecure.hookSystemUI(classLoader)
                }
                if (preference.systemUI.other.disableScreenshotCaptureSound) {
                    SystemUIOther.disableScreenshotCaptureSound()
                }
            }

            Package.TELEPHONYUI -> {
                if (preference.call.supportVoiceCallRecording) {
                    Call.supportVoiceCallRecording(
                        preference.call.preferRecordingButton
                    )
                }

                if (preference.systemUI.qs.turnOn5gQsTile) {
                    QS.turnOn5gQsTile()
                }
            }

            Package.THEME_CENTER -> {
                if (preference.other.setThemeTrialNeverExpired) {
                    ThemeCenter.setTrialNeverExpired()
                }
            }

            Package.THEME_STORE -> {
                if (preference.other.setThemeStoreSimOperator) {
                    setSimOperator(preference.other.themeStoreSimOperator)
                }
            }

            Package.WEATHER -> {
                if (preference.other.setWeatherProviderCN) {
                    Weather.setProviderCN()
                }

                Weather.setWidgetTextScale(preference.other.weatherWidgetTextScale)
            }

            Package.VIDEO -> {
                if (preference.other.showMorePlaybackSpeeds) {
                    Video.showMorePlaybackSpeeds()
                }
            }

            Package.WATCH_MANAGER -> {
                if (preference.other.bypassWatchPairingRegionCheck ||
                    preference.other.watchPairingConnectionMode != WatchPairing.MODE_NONE
                ) {
                    WatchPairing.init(
                        bypassRegionCheck = preference.other.bypassWatchPairingRegionCheck,
                        connectionMode = preference.other.watchPairingConnectionMode,
                        supplementChinaWearOsGms = preference.other.supplementChinaWearOsGms
                    )
                }
            }

            Package.TRANSLATION -> {
                if (preference.other.useSPenGoogleTranslate) {
                    SPen.switchTranslateSource(useGoogle = true)
                }
            }
        }
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) = with(param) {
        val preference = PreferenceProvider.loadPreference() ?: return@with

        if (preference.android.disablePinVerifyPer72h) {
            Android.disablePinVerifyPer72h()
        }

        if (preference.android.modifyMaxNeverKilledAppNum) {
            Android.setMaxNeverKilledAppNum(
                preference.android.maxNeverKilledAppNum
            )
        }

        if (preference.android.setBlockableNotificationChannel) {
            Android.setBlockableNotificationChannel()
        }

        if (preference.android.disableWritingToolkitGlobally) {
            Android.disableWritingToolkitGlobally()
        }

        if (preference.android.supportAppJumpBlock) {
            CoreRune.supportAppJumpBlockAndroid()
        }

        if (preference.android.allowAllRotation) {
            CoreRune.allowAllRotation()
        }

        if (preference.android.liftFcmNetworkLimit) {
            Android.liftFcmNetworkLimit()
        }

        if (preference.android.disableScreenWakeOnPowerUnplugged) {
            Android.disableScreenWakeOnPowerUnplugged()
        }

        if (preference.android.disableMARsAdjustRestrictionMatch ||
            preference.android.whitelistGmsFromMARsAdjustRestrictionMatch
        ) {
            Android.setMARsAdjustRestrictionMatch(
                preference.android.disableMARsAdjustRestrictionMatch,
                preference.android.whitelistGmsFromMARsAdjustRestrictionMatch,
                preference.android.enableMARsAlarmLogging
            )
        }

        if (preference.android.grantGmsExactAlarm) {
            Android.grantGmsExactAlarm(preference.android.enableMARsAlarmLogging)
        }

        if (preference.android.disableLowBatteryDimming) {
            Android.disableLowBatteryDimming()
        }

        if (preference.android.disableFlagSecure) {
            DisableFlagSecure.hookSystemServer(classLoader)
        }

        if (preference.android.removeAasaInstallRestriction) {
            Android.removeAasaInstallRestriction()
        }

        if (preference.android.disableSafeMediaVolume) {
            Android.disableSafeMediaVolume()
        }
    }
}
