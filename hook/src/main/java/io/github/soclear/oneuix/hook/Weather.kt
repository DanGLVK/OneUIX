package io.github.soclear.oneuix.hook

import android.os.Build
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.common.WeatherWidgetText
import io.github.soclear.oneuix.hook.util.xlog
import kotlin.math.roundToInt

object Weather {
    /**
     * Scales every text element of the Glance Big Clock / weather widget.
     *
     * The widget resolves each string size through two final Kotlin methods that
     * only branch on `this`:
     *  - `ClockSize.TimeText` / `ClockSize.DateText` return sp for the clock;
     *  - `WeatherTextType.min` returns the sp floor for temperature, description,
     *    high/low, refresh time and the rest; `textSize()` and the auto-shrink
     *    helper `getMinTextSize()` are computed from it, so they follow along.
     *
     * The receiver's class name is the element key, so no id table is needed.
     */
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setWidgetTextScale(scales: Map<String, Int>) {
        if (param.packageName != Package.WEATHER) return
        if (!WeatherWidgetText.hasCustomScale(scales)) return
        try {
            val classLoader = param.classLoader

            fun keyOf(receiver: Any?, prefix: String): String {
                val name = receiver?.javaClass?.simpleName?.lowercase() ?: return ""
                return prefix + name
            }

            // Clock time and date: int sp, branched on Large/Medium/WideSmall.
            runCatching {
                val clockSizeClass =
                    classLoader.loadClass("com.sec.android.daemonapp.widget.glance.module.ClockSize")
                listOf(
                    "TimeText" to WeatherWidgetText.CLOCK_TIME_PREFIX,
                    "DateText" to WeatherWidgetText.CLOCK_DATE_PREFIX
                ).forEach { (methodName, prefix) ->
                    clockSizeClass.declaredMethods
                        .filter { it.name == methodName && it.parameterCount == 2 }
                        .forEach { method ->
                            xposedModule.hook(method).intercept { chain ->
                                val key = keyOf(chain.thisObject, prefix)
                                val scale = WeatherWidgetText.scaleOf(key, scales)
                                val result = chain.proceed()
                                if (scale == 1f || result !is Int) {
                                    result
                                } else {
                                    (result * scale).roundToInt().coerceAtLeast(1)
                                }
                            }
                        }
                }
            }.onFailure { xlog(it) }

            // Everything else: sp floor per WeatherTextType element.
            runCatching {
                val textTypeClass = classLoader.loadClass(
                    "com.sec.android.daemonapp.widget.glance.component.WeatherTextType"
                )
                textTypeClass.declaredMethods
                    .filter {
                        it.parameterCount == 2 &&
                            it.returnType == Float::class.javaPrimitiveType &&
                            (it.name.startsWith("min") || it.name.startsWith("max"))
                    }
                    .forEach { method ->
                        xposedModule.hook(method).intercept { chain ->
                            val key = chain.thisObject?.javaClass?.simpleName ?: ""
                            val scale = WeatherWidgetText.scaleOf(key, scales)
                            val result = chain.proceed()
                            if (scale == 1f || result !is Float) {
                                result
                            } else {
                                (result * scale).coerceAtLeast(1f)
                            }
                        }
                    }
            }.onFailure { xlog(it) }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setProviderCN() {
        if (param.packageName != Package.WEATHER) return
        try {
            if (param.applicationInfo.targetSdkVersion >= Build.VERSION_CODES.BAKLAVA) {
                setProvider("CN")
                return
            }
            xposedModule.hook(
                param.classLoader.loadClass("com.samsung.android.weather.domain.entity.forecast.ForecastProvider")
                    .getDeclaredMethod("dispatchByCountryCode", String::class.java)
            ).intercept { chain ->
                val newArgs = chain.args.toTypedArray()
                newArgs[0] = "CN"
                chain.proceed(newArgs)
            }
        } catch (t: Throwable) {
            xlog(t)
        }
        /*
        findAndHookMethod(
            "com.samsung.android.weather.data.model.forecast.ForecastProviderManagerImpl",
            loadPackageParam.classLoader,
            "getDeviceCpType",
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.result = callMethod(param.thisObject, "getInfo", "HUA")
                }
            }
        )
         */
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setProvider(countryCode: String) {
        if (param.packageName != Package.WEATHER) return

        val weatherRegionClass =
            param.classLoader.loadClass("com.samsung.android.weather.domain.WeatherRegion")

        val hooker = XposedInterface.Hooker { chain ->
            val newArgs = chain.args.toTypedArray()
            newArgs[0] = countryCode
            chain.proceed(newArgs)
        }

        listOf(
            weatherRegionClass.getDeclaredMethod("getActiveCp", String::class.java, Int::class.javaPrimitiveType),
            weatherRegionClass.getDeclaredMethod("isChina", String::class.java),
            weatherRegionClass.getDeclaredMethod("isGlobal", String::class.java, Int::class.javaPrimitiveType),
            weatherRegionClass.getDeclaredMethod("isJapan", String::class.java),
            weatherRegionClass.getDeclaredMethod("isKorea", String::class.java)
        ).forEach { method ->
            xposedModule.hook(method).intercept(hooker)
        }
    }
}
