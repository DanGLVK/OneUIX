package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.component.OneUILayout

data class FeatureHookInfo(
    val titleRes: Int,
    val descriptionRes: Int,
    val technicalDetailsRes: Int
)

@Composable
fun DetailPaneHooks(modifier: Modifier = Modifier) {
    var selectedFeature by remember { mutableStateOf<FeatureHookInfo?>(null) }

    val androidFeatures = listOf(
        FeatureHookInfo(R.string.setBlockableNotificationChannel_title, R.string.hook_desc_setBlockableNotificationChannel, R.string.hook_tech_setBlockableNotificationChannel),
        FeatureHookInfo(R.string.disablePinVerifyPer72h_title, R.string.hook_desc_disablePinVerifyPer72h, R.string.hook_tech_disablePinVerifyPer72h),
        FeatureHookInfo(R.string.modifyMaxNeverKilledAppNum_title, R.string.hook_desc_modifyMaxNeverKilledAppNum, R.string.hook_tech_modifyMaxNeverKilledAppNum),
        FeatureHookInfo(R.string.supportAppJumpBlock_title, R.string.hook_desc_supportAppJumpBlock, R.string.hook_tech_supportAppJumpBlock),
        FeatureHookInfo(R.string.allowAllRotation_title, R.string.hook_desc_allowAllRotation, R.string.hook_tech_allowAllRotation),
        FeatureHookInfo(R.string.liftFcmNetworkLimit_title, R.string.hook_desc_liftFcmNetworkLimit, R.string.hook_tech_liftFcmNetworkLimit),
        FeatureHookInfo(R.string.disableMARsAdjustRestrictionMatch_title, R.string.disableMARsAdjustRestrictionMatch_summary, R.string.hook_tech_liftFcmNetworkLimit), // Reusing tech info for now
        FeatureHookInfo(R.string.whitelistGmsFromMARsAdjustRestrictionMatch_title, R.string.whitelistGmsFromMARsAdjustRestrictionMatch_summary, R.string.hook_tech_liftFcmNetworkLimit),
        FeatureHookInfo(R.string.grantGmsExactAlarm_title, R.string.grantGmsExactAlarm_summary, R.string.hook_tech_liftFcmNetworkLimit),
        FeatureHookInfo(R.string.enableMARsAlarmLogging_title, R.string.enableMARsAlarmLogging_summary, R.string.hook_tech_liftFcmNetworkLimit),
        FeatureHookInfo(R.string.disableScreenWakeOnPowerUnplugged_title, R.string.hook_desc_disableScreenWakeOnPowerUnplugged, R.string.hook_tech_disableScreenWakeOnPowerUnplugged),
        FeatureHookInfo(R.string.disableWritingToolkitGlobally_title, R.string.hook_desc_disableWritingToolkitGlobally, R.string.hook_tech_disableWritingToolkitGlobally),
    )

    val bluetoothFeatures = listOf(
        FeatureHookInfo(R.string.dismissBatteryNotificationOnDisconnect_title, R.string.hook_desc_dismissBatteryNotificationOnDisconnect, R.string.hook_tech_dismissBatteryNotificationOnDisconnect),
    )

    val systemUiFeatures = listOf(
        FeatureHookInfo(R.string.alwaysExpandQsTileChunk_title, R.string.hook_desc_alwaysExpandQsTileChunk, R.string.hook_tech_alwaysExpandQsTileChunk),
        FeatureHookInfo(R.string.alwaysShowTimeDateOnQs_title, R.string.hook_desc_alwaysShowTimeDateOnQs, R.string.hook_tech_alwaysShowTimeDateOnQs),
        FeatureHookInfo(R.string.hook_title_batteryIconScale, R.string.hook_desc_batteryIconScale, R.string.hook_tech_batteryIconScale),
        FeatureHookInfo(R.string.disableDeviceControlUiOverride_title, R.string.hook_desc_disableDeviceControlUiOverride, R.string.hook_tech_disableDeviceControlUiOverride),
        FeatureHookInfo(R.string.disableScreenshotCaptureSound_title, R.string.hook_desc_disableScreenshotCaptureSound, R.string.hook_tech_disableScreenshotCaptureSound),
        FeatureHookInfo(R.string.enableExtraBrightnessOutdoorMode_title, R.string.hook_desc_enableExtraBrightnessOutdoorMode, R.string.hook_tech_enableExtraBrightnessOutdoorMode),
        FeatureHookInfo(R.string.doubleTapStatusBarToSleep_title, R.string.hook_desc_doubleTapStatusBarToSleep, R.string.hook_tech_doubleTapStatusBarToSleep),
        FeatureHookInfo(R.string.enableNotificationExpansionAnimation_title, R.string.hook_desc_enableNotificationExpansionAnimation, R.string.hook_tech_enableNotificationExpansionAnimation),
        FeatureHookInfo(R.string.hideAODStatusBar_title, R.string.hook_desc_hideAODStatusBar, R.string.hook_tech_hideAODStatusBar),
        FeatureHookInfo(R.string.hideBatteryPercentageSign_title, R.string.hook_desc_hideBatteryPercentageSign, R.string.hook_tech_hideBatteryPercentageSign),
        FeatureHookInfo(R.string.hideCutoutInReversePortrait_title, R.string.hook_desc_hideCutoutInReversePortrait, R.string.hook_tech_hideCutoutInReversePortrait),
        FeatureHookInfo(R.string.hideDeviceControlQsTile_title, R.string.hook_desc_hideDeviceControlQsTile, R.string.hook_tech_hideDeviceControlQsTile),
        FeatureHookInfo(R.string.hideQsBarMediaPlayer_title, R.string.hook_desc_hideQsBarMediaPlayer, R.string.hook_tech_hideQsBarMediaPlayer),
        FeatureHookInfo(R.string.hideQsBarNearbyDevicesAndDeviceControl_title, R.string.hook_desc_hideQsBarNearbyDevicesAndDeviceControl, R.string.hook_tech_hideQsBarNearbyDevicesAndDeviceControl),
        FeatureHookInfo(R.string.hideQsBarSecurityFooter_title, R.string.hook_desc_hideQsBarSecurityFooter, R.string.hook_tech_hideQsBarSecurityFooter),
        FeatureHookInfo(R.string.hideQsBarSmartViewAndModes_title, R.string.hook_desc_hideQsBarSmartViewAndModes, R.string.hook_tech_hideQsBarSmartViewAndModes),
        FeatureHookInfo(R.string.hideQsLabels_title, R.string.hook_desc_hideQsLabels, R.string.hook_tech_hideQsLabels),
        FeatureHookInfo(R.string.hideSecureFolderStatusBarIcon_title, R.string.hook_desc_hideSecureFolderStatusBarIcon, R.string.hook_tech_hideSecureFolderStatusBarIcon),
        FeatureHookInfo(R.string.modifyQSClockTextSize_title, R.string.hook_desc_modifyQSClockTextSize, R.string.hook_tech_modifyQSClockTextSize),
        FeatureHookInfo(R.string.setCustomCarrierName_title, R.string.hook_desc_setCustomCarrierName, R.string.hook_tech_setCustomCarrierName),
        FeatureHookInfo(R.string.setQsClockMonospaced_title, R.string.hook_desc_setQsClockMonospaced, R.string.hook_tech_setQsClockMonospaced),
        FeatureHookInfo(R.string.setStatusBarClockFormat_title, R.string.hook_desc_setStatusBarClockFormat, R.string.hook_tech_setStatusBarClockFormat),
        FeatureHookInfo(R.string.setStatusBarMaxNotificationIcons_title, R.string.hook_desc_setStatusBarMaxNotificationIcons, R.string.hook_tech_setStatusBarMaxNotificationIcons),
        FeatureHookInfo(R.string.addBrightnessProgressToQsBar_title, R.string.hook_desc_addBrightnessProgressToQsBar, R.string.hook_tech_addBrightnessProgressToQsBar),
        FeatureHookInfo(R.string.showBluetoothConnectedIcon_title, R.string.hook_desc_showBluetoothConnectedIcon, R.string.hook_tech_showBluetoothConnectedIcon),
        FeatureHookInfo(R.string.showTraditionalChineseDateOnQS_title, R.string.hook_desc_showTraditionalChineseDateOnQS, R.string.hook_tech_showTraditionalChineseDateOnQS),
        FeatureHookInfo(R.string.aodLockSupportLunar_title, R.string.hook_desc_aodLockSupportLunar, R.string.hook_tech_aodLockSupportLunar),
        FeatureHookInfo(R.string.showSeparateUpDownNetworkSpeeds_title, R.string.hook_desc_showSeparateUpDownNetworkSpeeds, R.string.hook_tech_showSeparateUpDownNetworkSpeeds),
        FeatureHookInfo(R.string.addVolumeProgressToQsBar_title, R.string.hook_desc_addVolumeProgressToQsBar, R.string.hook_tech_addVolumeProgressToQsBar),
        FeatureHookInfo(R.string.hook_title_statusBarPadding, R.string.hook_desc_statusBarPadding, R.string.hook_tech_statusBarPadding),
        FeatureHookInfo(R.string.supportRealTimeNetworkSpeed_title, R.string.hook_desc_supportRealTimeNetworkSpeed, R.string.hook_tech_supportRealTimeNetworkSpeed),
        FeatureHookInfo(R.string.turnOn5gQsTile_title, R.string.hook_desc_turnOn5gQsTile, R.string.hook_tech_turnOn5gQsTile),
        FeatureHookInfo(R.string.updateStatusBarClockEverySecond_title, R.string.hook_desc_updateStatusBarClockEverySecond, R.string.hook_tech_updateStatusBarClockEverySecond),
        FeatureHookInfo(R.string.addBatteryLevelText_title, R.string.hook_desc_addBatteryLevelText, R.string.hook_tech_addBatteryLevelText),
        FeatureHookInfo(R.string.physicalEsimAdapterWorkaround_title, R.string.hook_desc_physicalEsimAdapterWorkaround, R.string.hook_tech_physicalEsimAdapterWorkaround),
        FeatureHookInfo(R.string.hideQsBarDataUsage_title, R.string.hook_desc_hideQsBarDataUsage, R.string.hook_tech_hideQsBarDataUsage),
        FeatureHookInfo(R.string.disableNotificationGrouping_title, R.string.hook_desc_disableNotificationGrouping, R.string.hook_tech_disableNotificationGrouping),
        FeatureHookInfo(R.string.autoExpandNotifications_title, R.string.hook_desc_autoExpandNotifications, R.string.hook_tech_autoExpandNotifications),
        FeatureHookInfo(R.string.hideOngoingActivityMedia_title, R.string.hook_desc_hideOngoingActivityMedia, R.string.hook_tech_hideOngoingActivityMedia),
        FeatureHookInfo(R.string.restoreBluetoothStatusBarIcon_title, R.string.hook_desc_restoreBluetoothStatusBarIcon, R.string.hook_tech_restoreBluetoothStatusBarIcon),
        FeatureHookInfo(R.string.useBreezyWeather_title, R.string.hook_desc_useBreezyWeather, R.string.hook_tech_useBreezyWeather),
        FeatureHookInfo(R.string.customPowerMenu_title, R.string.hook_desc_customPowerMenu, R.string.hook_tech_customPowerMenu),
        FeatureHookInfo(R.string.hideLockscreenStatusBar_title, R.string.hook_desc_hideLockscreenStatusBar, R.string.hook_tech_hideLockscreenStatusBar),
        FeatureHookInfo(R.string.hideSmartViewQsTile_title, R.string.hook_desc_hideSmartViewQsTile, R.string.hook_tech_hideSmartViewQsTile),
        FeatureHookInfo(R.string.networkSpeedThreshold_title, R.string.hook_desc_networkSpeedThreshold, R.string.hook_tech_networkSpeedThreshold),
        FeatureHookInfo(R.string.customizeMusicWaves_title, R.string.hook_desc_customizeMusicWaves, R.string.hook_tech_customizeMusicWaves),
        FeatureHookInfo(R.string.disableLockscreenWidgetBlur_title, R.string.hook_desc_disableLockscreenWidgetBlur, R.string.hook_tech_disableLockscreenWidgetBlur),
        FeatureHookInfo(R.string.removeWidgetBackgrounds_title, R.string.hook_desc_removeWidgetBackgrounds, R.string.hook_tech_removeWidgetBackgrounds),
        FeatureHookInfo(R.string.disableMediaPlayerMarquee_title, R.string.hook_desc_disableMediaPlayerMarquee, R.string.hook_tech_disableMediaPlayerMarquee),
        FeatureHookInfo(R.string.disableNotificationShadows_title, R.string.hook_desc_disableNotificationShadows, R.string.hook_tech_disableNotificationShadows),
        FeatureHookInfo(R.string.disableProgressBarOutline_title, R.string.hook_desc_disableProgressBarOutline, R.string.hook_tech_disableProgressBarOutline),
    )

    val settingsFeatures = listOf(
        FeatureHookInfo(R.string.showForcePeakRefreshRatePreference_title, R.string.hook_desc_showForcePeakRefreshRatePreference, R.string.hook_tech_showForcePeakRefreshRatePreference),
        FeatureHookInfo(R.string.showMoreBatteryInfo_title, R.string.hook_desc_showMoreBatteryInfo, R.string.hook_tech_showMoreBatteryInfo),
        FeatureHookInfo(R.string.showPackageInfo_title, R.string.hook_desc_showPackageInfo, R.string.hook_tech_showPackageInfo),
        FeatureHookInfo(R.string.showWiFiLinkSpeed_title, R.string.hook_desc_showWiFiLinkSpeed, R.string.hook_tech_showWiFiLinkSpeed),
        FeatureHookInfo(R.string.supportAnyFont_title, R.string.hook_desc_supportAnyFont, R.string.hook_tech_supportAnyFont),
        FeatureHookInfo(R.string.supportAutoPowerOnOff_title, R.string.hook_desc_supportAutoPowerOnOff, R.string.hook_tech_supportAutoPowerOnOff),
        FeatureHookInfo(R.string.supportOutdoorMode_title, R.string.hook_desc_supportOutdoorMode, R.string.hook_tech_supportOutdoorMode),
        FeatureHookInfo(R.string.spoofPhoneStatusAsOfficial_title, R.string.hook_desc_spoofPhoneStatusAsOfficial, R.string.hook_tech_spoofPhoneStatusAsOfficial),
    )

    val callFeatures = listOf(
        FeatureHookInfo(R.string.isOpStyleCHN_title, R.string.hook_desc_isOpStyleCHN, R.string.hook_tech_isOpStyleCHN),
        FeatureHookInfo(R.string.showGeocodedLocationInRecentCall_title, R.string.hook_desc_showGeocodedLocationInRecentCall, R.string.hook_tech_showGeocodedLocationInRecentCall),
        FeatureHookInfo(R.string.supportCallAndTextOnOtherDevices_title, R.string.hook_desc_supportCallAndTextOnOtherDevices, R.string.hook_tech_supportCallAndTextOnOtherDevices),
        FeatureHookInfo(R.string.supportVoiceCallRecording_title, R.string.hook_desc_supportVoiceCallRecording, R.string.hook_tech_supportVoiceCallRecording),
    )

    val cameraFeatures = listOf(
        FeatureHookInfo(R.string.disableCameraTemperatureCheck_title, R.string.hook_desc_disableCameraTemperatureCheck, R.string.hook_tech_disableCameraTemperatureCheck),
        FeatureHookInfo(R.string.supportAllCameraMenu_title, R.string.hook_desc_supportAllCameraMenu, R.string.hook_tech_supportAllCameraMenu),
    )

    val videoFeatures = listOf(
        FeatureHookInfo(R.string.showMorePlaybackSpeeds_title, R.string.hook_desc_showMorePlaybackSpeeds, R.string.hook_tech_showMorePlaybackSpeeds),
    )

    val galaxyStoreFeatures = listOf(
        FeatureHookInfo(R.string.blockGalaxyStoreAds_title, R.string.hook_desc_blockGalaxyStoreAds, R.string.hook_tech_blockGalaxyStoreAds),
    )

    val dualAppFeatures = listOf(
        FeatureHookInfo(R.string.makeAllUserAppsAvailable_title, R.string.hook_desc_makeAllUserAppsAvailable, R.string.hook_tech_makeAllUserAppsAvailable),
    )

    val weatherFeatures = listOf(
        FeatureHookInfo(R.string.setWeatherProviderCN_title, R.string.hook_desc_setWeatherProviderCN, R.string.hook_tech_setWeatherProviderCN),
    )

    val launcherFeatures = listOf(
        FeatureHookInfo(R.string.showMemoryUsageInRecents_title, R.string.hook_desc_showMemoryUsageInRecents, R.string.hook_tech_showMemoryUsageInRecents),
        FeatureHookInfo(R.string.hideAppsSearchBar_title, R.string.hook_desc_hideAppsSearchBar, R.string.hook_tech_hideAppsSearchBar),
        FeatureHookInfo(R.string.hideRecentsCloseAllButton_title, R.string.hook_desc_hideRecentsCloseAllButton, R.string.hook_tech_hideRecentsCloseAllButton),
        FeatureHookInfo(R.string.recentsGridThreeRows_title, R.string.hook_desc_recentsGridThreeRows, R.string.hook_tech_recentsGridThreeRows),
        FeatureHookInfo(R.string.recentsGridVerticalScroll_title, R.string.hook_desc_recentsGridVerticalScroll, R.string.hook_tech_recentsGridVerticalScroll),
        FeatureHookInfo(R.string.removeShortcutBadge_title, R.string.hook_desc_removeShortcutBadge, R.string.hook_tech_removeShortcutBadge),
        FeatureHookInfo(R.string.allowLandscapeInDiyMode_title, R.string.hook_desc_allowLandscapeInDiyMode, R.string.hook_tech_allowLandscapeInDiyMode),
    )

    val galleryFeatures = listOf(
        FeatureHookInfo(R.string.supportAllGallerySettings_title, R.string.hook_desc_supportAllGallerySettings, R.string.hook_tech_supportAllGallerySettings),
        FeatureHookInfo(R.string.hideVideoEditorStudio_title, R.string.hook_desc_hideVideoEditorStudio, R.string.hook_tech_hideVideoEditorStudio),
        FeatureHookInfo(R.string.supportSharedAlbumsInHide_title, R.string.hook_desc_supportSharedAlbumsInHide, R.string.hook_tech_supportSharedAlbumsInHide),
    )

    val notesFeatures = listOf(
        FeatureHookInfo(R.string.supportAllNotesFeatures_title, R.string.hook_desc_supportAllNotesFeatures, R.string.hook_tech_supportAllNotesFeatures),
    )

    val calendarFeatures = listOf(
        FeatureHookInfo(R.string.enableChineseHolidayDisplay_title, R.string.hook_desc_enableChineseHolidayDisplay, R.string.hook_tech_enableChineseHolidayDisplay),
    )

    val messagingFeatures = listOf(
        FeatureHookInfo(R.string.supportBlockMessage_title, R.string.hook_desc_supportBlockMessage, R.string.hook_tech_supportBlockMessage),
    )

    val themeCenterFeatures = listOf(
        FeatureHookInfo(R.string.setThemeTrialNeverExpired_title, R.string.hook_desc_setThemeTrialNeverExpired, R.string.hook_tech_setThemeTrialNeverExpired),
    )

    val spenFeatures = listOf(
        FeatureHookInfo(R.string.useSPenGoogleTranslate_title, R.string.hook_desc_useSPenGoogleTranslate, R.string.hook_tech_useSPenGoogleTranslate),
    )

    val watchManagerFeatures = listOf(
        FeatureHookInfo(R.string.bypassWatchPairingRegionCheck_title, R.string.hook_desc_bypassWatchPairingRegionCheck, R.string.hook_tech_bypassWatchPairingRegionCheck),
        FeatureHookInfo(R.string.supplementChinaWearOsGms_title, R.string.hook_desc_supplementChinaWearOsGms, R.string.hook_tech_supplementChinaWearOsGms),
        FeatureHookInfo(R.string.watchPairing_connectionMode_title, R.string.hook_desc_watchPairingConnectionMode, R.string.hook_tech_watchPairingConnectionMode),
    )

    val browserFeatures = listOf(
        FeatureHookInfo(R.string.spoofBrowserCountryCodeToUS_title, R.string.hook_desc_spoofBrowserCountryCodeToUS, R.string.hook_tech_spoofBrowserCountryCodeToUS),
        FeatureHookInfo(R.string.redirect_custom_tab_title, R.string.hook_desc_redirectCustomTab, R.string.hook_tech_redirectCustomTab),
    )

    val photoEditorFeatures = listOf(
        FeatureHookInfo(R.string.noAIWatermark_title, R.string.hook_desc_noAIWatermark, R.string.hook_tech_noAIWatermark),
    )

    val healthMonitorFeatures = listOf(
        FeatureHookInfo(R.string.bypassHealthMonitorCountryCheck_title, R.string.hook_desc_bypassHealthMonitorCountryCheck, R.string.hook_tech_bypassHealthMonitorCountryCheck),
    )

    OneUILayout(
        title = stringResource(R.string.hooks),
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.hooks_technical_tip),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )

        val hookSections = listOf(
            stringResource(R.string.hook_title_android_system) to androidFeatures,
            stringResource(R.string.hook_title_bluetooth) to bluetoothFeatures,
            stringResource(R.string.calendar) to calendarFeatures,
            stringResource(R.string.call_settings) to callFeatures,
            stringResource(R.string.camera_settings) to cameraFeatures,
            stringResource(R.string.dual_app) to dualAppFeatures,
            stringResource(R.string.galaxy_store) to galaxyStoreFeatures,
            stringResource(R.string.gallery) to galleryFeatures,
            stringResource(R.string.health_monitor) to healthMonitorFeatures,
            stringResource(R.string.launcher) to launcherFeatures,
            stringResource(R.string.messaging) to messagingFeatures,
            stringResource(R.string.photo_editor) to photoEditorFeatures,
            stringResource(R.string.samsung_browser) to browserFeatures,
            stringResource(R.string.spen) to spenFeatures,
            stringResource(R.string.watch_pairing) to watchManagerFeatures,
            stringResource(R.string.samsung_notes) to notesFeatures,
            stringResource(R.string.hook_title_settings_app) to settingsFeatures,
            stringResource(R.string.hook_title_system_ui) to systemUiFeatures,
            stringResource(R.string.theme_center) to themeCenterFeatures,
            stringResource(R.string.video) to videoFeatures,
            stringResource(R.string.weather) to weatherFeatures,
        ).sortedBy { it.first }

        hookSections.forEach { (title, features) ->
            HookSection(title, features) { selectedFeature = it }
        }
    }

    selectedFeature?.let { feature ->
        AlertDialog(
            onDismissRequest = { selectedFeature = null },
            title = {
                Text(
                    text = stringResource(feature.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = stringResource(feature.descriptionRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(R.string.hooks_technical_logic),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(feature.technicalDetailsRes),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedFeature = null }) {
                    Text(stringResource(R.string.close))
                }
            },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        )
    }
}

@Composable
fun HookSection(
    title: String,
    features: List<FeatureHookInfo>,
    onFeatureClick: (FeatureHookInfo) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 24.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp, start = 8.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val sortedFeatures = features.map { it to stringResource(it.titleRes) }.sortedBy { it.second }
                sortedFeatures.forEachIndexed { index, (feature, _) ->
                    HookItem(feature, onFeatureClick)
                    if (index < sortedFeatures.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HookItem(feature: FeatureHookInfo, onClick: (FeatureHookInfo) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(0.dp)) // Managed by parent surface and clipping
            .clickable { onClick(feature) }
            .padding(20.dp)
    ) {
        Text(
            text = stringResource(feature.titleRes),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(feature.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
