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
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import io.github.soclear.oneuix.data.ONE_UI_VERSION
import io.github.soclear.oneuix.data.PowerMenuAction
import io.github.soclear.oneuix.data.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.SelectItem
import io.github.soclear.oneuix.ui.component.OneUILayout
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
    modifier: Modifier = Modifier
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

        DividerText(R.string.status_bar)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.doubleTapStatusBarToSleep_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.doubleTapStatusBarToSleep_title),
                        checked = uiState.statusBar.doubleTapStatusBarToSleep,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.DoubleTapStatusBarToSleep(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.hideBatteryIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.hideBatteryIcon_title),
                        summary = stringResource(id = R.string.hideBatteryIcon_summary),
                        checked = uiState.statusBar.hideBatteryIcon,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.HideBatteryIcon(it))
                        }
                    )
                })

                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    items.add(stringResource(id = R.string.hideBatteryPercentageSign_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            title = stringResource(id = R.string.hideBatteryPercentageSign_title),
                            summary = stringResource(id = R.string.hideBatteryPercentageSign_summary),
                            checked = uiState.statusBar.hideBatteryPercentageSign,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.StatusBar.HideBatteryPercentageSign(it))
                            }
                        )
                    })
                }

                items.add(stringResource(id = R.string.addBatteryLevelText_title) to {
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            title = stringResource(id = R.string.addBatteryLevelText_title),
                            summary = stringResource(id = R.string.addBatteryLevelText_summary),
                            checked = uiState.statusBar.addBatteryLevelText,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.StatusBar.AddBatteryLevelText(it))
                            }
                        )

                        AnimatedVisibility(uiState.statusBar.addBatteryLevelText) {
                            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                                SwitchItem(
                                    title = stringResource(id = R.string.hideBatteryLevelTextPercentageSign_title),
                                    checked = uiState.statusBar.hideBatteryLevelTextPercentageSign,
                                    onCheckedChange = {
                                        onEvent(SystemUIEvent.StatusBar.HideBatteryLevelTextPercentageSign(it))
                                    },
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                                SwitchItem(
                                    title = stringResource(id = R.string.hideBatteryLevelTextChargingIcon_title),
                                    checked = uiState.statusBar.hideBatteryLevelTextChargingIcon,
                                    onCheckedChange = {
                                        onEvent(SystemUIEvent.StatusBar.HideBatteryLevelTextChargingIcon(it))
                                    },
                                    modifier = Modifier.padding(start = 32.dp)
                                )
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.physicalEsimAdapterWorkaround_title) to {
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                            title = stringResource(id = R.string.physicalEsimAdapterWorkaround_title),
                            summary = stringResource(id = R.string.physicalEsimAdapterWorkaround_summary),
                            checked = uiState.statusBar.physicalEsimAdapterWorkaround,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.StatusBar.PhysicalEsimAdapterWorkaround(it))
                            }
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
                                selectedIndex = uiState.statusBar.physicalEsimAdapterSimSlot.coerceIn(
                                    0,
                                    ESIM_ADAPTER_SIM_BOTH
                                ),
                                onSelectedIndexChange = {
                                    onEvent(SystemUIEvent.StatusBar.PhysicalEsimAdapterSimSlot(it))
                                },
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.hideSecureFolderStatusBarIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.folder_managed),
                        title = stringResource(id = R.string.hideSecureFolderStatusBarIcon_title),
                        checked = uiState.statusBar.hideSecureFolderStatusBarIcon,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.HideSecureFolderStatusBarIcon(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.restoreBluetoothStatusBarIcon_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.bluetooth),
                        title = stringResource(id = R.string.restoreBluetoothStatusBarIcon_title),
                        checked = uiState.statusBar.restoreBluetoothStatusBarIcon,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.RestoreBluetoothStatusBarIcon(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.setBatteryIconHeightScale_title) to {
                    var heightScale by remember {
                        mutableFloatStateOf(uiState.statusBar.batteryIconHeightScale)
                    }
                    var expanded by rememberSaveable { mutableStateOf(false) }

                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setBatteryIconHeightScale_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setBatteryIconHeightScale) {
                                "%.2f".format(heightScale)
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setBatteryIconHeightScale,
                            onCheckedChange = {
                                if (it && heightScale == 0f) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.SetBatteryIconHeightScale(it))
                            }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setBatteryIconHeightScale) {
                            Slider(
                                value = heightScale,
                                onValueChange = { heightScale = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0.5f..2f,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.StatusBar.BatteryIconHeightScale(heightScale))
                                }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setBatteryIconWidthScale_title) to {
                    var widthScale by remember {
                        mutableFloatStateOf(uiState.statusBar.batteryIconWidthScale)
                    }
                    var expanded by rememberSaveable { mutableStateOf(false) }

                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.setBatteryIconWidthScale_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.setBatteryIconWidthScale) {
                                "%.2f".format(widthScale)
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.battery),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setBatteryIconWidthScale,
                            onCheckedChange = {
                                if (it && widthScale == 0f) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.SetBatteryIconWidthScale(it))
                            }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.setBatteryIconWidthScale) {
                            Slider(
                                value = widthScale,
                                onValueChange = { widthScale = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0.5f..2f,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.StatusBar.BatteryIconWidthScale(widthScale))
                                }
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
                            summary = if (uiState.statusBar.setCustomCarrierName) {
                                uiState.statusBar.customCarrierName
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setCustomCarrierName,
                            onCheckedChange = {
                                if (it && uiState.statusBar.customCarrierName.isEmpty()) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.SetCustomCarrierName(it))
                            }
                        )

                        AnimatedVisibility(expanded && uiState.statusBar.setCustomCarrierName) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                            ) {
                                var tempCustomCarrierName by remember {
                                    mutableStateOf(uiState.statusBar.customCarrierName)
                                }

                                OutlinedTextField(
                                    value = tempCustomCarrierName,
                                    onValueChange = { tempCustomCarrierName = it },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        onEvent(
                                            SystemUIEvent.StatusBar.CustomCarrierName(
                                                tempCustomCarrierName
                                            )
                                        )
                                    },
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
                            summary = if (uiState.statusBar.setStatusBarClockFormat) {
                                uiState.statusBar.statusBarClockFormat
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.setStatusBarClockFormat,
                            onCheckedChange = {
                                if (it && uiState.statusBar.statusBarClockFormat == "HH:mm") {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.SetStatusBarClockFormat(it))
                            }
                        )

                        AnimatedVisibility(expanded && uiState.statusBar.setStatusBarClockFormat) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                            ) {
                                var tempDataTimeFormat by remember {
                                    mutableStateOf(uiState.statusBar.statusBarClockFormat)
                                }
                                var label by remember { mutableStateOf("") }
                                OutlinedTextField(
                                    value = tempDataTimeFormat,
                                    onValueChange = { tempDataTimeFormat = it },
                                    modifier = Modifier.weight(1f),
                                    label = { Text(text = label) },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        var right = true
                                        label = try {
                                            DateTimeFormatter
                                                .ofPattern(tempDataTimeFormat)
                                                .format(LocalDateTime.now())
                                        } catch (_: Throwable) {
                                            right = false
                                            "error"
                                        }
                                        if (right) {
                                            onEvent(
                                                SystemUIEvent.StatusBar.StatusBarClockFormat(
                                                    tempDataTimeFormat
                                                )
                                            )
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

                items.add(stringResource(id = R.string.setStatusBarMaxNotificationIcons_title) to {
                    var max by remember {
                        mutableIntStateOf(uiState.statusBar.statusBarMaxNotificationIcons)
                    }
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
                            onCheckedChange = {
                                if (it && max == 4) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.ModifyStatusBarMaxNotificationIcons(it))
                            }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarMaxNotificationIcons) {
                            Slider(
                                value = max.toFloat(),
                                onValueChange = { max = it.roundToInt() },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 4f..20f,
                                steps = 15,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.StatusBar.StatusBarMaxNotificationIcons(max))
                                }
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
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.ShowBluetoothConnectedIcon(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.showSeparateUpDownNetworkSpeeds_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.net_speed),
                        title = stringResource(id = R.string.showSeparateUpDownNetworkSpeeds_title),
                        summary = stringResource(id = R.string.showSeparateUpDownNetworkSpeeds_summary),
                        checked = uiState.statusBar.showSeparateUpDownNetworkSpeeds,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.ShowSeparateUpDownNetworkSpeeds(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.statusBarLeftPaddingDp_title) to {
                    var padding by remember {
                        mutableFloatStateOf(uiState.statusBar.statusBarLeftPaddingDp)
                    }
                    var expanded by rememberSaveable { mutableStateOf(false) }

                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.statusBarLeftPaddingDp_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.modifyStatusBarLeftPadding) {
                                "%.1fdp".format(padding)
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.padding),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.modifyStatusBarLeftPadding,
                            onCheckedChange = {
                                if (it && padding == 0f) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.ModifyStatusBarLeftPadding(it))
                            }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarLeftPadding) {
                            Slider(
                                value = padding,
                                onValueChange = { padding = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0f..100f,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.StatusBar.StatusBarLeftPaddingDp(padding))
                                }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.statusBarRightPaddingDp_title) to {
                    var padding by remember {
                        mutableFloatStateOf(uiState.statusBar.statusBarRightPaddingDp)
                    }
                    var expanded by rememberSaveable { mutableStateOf(false) }

                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.statusBarRightPaddingDp_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.statusBar.modifyStatusBarRightPadding) {
                                "%.1fdp".format(padding)
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.padding),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.statusBar.modifyStatusBarRightPadding,
                            onCheckedChange = {
                                if (it && padding == 0f) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.StatusBar.ModifyStatusBarRightPadding(it))
                            }
                        )
                        AnimatedVisibility(expanded && uiState.statusBar.modifyStatusBarRightPadding) {
                            Slider(
                                value = padding,
                                onValueChange = { padding = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 0f..100f,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.StatusBar.StatusBarRightPaddingDp(padding))
                                }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.supportRealTimeNetworkSpeed_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.net_speed),
                        title = stringResource(id = R.string.supportRealTimeNetworkSpeed_title),
                        summary = stringResource(id = R.string.supportRealTimeNetworkSpeed_summary),
                        checked = uiState.statusBar.supportRealTimeNetworkSpeed,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.SupportRealTimeNetworkSpeed(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.updateStatusBarClockEverySecond_title) to {
                    SwitchItem(
                        title = stringResource(id = R.string.updateStatusBarClockEverySecond_title),
                        summary = stringResource(id = R.string.updateStatusBarClockEverySecond_summary),
                        icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                        checked = uiState.statusBar.updateStatusBarClockEverySecond,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.StatusBar.UpdateStatusBarClockEverySecond(it))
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
        SwitchItem(
            icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
            title = stringResource(id = R.string.hideLockscreenStatusBar_title),
            checked = uiState.statusBar.hideLockscreenStatusBar,
            onCheckedChange = {
                onEvent(SystemUIEvent.StatusBar.HideLockscreenStatusBar(it))
            }
        )

        DividerText(R.string.qs)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.addBrightnessProgressToQsBar_title) to {
                    if (ONE_UI_VERSION < 80500) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                            title = stringResource(id = R.string.addBrightnessProgressToQsBar_title),
                            checked = uiState.qs.addBrightnessProgressToQsBar,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.AddBrightnessProgressToQsBar(it))
                            }
                        )
                    }
                })

                items.add(stringResource(id = R.string.addVolumeProgressToQsBar_title) to {
                    if (ONE_UI_VERSION < 80500) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.music_note),
                            title = stringResource(id = R.string.addVolumeProgressToQsBar_title),
                            checked = uiState.qs.addVolumeProgressToQsBar,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.AddVolumeProgressToQsBar(it))
                            }
                        )
                    }
                })

                items.add(stringResource(id = R.string.alwaysExpandQsTileChunk_title) to {
                    if (ONE_UI_VERSION < 80500) {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.expand),
                            title = stringResource(id = R.string.alwaysExpandQsTileChunk_title),
                            checked = uiState.qs.alwaysExpandQsTileChunk,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.AlwaysExpandQsTileChunk(it))
                            }
                        )
                    }
                })

                items.add(stringResource(id = R.string.alwaysShowTimeDateOnQs_title) to {
                    if (ONE_UI_VERSION < 80500) {
                        SwitchItem(
                            title = stringResource(id = R.string.alwaysShowTimeDateOnQs_title),
                            icon = ImageVector.vectorResource(id = R.drawable.nest_clock_farsight_digital),
                            checked = uiState.qs.alwaysShowTimeDateOnQs,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.AlwaysShowTimeDateOnQs(it))
                            }
                        )
                    }
                })

                items.add(stringResource(id = R.string.disableDeviceControlUiOverride_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                        title = stringResource(id = R.string.disableDeviceControlUiOverride_title),
                        summary = stringResource(id = R.string.disableDeviceControlUiOverride_summary),
                        checked = uiState.qs.disableDeviceControlUiOverride,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.QS.DisableDeviceControlUiOverride(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.enableExtraBrightnessOutdoorMode_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.light_mode),
                        title = stringResource(id = R.string.enableExtraBrightnessOutdoorMode_title),
                        summary = stringResource(id = R.string.enableExtraBrightnessOutdoorMode_summary),
                        checked = uiState.qs.enableExtraBrightnessOutdoorMode,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.QS.EnableExtraBrightnessOutdoorMode(it))
                        }
                    )
                })

                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    items.add(stringResource(id = R.string.hideDeviceControlQsTile_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideDeviceControlQsTile_title),
                            checked = uiState.qs.hideDeviceControlQsTile,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.HideDeviceControlQsTile(it))
                            }
                        )
                    })

                    items.add(stringResource(id = R.string.hideSmartViewQsTile_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideSmartViewQsTile_title),
                            checked = uiState.qs.hideSmartViewQsTile,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.HideSmartViewQsTile(it))
                            }
                        )
                    })
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    items.add(stringResource(id = R.string.hideQsBarMediaPlayer_title) to {
                        if (ONE_UI_VERSION < 80500) {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarMediaPlayer_title),
                                checked = uiState.qs.hideQsBarMediaPlayer,
                                onCheckedChange = {
                                    onEvent(SystemUIEvent.QS.HideQsBarMediaPlayer(it))
                                }
                            )
                        }
                    })

                    items.add(stringResource(id = R.string.hideQsBarNearbyDevicesAndDeviceControl_title) to {
                        if (ONE_UI_VERSION < 80500) {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarNearbyDevicesAndDeviceControl_title),
                                checked = uiState.qs.hideQsBarNearbyDevicesAndDeviceControl,
                                onCheckedChange = {
                                    onEvent(SystemUIEvent.QS.HideQsBarNearbyDevicesAndDeviceControl(it))
                                }
                            )
                        }
                    })

                    items.add(stringResource(id = R.string.hideQsBarSecurityFooter_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideQsBarSecurityFooter_title),
                            summary = stringResource(id = R.string.hideQsBarSecurityFooter_summary),
                            checked = uiState.qs.hideQsBarSecurityFooter,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.HideQsBarSecurityFooter(it))
                            }
                        )
                    })

                    items.add(stringResource(id = R.string.hideQsBarSmartViewAndModes_title) to {
                        if (ONE_UI_VERSION < 80500) {
                            SwitchItem(
                                icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                                title = stringResource(id = R.string.hideQsBarSmartViewAndModes_title),
                                checked = uiState.qs.hideQsBarSmartViewAndModes,
                                onCheckedChange = {
                                    onEvent(SystemUIEvent.QS.HideQsBarSmartViewAndModes(it))
                                }
                            )
                        }
                    })

                    items.add(stringResource(id = R.string.hideQsBarDataUsage_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                            title = stringResource(id = R.string.hideQsBarDataUsage_title),
                            checked = uiState.qs.hideQsBarDataUsage,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.HideQsBarDataUsage(it))
                            }
                        )
                    })
                }

                items.add(stringResource(id = R.string.hideQsLabels_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.tile_medium),
                        title = stringResource(id = R.string.hideQsLabels_title),
                        checked = uiState.qs.hideQsLabels,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.QS.HideQsLabels(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.modifyQSClockTextSize_title) to {
                    var textSize by remember { mutableFloatStateOf(uiState.qs.qsClockTextSize) }
                    var expanded by rememberSaveable { mutableStateOf(false) }

                    Column {
                        SwitchItem(
                            title = stringResource(id = R.string.modifyQSClockTextSize_title),
                            modifier = Modifier.animateContentSize(),
                            summary = if (uiState.qs.modifyQSClockTextSize) {
                                " %.1fsp".format(textSize)
                            } else null,
                            icon = ImageVector.vectorResource(id = R.drawable.format_size),
                            clickable = true,
                            onClick = { expanded = !expanded },
                            checked = uiState.qs.modifyQSClockTextSize,
                            onCheckedChange = {
                                if (it && textSize == 32f) {
                                    expanded = true
                                } else if (!it) {
                                    expanded = false
                                }
                                onEvent(SystemUIEvent.QS.ModifyQSClockTextSize(it))
                            }
                        )

                        AnimatedVisibility(expanded && uiState.qs.modifyQSClockTextSize) {
                            Slider(
                                value = textSize,
                                onValueChange = { textSize = it },
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                                valueRange = 15f..70f,
                                onValueChangeFinished = {
                                    onEvent(SystemUIEvent.QS.QSClockTextSize(textSize))
                                }
                            )
                        }
                    }
                })

                items.add(stringResource(id = R.string.setQsClockMonospaced_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.format_letter_spacing),
                        title = stringResource(id = R.string.setQsClockMonospaced_title),
                        checked = uiState.qs.setQsClockMonospaced,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.QS.SetQsClockMonospaced(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.showTraditionalChineseDateOnQS_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.today),
                        title = stringResource(id = R.string.showTraditionalChineseDateOnQS_title),
                        checked = uiState.qs.showTraditionalChineseDateOnQS,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.QS.ShowTraditionalChineseDateOnQS(it))
                        }
                    )
                })

                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    items.add(stringResource(id = R.string.turnOn5gQsTile_title) to {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.five_g),
                            title = stringResource(id = R.string.turnOn5gQsTile_title),
                            summary = stringResource(id = R.string.turnOn5gQsTile_summary),
                            checked = uiState.qs.turnOn5gQsTile,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.QS.TurnOn5gQsTile(it))
                            }
                        )
                    })
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    items.add(stringResource(id = R.string.turnOn5gQsTile_title) to {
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
                            modifier = Modifier
                                .padding(vertical = 4.dp),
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
                        onCheckedChange = {
                            onEvent(SystemUIEvent.AOD.AODLockSupportLunar(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.disableLockscreenWidgetBlur_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.mobile_screensaver),
                        title = stringResource(id = R.string.disableLockscreenWidgetBlur_title),
                        summary = stringResource(id = R.string.disableLockscreenWidgetBlur_summary),
                        checked = uiState.aod.disableLockscreenWidgetBlur,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.AOD.DisableLockscreenWidgetBlur(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.hideAODStatusBar_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.battery),
                        title = stringResource(id = R.string.hideAODStatusBar_title),
                        checked = uiState.aod.hideAODStatusBar,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.AOD.HideAODStatusBar(it))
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
                    onCheckedChange = {
                        onEvent(SystemUIEvent.MusicWaves.CustomizeMusicWaves(it))
                    }
                )

                AnimatedVisibility(uiState.musicWaves.customizeMusicWaves) {
                    Column {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        var numWaves by remember { mutableIntStateOf(uiState.musicWaves.numWaves) }
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.numWaves_title)) },
                            supportingContent = {
                                Slider(
                                    value = numWaves.toFloat(),
                                    onValueChange = { numWaves = it.roundToInt() },
                                    valueRange = 0f..2f,
                                    steps = 1,
                                    onValueChangeFinished = {
                                        onEvent(SystemUIEvent.MusicWaves.NumWaves(numWaves))
                                    }
                                )
                            },
                            trailingContent = { Text(numWaves.toString()) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        var cycleCount by remember { mutableIntStateOf(uiState.musicWaves.cycleCount) }
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.cycleCount_title)) },
                            supportingContent = {
                                Slider(
                                    value = cycleCount.toFloat(),
                                    onValueChange = { cycleCount = it.roundToInt() },
                                    valueRange = 1f..10f,
                                    steps = 8,
                                    onValueChangeFinished = {
                                        onEvent(SystemUIEvent.MusicWaves.CycleCount(cycleCount))
                                    }
                                )
                            },
                            trailingContent = { Text(cycleCount.toString()) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        var phaseShift by remember { mutableFloatStateOf(uiState.musicWaves.phaseShift) }
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.phaseShift_title)) },
                            supportingContent = {
                                Slider(
                                    value = phaseShift,
                                    onValueChange = { phaseShift = it },
                                    valueRange = -0.1f..0.1f,
                                    onValueChangeFinished = {
                                        onEvent(SystemUIEvent.MusicWaves.PhaseShift(phaseShift))
                                    }
                                )
                            },
                            trailingContent = { Text("%.3f".format(phaseShift)) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        var stepX by remember { mutableIntStateOf(uiState.musicWaves.stepX) }
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.stepX_title)) },
                            supportingContent = {
                                Slider(
                                    value = stepX.toFloat(),
                                    onValueChange = { stepX = it.roundToInt() },
                                    valueRange = 1f..50f,
                                    steps = 48,
                                    onValueChangeFinished = {
                                        onEvent(SystemUIEvent.MusicWaves.StepX(stepX))
                                    }
                                )
                            },
                            trailingContent = { Text(stepX.toString()) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                    }
                }
            }
        }

        DividerText(R.string.other)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.disableMediaPlayerMarquee_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.music_note),
                        title = stringResource(id = R.string.disableMediaPlayerMarquee_title),
                        summary = stringResource(id = R.string.disableMediaPlayerMarquee_summary),
                        checked = uiState.other.disableMediaPlayerMarquee,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.DisableMediaPlayerMarquee(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.disableNotificationShadows_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.disableNotificationShadows_title),
                        summary = stringResource(id = R.string.disableNotificationShadows_summary),
                        checked = uiState.other.disableNotificationShadows,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.DisableNotificationShadows(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.disableProgressBarOutline_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.music_note),
                        title = stringResource(id = R.string.disableProgressBarOutline_title),
                        summary = stringResource(id = R.string.disableProgressBarOutline_summary),
                        checked = uiState.other.disableProgressBarOutline,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.DisableProgressBarOutline(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.disableScreenshotCaptureSound_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.screenshot),
                        title = stringResource(id = R.string.disableScreenshotCaptureSound_title),
                        checked = uiState.other.disableScreenshotCaptureSound,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.DisableScreenshotCaptureSound(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.disableNotificationGrouping_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.disableNotificationGrouping_title),
                        summary = stringResource(id = R.string.disableNotificationGrouping_summary),
                        checked = uiState.other.disableNotificationGrouping,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.DisableNotificationGrouping(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.autoExpandNotifications_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.notifications),
                        title = stringResource(id = R.string.autoExpandNotifications_title),
                        checked = uiState.other.autoExpandNotifications,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.AutoExpandNotifications(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.hideOngoingActivityMedia_title) to {
                    Column {
                        SwitchItem(
                            icon = ImageVector.vectorResource(id = R.drawable.music_note),
                            title = stringResource(id = R.string.hideOngoingActivityMedia_title),
                            summary = stringResource(id = R.string.hideOngoingActivityMedia_summary),
                            checked = uiState.other.hideOngoingActivityMedia,
                            onCheckedChange = {
                                onEvent(SystemUIEvent.Other.HideOngoingActivityMedia(it))
                            }
                        )

                        AnimatedVisibility(uiState.other.hideOngoingActivityMedia) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 32.dp, end = 32.dp, bottom = 16.dp),
                            ) {
                                var tempPackages by remember {
                                    mutableStateOf(uiState.other.hideOngoingActivityMediaPackages)
                                }

                                OutlinedTextField(
                                    value = tempPackages,
                                    onValueChange = { tempPackages = it },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    placeholder = { Text(text = stringResource(R.string.hideOngoingActivityMedia_packages_hint)) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        onEvent(
                                            SystemUIEvent.Other.HideOngoingActivityMediaPackages(
                                                tempPackages
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(text = stringResource(id = R.string.confirm))
                                }
                            }
                        }
                    }
                })

                items.add(stringResource(id = R.string.enable5BarSignalStrength_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.sim_card),
                        title = stringResource(id = R.string.enable5BarSignalStrength_title),
                        summary = stringResource(id = R.string.enable5BarSignalStrength_summary),
                        checked = uiState.other.enable5BarSignalStrength,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.Enable5BarSignalStrength(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.enableNotificationExpansionAnimation_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.expand),
                        title = stringResource(id = R.string.enableNotificationExpansionAnimation_title),
                        summary = stringResource(id = R.string.enableNotificationExpansionAnimation_summary),
                        checked = uiState.other.enableNotificationExpansionAnimation,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.EnableNotificationExpansionAnimation(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.hideCutoutInReversePortrait_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.camera),
                        title = stringResource(id = R.string.hideCutoutInReversePortrait_title),
                        summary = stringResource(id = R.string.hideCutoutInReversePortrait_summary),
                        checked = uiState.other.hideCutoutInReversePortrait,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.HideCutoutInReversePortrait(it))
                        }
                    )
                })

                items.add(stringResource(id = R.string.useBreezyWeather_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.partly_cloudy_day),
                        title = stringResource(id = R.string.useBreezyWeather_title),
                        summary = stringResource(id = R.string.useBreezyWeather_summary),
                        checked = uiState.other.useBreezyWeather,
                        onCheckedChange = {
                            onEvent(SystemUIEvent.Other.UseBreezyWeather(it))
                        }
                    )
                })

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
                            onCheckedChange = {
                                expanded = it
                                onEvent(SystemUIEvent.Other.CustomPowerMenu(it))
                            }
                        )

                        AnimatedVisibility(expanded && uiState.other.customPowerMenu) {
                            PowerMenuActionEditor(
                                actions = uiState.other.powerMenuActions,
                                onActionsChange = {
                                    onEvent(SystemUIEvent.Other.PowerMenuActions(it))
                                }
                            )
                        }
                    }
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
    }
}

