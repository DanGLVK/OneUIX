package io.github.soclear.oneuix.common

/**
 * Text elements of the Samsung Glance Big Clock / weather widget
 * (com.sec.android.daemonapp), and the keys used to scale them.
 *
 * The widget sizes every string through two Kotlin sealed hierarchies:
 *  - `glance.module.ClockSize` returns the clock time / date size in sp
 *    (`TimeText`, `DateText`), branched on the receiver (Large/Medium/WideSmall);
 *  - `glance.component.WeatherTextType` returns the minimum size in sp for all
 *    remaining strings (temperature, description, high/low, refresh time, ...)
 *    branched on the receiver; `textSize` and the auto-shrink helper derive
 *    from it, so scaling it scales those strings too.
 *
 * The weather keys are the nested class simple names verbatim, so the hook can
 * build the key from the receiver with no lookup table to keep in sync.
 */
object WeatherWidgetText {
    const val CLOCK_TIME_PREFIX = "clock_time_"
    const val CLOCK_DATE_PREFIX = "clock_date_"

    val clockSizes = listOf("large", "medium", "widesmall")

    val clockKeys: List<String> =
        clockSizes.flatMap { listOf(CLOCK_TIME_PREFIX + it, CLOCK_DATE_PREFIX + it) }

    val weatherTextTypes = listOf(
        "Large_Clock_Temp",
        "Large_Forecast_Desc_Text",
        "Large_Forecast_Desc_Text_Easy",
        "Large_Forecast_Desc_Text_Temp",
        "Large_Forecast_Desc_Text_Temp_Easy",
        "Medium_Clock_Temp",
        "Medium_Desc_Text",
        "Medium_Desc_Text_Temp",
        "Medium_HL_Text",
        "Midium_Forecast_Temp",
        "Proactive_Temp",
        "Proactive_Time_Text",
        "Small_Text",
        "Small_Text_Temp",
        "WideSmall_Desc_Text"
    )

    val allKeys: List<String> = clockKeys + weatherTextTypes

    /** Stock size is 100; anything else is a percentage of it. */
    const val DEFAULT_SCALE = 100
    const val MIN_SCALE = 40
    const val MAX_SCALE = 250

    fun scaleOf(key: String, scales: Map<String, Int>): Float {
        val percent = (scales[key] ?: DEFAULT_SCALE).coerceIn(MIN_SCALE, MAX_SCALE)
        return percent / 100f
    }

    fun hasCustomScale(scales: Map<String, Int>): Boolean =
        allKeys.any { (scales[it] ?: DEFAULT_SCALE) != DEFAULT_SCALE }
}