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
fun DetailPaneWeather(
    uiState: Preference.Other,
    onEvent: (WeatherEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    OneUILayout(
        title = stringResource(id = R.string.weather),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.partly_cloudy_day),
                    title = stringResource(id = R.string.setWeatherProviderCN_title),
                    checked = uiState.setWeatherProviderCN,
                    onCheckedChange = { onEvent(WeatherEvent.SetWeatherProviderCN(it)) }
                )
            }
        }
    }
}

sealed interface WeatherEvent {
    @JvmInline
    value class SetWeatherProviderCN(val value: Boolean) : WeatherEvent
}

fun SettingViewModel.onWeatherEvent(event: WeatherEvent) {
    updateData { preference ->
        when (event) {
            is WeatherEvent.SetWeatherProviderCN -> preference.copy(
                other = preference.other.copy(
                    setWeatherProviderCN = event.value
                )
            )
        }
    }
}