@Composable
private fun DividerText(@StringRes id: Int) = Text(
    text = stringResource(id),
    modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 8.dp),
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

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
                headlineContent = {
                    Text(text = stringResource(id = powerMenuActionTitle(action.name)))
                },
                supportingContent = {
                    Text(
                        text = if (action.visible) {
                            stringResource(
                                id = R.string.powerMenuActionVisible_summary,
                                visiblePosition
                            )
                        } else {
                            stringResource(id = R.string.powerMenuActionHidden_summary)
                        }
                    )
                },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                onActionsChange(normalizedActions.move(index, index - 1))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(id = R.string.moveUp),
                                tint = if (index > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                            )
                        }
                        IconButton(
                            enabled = index < normalizedActions.lastIndex,
                            onClick = {
                                onActionsChange(normalizedActions.move(index, index + 1))
                            }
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
    toMutableList().apply {
        add(toIndex, removeAt(fromIndex))
    }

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
    else -> R.string.other
}

sealed interface SystemUIEvent {
    sealed interface StatusBar : SystemUIEvent {
        @JvmInline
        value class BatteryIconHeightScale(val value: Float) : StatusBar

        @JvmInline
        value class BatteryIconWidthScale(val value: Float) : StatusBar

        @JvmInline
        value class CustomCarrierName(val value: String) : StatusBar

