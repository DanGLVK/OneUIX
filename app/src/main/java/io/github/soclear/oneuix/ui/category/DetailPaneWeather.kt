package io.github.soclear.oneuix.ui.category

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.common.WeatherWidgetText
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.component.OneUILayout
import io.github.soclear.oneuix.ui.component.ForceStopApp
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
                ForceStopApp(Package.WEATHER)
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.partly_cloudy_day),
                    title = stringResource(id = R.string.setWeatherProviderCN_title),
                    checked = uiState.setWeatherProviderCN,
                    onCheckedChange = { onEvent(WeatherEvent.SetWeatherProviderCN(it)) }
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 16.dp),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                SwitchItem(
                    icon = ImageVector.vectorResource(id = R.drawable.format_size),
                    title = stringResource(id = R.string.weatherWidgetTextSize_title),
                    checked = uiState.weatherWidgetTextScale.isNotEmpty(),
                    onCheckedChange = { onEvent(WeatherEvent.SetWeatherWidgetTextSizeVisible(it)) }
                )
                AnimatedVisibility(visible = uiState.weatherWidgetTextScale.isNotEmpty()) {
                    Column {
                        Text(
                            text = stringResource(id = R.string.weatherWidgetTextSize_summary),
                            modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        WeatherWidgetText.allKeys.forEach { key ->
                            WidgetTextSizeSlider(
                                key = key,
                                percent = uiState.weatherWidgetTextScale[key]
                                    ?: WeatherWidgetText.DEFAULT_SCALE,
                                onPercentChange = {
                                    onEvent(WeatherEvent.SetWeatherWidgetTextScale(key, it))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTextSizeSlider(key: String, percent: Int, onPercentChange: (Int) -> Unit) {
    var sliderValue by remember(key, percent) {
        mutableFloatStateOf(percent.toFloat())
    }
    Column {
        Text(
            text = weatherWidgetTextLabel(key) + ": ${sliderValue.roundToInt()}%",
            modifier = Modifier.padding(start = 72.dp, top = 8.dp, end = 24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            modifier = Modifier.padding(start = 72.dp, end = 24.dp, bottom = 8.dp),
            valueRange = WeatherWidgetText.MIN_SCALE.toFloat()..WeatherWidgetText.MAX_SCALE.toFloat(),
            onValueChangeFinished = { onPercentChange(sliderValue.roundToInt()) }
        )
    }
}

@Composable
private fun weatherWidgetTextLabel(key: String): String = when (key) {
    WeatherWidgetText.CLOCK_TIME_PREFIX + "large" -> stringResource(id = R.string.weatherText_clockTimeLarge)
    WeatherWidgetText.CLOCK_TIME_PREFIX + "medium" -> stringResource(id = R.string.weatherText_clockTimeMedium)
    WeatherWidgetText.CLOCK_TIME_PREFIX + "widesmall" -> stringResource(id = R.string.weatherText_clockTimeWideSmall)
    WeatherWidgetText.CLOCK_DATE_PREFIX + "large" -> stringResource(id = R.string.weatherText_clockDateLarge)
    WeatherWidgetText.CLOCK_DATE_PREFIX + "medium" -> stringResource(id = R.string.weatherText_clockDateMedium)
    WeatherWidgetText.CLOCK_DATE_PREFIX + "widesmall" -> stringResource(id = R.string.weatherText_clockDateWideSmall)
    "Large_Clock_Temp" -> stringResource(id = R.string.weatherText_largeClockTemp)
    "Large_Forecast_Desc_Text" -> stringResource(id = R.string.weatherText_largeForecastDesc)
    "Large_Forecast_Desc_Text_Easy" -> stringResource(id = R.string.weatherText_largeForecastDescEasy)
    "Large_Forecast_Desc_Text_Temp" -> stringResource(id = R.string.weatherText_largeForecastDescTemp)
    "Large_Forecast_Desc_Text_Temp_Easy" -> stringResource(id = R.string.weatherText_largeForecastDescTempEasy)
    "Medium_Clock_Temp" -> stringResource(id = R.string.weatherText_mediumClockTemp)
    "Medium_Desc_Text" -> stringResource(id = R.string.weatherText_mediumDesc)
    "Medium_Desc_Text_Temp" -> stringResource(id = R.string.weatherText_mediumDescTemp)
    "Medium_HL_Text" -> stringResource(id = R.string.weatherText_mediumHighLow)
    "Midium_Forecast_Temp" -> stringResource(id = R.string.weatherText_mediumForecastTemp)
    "Proactive_Temp" -> stringResource(id = R.string.weatherText_proactiveTemp)
    "Proactive_Time_Text" -> stringResource(id = R.string.weatherText_proactiveTime)
    "Small_Text" -> stringResource(id = R.string.weatherText_smallText)
    "Small_Text_Temp" -> stringResource(id = R.string.weatherText_smallTextTemp)
    "WideSmall_Desc_Text" -> stringResource(id = R.string.weatherText_wideSmallDesc)
    else -> key
}

sealed interface WeatherEvent {
    @JvmInline
    value class SetWeatherProviderCN(val value: Boolean) : WeatherEvent

    @JvmInline
    value class SetWeatherWidgetTextSizeVisible(val value: Boolean) : WeatherEvent

    data class SetWeatherWidgetTextScale(val key: String, val value: Int) : WeatherEvent
}

fun SettingViewModel.onWeatherEvent(event: WeatherEvent) {
    updateData { preference ->
        when (event) {
            is WeatherEvent.SetWeatherProviderCN -> preference.copy(
                other = preference.other.copy(
                    setWeatherProviderCN = event.value
                )
            )

            is WeatherEvent.SetWeatherWidgetTextSizeVisible -> preference.copy(
                other = preference.other.copy(
                    weatherWidgetTextScale = if (event.value) {
                        WeatherWidgetText.allKeys.associateWith {
                            preference.other.weatherWidgetTextScale[it] ?: WeatherWidgetText.DEFAULT_SCALE
                        }
                    } else {
                        emptyMap()
                    }
                )
            )

            is WeatherEvent.SetWeatherWidgetTextScale -> preference.copy(
                other = preference.other.copy(
                    weatherWidgetTextScale = preference.other.weatherWidgetTextScale +
                            (event.key to event.value)
                )
            )
        }
    }
}
