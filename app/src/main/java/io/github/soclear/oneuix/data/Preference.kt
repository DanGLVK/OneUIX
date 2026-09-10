package io.github.soclear.oneuix.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Preference(
    val android: Android = Android(),
    val systemUI: SystemUI = SystemUI(),
    val settings: Settings = Settings(),
    val call: Call = Call(),
    val camera: Camera = Camera(),
    val other: Other = Other(),
) {
    @Serializable
    data class Android(
        val disablePinVerifyPer72h: Boolean = false,
        val maxNeverKilledAppNum: Int = 5,
        val modifyMaxNeverKilledAppNum: Boolean = false,
        val setBlockableNotificationChannel: Boolean = false,
        val supportAppJumpBlock: Boolean = false,
        val allowAllRotation: Boolean = false,
        val liftFcmNetworkLimit: Boolean = false,
        val disableScreenWakeOnPowerUnplugged: Boolean = false,
        val disableMARsAdjustRestrictionMatch: Boolean = false,
        val whitelistGmsFromMARsAdjustRestrictionMatch: Boolean = false,
        val grantGmsExactAlarm: Boolean = false,
        val enableMARsAlarmLogging: Boolean = false,
        val disableWritingToolkitGlobally: Boolean = false,
    )

    @Serializable
    data class SystemUI(
        val statusBar: StatusBar = StatusBar(),
        val qs: QS = QS(),
        val aod: AOD = AOD(),
        val musicWaves: MusicWaves = MusicWaves(),
        val other: Other = Other(),
    ) {
        @Serializable
        data class MusicWaves(
            val customizeMusicWaves: Boolean = false,
            val numWaves: Int = 2,
            val cycleCount: Int = 3,
            val phaseShift: Float = -0.025f,
            val stepX: Int = 2,
        )

        @Serializable
        data class StatusBar(
            val addBatteryLevelText: Boolean = false,
            val batteryIconHeightScale: Float = 1f,
            val batteryIconWidthScale: Float = 1f,
            val customCarrierName: String = "",
            val doubleTapStatusBarToSleep: Boolean = false,
            val hideBatteryIcon: Boolean = false,
            val hideBatteryLevelTextChargingIcon: Boolean = false,
            val hideBatteryLevelTextPercentageSign: Boolean = false,
            val hideBatteryPercentageSign: Boolean = false,
            val hideLockscreenStatusBar: Boolean = false,
            val hideSecureFolderStatusBarIcon: Boolean = false,
            val modifyStatusBarLeftPadding: Boolean = false,
            val modifyStatusBarMaxNotificationIcons: Boolean = false,
            val modifyStatusBarRightPadding: Boolean = false,
            val physicalEsimAdapterSimSlot: Int = 1,
            val physicalEsimAdapterWorkaround: Boolean = false,
            val restoreBluetoothStatusBarIcon: Boolean = false,
            val setBatteryIconHeightScale: Boolean = false,
            val setBatteryIconWidthScale: Boolean = false,
            val setCustomCarrierName: Boolean = false,
            val setStatusBarClockFormat: Boolean = false,
            val setStatusBarClockTextScale: Boolean = false,
            val showBluetoothConnectedIcon: Boolean = false,
            val showSeparateUpDownNetworkSpeeds: Boolean = false,
            val statusBarClockFormat: String = "HH:mm",
            val statusBarClockTextScale: Float = 1f,
            val statusBarLeftPaddingDp: Float = 0f,
            val statusBarMaxNotificationIcons: Int = 4,
            val statusBarRightPaddingDp: Float = 0f,
            val supportRealTimeNetworkSpeed: Boolean = true,
            val updateStatusBarClockEverySecond: Boolean = false,
        )

        @Serializable
        data class QS(
            val addBrightnessProgressToQsBar: Boolean = false,
            val addVolumeProgressToQsBar: Boolean = false,
            val alwaysExpandQsTileChunk: Boolean = false,
            val alwaysShowTimeDateOnQs: Boolean = false,
            val disableDeviceControlUiOverride: Boolean = false,
            val enableExtraBrightnessOutdoorMode: Boolean = false,
            val hideDeviceControlQsTile: Boolean = false,
            val hideQsBarDataUsage: Boolean = false,
            val hideQsBarMediaPlayer: Boolean = false,
            val hideQsBarNearbyDevicesAndDeviceControl: Boolean = false,
            val hideQsBarSecurityFooter: Boolean = false,
            val hideQsBarSmartViewAndModes: Boolean = false,
            val hideQsLabels: Boolean = false,
            val hideSmartViewQsTile: Boolean = false,
            val modifyQSClockTextSize: Boolean = false,
            val qsClockTextSize: Float = 32f,
            val setQsClockMonospaced: Boolean = false,
            val showTraditionalChineseDateOnQS: Boolean = false,
            val turnOn5gQsTile: Boolean = false,
        )

        @Serializable
        data class AOD(
            val aodLockSupportLunar: Boolean = false,
            val disableLockscreenWidgetBlur: Boolean = false,
            val hideAODStatusBar: Boolean = false,
        )

        @Serializable
        data class Other(
            val customPowerMenu: Boolean = false,
            val disableMediaPlayerMarquee: Boolean = false,
            val disableNotificationGrouping: Boolean = false,
            val autoExpandNotifications: Boolean = false,
            val disableNotificationShadows: Boolean = false,
            val disableProgressBarOutline: Boolean = false,
            val disableScreenshotCaptureSound: Boolean = false,
            val enable5BarSignalStrength: Boolean = false,
            val enableNotificationExpansionAnimation: Boolean = false,
            val hideCutoutInReversePortrait: Boolean = false,
            val hideOngoingActivityMedia: Boolean = false,
            val hideOngoingActivityMediaPackages: String = "",
            val powerMenuActions: List<PowerMenuAction> = PowerMenuAction.defaultPreferences(),
            val useBreezyWeather: Boolean = false,
        )
    }

    @Serializable
    data class Settings(
        val showForcePeakRefreshRatePreference: Boolean = true,
        val showMoreBatteryInfo: Boolean = true,
        val showPackageInfo: Boolean = true,
        val showWiFiLinkSpeed: Boolean = false,
        val spoofPhoneStatusAsOfficial: Boolean = false,
        val supportAnyFont: Boolean = true,
        val supportAutoPowerOnOff: Boolean = false,
        val supportOutdoorMode: Boolean = false,
    )

    @Serializable
    data class Call(
        val isOpStyleCHN: Boolean = false,
        val preferRecordingButton: Boolean = true,
        val showGeocodedLocationInRecentCall: Boolean = false,
        val supportCallAndTextOnOtherDevices: Boolean = false,
        val supportVoiceCallRecording: Boolean = true,
    )

    @Serializable
    data class Camera(
        val disableCameraTemperatureCheck: Boolean = false,
        val supportAllCameraMenu: Boolean = true,
    )

    @Serializable
    data class Other(
        val blockGalaxyStoreAds: Boolean = true,
        val bypassHealthMonitorCountryCheck: Boolean = false,
        val bypassWatchPairingRegionCheck: Boolean = false,
        val enableChineseHolidayDisplay: Boolean = false,
        val hideAppsSearchBar: Boolean = false,
        val makeAllUserAppsAvailable: Boolean = true,
        val noAIWatermark: Boolean = true,
        val redirectCustomTab: Boolean = false,
        val removeShortcutBadge: Boolean = false,
        val setThemeTrialNeverExpired: Boolean = true,
        val setWeatherProviderCN: Boolean = false,
        val showMemoryUsageInRecents: Boolean = false,
        val memoryUsageHeight: Int = 150,
        val memoryUsagePosition: Int = 0, // 0: Bottom, 1: Top
        val hideRecentsCloseAllButton: Boolean = false,
        val showMorePlaybackSpeeds: Boolean = false,
        val spoofBrowserCountryCodeToUS: Boolean = false,
        val supplementChinaWearOsGms: Boolean = false,
        val supportAllGallerySettings: Boolean = true,
        val supportSharedAlbumsInHide: Boolean = false,
        val hideVideoEditorStudio: Boolean = false,
        val supportAllNotesFeatures: Boolean = true,
        val supportBlockMessage: Boolean = true,
        val useSPenGoogleTranslate: Boolean = false,
        val watchPairingConnectionMode: Int = 0,
    )

    companion object {
        const val FILE_NAME = "preference.json"
    }
}

val IgnoreUnknownKeysJson = Json {
    ignoreUnknownKeys = true
}