        @JvmInline
        value class RestoreBluetoothStatusBarIcon(val value: Boolean) : StatusBar

        @JvmInline
        value class PhysicalEsimAdapterWorkaround(val value: Boolean) : StatusBar

        @JvmInline
        value class PhysicalEsimAdapterSimSlot(val value: Int) : StatusBar

        @JvmInline
        value class DoubleTapStatusBarToSleep(val value: Boolean) : StatusBar

        @JvmInline
        value class AddBatteryLevelText(val value: Boolean) : StatusBar

        @JvmInline
        value class HideBatteryLevelTextPercentageSign(val value: Boolean) : StatusBar

        @JvmInline
        value class HideBatteryLevelTextChargingIcon(val value: Boolean) : StatusBar

        @JvmInline
        value class HideBatteryIcon(val value: Boolean) : StatusBar

        @JvmInline
        value class HideBatteryPercentageSign(val value: Boolean) : StatusBar

        @JvmInline
        value class HideLockscreenStatusBar(val value: Boolean) : StatusBar

        @JvmInline
        value class HideSecureFolderStatusBarIcon(val value: Boolean) : StatusBar

        @JvmInline
        value class ModifyStatusBarLeftPadding(val value: Boolean) : StatusBar

        @JvmInline
        value class ModifyStatusBarMaxNotificationIcons(val value: Boolean) : StatusBar

