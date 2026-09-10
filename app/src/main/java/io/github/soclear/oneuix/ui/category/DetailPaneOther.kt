package io.github.soclear.oneuix.ui.category

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.data.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SelectItem
import io.github.soclear.oneuix.ui.component.SwitchItem
import java.text.Collator
import kotlin.math.roundToInt

private const val WATCH_PAIRING_MODE_CN = 1

@Composable
fun DetailPaneOther(
    uiState: Preference.Other,
    onEvent: (OtherEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val collator = Collator.getInstance()
    OneUILayout(
        title = stringResource(R.string.other_features),
        modifier = modifier
    ) {
        val sections = mutableListOf<Pair<String, List<Pair<String, @Composable () -> Unit>>>>()

        // Galaxy Store
        sections.add(
            stringResource(id = R.string.galaxy_store) to listOf(
                stringResource(id = R.string.blockGalaxyStoreAds_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.ad_off),
                        title = stringResource(id = R.string.blockGalaxyStoreAds_title),
                        summary = stringResource(id = R.string.blockGalaxyStoreAds_summary),
                        checked = uiState.blockGalaxyStoreAds,
                        onCheckedChange = { onEvent(OtherEvent.BlockGalaxyStoreAds(it)) }
                    )
                }
            )
        )

        // Samsung Health
        sections.add(
            stringResource(id = R.string.health_monitor) to listOf(
                stringResource(id = R.string.bypassHealthMonitorCountryCheck_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.health_metrics),
                        title = stringResource(id = R.string.bypassHealthMonitorCountryCheck_title),
                        summary = stringResource(id = R.string.bypassHealthMonitorCountryCheck_summary),
                        checked = uiState.bypassHealthMonitorCountryCheck,
                        onCheckedChange = { onEvent(OtherEvent.BypassHealthMonitorCountryCheck(it)) }
                    )
                }
            )
        )

        // Samsung Browser
        sections.add(
            stringResource(id = R.string.samsung_browser) to listOf(
                stringResource(id = R.string.spoofBrowserCountryCodeToUS_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.language_us),
                        title = stringResource(id = R.string.spoofBrowserCountryCodeToUS_title),
                        summary = stringResource(id = R.string.spoofBrowserCountryCodeToUS_summary),
                        checked = uiState.spoofBrowserCountryCodeToUS,
                        onCheckedChange = { onEvent(OtherEvent.SpoofBrowserCountryCodeToUS(it)) }
                    )
                },
                stringResource(id = R.string.redirect_custom_tab_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.tab_move),
                        title = stringResource(id = R.string.redirect_custom_tab_title),
                        summary = stringResource(id = R.string.redirect_custom_tab_summary),
                        checked = uiState.redirectCustomTab,
                        onCheckedChange = { onEvent(OtherEvent.RedirectCustomTab(it)) }
                    )
                }
            )
        )

        // Productivity (Calendar & Notes)
        val productivityItems = mutableListOf<Pair<String, @Composable () -> Unit>>()
        productivityItems.add(stringResource(id = R.string.enableChineseHolidayDisplay_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.today),
                title = stringResource(id = R.string.enableChineseHolidayDisplay_title),
                checked = uiState.enableChineseHolidayDisplay,
                onCheckedChange = { onEvent(OtherEvent.EnableChineseHolidayDisplay(it)) }
            )
        })
        productivityItems.add(stringResource(id = R.string.supportAllNotesFeatures_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.notes),
                title = stringResource(id = R.string.supportAllNotesFeatures_title),
                summary = stringResource(id = R.string.supportAllNotesFeatures_summary),
                checked = uiState.supportAllNotesFeatures,
                onCheckedChange = { onEvent(OtherEvent.SupportAllNotesFeatures(it)) }
            )
        })
        productivityItems.add(stringResource(id = R.string.useSPenGoogleTranslate_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.spen),
                title = stringResource(id = R.string.useSPenGoogleTranslate_title),
                summary = stringResource(id = R.string.useSPenGoogleTranslate_summary),
                checked = uiState.useSPenGoogleTranslate,
                onCheckedChange = { onEvent(OtherEvent.UseSPenGoogleTranslate(it)) }
            )
        })
        sections.add(stringResource(id = R.string.calendar) to productivityItems)

        // Multimedia (Gallery & Video)
        val multimediaItems = mutableListOf<Pair<String, @Composable () -> Unit>>()
        multimediaItems.add(stringResource(id = R.string.noAIWatermark_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.branding_watermark),
                title = stringResource(id = R.string.noAIWatermark_title),
                checked = uiState.noAIWatermark,
                onCheckedChange = { onEvent(OtherEvent.NoAIWatermark(it)) }
            )
        })
        multimediaItems.add(stringResource(id = R.string.supportAllGallerySettings_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.photo_library),
                title = stringResource(id = R.string.supportAllGallerySettings_title),
                summary = stringResource(id = R.string.supportAllGallerySettings_summary),
                checked = uiState.supportAllGallerySettings,
                onCheckedChange = { onEvent(OtherEvent.SupportAllGallerySettings(it)) }
            )
        })
        multimediaItems.add(stringResource(id = R.string.showMorePlaybackSpeeds_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.fast_forward),
                title = stringResource(id = R.string.showMorePlaybackSpeeds_title),
                summary = stringResource(id = R.string.showMorePlaybackSpeeds_summary),
                checked = uiState.showMorePlaybackSpeeds,
                onCheckedChange = { onEvent(OtherEvent.ShowMorePlaybackSpeeds(it)) }
            )
        })
        sections.add(stringResource(id = R.string.gallery) to multimediaItems)

        // System & Other
        val systemItems = mutableListOf<Pair<String, @Composable () -> Unit>>()
        systemItems.add(stringResource(id = R.string.makeAllUserAppsAvailable_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.apk_document),
                title = stringResource(id = R.string.makeAllUserAppsAvailable_title),
                checked = uiState.makeAllUserAppsAvailable,
                onCheckedChange = { onEvent(OtherEvent.MakeAllUserAppsAvailable(it)) }
            )
        })
        systemItems.add(stringResource(id = R.string.setThemeTrialNeverExpired_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.format_paint),
                title = stringResource(id = R.string.setThemeTrialNeverExpired_title),
                checked = uiState.setThemeTrialNeverExpired,
                onCheckedChange = { onEvent(OtherEvent.SetThemeTrialNeverExpired(it)) }
            )
        })
        systemItems.add(stringResource(id = R.string.setWeatherProviderCN_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.partly_cloudy_day),
                title = stringResource(id = R.string.setWeatherProviderCN_title),
                checked = uiState.setWeatherProviderCN,
                onCheckedChange = { onEvent(OtherEvent.SetWeatherProviderCN(it)) }
            )
        })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            systemItems.add(stringResource(id = R.string.showMemoryUsageInRecents_title) to {
                var height by remember { mutableFloatStateOf(uiState.memoryUsageHeight.toFloat()) }
                Column(modifier = Modifier.animateContentSize()) {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.memory),
                        title = stringResource(id = R.string.showMemoryUsageInRecents_title),
                        checked = uiState.showMemoryUsageInRecents,
                        onCheckedChange = { onEvent(OtherEvent.ShowMemoryUsageInRecents(it)) }
                    )
                    AnimatedVisibility(visible = uiState.showMemoryUsageInRecents) {
                        Column {
                            SelectItem(
                                title = stringResource(id = R.string.memoryUsagePosition_title),
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                entries = listOf(
                                    stringResource(id = R.string.memoryUsagePosition_bottom),
                                    stringResource(id = R.string.memoryUsagePosition_top)
                                ),
                                selectedIndex = uiState.memoryUsagePosition,
                                onSelectedIndexChange = { onEvent(OtherEvent.MemoryUsagePosition(it)) }
                            )

                            Text(
                                text = stringResource(id = R.string.memoryUsageHeight_title) + ": ${height.roundToInt()}dp",
                                modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Slider(
                                value = height,
                                onValueChange = { height = it },
                                modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 16.dp),
                                valueRange = 0f..500f,
                                onValueChangeFinished = {
                                    onEvent(OtherEvent.MemoryUsageHeight(height.roundToInt()))
                                }
                            )
                        }
                    }
                }
            })
        }
        systemItems.add(stringResource(id = R.string.supportBlockMessage_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.sms),
                title = stringResource(id = R.string.supportBlockMessage_title),
                checked = uiState.supportBlockMessage,
                onCheckedChange = { onEvent(OtherEvent.SupportBlockMessage(it)) }
            )
        })
        sections.add(stringResource(id = R.string.category_system) to systemItems)

        // Launcher
        val launcherItems = mutableListOf<Pair<String, @Composable () -> Unit>>()
        launcherItems.add(stringResource(id = R.string.hideAppsSearchBar_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.apps),
                title = stringResource(id = R.string.hideAppsSearchBar_title),
                checked = uiState.hideAppsSearchBar,
                onCheckedChange = { onEvent(OtherEvent.HideAppsSearchBar(it)) }
            )
        })
        launcherItems.add(stringResource(id = R.string.removeShortcutBadge_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.position_bottom_right),
                title = stringResource(id = R.string.removeShortcutBadge_title),
                summary = stringResource(id = R.string.removeShortcutBadge_summary),
                checked = uiState.removeShortcutBadge,
                onCheckedChange = { onEvent(OtherEvent.RemoveShortcutBadge(it)) }
            )
        })
        sections.add(stringResource(id = R.string.launcher) to launcherItems)

        // Watch Pairing
        val watchPairingItems = mutableListOf<Pair<String, @Composable () -> Unit>>()
        watchPairingItems.add(stringResource(id = R.string.bypassWatchPairingRegionCheck_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.lock_open),
                title = stringResource(id = R.string.bypassWatchPairingRegionCheck_title),
                summary = stringResource(id = R.string.bypassWatchPairingRegionCheck_summary),
                checked = uiState.bypassWatchPairingRegionCheck,
                onCheckedChange = { onEvent(OtherEvent.BypassWatchPairingRegionCheck(it)) }
            )
        })
        watchPairingItems.add(stringResource(id = R.string.watchPairingConnectionMode_title) to {
            SelectItem(
                title = stringResource(id = R.string.watchPairingConnectionMode_title),
                icon = ImageVector.vectorResource(id = R.drawable.watch_pairing),
                entries = listOf(
                    stringResource(id = R.string.watchPairingConnectionMode_none),
                    stringResource(id = R.string.watchPairingConnectionMode_china),
                    stringResource(id = R.string.watchPairingConnectionMode_global)
                ),
                selectedIndex = uiState.watchPairingConnectionMode,
                onSelectedIndexChange = { onEvent(OtherEvent.WatchPairingConnectionMode(it)) }
            )
        })
        watchPairingItems.add(stringResource(id = R.string.supplementChinaWearOsGms_title) to {
            SwitchItem(
                icon = ImageVector.vectorResource(id = R.drawable.google_play),
                title = stringResource(id = R.string.supplementChinaWearOsGms_title),
                summary = stringResource(id = R.string.supplementChinaWearOsGms_summary),
                checked = uiState.supplementChinaWearOsGms,
                onCheckedChange = { onEvent(OtherEvent.SupplementChinaWearOsGms(it)) }
            )
        })
        sections.add(stringResource(id = R.string.watch_pairing) to watchPairingItems)

        // Sort sections alphabetically by title
        sections.sortWith { a, b -> collator.compare(a.first, b.first) }

        sections.forEach { (sectionTitle, items) ->
            DividerText(sectionTitle)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    // Sort items within section alphabetically by title
                    val sortedItems = items.sortedWith { a, b -> collator.compare(a.first, b.first) }
                    sortedItems.forEachIndexed { index, item ->
                        item.second()
                        if (index < sortedItems.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DividerText(text: String) = Text(
    text = text,
    modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 8.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun DividerText(@StringRes id: Int) = DividerText(stringResource(id))

sealed interface OtherEvent {
    @JvmInline
    value class BlockGalaxyStoreAds(val value: Boolean) : OtherEvent

    @JvmInline
    value class BypassHealthMonitorCountryCheck(val value: Boolean) : OtherEvent

    @JvmInline
    value class BypassWatchPairingRegionCheck(val value: Boolean) : OtherEvent

    @JvmInline
    value class EnableChineseHolidayDisplay(val value: Boolean) : OtherEvent

    @JvmInline
    value class HideAppsSearchBar(val value: Boolean) : OtherEvent

    @JvmInline
    value class MakeAllUserAppsAvailable(val value: Boolean) : OtherEvent

    @JvmInline
    value class NoAIWatermark(val value: Boolean) : OtherEvent

    @JvmInline
    value class RemoveShortcutBadge(val value: Boolean) : OtherEvent

    @JvmInline
    value class SetThemeTrialNeverExpired(val value: Boolean) : OtherEvent

    @JvmInline
    value class SetWeatherProviderCN(val value: Boolean) : OtherEvent

    @JvmInline
    value class ShowMemoryUsageInRecents(val value: Boolean) : OtherEvent

    @JvmInline
    value class MemoryUsageHeight(val value: Int) : OtherEvent

    @JvmInline
    value class MemoryUsagePosition(val value: Int) : OtherEvent

    @JvmInline
    value class ShowMorePlaybackSpeeds(val value: Boolean) : OtherEvent

    @JvmInline
    value class RedirectCustomTab(val value: Boolean) : OtherEvent

    @JvmInline
    value class SpoofBrowserCountryCodeToUS(val value: Boolean) : OtherEvent

    @JvmInline
    value class SupplementChinaWearOsGms(val value: Boolean) : OtherEvent

    @JvmInline
    value class SupportAllGallerySettings(val value: Boolean) : OtherEvent

    @JvmInline
    value class SupportAllNotesFeatures(val value: Boolean) : OtherEvent

    @JvmInline
    value class SupportBlockMessage(val value: Boolean) : OtherEvent

    @JvmInline
    value class UseSPenGoogleTranslate(val value: Boolean) : OtherEvent

    @JvmInline
    value class WatchPairingConnectionMode(val value: Int) : OtherEvent
}

fun SettingViewModel.onOtherEvent(event: OtherEvent) {
    updateData { preference ->
        when (event) {
            is OtherEvent.BlockGalaxyStoreAds -> preference.copy(
                other = preference.other.copy(
                    blockGalaxyStoreAds = event.value
                )
            )

            is OtherEvent.BypassHealthMonitorCountryCheck -> preference.copy(
                other = preference.other.copy(
                    bypassHealthMonitorCountryCheck = event.value
                )
            )

            is OtherEvent.BypassWatchPairingRegionCheck -> preference.copy(
                other = preference.other.copy(
                    bypassWatchPairingRegionCheck = event.value
                )
            )

            is OtherEvent.EnableChineseHolidayDisplay -> preference.copy(
                other = preference.other.copy(
                    enableChineseHolidayDisplay = event.value
                )
            )

            is OtherEvent.HideAppsSearchBar -> preference.copy(
                other = preference.other.copy(
                    hideAppsSearchBar = event.value
                )
            )

            is OtherEvent.MakeAllUserAppsAvailable -> preference.copy(
                other = preference.other.copy(
                    makeAllUserAppsAvailable = event.value
                )
            )

            is OtherEvent.NoAIWatermark -> preference.copy(
                other = preference.other.copy(
                    noAIWatermark = event.value
                )
            )

            is OtherEvent.RemoveShortcutBadge -> preference.copy(
                other = preference.other.copy(
                    removeShortcutBadge = event.value
                )
            )

            is OtherEvent.SetThemeTrialNeverExpired -> preference.copy(
                other = preference.other.copy(
                    setThemeTrialNeverExpired = event.value
                )
            )

            is OtherEvent.SetWeatherProviderCN -> preference.copy(
                other = preference.other.copy(
                    setWeatherProviderCN = event.value
                )
            )

            is OtherEvent.ShowMemoryUsageInRecents -> preference.copy(
                other = preference.other.copy(
                    showMemoryUsageInRecents = event.value
                )
            )

            is OtherEvent.MemoryUsageHeight -> preference.copy(
                other = preference.other.copy(
                    memoryUsageHeight = event.value
                )
            )

            is OtherEvent.MemoryUsagePosition -> preference.copy(
                other = preference.other.copy(
                    memoryUsagePosition = event.value
                )
            )

            is OtherEvent.ShowMorePlaybackSpeeds -> preference.copy(
                other = preference.other.copy(
                    showMorePlaybackSpeeds = event.value
                )
            )

            is OtherEvent.RedirectCustomTab -> preference.copy(
                other = preference.other.copy(
                    redirectCustomTab = event.value
                )
            )

            is OtherEvent.SpoofBrowserCountryCodeToUS -> preference.copy(
                other = preference.other.copy(
                    spoofBrowserCountryCodeToUS = event.value
                )
            )

            is OtherEvent.SupplementChinaWearOsGms -> preference.copy(
                other = preference.other.copy(
                    supplementChinaWearOsGms = event.value
                )
            )

            is OtherEvent.SupportAllGallerySettings -> preference.copy(
                other = preference.other.copy(
                    supportAllGallerySettings = event.value
                )
            )

            is OtherEvent.SupportAllNotesFeatures -> preference.copy(
                other = preference.other.copy(
                    supportAllNotesFeatures = event.value
                )
            )

            is OtherEvent.SupportBlockMessage -> preference.copy(
                other = preference.other.copy(
                    supportBlockMessage = event.value
                )
            )

            is OtherEvent.UseSPenGoogleTranslate -> preference.copy(
                other = preference.other.copy(
                    useSPenGoogleTranslate = event.value
                )
            )

            is OtherEvent.WatchPairingConnectionMode -> preference.copy(
                other = preference.other.copy(
                    watchPairingConnectionMode = event.value,
                    supplementChinaWearOsGms = if (event.value == WATCH_PAIRING_MODE_CN) {
                        preference.other.supplementChinaWearOsGms
                    } else {
                        false
                    }
                )
            )
        }
    }
}
