package io.github.soclear.oneuix.hook.systemui

import android.content.Context
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.ViewGroup
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.afterAttachTry
import io.github.soclear.oneuix.hook.util.currentContext
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

object Other {
    context(xposedModule: XposedModule)
    fun disableScreenshotCaptureSound() = afterAttachTry {
        classLoader
            .loadClass(
                "com.android.systemui.screenshot.${
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) "sep."
                    else ""
                }ScreenshotCaptureSound"
            )
            .declaredMethods
            .filter { it.name == "play" }
            .forEach {
                xposedModule.hook(it).intercept { }
            }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hideCutoutInReversePortrait() {
        try {
            val rotation180 = 2 // Surface.ROTATION_180
            val displayCutoutClass = android.view.DisplayCutout::class.java
            val noCutout = runCatching {
                displayCutoutClass.getDeclaredField("NO_CUTOUT").apply { isAccessible = true }.get(null)
            }.getOrNull()

            try {
                val getCutoutMethod = android.view.Display::class.java.getDeclaredMethod("getCutout")
                xposedModule.hook(getCutoutMethod).intercept { chain ->
                    val result = chain.proceed()
                    val display = chain.thisObject as? Display
                    if (result != null && display?.rotation == rotation180) {
                        noCutout ?: result
                    } else {
                        result
                    }
                }
            } catch (t: Throwable) {
                xlog(t)
            }

            try {
                val getRotatedMethod = displayCutoutClass.getDeclaredMethod(
                    "getRotated",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                )
                xposedModule.hook(getRotatedMethod).intercept { chain ->
                    if ((chain.args[3] as? Int) == rotation180) {
                        noCutout
                    } else {
                        chain.proceed()
                    }
                }
            } catch (t: Throwable) {
                xlog(t)
            }

            listOf(
                "getSafeInsetTop",
                "getSafeInsetBottom",
                "getSafeInsetLeft",
                "getSafeInsetRight",
                "getSafeInsets",
                "isEmpty"
            ).forEach { name ->
                try {
                    val method = displayCutoutClass.getDeclaredMethod(name)
                    xposedModule.hook(method).intercept { chain ->
                        val parserInfo = runCatching {
                            chain.thisObject.reflect["mCutoutPathParserInfo"]
                        }.getOrNull() ?: return@intercept chain.proceed()
                        val rotation = runCatching {
                            parserInfo.reflect["mRotation"] as? Int
                        }.getOrNull() ?: return@intercept chain.proceed()
                        if (rotation == rotation180) {
                            when (name) {
                                "getSafeInsets" -> Rect()
                                "isEmpty" -> true
                                else -> 0
                            }
                        } else {
                            chain.proceed()
                        }
                    }
                } catch (t: Throwable) {
                    xlog(t)
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun disableMediaPlayerMarquee() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val clazz = runCatching {
                param.classLoader.loadClass("com.android.systemui.media.SecMediaControlPanel")
            }.getOrNull() ?: return
            val method = clazz.getDeclaredMethod(
                "setTitleAndArtistMarquee",
                Boolean::class.javaPrimitiveType
            )
            xposedModule.hook(method).intercept { chain ->
                val newArgs = chain.args.toTypedArray()
                newArgs[0] = false
                chain.proceed(newArgs)
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun disableProgressBarOutline() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val rendererClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.media.audiovisseekbar.renderer.track.RemainTrackLineRenderer"
                )
            }.getOrNull() ?: return
            val configClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.media.audiovisseekbar.config.AudioVisSeekBarConfig"
                )
            }.getOrNull() ?: return
            val constructor = rendererClass.getDeclaredConstructor(
                View::class.java,
                configClass
            )
            xposedModule.hook(constructor).intercept { chain ->
                val result = chain.proceed()
                try {
                    (chain.thisObject.reflect["trackBorderPaint"] as? Paint)?.color =
                        Color.TRANSPARENT
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setMusicWaves(
        numWaves: Int,
        cycleCount: Int,
        phaseShift: Float,
        stepX: Int
    ) {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val rendererClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.media.audiovisseekbar.renderer.track.auto.MultiWaveAreaTrackRenderer"
                )
            }.getOrNull() ?: return
            val configClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.media.audiovisseekbar.config.AudioVisSeekBarConfig"
                )
            }.getOrNull() ?: return
            val constructor = rendererClass.getDeclaredConstructor(
                View::class.java,
                configClass
            )
            xposedModule.hook(constructor).intercept { chain ->
                val result = chain.proceed()
                try {
                    chain.thisObject.reflect["numWaves"] = numWaves
                    chain.thisObject.reflect["cycleCount"] = cycleCount
                    chain.thisObject.reflect["phaseShift"] = phaseShift
                    chain.thisObject.reflect["stepX"] = stepX
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun disableLockscreenWidgetBlur() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val clazz = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.facewidget.plugin.PluginFaceWidgetManager"
                )
            }.getOrNull() ?: return

            runCatching {
                val method = clazz.getDeclaredMethod("isBlurSupported")
                xposedModule.hook(method).intercept { false }
            }
            runCatching {
                val method = clazz.getDeclaredMethod("isCapturedBlurSupported")
                xposedModule.hook(method).intercept { false }
            }
            runCatching {
                val method = clazz.getDeclaredMethod(
                    "applyBlur",
                    Float::class.javaPrimitiveType
                )
                xposedModule.hook(method).intercept { null }
            }
            runCatching {
                val method = clazz.getDeclaredMethod(
                    "applyBlur",
                    Int::class.javaPrimitiveType
                )
                xposedModule.hook(method).intercept { null }
            }
            runCatching {
                val method = clazz.getDeclaredMethod(
                    "applyBlur",
                    View::class.java,
                    Int::class.javaPrimitiveType
                )
                xposedModule.hook(method).intercept { null }
            }
        } catch (t: Throwable) {
            xlog(t)
        }

        try {
            val floatingFeatureClass = param.classLoader.loadClass(
                "com.samsung.android.feature.SemFloatingFeature"
            )
            val method = floatingFeatureClass.getDeclaredMethod(
                "getBoolean",
                String::class.java
            )
            xposedModule.hook(method).intercept { chain ->
                val key = chain.args[0] as? String ?: return@intercept chain.proceed()
                if ((key.contains("GRAPHICS_SUPPORT_3D_SURFACE_TRANSITION_FLAG") ||
                            key.contains("GRAPHICS_SUPPORT_CAPTURED_BLUR")) &&
                    isCallerLockscreenRelated()
                ) {
                    false
                } else {
                    chain.proceed()
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    private fun isCallerLockscreenRelated(): Boolean {
        return Thread.currentThread().stackTrace.any {
            it.className.contains("facewidget") || it.className.contains("keyguard")
        }
    }

    private val widgetContainers =
        java.util.Collections.synchronizedMap(java.util.WeakHashMap<View, Boolean>())

    private val loggedWidgetComponents =
        java.util.Collections.synchronizedSet(java.util.HashSet<String>())

    private var widgetDecoratorHooked = false

    private fun clearWidgetBackgrounds(root: View) {
        try {
            root.background = null
            (root as? ViewGroup)?.let { group ->
                for (i in 0 until group.childCount) {
                    group.getChildAt(i)?.let { clearWidgetBackgrounds(it) }
                }
            }
        } catch (_: Throwable) { }
    }

    private fun isInWidgetContainer(view: View?): Boolean {
        var v: View? = view
        var depth = 0
        while (v != null && depth < 16) {
            if (widgetContainers.containsKey(v)) return true
            v = v.parent as? View
            depth++
        }
        return false
    }

    // The plugin draws card backgrounds behind lockscreen/AOD widgets. Track
    // its container and drop every background set inside it (present and
    // future) so widgets float with no card behind them.
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun removeWidgetBackgrounds() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val wrapperClass = param.classLoader.loadClass(
                "com.android.systemui.facewidget.plugin.FaceWidgetContainerWrapper"
            )
            wrapperClass.declaredMethods
                .filter { it.name == "initPlugin" && it.parameterCount == 3 }
                .forEach { method ->
                    xposedModule.hook(method).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            (chain.args.getOrNull(1) as? View)?.let { container ->
                                widgetContainers[container] = true
                                clearWidgetBackgrounds(container)
                            }
                            hookWidgetBackgroundDecorator(chain.args.getOrNull(0))
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                        result
                    }
                }
            for (m in android.view.View::class.java.declaredMethods) {
                val p = m.parameterTypes
                if (((m.name == "setBackgroundDrawable" || m.name == "setBackground") &&
                            p.size == 1 && p[0] == Drawable::class.java) ||
                    ((m.name == "setBackgroundColor" || m.name == "setBackgroundResource") &&
                            p.size == 1 && p[0] == Int::class.javaPrimitiveType)
                ) {
                    xposedModule.hook(m).intercept { chain ->
                        if (isInWidgetContainer(chain.thisObject as? View)) null else chain.proceed()
                    }
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    // Precise path: the facewidget plugin decorates backgrounds per widget via
    // ComplicationWidgetBackgroundDecorator (plugin classloader). Skip decoration
    // and log each widget's component name once for future allowlisting.
    context(xposedModule: XposedModule)
    private fun hookWidgetBackgroundDecorator(pluginImpl: Any?) {
        if (widgetDecoratorHooked) return
        try {
            val pluginLoader = pluginImpl?.javaClass?.classLoader ?: return
            val decorClass = runCatching {
                pluginLoader.loadClass(
                    "com.samsung.android.app.facewidget.complication.ComplicationWidgetBackgroundDecorator"
                )
            }.getOrNull() ?: return
            widgetDecoratorHooked = true
            decorClass.declaredMethods
                .filter {
                    (it.name == "applyBackground" && it.parameterCount == 3) ||
                        (it.name == "updateBackground" && it.parameterCount == 2)
                }
                .forEach { method ->
                    xposedModule.hook(method).intercept { chain ->
                        try {
                            val info = chain.args.getOrNull(1) ?: chain.args.getOrNull(2)
                            val component = info?.reflect?.call("getComponentName") as? String
                                ?: info?.reflect?.call("getId") as? String
                                ?: "unknown"
                            if (loggedWidgetComponents.add(component)) {
                                xlog("facewidget background skipped for $component")
                            }
                        } catch (_: Throwable) { }
                        // applyBackground returns the (un)decorated view; updateBackground is Unit.
                        if (method.name == "applyBackground") chain.args[0] else null
                    }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun enable5BarSignalStrength() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val carrierClass = param.classLoader.loadClass(
                "com.samsung.android.feature.SemCarrierFeature"
            )
            val method = carrierClass.getDeclaredMethod(
                "getInt",
                Int::class.javaPrimitiveType,
                String::class.java,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType
            )
            xposedModule.hook(method).intercept { chain ->
                if (chain.args.getOrNull(1) == "CarrierFeature_SystemUI_ConfigMaxRssiLevel") {
                    5
                } else {
                    chain.proceed()
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }

        try {
            val resourceClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.statusbar.pipeline.mobile.ui.util.MobileSignalIconResource"
                )
            }.getOrNull() ?: return
            val method = resourceClass.getDeclaredMethod(
                "getMobileSignalIconGroup",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType
            )
            xposedModule.hook(method).intercept { chain ->
                val newArgs = chain.args.toTypedArray()
                newArgs[1] = 5
                chain.proceed(newArgs)
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    private var mKeyguardUpdateMonitor: Any? = null
    private var mObserverRegistered = false

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun useBreezyWeather() = afterAttach {
        if (param.packageName != Package.SYSTEMUI) return@afterAttach
        try {
            val clazz = runCatching {
                param.classLoader.loadClass("com.android.keyguard.KeyguardUpdateMonitor")
            }.getOrNull() ?: return@afterAttach
            clazz.declaredConstructors.forEach { constructor ->
                xposedModule.hook(constructor).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        mKeyguardUpdateMonitor = chain.thisObject
                        val context = runCatching {
                            chain.thisObject.reflect["mContext"] as? Context
                        }.getOrNull() ?: currentContext()
                        registerBreezyObserver(context)
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun registerBreezyObserver(context: Context) {
        if (mObserverRegistered) return
        val breezyUri = Uri.parse("content://org.breezyweather.provider.weather/weather")
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                updateWeatherFromBreezy(context)
            }
        }
        try {
            context.contentResolver.registerContentObserver(breezyUri, true, observer)
            mObserverRegistered = true
            updateWeatherFromBreezy(context)
        } catch (t: Throwable) {
            xlog("Failed to register Breezy observer: ${t.message}")
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun updateWeatherFromBreezy(context: Context) {
        val breezyUri = Uri.parse("content://org.breezyweather.provider.weather/weather")
        try {
            context.contentResolver.query(breezyUri, null, "id=-1", null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return
                var weatherIndex = cursor.getColumnIndex("weather")
                if (weatherIndex == -1 && cursor.columnCount > 18) weatherIndex = 18
                if (weatherIndex == -1) return
                val blob = cursor.getBlob(weatherIndex) ?: return
                val json = JSONObject(
                    GZIPInputStream(ByteArrayInputStream(blob)).bufferedReader(Charsets.UTF_8).use { it.readText() }
                )
                val current = json.optJSONObject("current") ?: return
                val weatherCode = current.optString("weatherCode", "clear")
                val description = current.optString("weatherText", "")
                val tempObj = current.optJSONObject("temperature")
                var tempValue = 0
                var useCelsius = true
                if (tempObj != null) {
                    val valObj = tempObj.optJSONObject("temperature")
                    if (valObj != null) {
                        tempValue = valObj.optDouble("value", 0.0).roundToInt()
                        useCelsius = valObj.optString("unit", "c").equals("c", ignoreCase = true)
                    }
                }
                val bundle = Bundle().apply {
                    putString("description", description)
                    putInt("state", mapWeatherCodeToId(weatherCode))
                    putString("temperature", tempValue.toString())
                    putBoolean("use_celsius", useCelsius)
                }
                val weatherDataClass = runCatching {
                    param.classLoader.loadClass("com.android.systemui.plugins.clocks.WeatherData")
                }.getOrNull() ?: return
                val companion = runCatching {
                    weatherDataClass.reflect["Companion"]
                }.getOrNull() ?: return
                val weatherData = runCatching {
                    companion.reflect.call("fromBundle", bundle)
                }.getOrNull()
                if (mKeyguardUpdateMonitor != null && weatherData != null) {
                    runCatching {
                        mKeyguardUpdateMonitor?.reflect?.call("onWeatherDataChanged", weatherData)
                    }
                }
            }
        } catch (t: Throwable) {
            xlog("Error updating Breezy weather: ${t.message}")
        }
    }

    private fun mapWeatherCodeToId(code: String): Int = when (code.lowercase()) {
        "clear" -> 1
        "partly_cloudy" -> 5
        "cloudy" -> 9
        "rain" -> 13
        "snow" -> 25
        "wind" -> 30
        "fog", "haze" -> 10
        "sleet", "hail" -> 27
        "thunder", "thunderstorm" -> 18
        else -> 1
    }
}