        @JvmInline
        value class ModifyStatusBarRightPadding(val value: Boolean) : StatusBar

        @JvmInline
        value class SetBatteryIconHeightScale(val value: Boolean) : StatusBar

        @JvmInline
        value class SetBatteryIconWidthScale(val value: Boolean) : StatusBar

        @JvmInline
        value class SetCustomCarrierName(val value: Boolean) : StatusBar

        @JvmInline
        value class SetStatusBarClockFormat(val value: Boolean) : StatusBar

        @JvmInline
        value class ShowBluetoothConnectedIcon(val value: Boolean) : StatusBar

        @JvmInline
        value class ShowSeparateUpDownNetworkSpeeds(val value: Boolean) : StatusBar

        @JvmInline
        value class StatusBarClockFormat(val value: String) : StatusBar

        @JvmInline
        value class StatusBarLeftPaddingDp(val value: Float) : StatusBar

        @JvmInline
        value class StatusBarMaxNotificationIcons(val value: Int) : StatusBar

        @JvmInline
        value class StatusBarRightPaddingDp(val value: Float) : StatusBar

        @JvmInline
        value class SupportRealTimeNetworkSpeed(val value: Boolean) : StatusBar

        @JvmInline
        value class UpdateStatusBarClockEverySecond(val value: Boolean) : StatusBar
    }

