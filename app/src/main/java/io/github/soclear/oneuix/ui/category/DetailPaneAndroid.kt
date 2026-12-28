package io.github.soclear.oneuix.ui.category

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SwitchItem
import java.text.Collator
import kotlin.math.roundToInt
import io.github.soclear.oneuix.common.R as CommonR

@Composable
fun DetailPaneAndroid(
    uiState: Preference.Android,
    onEvent: (AndroidEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val collator = Collator.getInstance()
    OneUILayout(
        title = stringResource(R.string.android_system),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Spacer(modifier = Modifier.height(30.dp))
                Button(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    onClick = {
                        runCatching { ProcessBuilder("su", "-c", "setprop ctl.restart zygote").start() }
                    }
                ) {
                    Text(text = stringResource(CommonR.string.softReboot))
                }
                Spacer(modifier = Modifier.height(16.dp))
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(
                    stringResource(id = R.string.disablePinVerifyPer72h_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.lock_clock),
                            title = stringResource(id = R.string.disablePinVerifyPer72h_title),
                            checked = uiState.disablePinVerifyPer72h,
                            onCheckedChange = { onEvent(AndroidEvent.DisablePinVerifyPer72h(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.modifyMaxNeverKilledAppNum_title) to {
                        var max by remember { mutableIntStateOf(uiState.maxNeverKilledAppNum) }
                        var expanded by rememberSaveable { mutableStateOf(false) }

                        Column {
                            SwitchItem(
                                title = stringResource(id = R.string.modifyMaxNeverKilledAppNum_title),
                                modifier = Modifier.animateContentSize(),
                                summary = if (uiState.modifyMaxNeverKilledAppNum) max.toString() else null,
                                icon = ImageVector.vectorResource(id = R.drawable.apps),
                                clickable = true,
                                onClick = { expanded = !expanded },
                                checked = uiState.modifyMaxNeverKilledAppNum,
                                onCheckedChange = {
                                    if (it && max == 5) {
                                        expanded = true
                                    } else if (!it) {
                                        expanded = false
                                    }
                                    onEvent(AndroidEvent.ModifyMaxNeverKilledAppNum(it))
                                }
                            )

                            AnimatedVisibility(expanded && uiState.modifyMaxNeverKilledAppNum) {
                                Slider(
                                    value = max.toFloat(),
                                    onValueChange = { max = it.roundToInt() },
                                    modifier = Modifier.padding(
                                        start = 32.dp,
                                        end = 32.dp,
                                        bottom = 16.dp
                                    ),
                                    valueRange = 5f..30f,
                                    steps = 24,
                                    onValueChangeFinished = {
                                        onEvent(AndroidEvent.MaxNeverKilledAppNum(max))
                                    }
                                )
                            }
                        }
                    }
                )

                items.add(
                    stringResource(id = R.string.setBlockableNotificationChannel_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.notifications),
                            title = stringResource(id = R.string.setBlockableNotificationChannel_title),
                            summary = stringResource(id = R.string.setBlockableNotificationChannel_summary),
                            checked = uiState.setBlockableNotificationChannel,
                            onCheckedChange = { onEvent(AndroidEvent.SetBlockableNotificationChannel(it)) }
                        )
                    }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    items.add(
                        stringResource(id = R.string.supportAppJumpBlock_title) to {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.block),
                                title = stringResource(id = R.string.supportAppJumpBlock_title),
                                summary = stringResource(id = R.string.supportAppJumpBlock_summary),
                                checked = uiState.supportAppJumpBlock,
                                onCheckedChange = { onEvent(AndroidEvent.SupportAppJumpBlock(it)) }
                            )
                        }
                    )
                }

                items.add(
                    stringResource(id = R.string.allowAllRotation_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.expand),
                            title = stringResource(id = R.string.allowAllRotation_title),
                            summary = stringResource(id = R.string.allowAllRotation_summary),
                            checked = uiState.allowAllRotation,
                            onCheckedChange = { onEvent(AndroidEvent.AllowAllRotation(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.liftFcmNetworkLimit_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.google_play),
                            title = stringResource(id = R.string.liftFcmNetworkLimit_title),
                            summary = stringResource(id = R.string.liftFcmNetworkLimit_summary),
                            checked = uiState.liftFcmNetworkLimit,
                            onCheckedChange = { onEvent(AndroidEvent.LiftFcmNetworkLimit(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.disableScreenWakeOnPowerUnplugged_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                            title = stringResource(id = R.string.disableScreenWakeOnPowerUnplugged_title),
                            checked = uiState.disableScreenWakeOnPowerUnplugged,
                            onCheckedChange = { onEvent(AndroidEvent.DisableScreenWakeOnPowerUnplugged(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.disableMARsAdjustRestrictionMatch_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.block),
                            title = stringResource(id = R.string.disableMARsAdjustRestrictionMatch_title),
                            summary = stringResource(id = R.string.disableMARsAdjustRestrictionMatch_summary),
                            checked = uiState.disableMARsAdjustRestrictionMatch,
                            onCheckedChange = { onEvent(AndroidEvent.DisableMARsAdjustRestrictionMatch(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.whitelistGmsFromMARsAdjustRestrictionMatch_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.google_play),
                            title = stringResource(id = R.string.whitelistGmsFromMARsAdjustRestrictionMatch_title),
                            summary = stringResource(id = R.string.whitelistGmsFromMARsAdjustRestrictionMatch_summary),
                            checked = uiState.whitelistGmsFromMARsAdjustRestrictionMatch,
                            onCheckedChange = { onEvent(AndroidEvent.WhitelistGmsFromMARsAdjustRestrictionMatch(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.grantGmsExactAlarm_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.lock_clock),
                            title = stringResource(id = R.string.grantGmsExactAlarm_title),
                            summary = stringResource(id = R.string.grantGmsExactAlarm_summary),
                            checked = uiState.grantGmsExactAlarm,
                            onCheckedChange = { onEvent(AndroidEvent.GrantGmsExactAlarm(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.enableMARsAlarmLogging_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.notes),
                            title = stringResource(id = R.string.enableMARsAlarmLogging_title),
                            summary = stringResource(id = R.string.enableMARsAlarmLogging_summary),
                            checked = uiState.enableMARsAlarmLogging,
                            onCheckedChange = { onEvent(AndroidEvent.EnableMARsAlarmLogging(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.disableWritingToolkitGlobally_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.format_letter_spacing),
                            title = stringResource(id = R.string.disableWritingToolkitGlobally_title),
                            summary = stringResource(id = R.string.disableWritingToolkitGlobally_summary),
                            checked = uiState.disableWritingToolkitGlobally,
                            onCheckedChange = { onEvent(AndroidEvent.DisableWritingToolkitGlobally(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.disableLowBatteryDimming_title) to {
                        val context = LocalContext.current
                        val hasNativeAutoDim = remember {
                            Settings.Global.getString(context.contentResolver, "auto_dim_screen") != null
                        }
                        if (!hasNativeAutoDim) {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                                title = stringResource(id = R.string.disableLowBatteryDimming_title),
                                summary = stringResource(id = R.string.disableLowBatteryDimming_summary),
                                checked = uiState.disableLowBatteryDimming,
                                onCheckedChange = { onEvent(AndroidEvent.DisableLowBatteryDimming(it)) }
                            )
                        }
                    }
                )

                items.add(
                    stringResource(id = R.string.disableFlagSecure_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.screenshot),
                            title = stringResource(id = R.string.disableFlagSecure_title),
                            summary = stringResource(id = R.string.disableFlagSecure_summary),
                            checked = uiState.disableFlagSecure,
                            onCheckedChange = { onEvent(AndroidEvent.DisableFlagSecure(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.removeAasaInstallRestriction_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.lock_open),
                            title = stringResource(id = R.string.removeAasaInstallRestriction_title),
                            summary = stringResource(id = R.string.removeAasaInstallRestriction_summary),
                            checked = uiState.removeAasaInstallRestriction,
                            onCheckedChange = { onEvent(AndroidEvent.RemoveAasaInstallRestriction(it)) }
                        )
                    }
                )

                items.add(
                    stringResource(id = R.string.disableSafeMediaVolume_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.music_note),
                            title = stringResource(id = R.string.disableSafeMediaVolume_title),
                            summary = stringResource(id = R.string.disableSafeMediaVolume_summary),
                            checked = uiState.disableSafeMediaVolume,
                            onCheckedChange = { onEvent(AndroidEvent.DisableSafeMediaVolume(it)) }
                        )
                    }
                )

                items.sortWith { a, b -> collator.compare(a.first, b.first) }

                items.forEachIndexed { index, item ->
                    item.second()
                    if (index < items.size - 1) {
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
sealed interface AndroidEvent {
    @JvmInline
    value class DisablePinVerifyPer72h(val value: Boolean) : AndroidEvent

    @JvmInline
    value class MaxNeverKilledAppNum(val value: Int) : AndroidEvent

    @JvmInline
    value class ModifyMaxNeverKilledAppNum(val value: Boolean) : AndroidEvent

    @JvmInline
    value class SetBlockableNotificationChannel(val value: Boolean) : AndroidEvent

    @JvmInline
    value class SupportAppJumpBlock(val value: Boolean) : AndroidEvent

    @JvmInline
    value class AllowAllRotation(val value: Boolean) : AndroidEvent

    @JvmInline
    value class LiftFcmNetworkLimit(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableScreenWakeOnPowerUnplugged(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableMARsAdjustRestrictionMatch(val value: Boolean) : AndroidEvent

    @JvmInline
    value class WhitelistGmsFromMARsAdjustRestrictionMatch(val value: Boolean) : AndroidEvent

    @JvmInline
    value class GrantGmsExactAlarm(val value: Boolean) : AndroidEvent

    @JvmInline
    value class EnableMARsAlarmLogging(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableWritingToolkitGlobally(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableLowBatteryDimming(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableFlagSecure(val value: Boolean) : AndroidEvent

    @JvmInline
    value class RemoveAasaInstallRestriction(val value: Boolean) : AndroidEvent

    @JvmInline
    value class DisableSafeMediaVolume(val value: Boolean) : AndroidEvent
}
fun SettingViewModel.onAndroidEvent(event: AndroidEvent) {
    updateData { preference ->
        when (event) {
            is AndroidEvent.DisablePinVerifyPer72h -> {
                preference.copy(
                    android = preference.android.copy(
                        disablePinVerifyPer72h = event.value
                    )
                )
            }

            is AndroidEvent.MaxNeverKilledAppNum -> {
                preference.copy(
                    android = preference.android.copy(
                        maxNeverKilledAppNum = event.value
                    )
                )
            }

            is AndroidEvent.ModifyMaxNeverKilledAppNum -> {
                preference.copy(
                    android = preference.android.copy(
                        modifyMaxNeverKilledAppNum = event.value
                    )
                )
            }

            is AndroidEvent.SetBlockableNotificationChannel -> {
                preference.copy(
                    android = preference.android.copy(
                        setBlockableNotificationChannel = event.value
                    )
                )
            }

            is AndroidEvent.SupportAppJumpBlock -> {
                preference.copy(
                    android = preference.android.copy(
                        supportAppJumpBlock = event.value
                    )
                )
            }

            is AndroidEvent.AllowAllRotation -> {
                preference.copy(
                    android = preference.android.copy(
                        allowAllRotation = event.value
                    )
                )
            }

            is AndroidEvent.LiftFcmNetworkLimit -> {
                preference.copy(
                    android = preference.android.copy(
                        liftFcmNetworkLimit = event.value
                    )
                )
            }

            is AndroidEvent.DisableScreenWakeOnPowerUnplugged -> {
                preference.copy(
                    android = preference.android.copy(
                        disableScreenWakeOnPowerUnplugged = event.value
                    )
                )
            }

            is AndroidEvent.DisableMARsAdjustRestrictionMatch -> {
                preference.copy(
                    android = preference.android.copy(
                        disableMARsAdjustRestrictionMatch = event.value
                    )
                )
            }

            is AndroidEvent.WhitelistGmsFromMARsAdjustRestrictionMatch -> {
                preference.copy(
                    android = preference.android.copy(
                        whitelistGmsFromMARsAdjustRestrictionMatch = event.value
                    )
                )
            }

            is AndroidEvent.GrantGmsExactAlarm -> {
                preference.copy(
                    android = preference.android.copy(
                        grantGmsExactAlarm = event.value
                    )
                )
            }

            is AndroidEvent.EnableMARsAlarmLogging -> {
                preference.copy(
                    android = preference.android.copy(
                        enableMARsAlarmLogging = event.value
                    )
                )
            }

            is AndroidEvent.DisableWritingToolkitGlobally -> {
                preference.copy(
                    android = preference.android.copy(
                        disableWritingToolkitGlobally = event.value
                    )
                )
            }

            is AndroidEvent.DisableLowBatteryDimming -> {
                preference.copy(
                    android = preference.android.copy(
                        disableLowBatteryDimming = event.value
                    )
                )
            }

            is AndroidEvent.DisableFlagSecure -> {
                preference.copy(
                    android = preference.android.copy(
                        disableFlagSecure = event.value
                    )
                )
            }
            is AndroidEvent.RemoveAasaInstallRestriction -> {
                preference.copy(
                    android = preference.android.copy(
                        removeAasaInstallRestriction = event.value
                    )
                )
            }

            is AndroidEvent.DisableSafeMediaVolume -> {
                preference.copy(
                    android = preference.android.copy(
                        disableSafeMediaVolume = event.value
                    )
                )
            }
        }
    }
}
