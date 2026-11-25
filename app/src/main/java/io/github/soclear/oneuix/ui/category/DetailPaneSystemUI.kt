package io.github.soclear.oneuix.ui.category

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.R as CommonR
import io.github.soclear.oneuix.common.ONE_UI_VERSION
import io.github.soclear.oneuix.common.PowerMenuAction
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.common.Preference.SystemUI.StatusBar.NetWorkSpeed
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SelectItem
import io.github.soclear.oneuix.ui.component.SwitchItem
import java.text.Collator
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val ESIM_ADAPTER_SIM_BOTH = 2

@Composable
fun DetailPaneSystemUI(
    uiState: Preference.SystemUI,
    onEvent: (SystemUIEvent) -> Unit,
    onNavigateToAppPicker: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToNetworkSpeed: () -> Unit = {}
) {
    val collator = Collator.getInstance()
    OneUILayout(
        title = stringResource(R.string.system_ui),
        modifier = modifier
    ) {
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            onClick = {
                runCatching { Runtime.getRuntime().exec("su -c killall com.android.systemui") }
            },
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(id = R.drawable.power_settings_new),
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(text = stringResource(R.string.rebootSystemUI))
        }

        // Status Bar Section
        DividerText(R.string.status_bar)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.addBatteryLevelText_title) to {
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            title = stringResource(id = R.string.addBatteryLevelText_title),
                            summary = stringResource(id = R.string.addBatteryLevelText_summary),
                            checked = uiState.statusBar.addBatteryLevelText,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.AddBatteryLevelText(it)) }
                        )
                        AnimatedVisibility(uiState.statusBar.addBatteryLevelText) {
                            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                                SwitchItem(
                                    title = stringResource(id = R.string.hideBatteryLevelTextPercentageSign_title),
                                    checked = uiState.statusBar.hideBatteryLevelTextPercentageSign,
                                    onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideBatteryLevelTextPercentageSign(it)) },
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                                SwitchItem(
                                    title = stringResource(id = R.string.hideBatteryLevelTextChargingIcon_title),
                                    checked = uiState.statusBar.hideBatteryLevelTextChargingIcon,
                                    onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideBatteryLevelTextChargingIcon(it)) },
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.doubleTapStatusBarToSleep_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.doubleTapStatusBarToSleep_title),
                        checked = uiState.statusBar.doubleTapStatusBarToSleep,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.DoubleTapStatusBarToSleep(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideBatteryIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.hideBatteryIcon_title),
                        summary = stringResource(id = R.string.hideBatteryIcon_summary),
                        checked = uiState.statusBar.hideBatteryIcon,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideBatteryIcon(it)) }
                    )
                })

                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    items.add(stringResource(id = R.string.hideBatteryPercentageSign_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            title = stringResource(id = R.string.hideBatteryPercentageSign_title),
                            summary = stringResource(id = R.string.hideBatteryPercentageSign_summary),
                            checked = uiState.statusBar.hideBatteryPercentageSign,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideBatteryPercentageSign(it)) }
                        )
                    })
                }

                items.add(stringResource(id = R.string.hideLockscreenStatusBar_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.hideLockscreenStatusBar_title),
                        checked = uiState.statusBar.hideLockscreenStatusBar,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideLockscreenStatusBar(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideSecureFolderStatusBarIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.folder_managed),
                        title = stringResource(id = R.string.hideSecureFolderStatusBarIcon_title),
                        checked = uiState.statusBar.hideSecureFolderStatusBarIcon,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.HideSecureFolderStatusBarIcon(it)) }
                    )
                })

                items.add(stringResource(id = R.string.restoreBluetoothStatusBarIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.bluetooth),
                        title = stringResource(id = R.string.restoreBluetoothStatusBarIcon_title),
                        checked = uiState.statusBar.restoreBluetoothStatusBarIcon,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.RestoreBluetoothStatusBarIcon(it)) }
                    )
                })

                items.add(stringResource(id = R.string.physicalEsimAdapterWorkaround_title) to {
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                            title = stringResource(id = R.string.physicalEsimAdapterWorkaround_title),
                            summary = stringResource(id = R.string.physicalEsimAdapterWorkaround_summary),
                            checked = uiState.statusBar.physicalEsimAdapterWorkaround,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.PhysicalEsimAdapterWorkaround(it)) }
                        )
                        AnimatedVisibility(uiState.statusBar.physicalEsimAdapterWorkaround) {
                            SelectItem(
                                icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                                title = stringResource(id = R.string.physicalEsimAdapterSimSlot_title),
                                entries = listOf(
                                    stringResource(id = R.string.sim_slot_1),
                                    stringResource(id = R.string.sim_slot_2),
                                    stringResource(id = R.string.sim_slot_both)
                                ),
                                selectedIndex = uiState.statusBar.physicalEsimAdapterSimSlot.coerceIn(0, ESIM_ADAPTER_SIM_BOTH),
                                onSelectedIndexChange = { onEvent(SystemUIEvent.StatusBar.PhysicalEsimAdapterSimSlot(it)) },
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setBatteryIconHeightScale_title) to {
                    var scale by remember { mutableFloatStateOf(uiState.statusBar.batteryIconHeightScale) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setBatteryIconHeightScale_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setBatteryIconHeightScale) "%.2f".format(scale) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setBatteryIconHeightScale,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SetBatteryIconHeightScale(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setBatteryIconHeightScale) {
                            Slider(
                                value = scale,
                                onValueChange = { scale = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0.5f..2f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.BatteryIconHeightScale(scale)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setBatteryIconWidthScale_title) to {
                    var scale by remember { mutableFloatStateOf(uiState.statusBar.batteryIconWidthScale) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setBatteryIconWidthScale_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setBatteryIconWidthScale) "%.2f".format(scale) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setBatteryIconWidthScale,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SetBatteryIconWidthScale(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setBatteryIconWidthScale) {
                            Slider(
                                value = scale,
                                onValueChange = { scale = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0.5f..2f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.BatteryIconWidthScale(scale)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setCustomCarrierName_title) to {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setCustomCarrierName_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setCustomCarrierName) uiState.statusBar.customCarrierName else null,
                            icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setCustomCarrierName,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SetCustomCarrierName(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setCustomCarrierName) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                            ) {
                                var name by remember { mutableStateOf(uiState.statusBar.customCarrierName) }
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { onEvent(SystemUIEvent.StatusBar.CustomCarrierName(name)) },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = stringResource(id = R.string.confirm))
                                }
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.setStatusBarClockFormat_title) to {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setStatusBarClockFormat_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setStatusBarClockFormat) uiState.statusBar.statusBarClockFormat else null,
                            icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setStatusBarClockFormat,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SetStatusBarClockFormat(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setStatusBarClockFormat) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                            ) {
                                var format by remember { mutableStateOf(uiState.statusBar.statusBarClockFormat) }
                                var preview by remember { mutableStateOf("") }
                                OutlinedTextField(
                                    value = format,
                                    onValueChange = { format = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text(text = preview) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        preview = try {
                                            DateTimeFormatter.ofPattern(format).format(LocalDateTime.now())
                                        } catch (_: Throwable) { "error" }
                                        if (preview != "error") {
                                            onEvent(SystemUIEvent.StatusBar.StatusBarClockFormat(format))
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = stringResource(id = R.string.confirm))
                                }
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.setStatusBarClockTextScale_title) to {
                    var scale by remember { mutableFloatStateOf(uiState.statusBar.statusBarClockTextScale) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setStatusBarClockTextScale_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setStatusBarClockTextScale) "%.2fx".format(scale) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.format_size),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setStatusBarClockTextScale,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SetStatusBarClockTextScale(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setStatusBarClockTextScale) {
                            Slider(
                                value = scale,
                                onValueChange = { scale = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0.5f..2.5f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.StatusBarClockTextScale(scale)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setStatusBarMaxNotificationIcons_title) to {
                    var max by remember { mutableIntStateOf(uiState.statusBar.statusBarMaxNotificationIcons) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setStatusBarMaxNotificationIcons_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.modifyStatusBarMaxNotificationIcons) " $max" else null,
                            icon = ImageVector.vectorResource(id = R.drawable.notifications),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.modifyStatusBarMaxNotificationIcons,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ModifyStatusBarMaxNotificationIcons(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarMaxNotificationIcons) {
                            Slider(
                                value = max.toFloat(),
                                onValueChange = { max = it.roundToInt() },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 4f..20f,
                                steps = 15,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.StatusBarMaxNotificationIcons(max)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.statusBarLeftPaddingDp_title) to {
                    var padding by remember { mutableFloatStateOf(uiState.statusBar.statusBarLeftPaddingDp) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.statusBarLeftPaddingDp_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.modifyStatusBarLeftPadding) "%.1fdp".format(padding) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.padding),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.modifyStatusBarLeftPadding,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ModifyStatusBarLeftPadding(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarLeftPadding) {
                            Slider(
                                value = padding,
                                onValueChange = { padding = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0f..100f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.StatusBarLeftPaddingDp(padding)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.statusBarRightPaddingDp_title) to {
                    var padding by remember { mutableFloatStateOf(uiState.statusBar.statusBarRightPaddingDp) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.statusBarRightPaddingDp_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.modifyStatusBarRightPadding) "%.1fdp".format(padding) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.padding),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.modifyStatusBarRightPadding,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ModifyStatusBarRightPadding(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarRightPadding) {
                            Slider(
                                value = padding,
                                onValueChange = { padding = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0f..100f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.StatusBar.StatusBarRightPaddingDp(padding)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.showBluetoothConnectedIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.bluetooth),
                        title = stringResource(id = R.string.showBluetoothConnectedIcon_title),
                        summary = stringResource(id = R.string.showBluetoothConnectedIcon_summary),
                        checked = uiState.statusBar.showBluetoothConnectedIcon,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ShowBluetoothConnectedIcon(it)) }
                    )
                })

                items.add(stringResource(id = R.string.showChargingCurrent_title) to {
                    var offset by remember { mutableFloatStateOf(uiState.statusBar.chargingCurrentOffsetMa.toFloat()) }
                    Column(modifier = Modifier.animateContentSize()) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            title = stringResource(id = R.string.showChargingCurrent_title),
                            summary = stringResource(id = R.string.showChargingCurrent_summary),
                            checked = uiState.statusBar.showChargingCurrent,
                            onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ShowChargingCurrent(it)) }
                        )
                        AnimatedVisibility(visible = uiState.statusBar.showChargingCurrent) {
                            Column {
                                Text(
                                    text = stringResource(id = R.string.chargingCurrentOffset_title) + ": ${offset.roundToInt()} mA",
                                    modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 16.dp)
                                ) {
                                    Slider(
                                        value = offset,
                                        onValueChange = { offset = it },
                                        modifier = Modifier.weight(1f),
                                        valueRange = -1000f..1000f,
                                        onValueChangeFinished = {
                                            onEvent(SystemUIEvent.StatusBar.ChargingCurrentOffset(offset.roundToInt()))
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(onClick = {
                                        offset = 0f
                                        onEvent(SystemUIEvent.StatusBar.ChargingCurrentOffset(0))
                                    }) {
                                        Text(text = stringResource(id = R.string.reset))
                                    }
                                }
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.suppressSlowCharging_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.suppressSlowCharging_title),
                        summary = stringResource(id = R.string.suppressSlowCharging_summary),
                        checked = uiState.statusBar.suppressSlowCharging,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.SuppressSlowCharging(it)) }
                    )
                })

                items.add(stringResource(id = R.string.supportRealTimeNetworkSpeed_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.net_speed),
                        title = stringResource(id = R.string.supportRealTimeNetworkSpeed_title),
                        summary = stringResource(id = R.string.supportRealTimeNetworkSpeed_summary),
                        clickable = true,
                        onClick = onNavigateToNetworkSpeed,
                        checked = uiState.statusBar.networkSpeed.supportRealTime,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.NetWorkSpeedChange(uiState.statusBar.networkSpeed.copy(supportRealTime = it)))
                        }
                    )
                })

                items.add(stringResource(id = R.string.updateStatusBarClockEverySecond_title) to {
                    SwitchItem(
                        title = stringResource(id = R.string.updateStatusBarClockEverySecond_title),
                        summary = stringResource(id = R.string.updateStatusBarClockEverySecond_summary),
                        icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                        checked = uiState.statusBar.updateStatusBarClockEverySecond,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.UpdateStatusBarClockEverySecond(it)) }
                    )
                })

                items.add(stringResource(id = R.string.alignStatusBarContentToTop_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.padding),
                        title = stringResource(R.string.alignStatusBarContentToTop_title),
                        summary = stringResource(R.string.alignStatusBarContentToTop_summary),
                        checked = uiState.statusBar.alignStatusBarContentToTop,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.AlignContentToTop(it)) }
                    )
                })

                items.add(stringResource(id = R.string.showColoredNotificationIcons_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.showColoredNotificationIcons_title),
                        summary = stringResource(id = R.string.showColoredNotificationIcons_summary),
                        checked = uiState.statusBar.showColoredNotificationIcons,
                        onCheckedChange = { onEvent(SystemUIEvent.StatusBar.ShowColoredNotificationIcons(it)) }
                    )
                })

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

        // Quick Settings Section
        DividerText(R.string.qs)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                if (ONE_UI_VERSION < 80500) {
                    items.add(stringResource(id = R.string.addBrightnessProgressToQsBar_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                            title = stringResource(id = R.string.addBrightnessProgressToQsBar_title),
                            checked = uiState.qs.addBrightnessProgressToQsBar,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.AddBrightnessProgressToQsBar(it)) }
                        )
                    })

                    items.add(stringResource(id = R.string.addVolumeProgressToQsBar_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.music_note),
                            title = stringResource(id = R.string.addVolumeProgressToQsBar_title),
                            checked = uiState.qs.addVolumeProgressToQsBar,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.AddVolumeProgressToQsBar(it)) }
                        )
                    })

                    items.add(stringResource(id = R.string.alwaysExpandQsTileChunk_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.expand),
                            title = stringResource(id = R.string.alwaysExpandQsTileChunk_title),
                            checked = uiState.qs.alwaysExpandQsTileChunk,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.AlwaysExpandQsTileChunk(it)) }
                        )
                    })

                    items.add(stringResource(id = R.string.alwaysShowTimeDateOnQs_title) to {
                        SwitchItem(
                            title = stringResource(id = R.string.alwaysShowTimeDateOnQs_title),
                            icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                            checked = uiState.qs.alwaysShowTimeDateOnQs,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.AlwaysShowTimeDateOnQs(it)) }
                        )
                    })
                }

                items.add(stringResource(id = R.string.disableDeviceControlUiOverride_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                        title = stringResource(id = R.string.disableDeviceControlUiOverride_title),
                        summary = stringResource(id = R.string.disableDeviceControlUiOverride_summary),
                        checked = uiState.qs.disableDeviceControlUiOverride,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.DisableDeviceControlUiOverride(it)) }
                    )
                })

                items.add(stringResource(id = R.string.enableExtraBrightnessOutdoorMode_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                        title = stringResource(id = R.string.enableExtraBrightnessOutdoorMode_title),
                        summary = stringResource(id = R.string.enableExtraBrightnessOutdoorMode_summary),
                        checked = uiState.qs.enableExtraBrightnessOutdoorMode,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.EnableExtraBrightnessOutdoorMode(it)) }
                    )
                })

                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    items.add(stringResource(id = R.string.hideDeviceControlQsTile_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideDeviceControlQsTile_title),
                            checked = uiState.qs.hideDeviceControlQsTile,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideDeviceControlQsTile(it)) }
                        )
                    })

                    items.add(stringResource(id = R.string.hideSmartViewQsTile_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideSmartViewQsTile_title),
                            checked = uiState.qs.hideSmartViewQsTile,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideSmartViewQsTile(it)) }
                        )
                    })
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    if (ONE_UI_VERSION < 80500) {
                        items.add(stringResource(id = R.string.hideQsBarMediaPlayer_title) to {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarMediaPlayer_title),
                                checked = uiState.qs.hideQsBarMediaPlayer,
                                onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsBarMediaPlayer(it)) }
                            )
                        })

                        items.add(stringResource(id = R.string.hideQsBarNearbyDevicesAndDeviceControl_title) to {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarNearbyDevicesAndDeviceControl_title),
                                checked = uiState.qs.hideQsBarNearbyDevicesAndDeviceControl,
                                onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsBarNearbyDevicesAndDeviceControl(it)) }
                            )
                        })

                        items.add(stringResource(id = R.string.hideQsBarSmartViewAndModes_title) to {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarSmartViewAndModes_title),
                                checked = uiState.qs.hideQsBarSmartViewAndModes,
                                onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsBarSmartViewAndModes(it)) }
                            )
                        })
                    }

                    items.add(stringResource(id = R.string.hideQsBarSecurityFooter_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideQsBarSecurityFooter_title),
                            summary = stringResource(id = R.string.hideQsBarSecurityFooter_summary),
                            checked = uiState.qs.hideQsBarSecurityFooter,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsBarSecurityFooter(it)) }
                        )
                    })

                    items.add(stringResource(id = R.string.hideQsBarDataUsage_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideQsBarDataUsage_title),
                            checked = uiState.qs.hideQsBarDataUsage,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsBarDataUsage(it)) }
                        )
                    })
                }

                items.add(stringResource(id = R.string.hideQsLabels_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                        title = stringResource(id = R.string.hideQsLabels_title),
                        checked = uiState.qs.hideQsLabels,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.HideQsLabels(it)) }
                    )
                })

                if (ONE_UI_VERSION >= 80000) {
                    items.add(stringResource(id = R.string.quickQsTileCount_title) to {
                        val tileCounts = listOf(0, 7, 8, 9)
                        SelectItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.quickQsTileCount_title),
                            entries = listOf(stringResource(id = R.string.quickQsTileCount_default)) +
                                tileCounts.drop(1).map { it.toString() },
                            selectedIndex = tileCounts.indexOf(uiState.qs.quickQsTileCount),
                            onSelectedIndexChange = {
                                onEvent(SystemUIEvent.QS.QuickQsTileCount(tileCounts[it]))
                            }
                        )
                    })
                }

                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    ONE_UI_VERSION in 60100 until 70000
                ) {
                    items.add(stringResource(id = R.string.hideQuickQsTiles_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideQuickQsTiles_title),
                            summary = stringResource(id = R.string.hideQuickQsTiles_summary),
                            checked = uiState.qs.hideQuickQsTiles,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideQuickQsTiles(it)) }
                        )
                    })
                }

                if (ONE_UI_VERSION >= 80500) {
                    items.add(stringResource(id = R.string.hideAudioEraserBanner_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideAudioEraserBanner_title),
                            summary = stringResource(id = R.string.hideAudioEraserBanner_summary),
                            checked = uiState.qs.hideAudioEraserBanner,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.HideAudioEraserBanner(it)) }
                        )
                    })
                }

                items.add(stringResource(id = R.string.disableHighBrightnessDialog_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.brightness_auto),
                        title = stringResource(id = R.string.disableHighBrightnessDialog_title),
                        summary = stringResource(id = R.string.disableHighBrightnessDialog_summary),
                        checked = uiState.qs.disableHighBrightnessDialog,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.DisableHighBrightnessDialog(it)) }
                    )
                })

                items.add(stringResource(id = R.string.openCalendarWhenTappingDate_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.today),
                        title = stringResource(id = R.string.openCalendarWhenTappingDate_title),
                        checked = uiState.qs.openCalendarWhenTappingDate,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.OpenCalendarWhenTappingDate(it)) }
                    )
                })

                items.add(stringResource(id = R.string.openClockWhenTappingTime_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                        title = stringResource(id = R.string.openClockWhenTappingTime_title),
                        checked = uiState.qs.openClockWhenTappingTime,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.OpenClockWhenTappingTime(it)) }
                    )
                })

                items.add(stringResource(id = R.string.modifyQSClockTextSize_title) to {
                    var size by remember { mutableFloatStateOf(uiState.qs.qsClockTextSize) }
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.modifyQSClockTextSize_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.qs.modifyQSClockTextSize) " %.1fsp".format(size) else null,
                            icon = ImageVector.vectorResource(id = R.drawable.format_size),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.qs.modifyQSClockTextSize,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.ModifyQSClockTextSize(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.qs.modifyQSClockTextSize) {
                            Slider(
                                value = size,
                                onValueChange = { size = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 15f..70f,
                                onValueChangeFinished = { onEvent(SystemUIEvent.QS.QSClockTextSize(size)) }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setQsClockMonospaced_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.format_letter_spacing),
                        title = stringResource(id = R.string.setQsClockMonospaced_title),
                        checked = uiState.qs.setQsClockMonospaced,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.SetQsClockMonospaced(it)) }
                    )
                })

                items.add(stringResource(id = R.string.showTraditionalChineseDateOnQS_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.today),
                        title = stringResource(id = R.string.showTraditionalChineseDateOnQS_title),
                        checked = uiState.qs.showTraditionalChineseDateOnQS,
                        onCheckedChange = { onEvent(SystemUIEvent.QS.ShowTraditionalChineseDateOnQS(it)) }
                    )
                })

                items.add(stringResource(id = R.string.turnOn5gQsTile_title) to {
                    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.five_g),
                            title = stringResource(id = R.string.turnOn5gQsTile_title),
                            summary = stringResource(id = R.string.turnOn5gQsTile_summary),
                            checked = uiState.qs.turnOn5gQsTile,
                            onCheckedChange = { onEvent(SystemUIEvent.QS.TurnOn5gQsTile(it)) }
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                        ListItem(
                            headlineContent = { Text(stringResource(id = R.string.turnOn5gQsTile_title), style = MaterialTheme.typography.titleMedium) },
                            leadingContent = {
                                Icon(
                                    ImageVector.vectorResource(id = R.drawable.five_g),
                                    stringResource(id = R.string.turnOn5gQsTile_title),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            supportingContent = { Text(stringResource(id = R.string.root5gQsTile_summary), style = MaterialTheme.typography.bodyMedium) },
                            modifier = Modifier.padding(vertical = 4.dp),
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                })

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    items.add(stringResource(id = R.string.immersiveModeQsTile_title) to {
                        ListItem(
                            headlineContent = { Text(stringResource(id = R.string.immersiveModeQsTile_title), style = MaterialTheme.typography.titleMedium) },
                            leadingContent = {
                                Icon(
                                    ImageVector.vectorResource(id = R.drawable.immersive_mode),
                                    stringResource(id = R.string.immersiveModeQsTile_title),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            supportingContent = { Text(stringResource(id = R.string.rootImmersiveModeQsTile_summary), style = MaterialTheme.typography.bodyMedium) },
                            modifier = Modifier.padding(vertical = 4.dp),
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    })
                }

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

        // AOD Section
        DividerText(R.string.aod)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.aodLockSupportLunar_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.today),
                        title = stringResource(id = R.string.aodLockSupportLunar_title),
                        checked = uiState.aod.aodLockSupportLunar,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.AODLockSupportLunar(it)) }
                    )
                })

                items.add(stringResource(id = R.string.disableLockscreenWidgetBlur_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.disableLockscreenWidgetBlur_title),
                        summary = stringResource(id = R.string.disableLockscreenWidgetBlur_summary),
                        checked = uiState.aod.disableLockscreenWidgetBlur,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.DisableLockscreenWidgetBlur(it)) }
                    )
                })

                items.add(stringResource(id = R.string.removeWidgetBackgrounds_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.removeWidgetBackgrounds_title),
                        summary = stringResource(id = R.string.removeWidgetBackgrounds_summary),
                        checked = uiState.aod.removeWidgetBackgrounds,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.RemoveWidgetBackgrounds(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideAODStatusBar_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.hideAODStatusBar_title),
                        checked = uiState.aod.hideAODStatusBar,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.HideAODStatusBar(it)) }
                    )
                })

                items.add(stringResource(id = R.string.edgeLightingDoubleTapToOpenApp_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.edgeLightingDoubleTapToOpenApp_title),
                        summary = stringResource(id = R.string.edgeLightingDoubleTapToOpenApp_summary),
                        checked = uiState.aod.edgeLightingDoubleTapToOpenApp,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.EdgeLightingDoubleTapToOpenApp(it)) }
                    )
                })

                items.add(stringResource(id = R.string.edgeLightingShowBrightWhenOffScreen_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.edgeLightingShowBrightWhenOffScreen_title),
                        summary = stringResource(id = R.string.edgeLightingShowBrightWhenOffScreen_summary),
                        checked = uiState.aod.edgeLightingShowBrightWhenOffScreen,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.EdgeLightingShowBrightWhenOffScreen(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideAODChargingInfo_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.hideAODChargingInfo_title),
                        checked = uiState.aod.hideAODChargingInfo,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.HideAODChargingInfo(it)) }
                    )
                })

                items.add(stringResource(id = R.string.removeAODBrightnessLimit_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                        title = stringResource(id = R.string.removeAODBrightnessLimit_title),
                        summary = stringResource(id = R.string.removeAODBrightnessLimit_summary),
                        checked = uiState.aod.removeAODBrightnessLimit,
                        onCheckedChange = { onEvent(SystemUIEvent.AOD.RemoveAODBrightnessLimit(it)) }
                    )
                })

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

        // Notification Section
        DividerText(R.string.notification)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.autoExpandNotifications_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.autoExpandNotifications_title),
                        checked = uiState.notification.autoExpandNotifications,
                        onCheckedChange = { onEvent(SystemUIEvent.Notification.AutoExpandNotifications(it)) }
                    )
                })

                items.add(stringResource(id = R.string.disableNotificationGrouping_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.disableNotificationGrouping_title),
                        summary = stringResource(id = R.string.disableNotificationGrouping_summary),
                        checked = uiState.notification.disableNotificationGrouping,
                        onCheckedChange = { onEvent(SystemUIEvent.Notification.DisableNotificationGrouping(it)) }
                    )
                })

                items.add(stringResource(id = R.string.disableNotificationShadows_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.disableNotificationShadows_title),
                        summary = stringResource(id = R.string.disableNotificationShadows_summary),
                        checked = uiState.other.disableNotificationShadows,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.DisableNotificationShadows(it)) }
                    )
                })

                items.add(stringResource(id = R.string.enableNotificationExpansionAnimation_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.expand),
                        title = stringResource(id = R.string.enableNotificationExpansionAnimation_title),
                        summary = stringResource(id = R.string.enableNotificationExpansionAnimation_summary),
                        checked = uiState.other.enableNotificationExpansionAnimation,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.EnableNotificationExpansionAnimation(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideOngoingActivityMedia_title) to {
                    val selectedPackages = uiState.notification.hideOngoingActivityMediaPackages
                        .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.music_note),
                        title = stringResource(id = R.string.hideOngoingActivityMedia_title),
                        summary = if (uiState.notification.hideOngoingActivityMedia && selectedPackages.isNotEmpty()) {
                            stringResource(R.string.app_picker_selected_count, selectedPackages.size)
                        } else {
                            stringResource(id = R.string.hideOngoingActivityMedia_summary)
                        },
                        clickable = true,
                        onClick = onNavigateToAppPicker,
                        checked = uiState.notification.hideOngoingActivityMedia,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Notification.HideOngoingActivityMedia(it))
                            if (it && selectedPackages.isEmpty()) onNavigateToAppPicker()
                        }
                    )
                })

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

        // Music Waves Section
        DividerText(R.string.music_waves)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.music_note),
                    title = stringResource(id = R.string.customizeMusicWaves_title),
                    summary = stringResource(id = R.string.customizeMusicWaves_summary),
                    checked = uiState.musicWaves.customizeMusicWaves,
                    onCheckedChange = { onEvent(SystemUIEvent.MusicWaves.CustomizeMusicWaves(it)) }
                )
                AnimatedVisibility(uiState.musicWaves.customizeMusicWaves) {
                    Column {
                        val sliders = listOf(
                            R.string.numWaves_title to { val v = uiState.musicWaves.numWaves.toFloat(); v to { it: Float -> onEvent(SystemUIEvent.MusicWaves.NumWaves(it.toInt())) } },
                            R.string.cycleCount_title to { val v = uiState.musicWaves.cycleCount.toFloat(); v to { it: Float -> onEvent(SystemUIEvent.MusicWaves.CycleCount(it.toInt())) } },
                            R.string.phaseShift_title to { val v = uiState.musicWaves.phaseShift; v to { it: Float -> onEvent(SystemUIEvent.MusicWaves.PhaseShift(it)) } },
                            R.string.stepX_title to { val v = uiState.musicWaves.stepX.toFloat(); v to { it: Float -> onEvent(SystemUIEvent.MusicWaves.StepX(it.toInt())) } }
                        )
                        sliders.forEach { (label, dataProvider) ->
                            val data = dataProvider()
                            val value = data.first
                            val callback = data.second
                            val range = when(label) {
                                R.string.numWaves_title -> 0f..2f
                                R.string.cycleCount_title -> 1f..10f
                                R.string.phaseShift_title -> -0.1f..0.1f
                                R.string.stepX_title -> 1f..50f
                                else -> 0f..1f
                            }
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            var tempValue by remember { mutableFloatStateOf(value) }
                            ListItem(
                                headlineContent = { Text(stringResource(label)) },
                                supportingContent = { Slider(value = tempValue, onValueChange = { tempValue = it }, valueRange = range, onValueChangeFinished = { callback(tempValue) }) },
                                trailingContent = { Text(if (label == R.string.phaseShift_title) "%.3f".format(tempValue) else tempValue.toInt().toString()) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.music_note),
                    title = stringResource(id = R.string.seekbarFps_title),
                    summary = stringResource(id = R.string.seekbarFps_summary),
                    checked = uiState.musicWaves.seekbarFpsCap > 0,
                    onCheckedChange = { onEvent(SystemUIEvent.SeekbarFps.EnableSeekbarFps(it)) }
                )
                AnimatedVisibility(visible = uiState.musicWaves.seekbarFpsCap > 0) {
                    val cap = uiState.musicWaves.seekbarFpsCap
                    ListItem(
                        headlineContent = { Text(stringResource(id = R.string.seekbarFps_rate)) },
                        supportingContent = {
                            Slider(
                                value = cap.toFloat(),
                                onValueChange = { onEvent(SystemUIEvent.SeekbarFps.SetSeekbarFps(it.toInt())) },
                                valueRange = 15f..120f,
                                steps = 6
                            )
                        },
                        trailingContent = { Text("$cap fps") },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }
        }

        // Other Section
        DividerText(R.string.other)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.customPowerMenu_title) to {
                    var expanded by rememberSaveable { mutableStateOf(false) }
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.power_settings_new),
                            title = stringResource(id = R.string.customPowerMenu_title),
                            summary = stringResource(id = R.string.customPowerMenu_summary),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.other.customPowerMenu,
                            onCheckedChange = { onEvent(SystemUIEvent.Other.CustomPowerMenu(it)) }
                        )
                        AnimatedVisibility(expanded && uiState.other.customPowerMenu) {
                            PowerMenuActionEditor(actions = uiState.other.powerMenuActions, onActionsChange = { onEvent(SystemUIEvent.Other.PowerMenuActions(it)) })
                        }
                    }
                })

                items.add(stringResource(id = R.string.disableMediaPlayerMarquee_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.music_note),
                        title = stringResource(id = R.string.disableMediaPlayerMarquee_title),
                        summary = stringResource(id = R.string.disableMediaPlayerMarquee_summary),
                        checked = uiState.other.disableMediaPlayerMarquee,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.DisableMediaPlayerMarquee(it)) }
                    )
                })

                items.add(stringResource(id = R.string.disableProgressBarOutline_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.music_note),
                        title = stringResource(id = R.string.disableProgressBarOutline_title),
                        summary = stringResource(id = R.string.disableProgressBarOutline_summary),
                        checked = uiState.other.disableProgressBarOutline,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.DisableProgressBarOutline(it)) }
                    )
                })

                items.add(stringResource(id = R.string.disableScreenshotCaptureSound_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.screenshot),
                        title = stringResource(id = R.string.disableScreenshotCaptureSound_title),
                        checked = uiState.other.disableScreenshotCaptureSound,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.DisableScreenshotCaptureSound(it)) }
                    )
                })

                items.add(stringResource(id = R.string.enable5BarSignalStrength_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                        title = stringResource(id = R.string.enable5BarSignalStrength_title),
                        summary = stringResource(id = R.string.enable5BarSignalStrength_summary),
                        checked = uiState.other.enable5BarSignalStrength,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.Enable5BarSignalStrength(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideCutoutInReversePortrait_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.camera),
                        title = stringResource(id = R.string.hideCutoutInReversePortrait_title),
                        summary = stringResource(id = R.string.hideCutoutInReversePortrait_summary),
                        checked = uiState.other.hideCutoutInReversePortrait,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.HideCutoutInReversePortrait(it)) }
                    )
                })

                items.add(stringResource(id = R.string.useBreezyWeather_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.partly_cloudy_day),
                        title = stringResource(id = R.string.useBreezyWeather_title),
                        summary = stringResource(id = R.string.useBreezyWeather_summary),
                        checked = uiState.other.useBreezyWeather,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.UseBreezyWeather(it)) }
                    )
                })

                items.add(stringResource(id = R.string.hideLockscreenEmergencyButton_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.block),
                        title = stringResource(R.string.hideLockscreenEmergencyButton_title),
                        summary = stringResource(R.string.hideLockscreenEmergencyButton_summary),
                        checked = uiState.other.hideLockscreenEmergencyButton,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.HideLockscreenEmergencyButton(it)) }
                    )
                })

                items.add(stringResource(id = R.string.allowLowBatteryFlashlight_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                        title = stringResource(id = R.string.allowLowBatteryFlashlight_title),
                        summary = stringResource(id = R.string.allowLowBatteryFlashlight_summary),
                        checked = uiState.other.allowLowBatteryFlashlight,
                        onCheckedChange = { onEvent(SystemUIEvent.Other.AllowLowBatteryFlashlight(it)) }
                    )
                })

                if (ONE_UI_VERSION >= 80500) {
                    items.add(stringResource(id = R.string.deferFaceUnlockUntilSwipe_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.lock_open),
                            title = stringResource(R.string.deferFaceUnlockUntilSwipe_title),
                            summary = stringResource(R.string.deferFaceUnlockUntilSwipe_summary),
                            checked = uiState.other.deferFaceUnlockUntilSwipe,
                            onCheckedChange = { onEvent(SystemUIEvent.Other.DeferFaceUnlockUntilSwipe(it)) }
                        )
                    })
                }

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