    sealed interface QS : SystemUIEvent {
        @JvmInline
        value class AddBrightnessProgressToQsBar(val value: Boolean) : QS

        @JvmInline
        value class AddVolumeProgressToQsBar(val value: Boolean) : QS

        @JvmInline
        value class AlwaysExpandQsTileChunk(val value: Boolean) : QS

        @JvmInline
        value class AlwaysShowTimeDateOnQs(val value: Boolean) : QS

        @JvmInline
        value class DisableDeviceControlUiOverride(val value: Boolean) : QS

        @JvmInline
        value class EnableExtraBrightnessOutdoorMode(val value: Boolean) : QS

        @JvmInline
        value class HideDeviceControlQsTile(val value: Boolean) : QS

        @JvmInline
        value class HideSmartViewQsTile(val value: Boolean) : QS

        @JvmInline
        value class HideQsBarMediaPlayer(val value: Boolean) : QS

        @JvmInline
        value class HideQsBarNearbyDevicesAndDeviceControl(val value: Boolean) : QS

        @JvmInline
        value class HideQsBarSecurityFooter(val value: Boolean) : QS

        @JvmInline
        value class HideQsBarDataUsage(val value: Boolean) : QS

        @JvmInline
        value class HideQsBarSmartViewAndModes(val value: Boolean) : QS

