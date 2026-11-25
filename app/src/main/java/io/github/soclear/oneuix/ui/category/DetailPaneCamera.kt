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
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.ForceStopApp
import io.github.soclear.oneuix.ui.component.SwitchItem
import java.text.Collator

@Composable
fun DetailPaneCamera(
    uiState: Preference.Camera,
    onEvent: (CameraEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val collator = Collator.getInstance()
    OneUILayout(
        title = stringResource(R.string.camera_settings),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                ForceStopApp(Package.CAMERA)
                val items = mutableListOf<Pair<String, @Composable () -> Unit>>()

                items.add(stringResource(id = R.string.disableCameraTemperatureCheck_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.camera),
                        title = stringResource(id = R.string.disableCameraTemperatureCheck_title),
                        checked = uiState.disableCameraTemperatureCheck,
                        onCheckedChange = { onEvent(CameraEvent.DisableCameraTemperatureCheck(it)) }
                    )
                })

                items.add(stringResource(id = R.string.supportAllCameraMenu_title) to {
                    SwitchItem(
                        icon = ImageVector.vectorResource(id = R.drawable.camera),
                        title = stringResource(id = R.string.supportAllCameraMenu_title),
                        summary = stringResource(id = R.string.supportAllCameraMenu_summary),
                        checked = uiState.supportAllCameraMenu,
                        onCheckedChange = { onEvent(CameraEvent.SupportAllCameraMenu(it)) }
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

sealed interface CameraEvent {
    @JvmInline
    value class DisableCameraTemperatureCheck(val value: Boolean) : CameraEvent

    @JvmInline
    value class SupportAllCameraMenu(val value: Boolean) : CameraEvent
}

fun SettingViewModel.onCameraEvent(event: CameraEvent) {
    updateData { preference ->
        when (event) {
            is CameraEvent.DisableCameraTemperatureCheck -> {
                preference.copy(
                    camera = preference.camera.copy(
                        disableCameraTemperatureCheck = event.value
                    )
                )
            }

            is CameraEvent.SupportAllCameraMenu -> {
                preference.copy(
                    camera = preference.camera.copy(
                        supportAllCameraMenu = event.value
                    )
                )
            }
        }
    }
}