@Composable
private fun DividerText(text: String) = Text(
    text = text,
    modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 8.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

@Composable
private fun DividerText(@StringRes id: Int) = DividerText(stringResource(id))

@Composable
private fun PowerMenuActionEditor(
    actions: List<PowerMenuAction>,
    onActionsChange: (List<PowerMenuAction>) -> Unit,
) {
    val normalizedActions = PowerMenuAction.normalize(actions)
    Column {
        normalizedActions.forEachIndexed { index, action ->
            val visiblePosition = normalizedActions.take(index + 1).count { it.visible }
            ListItem(
                headlineContent = { Text(text = stringResource(id = powerMenuActionTitle(action.name))) },
                supportingContent = {
                    Text(
                        text = if (action.visible) {
                            stringResource(id = R.string.powerMenuActionVisible_summary, visiblePosition)
                        } else {
                            stringResource(id = R.string.powerMenuActionHidden_summary)
                        }
                    )
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = index > 0,
                            onClick = { onActionsChange(normalizedActions.move(index, index - 1)) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(id = R.string.moveUp),
                                tint = if (index > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                        IconButton(
                            enabled = index < normalizedActions.lastIndex,
                            onClick = { onActionsChange(normalizedActions.move(index, index + 1)) }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(id = R.string.moveDown),
                                tint = if (index < normalizedActions.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = action.visible,
                            onCheckedChange = { visible ->
                                onActionsChange(
                                    normalizedActions.mapIndexed { actionIndex, item ->
                                        if (actionIndex == index) item.copy(visible = visible) else item
                                    }
                                )
                            }
                        )
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
    }
}

private fun List<PowerMenuAction>.move(fromIndex: Int, toIndex: Int): List<PowerMenuAction> =
    toMutableList().apply { add(toIndex, removeAt(fromIndex)) }

@StringRes
private fun powerMenuActionTitle(actionName: String): Int = when (actionName) {
    PowerMenuAction.POWER -> R.string.powerMenuAction_power
    PowerMenuAction.DATA_MODE -> R.string.powerMenuAction_dataMode
    PowerMenuAction.RESTART -> R.string.powerMenuAction_restart
    PowerMenuAction.SAFE_MODE -> R.string.powerMenuAction_safeMode
    PowerMenuAction.LOCK_DOWN_MODE -> R.string.powerMenuAction_lockDownMode
    PowerMenuAction.EMERGENCY_CALL -> R.string.powerMenuAction_emergencyCall
    PowerMenuAction.MEDICAL_INFO -> R.string.powerMenuAction_medicalInfo
    PowerMenuAction.SIDE_KEY_SETTINGS -> R.string.sideKeySettings
    PowerMenuAction.FORCE_RESTART_MESSAGE -> R.string.powerMenuAction_forceRestartMessage
    PowerMenuAction.RESTART_SYSTEMUI -> R.string.restartSystemUI
    PowerMenuAction.RESTART_RECOVERY -> R.string.restartRecovery
    PowerMenuAction.RESTART_DOWNLOAD -> R.string.restartDownload
    PowerMenuAction.SOFT_REBOOT -> CommonR.string.softReboot
    else -> R.string.other
}

sealed interface SystemUIEvent {
    sealed interface StatusBar : SystemUIEvent {
        @JvmInline value class BatteryIconHeightScale(val value: Float) : StatusBar
        @JvmInline value class BatteryIconWidthScale(val value: Float) : StatusBar
        @JvmInline value class CustomCarrierName(val value: String) : StatusBar
        @JvmInline value class DoubleTapStatusBarToSleep(val value: Boolean) : StatusBar
        @JvmInline value class AddBatteryLevelText(val value: Boolean) : StatusBar
        @JvmInline value class HideBatteryLevelTextPercentageSign(val value: Boolean) : StatusBar
        @JvmInline value class HideBatteryLevelTextChargingIcon(val value: Boolean) : StatusBar
        @JvmInline value class HideBatteryIcon(val value: Boolean) : StatusBar
        @JvmInline value class HideBatteryPercentageSign(val value: Boolean) : StatusBar
        @JvmInline value class HideLockscreenStatusBar(val value: Boolean) : StatusBar
        @JvmInline value class HideSecureFolderStatusBarIcon(val value: Boolean) : StatusBar
        @JvmInline value class RestoreBluetoothStatusBarIcon(val value: Boolean) : StatusBar
        @JvmInline value class ModifyStatusBarLeftPadding(val value: Boolean) : StatusBar
        @JvmInline value class ModifyStatusBarMaxNotificationIcons(val value: Boolean) : StatusBar
        @JvmInline value class ModifyStatusBarRightPadding(val value: Boolean) : StatusBar
        @JvmInline value class PhysicalEsimAdapterWorkaround(val value: Boolean) : StatusBar
        @JvmInline value class PhysicalEsimAdapterSimSlot(val value: Int) : StatusBar
        @JvmInline value class SetBatteryIconHeightScale(val value: Boolean) : StatusBar
        @JvmInline value class SetBatteryIconWidthScale(val value: Boolean) : StatusBar
        @JvmInline value class SetCustomCarrierName(val value: Boolean) : StatusBar
        @JvmInline value class SetStatusBarClockFormat(val value: Boolean) : StatusBar
        @JvmInline value class SetStatusBarClockTextScale(val value: Boolean) : StatusBar
        @JvmInline value class ShowBluetoothConnectedIcon(val value: Boolean) : StatusBar
        @JvmInline value class ShowChargingCurrent(val value: Boolean) : StatusBar
        @JvmInline value class SuppressSlowCharging(val value: Boolean) : StatusBar
        @JvmInline value class ChargingCurrentOffset(val value: Int) : StatusBar
        data class NetWorkSpeedChange(val value: NetWorkSpeed) : StatusBar
        @JvmInline value class AlignContentToTop(val value: Boolean) : StatusBar
        @JvmInline value class ShowColoredNotificationIcons(val value: Boolean) : StatusBar        @JvmInline value class StatusBarClockFormat(val value: String) : StatusBar
        @JvmInline value class StatusBarClockTextScale(val value: Float) : StatusBar
        @JvmInline value class StatusBarLeftPaddingDp(val value: Float) : StatusBar
        @JvmInline value class StatusBarMaxNotificationIcons(val value: Int) : StatusBar
        @JvmInline value class StatusBarRightPaddingDp(val value: Float) : StatusBar        @JvmInline value class UpdateStatusBarClockEverySecond(val value: Boolean) : StatusBar
    }

    sealed interface QS : SystemUIEvent {
        @JvmInline value class AddBrightnessProgressToQsBar(val value: Boolean) : QS
        @JvmInline value class AddVolumeProgressToQsBar(val value: Boolean) : QS
        @JvmInline value class AlwaysExpandQsTileChunk(val value: Boolean) : QS
        @JvmInline value class AlwaysShowTimeDateOnQs(val value: Boolean) : QS
        @JvmInline value class DisableDeviceControlUiOverride(val value: Boolean) : QS
        @JvmInline value class EnableExtraBrightnessOutdoorMode(val value: Boolean) : QS
        @JvmInline value class HideDeviceControlQsTile(val value: Boolean) : QS
        @JvmInline value class HideSmartViewQsTile(val value: Boolean) : QS
        @JvmInline value class HideQsBarMediaPlayer(val value: Boolean) : QS
        @JvmInline value class HideQsBarNearbyDevicesAndDeviceControl(val value: Boolean) : QS
        @JvmInline value class HideQsBarSecurityFooter(val value: Boolean) : QS
        @JvmInline value class HideQsBarDataUsage(val value: Boolean) : QS
        @JvmInline value class HideQsBarSmartViewAndModes(val value: Boolean) : QS
        @JvmInline value class HideQsLabels(val value: Boolean) : QS
        @JvmInline value class ModifyQSClockTextSize(val value: Boolean) : QS
        @JvmInline value class QSClockTextSize(val value: Float) : QS
        @JvmInline value class SetQsClockMonospaced(val value: Boolean) : QS
        @JvmInline value class ShowTraditionalChineseDateOnQS(val value: Boolean) : QS
        @JvmInline value class TurnOn5gQsTile(val value: Boolean) : QS
        @JvmInline value class HideQuickQsTiles(val value: Boolean) : QS
        @JvmInline value class HideAudioEraserBanner(val value: Boolean) : QS
        @JvmInline value class QuickQsTileCount(val value: Int) : QS
        @JvmInline value class DisableHighBrightnessDialog(val value: Boolean) : QS
        @JvmInline value class OpenCalendarWhenTappingDate(val value: Boolean) : QS
        @JvmInline value class OpenClockWhenTappingTime(val value: Boolean) : QS
    }

    sealed interface AOD : SystemUIEvent {
        @JvmInline value class AODLockSupportLunar(val value: Boolean) : AOD
        @JvmInline value class DisableLockscreenWidgetBlur(val value: Boolean) : AOD
        @JvmInline value class RemoveWidgetBackgrounds(val value: Boolean) : AOD
        @JvmInline value class HideAODStatusBar(val value: Boolean) : AOD
        @JvmInline value class EdgeLightingDoubleTapToOpenApp(val value: Boolean) : AOD
        @JvmInline value class EdgeLightingShowBrightWhenOffScreen(val value: Boolean) : AOD
        @JvmInline value class HideAODChargingInfo(val value: Boolean) : AOD
        @JvmInline value class RemoveAODBrightnessLimit(val value: Boolean) : AOD
    }

    sealed interface MusicWaves : SystemUIEvent {
        @JvmInline value class CustomizeMusicWaves(val value: Boolean) : MusicWaves
        @JvmInline value class NumWaves(val value: Int) : MusicWaves
        @JvmInline value class CycleCount(val value: Int) : MusicWaves
        @JvmInline value class PhaseShift(val value: Float) : MusicWaves
        @JvmInline value class StepX(val value: Int) : MusicWaves
    }

    sealed interface SeekbarFps : SystemUIEvent {
        @JvmInline value class EnableSeekbarFps(val value: Boolean) : SeekbarFps
        @JvmInline value class SetSeekbarFps(val value: Int) : SeekbarFps
    }

    sealed interface Notification : SystemUIEvent {
        @JvmInline value class HideOngoingActivityMedia(val value: Boolean) : Notification
        @JvmInline value class HideOngoingActivityMediaPackages(val value: String) : Notification
        @JvmInline value class DisableNotificationGrouping(val value: Boolean) : Notification
        @JvmInline value class AutoExpandNotifications(val value: Boolean) : Notification
    }

    sealed interface Other : SystemUIEvent {
        @JvmInline value class DisableMediaPlayerMarquee(val value: Boolean) : Other
        @JvmInline value class DisableNotificationShadows(val value: Boolean) : Other
        @JvmInline value class DisableProgressBarOutline(val value: Boolean) : Other
        @JvmInline value class DisableScreenshotCaptureSound(val value: Boolean) : Other
        @JvmInline value class Enable5BarSignalStrength(val value: Boolean) : Other
        @JvmInline value class EnableNotificationExpansionAnimation(val value: Boolean) : Other
        @JvmInline value class HideCutoutInReversePortrait(val value: Boolean) : Other
        @JvmInline value class CustomPowerMenu(val value: Boolean) : Other
        @JvmInline value class PowerMenuActions(val value: List<PowerMenuAction>) : Other
        @JvmInline value class UseBreezyWeather(val value: Boolean) : Other
        @JvmInline value class HideLockscreenEmergencyButton(val value: Boolean) : Other
        @JvmInline value class AllowLowBatteryFlashlight(val value: Boolean) : Other
        @JvmInline value class DeferFaceUnlockUntilSwipe(val value: Boolean) : Other
    }
}

fun SettingViewModel.onSystemUIEvent(event: SystemUIEvent) {
    updateData { preference ->
        val systemUI = preference.systemUI
        when (event) {
            is SystemUIEvent.StatusBar -> preference.copy(systemUI = systemUI.copy(statusBar = when (event) {
                is SystemUIEvent.StatusBar.BatteryIconHeightScale -> systemUI.statusBar.copy(batteryIconHeightScale = event.value)
                is SystemUIEvent.StatusBar.BatteryIconWidthScale -> systemUI.statusBar.copy(batteryIconWidthScale = event.value)
                is SystemUIEvent.StatusBar.CustomCarrierName -> systemUI.statusBar.copy(customCarrierName = event.value)
                is SystemUIEvent.StatusBar.DoubleTapStatusBarToSleep -> systemUI.statusBar.copy(doubleTapStatusBarToSleep = event.value)
                is SystemUIEvent.StatusBar.AddBatteryLevelText -> systemUI.statusBar.copy(addBatteryLevelText = event.value)
                is SystemUIEvent.StatusBar.HideBatteryLevelTextPercentageSign -> systemUI.statusBar.copy(hideBatteryLevelTextPercentageSign = event.value)
                is SystemUIEvent.StatusBar.HideBatteryLevelTextChargingIcon -> systemUI.statusBar.copy(hideBatteryLevelTextChargingIcon = event.value)
                is SystemUIEvent.StatusBar.HideBatteryIcon -> systemUI.statusBar.copy(hideBatteryIcon = event.value)
                is SystemUIEvent.StatusBar.HideBatteryPercentageSign -> systemUI.statusBar.copy(hideBatteryPercentageSign = event.value)
                is SystemUIEvent.StatusBar.HideLockscreenStatusBar -> systemUI.statusBar.copy(hideLockscreenStatusBar = event.value)
                is SystemUIEvent.StatusBar.HideSecureFolderStatusBarIcon -> systemUI.statusBar.copy(hideSecureFolderStatusBarIcon = event.value)
                is SystemUIEvent.StatusBar.RestoreBluetoothStatusBarIcon -> systemUI.statusBar.copy(restoreBluetoothStatusBarIcon = event.value)
                is SystemUIEvent.StatusBar.ModifyStatusBarLeftPadding -> systemUI.statusBar.copy(modifyStatusBarLeftPadding = event.value)
                is SystemUIEvent.StatusBar.ModifyStatusBarMaxNotificationIcons -> systemUI.statusBar.copy(modifyStatusBarMaxNotificationIcons = event.value)
                is SystemUIEvent.StatusBar.ModifyStatusBarRightPadding -> systemUI.statusBar.copy(modifyStatusBarRightPadding = event.value)
                is SystemUIEvent.StatusBar.PhysicalEsimAdapterWorkaround -> systemUI.statusBar.copy(physicalEsimAdapterWorkaround = event.value)
                is SystemUIEvent.StatusBar.PhysicalEsimAdapterSimSlot -> systemUI.statusBar.copy(physicalEsimAdapterSimSlot = event.value)
                is SystemUIEvent.StatusBar.SetBatteryIconHeightScale -> systemUI.statusBar.copy(setBatteryIconHeightScale = event.value)
                is SystemUIEvent.StatusBar.SetBatteryIconWidthScale -> systemUI.statusBar.copy(setBatteryIconWidthScale = event.value)
                is SystemUIEvent.StatusBar.SetCustomCarrierName -> systemUI.statusBar.copy(setCustomCarrierName = event.value)
                is SystemUIEvent.StatusBar.SetStatusBarClockFormat -> systemUI.statusBar.copy(setStatusBarClockFormat = event.value)
                is SystemUIEvent.StatusBar.SetStatusBarClockTextScale -> systemUI.statusBar.copy(setStatusBarClockTextScale = event.value)
                is SystemUIEvent.StatusBar.ShowBluetoothConnectedIcon -> systemUI.statusBar.copy(showBluetoothConnectedIcon = event.value)
                is SystemUIEvent.StatusBar.ShowChargingCurrent -> systemUI.statusBar.copy(showChargingCurrent = event.value)
                is SystemUIEvent.StatusBar.SuppressSlowCharging -> systemUI.statusBar.copy(suppressSlowCharging = event.value)
                is SystemUIEvent.StatusBar.ChargingCurrentOffset -> systemUI.statusBar.copy(chargingCurrentOffsetMa = event.value)
                is SystemUIEvent.StatusBar.NetWorkSpeedChange -> systemUI.statusBar.copy(networkSpeed = event.value)
                is SystemUIEvent.StatusBar.StatusBarClockFormat -> systemUI.statusBar.copy(statusBarClockFormat = event.value)
                is SystemUIEvent.StatusBar.StatusBarClockTextScale -> systemUI.statusBar.copy(statusBarClockTextScale = event.value)
                is SystemUIEvent.StatusBar.StatusBarLeftPaddingDp -> systemUI.statusBar.copy(statusBarLeftPaddingDp = event.value)
                is SystemUIEvent.StatusBar.StatusBarMaxNotificationIcons -> systemUI.statusBar.copy(statusBarMaxNotificationIcons = event.value)
                is SystemUIEvent.StatusBar.StatusBarRightPaddingDp -> systemUI.statusBar.copy(statusBarRightPaddingDp = event.value)
                is SystemUIEvent.StatusBar.AlignContentToTop -> systemUI.statusBar.copy(alignStatusBarContentToTop = event.value)
                is SystemUIEvent.StatusBar.ShowColoredNotificationIcons -> systemUI.statusBar.copy(showColoredNotificationIcons = event.value)
                is SystemUIEvent.StatusBar.UpdateStatusBarClockEverySecond -> systemUI.statusBar.copy(updateStatusBarClockEverySecond = event.value)
            }))
            is SystemUIEvent.QS -> preference.copy(systemUI = systemUI.copy(qs = when (event) {
                is SystemUIEvent.QS.AddBrightnessProgressToQsBar -> systemUI.qs.copy(addBrightnessProgressToQsBar = event.value)
                is SystemUIEvent.QS.AddVolumeProgressToQsBar -> systemUI.qs.copy(addVolumeProgressToQsBar = event.value)
                is SystemUIEvent.QS.AlwaysExpandQsTileChunk -> systemUI.qs.copy(alwaysExpandQsTileChunk = event.value)
                is SystemUIEvent.QS.AlwaysShowTimeDateOnQs -> systemUI.qs.copy(alwaysShowTimeDateOnQs = event.value)
                is SystemUIEvent.QS.DisableDeviceControlUiOverride -> systemUI.qs.copy(disableDeviceControlUiOverride = event.value)
                is SystemUIEvent.QS.EnableExtraBrightnessOutdoorMode -> systemUI.qs.copy(enableExtraBrightnessOutdoorMode = event.value)
                is SystemUIEvent.QS.HideDeviceControlQsTile -> systemUI.qs.copy(hideDeviceControlQsTile = event.value)
                is SystemUIEvent.QS.HideSmartViewQsTile -> systemUI.qs.copy(hideSmartViewQsTile = event.value)
                is SystemUIEvent.QS.HideQsBarMediaPlayer -> systemUI.qs.copy(hideQsBarMediaPlayer = event.value)
                is SystemUIEvent.QS.HideQsBarNearbyDevicesAndDeviceControl -> systemUI.qs.copy(hideQsBarNearbyDevicesAndDeviceControl = event.value)
                is SystemUIEvent.QS.HideQsBarSecurityFooter -> systemUI.qs.copy(hideQsBarSecurityFooter = event.value)
                is SystemUIEvent.QS.HideQsBarDataUsage -> systemUI.qs.copy(hideQsBarDataUsage = event.value)
                is SystemUIEvent.QS.HideQsBarSmartViewAndModes -> systemUI.qs.copy(hideQsBarSmartViewAndModes = event.value)
                is SystemUIEvent.QS.HideQsLabels -> systemUI.qs.copy(hideQsLabels = event.value)
                is SystemUIEvent.QS.ModifyQSClockTextSize -> systemUI.qs.copy(modifyQSClockTextSize = event.value)
                is SystemUIEvent.QS.QSClockTextSize -> systemUI.qs.copy(qsClockTextSize = event.value)
                is SystemUIEvent.QS.SetQsClockMonospaced -> systemUI.qs.copy(setQsClockMonospaced = event.value)
                is SystemUIEvent.QS.ShowTraditionalChineseDateOnQS -> systemUI.qs.copy(showTraditionalChineseDateOnQS = event.value)
                is SystemUIEvent.QS.TurnOn5gQsTile -> systemUI.qs.copy(turnOn5gQsTile = event.value)
                is SystemUIEvent.QS.TurnOn5gQsTile -> systemUI.qs.copy(turnOn5gQsTile = event.value)
                is SystemUIEvent.QS.HideQuickQsTiles -> systemUI.qs.copy(hideQuickQsTiles = event.value)
                is SystemUIEvent.QS.HideAudioEraserBanner -> systemUI.qs.copy(hideAudioEraserBanner = event.value)
                is SystemUIEvent.QS.QuickQsTileCount -> systemUI.qs.copy(quickQsTileCount = event.value)
                is SystemUIEvent.QS.DisableHighBrightnessDialog -> systemUI.qs.copy(disableHighBrightnessDialog = event.value)
                is SystemUIEvent.QS.OpenCalendarWhenTappingDate -> systemUI.qs.copy(openCalendarWhenTappingDate = event.value)
                is SystemUIEvent.QS.OpenClockWhenTappingTime -> systemUI.qs.copy(openClockWhenTappingTime = event.value)
            }))
            is SystemUIEvent.AOD -> preference.copy(systemUI = systemUI.copy(aod = when (event) {
                is SystemUIEvent.AOD.AODLockSupportLunar -> systemUI.aod.copy(aodLockSupportLunar = event.value)
                is SystemUIEvent.AOD.DisableLockscreenWidgetBlur -> systemUI.aod.copy(disableLockscreenWidgetBlur = event.value)
                is SystemUIEvent.AOD.RemoveWidgetBackgrounds -> systemUI.aod.copy(removeWidgetBackgrounds = event.value)
                is SystemUIEvent.AOD.HideAODStatusBar -> systemUI.aod.copy(hideAODStatusBar = event.value)
                is SystemUIEvent.AOD.HideAODChargingInfo -> systemUI.aod.copy(hideAODChargingInfo = event.value)
                is SystemUIEvent.AOD.EdgeLightingDoubleTapToOpenApp -> systemUI.aod.copy(edgeLightingDoubleTapToOpenApp = event.value)
                is SystemUIEvent.AOD.EdgeLightingShowBrightWhenOffScreen -> systemUI.aod.copy(edgeLightingShowBrightWhenOffScreen = event.value)
                is SystemUIEvent.AOD.EdgeLightingShowBrightWhenOffScreen -> systemUI.aod.copy(edgeLightingShowBrightWhenOffScreen = event.value)
                is SystemUIEvent.AOD.RemoveAODBrightnessLimit -> systemUI.aod.copy(removeAODBrightnessLimit = event.value)
            }))
            is SystemUIEvent.MusicWaves -> preference.copy(systemUI = systemUI.copy(musicWaves = when (event) {
                is SystemUIEvent.MusicWaves.CustomizeMusicWaves -> systemUI.musicWaves.copy(customizeMusicWaves = event.value)
                is SystemUIEvent.MusicWaves.NumWaves -> systemUI.musicWaves.copy(numWaves = event.value)
                is SystemUIEvent.MusicWaves.CycleCount -> systemUI.musicWaves.copy(cycleCount = event.value)
                is SystemUIEvent.MusicWaves.PhaseShift -> systemUI.musicWaves.copy(phaseShift = event.value)
                is SystemUIEvent.MusicWaves.StepX -> systemUI.musicWaves.copy(stepX = event.value)
            }))
            is SystemUIEvent.SeekbarFps -> preference.copy(systemUI = systemUI.copy(musicWaves = when (event) {
                is SystemUIEvent.SeekbarFps.EnableSeekbarFps -> systemUI.musicWaves.copy(
                    seekbarFpsCap = if (event.value) (systemUI.musicWaves.seekbarFpsCap.takeIf { it > 0 } ?: 60) else 0
                )
                is SystemUIEvent.SeekbarFps.SetSeekbarFps -> systemUI.musicWaves.copy(
                    seekbarFpsCap = event.value.coerceIn(15, 120)
                )
            }))
            is SystemUIEvent.Notification -> preference.copy(systemUI = systemUI.copy(notification = when (event) {
                is SystemUIEvent.Notification.DisableNotificationGrouping -> systemUI.notification.copy(disableNotificationGrouping = event.value)
                is SystemUIEvent.Notification.AutoExpandNotifications -> systemUI.notification.copy(autoExpandNotifications = event.value)
                is SystemUIEvent.Notification.HideOngoingActivityMedia -> systemUI.notification.copy(hideOngoingActivityMedia = event.value)
                is SystemUIEvent.Notification.HideOngoingActivityMediaPackages -> systemUI.notification.copy(hideOngoingActivityMediaPackages = event.value)
            }))
            is SystemUIEvent.Other -> preference.copy(systemUI = systemUI.copy(other = when (event) {
                is SystemUIEvent.Other.DisableMediaPlayerMarquee -> systemUI.other.copy(disableMediaPlayerMarquee = event.value)
                is SystemUIEvent.Other.DisableNotificationShadows -> systemUI.other.copy(disableNotificationShadows = event.value)
                is SystemUIEvent.Other.DisableProgressBarOutline -> systemUI.other.copy(disableProgressBarOutline = event.value)
                is SystemUIEvent.Other.DisableScreenshotCaptureSound -> systemUI.other.copy(disableScreenshotCaptureSound = event.value)
                is SystemUIEvent.Other.Enable5BarSignalStrength -> systemUI.other.copy(enable5BarSignalStrength = event.value)
                is SystemUIEvent.Other.EnableNotificationExpansionAnimation -> systemUI.other.copy(enableNotificationExpansionAnimation = event.value)
                is SystemUIEvent.Other.HideCutoutInReversePortrait -> systemUI.other.copy(hideCutoutInReversePortrait = event.value)
                is SystemUIEvent.Other.CustomPowerMenu -> systemUI.other.copy(customPowerMenu = event.value)
                is SystemUIEvent.Other.PowerMenuActions -> systemUI.other.copy(powerMenuActions = event.value)
                is SystemUIEvent.Other.UseBreezyWeather -> systemUI.other.copy(useBreezyWeather = event.value)
                is SystemUIEvent.Other.HideLockscreenEmergencyButton -> systemUI.other.copy(hideLockscreenEmergencyButton = event.value)
                is SystemUIEvent.Other.HideLockscreenEmergencyButton -> systemUI.other.copy(hideLockscreenEmergencyButton = event.value)
                is SystemUIEvent.Other.AllowLowBatteryFlashlight -> systemUI.other.copy(allowLowBatteryFlashlight = event.value)
                is SystemUIEvent.Other.DeferFaceUnlockUntilSwipe -> systemUI.other.copy(deferFaceUnlockUntilSwipe = event.value)
            }))
        }
    }
}