        @JvmInline
        value class HideQsLabels(val value: Boolean) : QS

        @JvmInline
        value class ModifyQSClockTextSize(val value: Boolean) : QS

        @JvmInline
        value class QSClockTextSize(val value: Float) : QS

        @JvmInline
        value class SetQsClockMonospaced(val value: Boolean) : QS

        @JvmInline
        value class ShowTraditionalChineseDateOnQS(val value: Boolean) : QS

        @JvmInline
        value class TurnOn5gQsTile(val value: Boolean) : QS
    }

    sealed interface AOD : SystemUIEvent {
        @JvmInline
        value class AODLockSupportLunar(val value: Boolean) : AOD

        @JvmInline
        value class DisableLockscreenWidgetBlur(val value: Boolean) : AOD

        @JvmInline
        value class HideAODStatusBar(val value: Boolean) : AOD
    }

    sealed interface MusicWaves : SystemUIEvent {
        @JvmInline
        value class CustomizeMusicWaves(val value: Boolean) : MusicWaves

        @JvmInline
        value class NumWaves(val value: Int) : MusicWaves

        @JvmInline
        value class CycleCount(val value: Int) : MusicWaves

        @JvmInline
        value class PhaseShift(val value: Float) : MusicWaves

        @JvmInline
        value class StepX(val value: Int) : MusicWaves
    }

