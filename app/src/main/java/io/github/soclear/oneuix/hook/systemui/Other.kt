package io.github.soclear.oneuix.hook.systemui

import android.content.Context
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.View
import android.view.ViewGroup
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XC_MethodReplacement.returnConstant
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedBridge.hookAllConstructors
import de.robv.android.xposed.XposedBridge.hookAllMethods
import de.robv.android.xposed.XposedHelpers.callMethod
import de.robv.android.xposed.XposedHelpers.callStaticMethod
import de.robv.android.xposed.XposedHelpers.findAndHookConstructor
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.getIntField
import de.robv.android.xposed.XposedHelpers.getObjectField
import de.robv.android.xposed.XposedHelpers.getStaticObjectField
import de.robv.android.xposed.XposedHelpers.setFloatField
import de.robv.android.xposed.XposedHelpers.setIntField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.Package
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

object Other {
    fun disableScreenshotCaptureSound(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val screenshotCaptureSoundClass = findClassIfExists(
                "com.android.systemui.screenshot.${
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) "sep."
                    else ""
                }ScreenshotCaptureSound", loadPackageParam.classLoader
            ) ?: return
            hookAllMethods(screenshotCaptureSoundClass, "play", returnConstant(null))
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hideCutoutInReversePortrait(loadPackageParam: LoadPackageParam) {
        try {
            val displayCutoutClass = findClass("android.view.DisplayCutout", loadPackageParam.classLoader)
            val rotation180 = 2 // Surface.ROTATION_180

            findAndHookMethod(
                "android.view.Display",
                loadPackageParam.classLoader,
                "getCutout",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val display = param.thisObject as? Display ?: return
                        if (param.result != null && display.rotation == rotation180) {
                            param.result = getStaticObjectField(displayCutoutClass, "NO_CUTOUT")
                        }
                    }
                }
            )

            findAndHookMethod(
                displayCutoutClass,
                "getRotated",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val targetRotation = param.args[3] as Int
                        if (targetRotation == rotation180) {
                            param.result = getStaticObjectField(displayCutoutClass, "NO_CUTOUT")
                        }
                    }
                }
            )

            val insetHook = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val parserInfo = getObjectField(param.thisObject, "mCutoutPathParserInfo") ?: return
                    val rotation = getIntField(parserInfo, "mRotation")
                    if (rotation == rotation180) {
                        when (param.method.name) {
                            "getSafeInsets" -> param.result = Rect()
                            "isEmpty" -> param.result = true
                            else -> param.result = 0
                        }
                    }
                }
            }

            findAndHookMethod(displayCutoutClass, "getSafeInsetTop", insetHook)
            findAndHookMethod(displayCutoutClass, "getSafeInsetBottom", insetHook)
            findAndHookMethod(displayCutoutClass, "getSafeInsetLeft", insetHook)
            findAndHookMethod(displayCutoutClass, "getSafeInsetRight", insetHook)
            findAndHookMethod(displayCutoutClass, "getSafeInsets", insetHook)
            findAndHookMethod(displayCutoutClass, "isEmpty", insetHook)
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun disableMediaPlayerMarquee(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val secMediaControlPanelClass = findClassIfExists(
                "com.android.systemui.media.SecMediaControlPanel",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                secMediaControlPanelClass,
                "setTitleAndArtistMarquee",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = false
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun disableProgressBarOutline(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val remainTrackLineRendererClass = findClassIfExists(
                "com.android.systemui.media.audiovisseekbar.renderer.track.RemainTrackLineRenderer",
                loadPackageParam.classLoader
            ) ?: return
            val audioVisSeekBarConfigClass = findClassIfExists(
                "com.android.systemui.media.audiovisseekbar.config.AudioVisSeekBarConfig",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookConstructor(
                remainTrackLineRendererClass,
                View::class.java,
                audioVisSeekBarConfigClass,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val borderPaint = getObjectField(param.thisObject, "trackBorderPaint") as? Paint
                        borderPaint?.color = Color.TRANSPARENT
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun setMusicWaves(
        loadPackageParam: LoadPackageParam,
        numWaves: Int,
        cycleCount: Int,
        phaseShift: Float,
        stepX: Int
    ) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val rendererClass = findClassIfExists(
                "com.android.systemui.media.audiovisseekbar.renderer.track.auto.MultiWaveAreaTrackRenderer",
                loadPackageParam.classLoader
            ) ?: return
            val configClass = findClassIfExists(
                "com.android.systemui.media.audiovisseekbar.config.AudioVisSeekBarConfig",
                loadPackageParam.classLoader
            ) ?: return

            findAndHookConstructor(
                rendererClass,
                View::class.java,
                configClass,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        setIntField(param.thisObject, "numWaves", numWaves)
                        setIntField(param.thisObject, "cycleCount", cycleCount)
                        setFloatField(param.thisObject, "phaseShift", phaseShift)
                        setIntField(param.thisObject, "stepX", stepX)
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun disableLockscreenWidgetBlur(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val pluginFaceWidgetManagerClass = findClassIfExists(
                "com.android.systemui.facewidget.plugin.PluginFaceWidgetManager",
                loadPackageParam.classLoader
            ) ?: return

            findAndHookMethod(pluginFaceWidgetManagerClass, "isBlurSupported", returnConstant(false))
            findAndHookMethod(pluginFaceWidgetManagerClass, "isCapturedBlurSupported", returnConstant(false))
            findAndHookMethod(pluginFaceWidgetManagerClass, "applyBlur", Float::class.javaPrimitiveType, XC_MethodReplacement.DO_NOTHING)
            findAndHookMethod(pluginFaceWidgetManagerClass, "applyBlur", Int::class.javaPrimitiveType, XC_MethodReplacement.DO_NOTHING)
            findAndHookMethod(pluginFaceWidgetManagerClass, "applyBlur", View::class.java, Int::class.javaPrimitiveType, XC_MethodReplacement.DO_NOTHING)

            findAndHookMethod(
                "com.samsung.android.feature.SemFloatingFeature",
                loadPackageParam.classLoader,
                "getBoolean",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val key = param.args[0] as String
                        if (key.contains("GRAPHICS_SUPPORT_3D_SURFACE_TRANSITION_FLAG") ||
                            key.contains("GRAPHICS_SUPPORT_CAPTURED_BLUR")
                        ) {
                            if (isCallerLockscreenRelated()) {
                                param.result = false
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    private fun isCallerLockscreenRelated(): Boolean {
        return Thread.currentThread().stackTrace.any {
            it.className.contains("facewidget") || it.className.contains("keyguard")
        }
    }

    fun enable5BarSignalStrength(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        val classLoader = loadPackageParam.classLoader
        try {
            findAndHookMethod(
                "com.samsung.android.feature.SemCarrierFeature",
                classLoader,
                "getInt",
                Int::class.javaPrimitiveType,
                String::class.java,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (param.args[1] == "CarrierFeature_SystemUI_ConfigMaxRssiLevel") {
                            param.result = 5
                        }
                    }
                }
            )

            val mobileSignalIconResourceClass = findClassIfExists(
                "com.android.systemui.statusbar.pipeline.mobile.ui.util.MobileSignalIconResource",
                classLoader
            ) ?: return
            findAndHookMethod(
                mobileSignalIconResourceClass,
                "getMobileSignalIconGroup",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[1] = 5
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    private var mKeyguardUpdateMonitor: Any? = null
    private var mObserverRegistered = false

    fun useBreezyWeather(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val classLoader = loadPackageParam.classLoader
            val keyguardUpdateMonitorClass = findClassIfExists(
                "com.android.keyguard.KeyguardUpdateMonitor",
                classLoader
            ) ?: return
            hookAllConstructors(
                keyguardUpdateMonitorClass,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        mKeyguardUpdateMonitor = param.thisObject
                        val context = getObjectField(mKeyguardUpdateMonitor, "mContext") as Context
                        registerBreezyObserver(context, classLoader)
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    private fun registerBreezyObserver(context: Context, classLoader: ClassLoader) {
        if (mObserverRegistered) return
        val breezyUri = Uri.parse("content://org.breezyweather.provider.weather/weather")
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                updateWeatherFromBreezy(context, classLoader)
            }
        }
        try {
            context.contentResolver.registerContentObserver(breezyUri, true, observer)
            mObserverRegistered = true
            updateWeatherFromBreezy(context, classLoader)
        } catch (t: Throwable) {
            XposedBridge.log("Failed to register Breezy observer: ${t.message}")
        }
    }

    private fun updateWeatherFromBreezy(context: Context, classLoader: ClassLoader) {
        val breezyUri = Uri.parse("content://org.breezyweather.provider.weather/weather")
        try {
            context.contentResolver.query(breezyUri, null, "id=-1", null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return
                var weatherIndex = cursor.getColumnIndex("weather")
                if (weatherIndex == -1 && cursor.columnCount > 18) weatherIndex = 18
                if (weatherIndex == -1) return
                val blob = cursor.getBlob(weatherIndex) ?: return
                val json = JSONObject(GZIPInputStream(ByteArrayInputStream(blob)).bufferedReader(Charsets.UTF_8).use { it.readText() })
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
                val weatherDataClass = findClassIfExists("com.android.systemui.plugins.clocks.WeatherData", classLoader) ?: return
                val weatherData = callMethod(getStaticObjectField(weatherDataClass, "Companion"), "fromBundle", bundle)
                if (mKeyguardUpdateMonitor != null && weatherData != null) {
                    callMethod(mKeyguardUpdateMonitor, "onWeatherDataChanged", weatherData)
                }
            }
        } catch (t: Throwable) {
            XposedBridge.log("Error updating Breezy weather: ${t.message}")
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
