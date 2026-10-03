package io.github.soclear.oneuix.ui.category

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.SwitchItem

@Composable
fun DetailPaneBluetooth(
    uiState: Preference.Bluetooth,
    onEvent: (BluetoothEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(R.string.bluetooth),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.bluetooth),
                    title = stringResource(id = R.string.dismissBatteryNotificationOnDisconnect_title),
                    summary = stringResource(id = R.string.dismissBatteryNotificationOnDisconnect_summary),
                    checked = uiState.dismissBatteryNotificationOnDisconnect,
                    onCheckedChange = { onEvent(BluetoothEvent.DismissBatteryNotificationOnDisconnect(it)) }
                )
            }
        }
    }
}

sealed interface BluetoothEvent {
    @JvmInline
    value class DismissBatteryNotificationOnDisconnect(val value: Boolean) : BluetoothEvent
}

fun SettingViewModel.onBluetoothEvent(event: BluetoothEvent) {
    updateData { preference ->
        when (event) {
            is BluetoothEvent.DismissBatteryNotificationOnDisconnect -> {
                preference.copy(
                    bluetooth = preference.bluetooth.copy(
                        dismissBatteryNotificationOnDisconnect = event.value
                    )
                )
            }
        }
    }
}