    sealed interface Other : SystemUIEvent {
        @JvmInline
        value class DisableMediaPlayerMarquee(val value: Boolean) : Other

        @JvmInline
        value class DisableNotificationShadows(val value: Boolean) : Other

        @JvmInline
        value class DisableProgressBarOutline(val value: Boolean) : Other

        @JvmInline
        value class DisableScreenshotCaptureSound(val value: Boolean) : Other

        @JvmInline
        value class Enable5BarSignalStrength(val value: Boolean) : Other

        @JvmInline
        value class EnableNotificationExpansionAnimation(val value: Boolean) : Other

        @JvmInline
        value class HideCutoutInReversePortrait(val value: Boolean) : Other

        @JvmInline
        value class DisableNotificationGrouping(val value: Boolean) : Other

        @JvmInline
        value class AutoExpandNotifications(val value: Boolean) : Other

        @JvmInline
        value class HideOngoingActivityMedia(val value: Boolean) : Other

        @JvmInline
        value class HideOngoingActivityMediaPackages(val value: String) : Other

        @JvmInline
        value class CustomPowerMenu(val value: Boolean) : Other

        @JvmInline
        value class PowerMenuActions(val value: List<PowerMenuAction>) : Other

        data class TogglePowerMenuAction(val name: String, val visible: Boolean) : Other

        @JvmInline
        value class UseBreezyWeather(val value: Boolean) : Other
    }
}

fun SettingViewModel.onSystemUIEvent(event: SystemUIEvent) {
    when (event) {
        is SystemUIEvent.StatusBar -> onStatusBarEvent(event)
        is SystemUIEvent.QS -> onQSEvent(event)
        is SystemUIEvent.AOD -> onAODEvent(event)
        is SystemUIEvent.MusicWaves -> onMusicWavesEvent(event)
        is SystemUIEvent.Other -> onOtherSystemUIEvent(event)
    }
}

private fun SettingViewModel.onMusicWavesEvent(event: SystemUIEvent.MusicWaves) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.MusicWaves.CustomizeMusicWaves -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        musicWaves = preference.systemUI.musicWaves.copy(
                            customizeMusicWaves = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.MusicWaves.NumWaves -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        musicWaves = preference.systemUI.musicWaves.copy(
                            numWaves = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.MusicWaves.CycleCount -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        musicWaves = preference.systemUI.musicWaves.copy(
                            cycleCount = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.MusicWaves.PhaseShift -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        musicWaves = preference.systemUI.musicWaves.copy(
                            phaseShift = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.MusicWaves.StepX -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        musicWaves = preference.systemUI.musicWaves.copy(
                            stepX = event.value
                        )
                    )
                )
            }
        }
    }
}

