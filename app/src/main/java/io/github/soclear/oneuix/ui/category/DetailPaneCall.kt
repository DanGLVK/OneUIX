package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.ForceStopApp
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SwitchItem
import java.text.Collator

@Composable
fun DetailPaneCall(
    uiState: Preference.Call,
    onEvent: (CallEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val collator = Collator.getInstance()
    OneUILayout(
        title = stringResource(R.string.call_settings),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ForceStopApp(Package.DIALER, Package.INCALLUI, Package.TELEPHONYUI, Package.MDEC_SERVICE)
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.isOpStyleCHN_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.call_log),
                        title = stringResource(id = R.string.isOpStyleCHN_title),
                        checked = uiState.isOpStyleCHN,
                        onCheckedChange = { onEvent(CallEvent.IsOpStyleCHN(it)) }
                    )
                })

                items.add(stringResource(id = R.string.preferRecordingButton_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.call_recording),
                        title = stringResource(id = R.string.preferRecordingButton_title),
                        checked = uiState.preferRecordingButton,
                        onCheckedChange = { onEvent(CallEvent.PreferRecordingButton(it)) }
                    )
                })

                items.add(stringResource(id = R.string.showGeocodedLocationInRecentCall_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.person_pin_circle),
                        title = stringResource(id = R.string.showGeocodedLocationInRecentCall_title),
                        checked = uiState.showGeocodedLocationInRecentCall,
                        onCheckedChange = { onEvent(CallEvent.ShowGeocodedLocationInRecentCall(it)) }
                    )
                })

                items.add(stringResource(id = R.string.supportCallAndTextOnOtherDevices_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.phone_forwarded),
                        title = stringResource(id = R.string.supportCallAndTextOnOtherDevices_title),
                        summary = stringResource(id = R.string.supportCallAndTextOnOtherDevices_summary),
                        checked = uiState.supportCallAndTextOnOtherDevices,
                        onCheckedChange = { onEvent(CallEvent.SupportCallAndTextOnOtherDevices(it)) }
                    )
                })

                items.add(stringResource(id = R.string.supportVoiceCallRecording_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.call_recording),
                        title = stringResource(id = R.string.supportVoiceCallRecording_title),
                        summary = stringResource(id = R.string.supportVoiceCallRecording_summary),
                        checked = uiState.supportVoiceCallRecording,
                        onCheckedChange = { onEvent(CallEvent.SupportVoiceCallRecording(it)) }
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

    }
}


sealed interface CallEvent {
    @JvmInline
    value class IsOpStyleCHN(val value: Boolean) : CallEvent

    @JvmInline
    value class PreferRecordingButton(val value: Boolean) : CallEvent

    @JvmInline
    value class ShowGeocodedLocationInRecentCall(val value: Boolean) : CallEvent

    @JvmInline
    value class SupportCallAndTextOnOtherDevices(val value: Boolean) : CallEvent

    @JvmInline
    value class SupportVoiceCallRecording(val value: Boolean) : CallEvent
}

fun SettingViewModel.onCallEvent(event: CallEvent) {
    updateData {
        when (event) {
            is CallEvent.IsOpStyleCHN -> {
                it.copy(call = it.call.copy(isOpStyleCHN = event.value))
            }

            is CallEvent.PreferRecordingButton -> {
                it.copy(call = it.call.copy(preferRecordingButton = event.value))
            }

            is CallEvent.ShowGeocodedLocationInRecentCall -> {
                it.copy(call = it.call.copy(showGeocodedLocationInRecentCall = event.value))
            }

            is CallEvent.SupportCallAndTextOnOtherDevices -> {
                it.copy(call = it.call.copy(supportCallAndTextOnOtherDevices = event.value))
            }

            is CallEvent.SupportVoiceCallRecording -> {
                it.copy(call = it.call.copy(supportVoiceCallRecording = event.value))
            }
        }
    }
}