private fun SettingViewModel.onStatusBarEvent(event: SystemUIEvent.StatusBar) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.StatusBar.BatteryIconHeightScale -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            batteryIconHeightScale = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.BatteryIconWidthScale -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            batteryIconWidthScale = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.CustomCarrierName -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            customCarrierName = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.DoubleTapStatusBarToSleep -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            doubleTapStatusBarToSleep = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.AddBatteryLevelText -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            addBatteryLevelText = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideBatteryLevelTextPercentageSign -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideBatteryLevelTextPercentageSign = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideBatteryLevelTextChargingIcon -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideBatteryLevelTextChargingIcon = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.PhysicalEsimAdapterWorkaround -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            physicalEsimAdapterWorkaround = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.PhysicalEsimAdapterSimSlot -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            physicalEsimAdapterSimSlot = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideBatteryIcon -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideBatteryIcon = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideBatteryPercentageSign -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideBatteryPercentageSign = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideLockscreenStatusBar -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideLockscreenStatusBar = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.HideSecureFolderStatusBarIcon -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            hideSecureFolderStatusBarIcon = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.RestoreBluetoothStatusBarIcon -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            restoreBluetoothStatusBarIcon = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.ModifyStatusBarLeftPadding -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            modifyStatusBarLeftPadding = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.ModifyStatusBarMaxNotificationIcons -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            modifyStatusBarMaxNotificationIcons = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.ModifyStatusBarRightPadding -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            modifyStatusBarRightPadding = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.SetBatteryIconHeightScale -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            setBatteryIconHeightScale = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.SetBatteryIconWidthScale -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            setBatteryIconWidthScale = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.SetCustomCarrierName -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            setCustomCarrierName = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.SetStatusBarClockFormat -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            setStatusBarClockFormat = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.ShowBluetoothConnectedIcon -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            showBluetoothConnectedIcon = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.ShowSeparateUpDownNetworkSpeeds -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            showSeparateUpDownNetworkSpeeds = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.StatusBarClockFormat -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            statusBarClockFormat = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.StatusBarLeftPaddingDp -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            statusBarLeftPaddingDp = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.StatusBarMaxNotificationIcons -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            statusBarMaxNotificationIcons = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.StatusBarRightPaddingDp -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            statusBarRightPaddingDp = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.StatusBar.SupportRealTimeNetworkSpeed -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            supportRealTimeNetworkSpeed = event.value
                        )
                    )
                )
            }


            is SystemUIEvent.StatusBar.UpdateStatusBarClockEverySecond -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        statusBar = preference.systemUI.statusBar.copy(
                            updateStatusBarClockEverySecond = event.value
                        )
                    )
                )
            }
        }
    }
}

private fun SettingViewModel.onQSEvent(event: SystemUIEvent.QS) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.QS.AddBrightnessProgressToQsBar -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            addBrightnessProgressToQsBar = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.AddVolumeProgressToQsBar -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            addVolumeProgressToQsBar = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.AlwaysExpandQsTileChunk -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            alwaysExpandQsTileChunk = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.AlwaysShowTimeDateOnQs -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            alwaysShowTimeDateOnQs = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.DisableDeviceControlUiOverride -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            disableDeviceControlUiOverride = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.EnableExtraBrightnessOutdoorMode -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            enableExtraBrightnessOutdoorMode = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideDeviceControlQsTile -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideDeviceControlQsTile = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideSmartViewQsTile -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideSmartViewQsTile = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsBarMediaPlayer -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsBarMediaPlayer = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsBarNearbyDevicesAndDeviceControl -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsBarNearbyDevicesAndDeviceControl = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsBarSecurityFooter -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsBarSecurityFooter = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsBarDataUsage -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsBarDataUsage = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsBarSmartViewAndModes -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsBarSmartViewAndModes = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.HideQsLabels -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            hideQsLabels = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.ModifyQSClockTextSize -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            modifyQSClockTextSize = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.QSClockTextSize -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            qsClockTextSize = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.SetQsClockMonospaced -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            setQsClockMonospaced = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.ShowTraditionalChineseDateOnQS -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            showTraditionalChineseDateOnQS = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.QS.TurnOn5gQsTile -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        qs = preference.systemUI.qs.copy(
                            turnOn5gQsTile = event.value
                        )
                    )
                )
            }
        }
    }
}

private fun SettingViewModel.onAODEvent(event: SystemUIEvent.AOD) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.AOD.AODLockSupportLunar -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        aod = preference.systemUI.aod.copy(
                            aodLockSupportLunar = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.AOD.DisableLockscreenWidgetBlur -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        aod = preference.systemUI.aod.copy(
                            disableLockscreenWidgetBlur = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.AOD.HideAODStatusBar -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        aod = preference.systemUI.aod.copy(
                            hideAODStatusBar = event.value
                        )
                    )
                )
            }
        }
    }
}

private fun SettingViewModel.onOtherSystemUIEvent(event: SystemUIEvent.Other) {
    updateData { preference ->
        when (event) {
            is SystemUIEvent.Other.DisableMediaPlayerMarquee -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            disableMediaPlayerMarquee = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.DisableNotificationShadows -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            disableNotificationShadows = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.DisableProgressBarOutline -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            disableProgressBarOutline = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.DisableScreenshotCaptureSound -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            disableScreenshotCaptureSound = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.Enable5BarSignalStrength -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            enable5BarSignalStrength = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.EnableNotificationExpansionAnimation -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            enableNotificationExpansionAnimation = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.HideCutoutInReversePortrait -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            hideCutoutInReversePortrait = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.DisableNotificationGrouping -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            disableNotificationGrouping = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.AutoExpandNotifications -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            autoExpandNotifications = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.HideOngoingActivityMedia -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            hideOngoingActivityMedia = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.HideOngoingActivityMediaPackages -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            hideOngoingActivityMediaPackages = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.CustomPowerMenu -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            customPowerMenu = event.value
                        )
                    )
                )
            }

            is SystemUIEvent.Other.PowerMenuActions -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            powerMenuActions = PowerMenuAction.normalize(event.value)
                        )
                    )
                )
            }

            is SystemUIEvent.Other.TogglePowerMenuAction -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            powerMenuActions = preference.systemUI.other.powerMenuActions.map {
                                if (it.name == event.name) it.copy(visible = event.visible) else it
                            }
                        )
                    )
                )
            }

            is SystemUIEvent.Other.UseBreezyWeather -> {
                preference.copy(
                    systemUI = preference.systemUI.copy(
                        other = preference.systemUI.other.copy(
                            useBreezyWeather = event.value
                        )
                    )
                )
            }
        }
    }
}
