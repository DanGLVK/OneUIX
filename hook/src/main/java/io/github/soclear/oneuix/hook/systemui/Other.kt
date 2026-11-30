package io.github.soclear.oneuix.hook.systemui

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.View
import android.view.ViewGroup
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.ONE_UI_VERSION
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.Breezy
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.afterAttachTry
import io.github.soclear.oneuix.hook.util.currentContext
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import java.lang.ref.WeakReference
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.atomic.AtomicBoolean

@SuppressLint("PrivateApi")
object Other {
    context(xposedModule: XposedModule)
    fun hideLockscreenEmergencyButton() = afterAttachTry {
        val controller = classLoader.loadClass("com.android.keyguard.EmergencyButtonController")
        val viewField = controller.reflect.findField("mView")
        xposedModule.hook(controller.getDeclaredMethod("updateEmergencyCallButton")).intercept { chain ->
            (viewField.get(chain.thisObject) as? View)?.visibility = View.GONE
            null
        }
    }

    context(xposedModule: XposedModule)
    fun allowLowBatteryFlashlight() = afterAttachTry {
        val tile = classLoader.loadClass("com.android.systemui.qs.tiles.FlashlightTile")
        val composeReceiver = runCatching {
            classLoader.loadClass(
                $$"com.android.systemui.samsung.quicksetting.data.repository.SecFlashlightRepositoryImpl$lowBattery$1$broadcastReceiver$1"
            )
        }.getOrNull()
        listOfNotNull(tile.getDeclaredField("mReceiver").type, composeReceiver).forEach { receiver ->
            val method = receiver.getDeclaredMethod("onReceive", Context::class.java, Intent::class.java)
            xposedModule.hook(method).intercept { chain ->
                val intent = chain.args[1] as Intent
                if (intent.action == Intent.ACTION_BATTERY_CHANGED &&
                    intent.getIntExtra("level", 0) in 1..5
                ) {
                    // Only this flashlight receiver sees 6%; other battery consumers stay untouched.
                    val args = chain.args.toTypedArray()
                    args[1] = Intent(intent).putExtra("level", 6)
                    chain.proceed(args)
                } else {
                    chain.proceed()
                }
            }
        }
    }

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
            val parserInfoField = runCatching {
                displayCutoutClass.getDeclaredField("mCutoutPathParserInfo")
                    .apply { isAccessible = true }
            }.getOrNull()
            val parserInfoClass = runCatching {
                Class.forName(
                    "android.view.DisplayCutout\$CutoutPathParserInfo",
                    false,
                    displayCutoutClass.classLoader
                )
            }.getOrNull()
            val rotationField = parserInfoClass?.let { clazz ->
                runCatching {
                    clazz.getDeclaredField("mRotation").apply { isAccessible = true }
                }.getOrNull()
            }
            val safeInsetsField = runCatching {
                displayCutoutClass.getDeclaredField("mSafeInsets").apply { isAccessible = true }
            }.getOrNull()
            val boundsField = runCatching {
                displayCutoutClass.getDeclaredField("mBounds").apply { isAccessible = true }
            }.getOrNull()
            val rectsField = runCatching {
                Class.forName(
                    "android.view.DisplayCutout\$Bounds",
                    false,
                    displayCutoutClass.classLoader
                ).getDeclaredField("mRects").apply { isAccessible = true }
            }.getOrNull()
            val neutralizeLogged = AtomicBoolean(false)

            fun isReversePortrait(cutout: Any?): Boolean {
                val parserInfo = runCatching { parserInfoField?.get(cutout) }.getOrNull()
                    ?: return false
                return runCatching { rotationField?.getInt(parserInfo) }.getOrNull() == rotation180
            }

            // mSafeInsets and mBounds are final references, but their Rect contents are
            // mutable. Emptying them once per instance covers every accessor (safe
            // insets, bounding rects, getBoundingRects, isEmpty, isBoundsEmpty, ...)
            // without a reflection round-trip on each getter call.
            fun emptyCutout(cutout: Any?) {
                if (!isReversePortrait(cutout)) return
                try {
                    (safeInsetsField?.get(cutout) as? Rect)?.setEmpty()
                    val rects = boundsField?.get(cutout)?.let { rectsField?.get(it) } as? Array<*>
                    rects?.forEach { (it as? Rect)?.setEmpty() }
                    if (neutralizeLogged.compareAndSet(false, true)) {
                        xlog("hideCutout: cutout neutralized in reverse portrait")
                    }
                } catch (t: Throwable) {
                    xlog(t)
                }
            }

            // Every construction path (parcel read, constructDisplayCutout, Builder,
            // getRotated, the public ctors) ends up in a constructor of this class, so
            // hook all of them and normalize the instance afterwards.
            var ctorCount = 0
            val ctorHooked = runCatching {
                displayCutoutClass.declaredConstructors.forEach { ctor ->
                    xposedModule.hook(ctor).intercept { chain ->
                        val result = chain.proceed()
                        emptyCutout(chain.thisObject)
                        result
                    }
                    ctorCount++
                }
                true
            }.getOrElse { t ->
                xlog("hideCutout: ctor hook unavailable, using accessors: $t")
                false
            }

            if (ctorHooked) {
                xlog("hideCutout: $ctorCount DisplayCutout constructors hooked")

                // getSafeInsetTop() gates the garden's getHasCutoutForIndicator() and
                // getBoundingRectTop() sizes the center container, so keep those two as
                // a guaranteed path in case a constructor call site is inlined past the
                // hook.
                listOf("getSafeInsetTop", "getBoundingRectTop").forEach { name ->
                    runCatching {
                        xposedModule.hook(displayCutoutClass.getDeclaredMethod(name)).intercept { chain ->
                            if (!isReversePortrait(chain.thisObject)) {
                                chain.proceed()
                            } else if (name == "getSafeInsetTop") {
                                0
                            } else {
                                Rect()
                            }
                        }
                    }.onFailure { xlog(it) }
                }
            } else {
                // Full accessor fallback for builds whose constructors cannot be hooked.
                val overrides = mapOf<String, Any>(
                    "getSafeInsetTop" to 0,
                    "getSafeInsetBottom" to 0,
                    "getSafeInsetLeft" to 0,
                    "getSafeInsetRight" to 0,
                    "getSafeInsets" to Rect(),
                    "getBoundingRectTop" to Rect(),
                    "getBoundingRectBottom" to Rect(),
                    "getBoundingRectLeft" to Rect(),
                    "getBoundingRectRight" to Rect(),
                    "getBoundingRects" to emptyList<Rect>(),
                    "getWaterfallInsets" to android.graphics.Insets.NONE,
                    "isEmpty" to true,
                    "isBoundsEmpty" to true,
                )
                overrides.forEach { (name, value) ->
                    try {
                        xposedModule.hook(displayCutoutClass.getDeclaredMethod(name)).intercept { chain ->
                            if (isReversePortrait(chain.thisObject)) value else chain.proceed()
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                }
                try {
                    xposedModule.hook(
                        displayCutoutClass.getDeclaredMethod(
                            "getRotated",
                            Int::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType
                        )
                    ).intercept { chain ->
                        if ((chain.args[3] as? Int) == rotation180) noCutout else chain.proceed()
                    }
                } catch (t: Throwable) {
                    xlog(t)
                }
            }

            // The decor paints the black notch overlay from getCutoutPath(); both
            // ScreenDecorations and DisplayCutoutBaseView null-check it, so returning
            // null here removes the overlay in reverse portrait as well.
            runCatching {
                xposedModule.hook(displayCutoutClass.getDeclaredMethod("getCutoutPath"))
                    .intercept { chain ->
                        if (isReversePortrait(chain.thisObject)) null else chain.proceed()
                    }
            }.onFailure { xlog(it) }

            // Display.getCutout() feeds the keyguard status bar height (waterfall
            // insets) and SysUICutoutProvider, which build their own state from it.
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

    /** Per-draw bookkeeping for [setMediaSeekbarFps]; thread-confined to the UI thread. */
    private class SeekbarDrawState(val drawable: Any, val entryTime: Long) {
        var scheduled = false
    }

    /**
     * Caps the media seekbar's self-animation frame rate.
     *
     * `AudioVisSeekBarProgressDrawable.draw()` ends with
     * `phase += phaseShift; if (motionActivity != 0f) view.invalidate()` — an
     * unconditional self-requeue, so while music plays the QS media card
     * redraws every vsync forever and QS never gets an idle frame. Simply
     * skipping draw() is not an option: HWUI re-records the display list per
     * invalidation, so a skipped body would make the wave disappear for that
     * frame. Instead the tail `View.invalidate()` is intercepted (thread-local
     * flag set only while this drawable draws, and only for its own view) and
     * re-scheduled at the capped cadence. Between scheduled frames nothing is
     * dirty, so HWUI just replays the last recorded frame.
     *
     * Samsung's `phase` animation is frame-based (advanced once per draw), so
     * each swallowed invalidate also advances `phase` by what stock would have
     * added during the skipped frames, keeping the wave's scroll speed
     * identical to the uncapped rate.
     */
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setMediaSeekbarFps(fps: Int) {
        if (param.packageName != Package.SYSTEMUI) return
        if (fps <= 0) return
        try {
            val intervalMs = (1000L / fps).coerceAtLeast(1L)
            val drawableClass = param.classLoader.loadClass(
                "com.android.systemui.media.audiovisseekbar.AudioVisSeekBarProgressDrawable"
            )
            val state = ThreadLocal<SeekbarDrawState>()

            xposedModule.hook(
                drawableClass.getDeclaredMethod("draw", Canvas::class.java)
            ).intercept { chain ->
                state.set(SeekbarDrawState(chain.thisObject, SystemClock.uptimeMillis()))
                try {
                    chain.proceed()
                } finally {
                    state.remove()
                }
            }

            xposedModule.hook(View::class.java.getDeclaredMethod("invalidate")).intercept { chain ->
                val s = state.get() ?: return@intercept chain.proceed()
                val view = runCatching { s.drawable.reflect["view"] as? View }.getOrNull()
                if (view == null || chain.thisObject !== view) return@intercept chain.proceed()

                val now = SystemClock.uptimeMillis()
                val refreshRate = runCatching { view.display?.refreshRate }.getOrNull() ?: 0f
                val vsyncMs = if (refreshRate > 0f) 1000f / refreshRate else intervalMs.toFloat()
                val effectiveMs = maxOf(intervalMs, vsyncMs.toLong())

                // Reschedule the animation loop at the capped cadence (once per draw).
                if (!s.scheduled) {
                    s.scheduled = true
                    val remaining = (effectiveMs - (now - s.entryTime)).coerceAtLeast(0L)
                    view.postInvalidateDelayed(remaining)
                }

                // Re-time the frame-based phase animation for swallowed frames.
                val factor = effectiveMs / vsyncMs - 1f
                if (factor > 0f) {
                    runCatching {
                        val renderer = s.drawable.reflect["trackRenderer"] ?: return@runCatching
                        val shift = renderer.reflect["phaseShift"] as? Float ?: return@runCatching
                        val phase = renderer.reflect["phase"] as? Float ?: return@runCatching
                        renderer.reflect["phase"] = phase + shift * factor
                    }.onFailure { xlog(it) }
                }
                // Swallow the immediate re-invalidate.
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

    private val loggedWidgetComponents =
        java.util.Collections.synchronizedSet(java.util.HashSet<String>())

    private var widgetDecoratorHooked = false

    // The plugin draws card backgrounds behind lockscreen/AOD widgets. Hook its
    // decorator directly so decoration never happens; the container gate is
    // intentionally not used (it also ate functional visuals).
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
                            (chain.args.getOrNull(1) as? View)?.let { clearWidgetSubtreeBackgrounds(it) }
                            hookWidgetBackgroundDecorator(chain.args.getOrNull(0))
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

    // Precise path: the facewidget plugin decorates backgrounds per widget via
    // ComplicationWidgetBackgroundDecorator (plugin classloader). Let decoration
    // run (it also applies accent/clock colors and container structure), then
    // strip only the background layers so widgets float. Logs each widget's
    // component name once for future allowlisting.
    context(xposedModule: XposedModule)
    private fun hookWidgetBackgroundDecorator(pluginImpl: Any?) {
        if (widgetDecoratorHooked) return
        try {
            val pluginLoader = pluginImpl?.javaClass?.classLoader
            xlog("facewidget decorator: initPlugin fired, loader=$pluginLoader")
            if (pluginLoader == null) return
            val decorClass = runCatching {
                pluginLoader.loadClass(
                    "com.samsung.android.app.facewidget.complication.ComplicationWidgetBackgroundDecorator"
                )
            }.getOrNull()
            xlog("facewidget decorator: class " + if (decorClass != null) "resolved" else "MISSING")
            if (decorClass == null) return
            widgetDecoratorHooked = true
            // Leaf background applicators: skipping these stops every card
            // fill at the source while colors, attach, flags and dim views
            // all proceed normally.
            runCatching {
                val containerClass = pluginLoader.loadClass(
                    "com.samsung.android.app.facewidget.complication.ComplicationWidgetHostViewContainer"
                )
                containerClass.declaredMethods
                    .filter {
                        (it.name == "addBgViews" || it.name == "addDimBackground") &&
                            it.parameterCount == 4 || it.name == "addDimBackground" && it.parameterCount == 2
                    }
                    .forEach { method ->
                        xposedModule.hook(method).intercept { null }
                    }
            }
            runCatching {
                decorClass.declaredMethods
                    .filter { it.name == "updateWidgetPreviewBgColor" && it.parameterCount == 2 }
                    .forEach { method ->
                        xposedModule.hook(method).intercept { null }
                    }
            }
            decorClass.declaredMethods
                .filter {
                    (it.name == "applyBackground" && it.parameterCount == 3) ||
                        ((it.name == "updateBackground" || it.name == "updateBlurBackground" ||
                            it.name == "updateDimBackground") && it.parameterCount == 2)
                }
                .forEach { method ->
                    xposedModule.hook(method).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            val info = chain.args.getOrNull(1) ?: chain.args.getOrNull(2)
                            val component = info?.reflect?.call("getComponentName") as? String
                                ?: info?.reflect?.call("getId") as? String
                                ?: "unknown"
                            val container =
                                if (method.name == "applyBackground") result as? ViewGroup
                                else chain.args.getOrNull(0) as? ViewGroup
                            val blurView = container?.reflect?.get("blurView") as? View
                            if (loggedWidgetComponents.add(component)) {
                                xlog("facewidget $component: containerBg=${container?.background != null} blurBg=${blurView?.background != null}")
                            }
                            container?.background = null
                            blurView?.background = null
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

    private fun clearWidgetSubtreeBackgrounds(root: View) {
        try {
            root.background = null
            (root as? ViewGroup)?.let { group ->
                for (i in 0 until group.childCount) {
                    group.getChildAt(i)?.let { clearWidgetSubtreeBackgrounds(it) }
                }
            }
        } catch (_: Throwable) { }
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
    private var mReceiverRegistered = false
    private var lastWeatherData: Any? = null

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
                        registerBreezyReceiver(context)
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
            // ClockEventController registers its callback after KUM construction, so the
            // initial Breezy push can land on an empty mCallbacks. Replay the last data
            // to any callback that registers afterwards.
            runCatching {
                clazz.declaredMethods
                    .firstOrNull { it.name == "registerCallback" && it.parameterTypes.size == 1 }
                    ?.let { method ->
                        xposedModule.hook(method).intercept { chain ->
                            val result = chain.proceed()
                            val data = lastWeatherData
                            val callback = chain.args.getOrNull(0)
                            if (data != null && callback != null) {
                                runCatching {
                                    val handler = chain.thisObject.reflect["mHandler"] as? Handler
                                    val push = Runnable {
                                        runCatching { callback.reflect.call("onWeatherDataChanged", data) }
                                    }
                                    if (handler != null) handler.post(push) else push.run()
                                }.onFailure { xlog(it) }
                            }
                            result
                        }
                    }
            }.onFailure { xlog(it) }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    /**
     * Receives the weather push from the Breezy-side hook (Breezy.kt).
     *
     * SystemUI can never read Breezy's provider itself: the query is denied on
     * `org.breezyweather.READ_PROVIDER` (acquired in AMS and again in the provider
     * process), and Breezy never calls notifyChange(), so the previous
     * ContentObserver approach could not work either. Instead Breezy queries its own
     * provider after every update job and broadcasts the parsed fields here.
     */
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun registerBreezyReceiver(context: Context) {
        if (mReceiverRegistered) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                try {
                    val description = intent.getStringExtra(Breezy.EXTRA_DESCRIPTION) ?: return
                    val weatherCode = intent.getStringExtra(Breezy.EXTRA_WEATHER_CODE) ?: "clear"
                    val temperature = intent.getIntExtra(Breezy.EXTRA_TEMPERATURE, 0)
                    val useCelsius = intent.getBooleanExtra(Breezy.EXTRA_USE_CELSIUS, true)
                    val bundle = Bundle().apply {
                        putString("description", description)
                        putInt("state", mapWeatherCodeToId(weatherCode))
                        putString("temperature", temperature.toString())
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
                    }.getOrNull() ?: return
                    lastWeatherData = weatherData
                    dispatchWeatherData(weatherData)
                } catch (t: Throwable) {
                    xlog(t)
                }
            }
        }
        try {
            context.registerReceiver(
                receiver,
                IntentFilter(Breezy.ACTION_WEATHER_UPDATE),
                Context.RECEIVER_EXPORTED
            )
            mReceiverRegistered = true
            // Ask Breezy for the current weather — covers SystemUI restarts while
            // the Breezy process stays alive (its dedup would suppress a re-send).
            // Retries catch the race where Breezy's process is not up yet; in that
            // case its own startup push delivers the data instead.
            val request = Intent(Breezy.ACTION_WEATHER_REQUEST).setPackage(Package.BREEZY_WEATHER)
            listOf(0L, 10_000L, 60_000L).forEach { delay ->
                Handler(Looper.getMainLooper()).postDelayed({
                    runCatching { context.sendBroadcast(request) }.onFailure { xlog(it) }
                }, delay)
            }
        } catch (t: Throwable) {
            xlog("Failed to register Breezy receiver: ${t.message}")
        }
    }

    /**
     * Pushes [weatherData] into KeyguardUpdateMonitor's callback funnel — the same
     * path LockscreenSmartspaceController uses to deliver the smartspace weather
     * target (KeyguardUpdateMonitorCallback.onWeatherDataChanged -> ClockEventController
     * -> clock face events).
     *
     * On Android 16 / One UI 8, R8 inlined `KeyguardUpdateMonitor.onWeatherDataChanged`
     * away, so the method no longer exists and a direct call throws
     * NoSuchMethodException (previously swallowed silently). Fallback replicates the
     * inlined dispatch: post to the monitor's handler, then fan out
     * `onWeatherDataChanged` to every registered callback — mCallbacks is a plain
     * `ArrayList<WeakReference<KeyguardUpdateMonitorCallback>>`.
     */
    context(xposedModule: XposedModule)
    private fun dispatchWeatherData(weatherData: Any) {
        val kum = mKeyguardUpdateMonitor ?: return
        val viaMethod = runCatching {
            kum.reflect.call("onWeatherDataChanged", weatherData)
        }.isSuccess
        if (viaMethod) return
        runCatching {
            val task = Runnable {
                runCatching {
                    val callbacks = kum.reflect["mCallbacks"] as? Collection<*> ?: return@runCatching
                    for (entry in callbacks.toList()) {
                        val cb = (entry as? WeakReference<*>)?.get() ?: continue
                        runCatching { cb.reflect.call("onWeatherDataChanged", weatherData) }
                    }
                }
            }
            val handler = kum.reflect["mHandler"] as? Handler
            if (handler != null) handler.post(task) else task.run()
        }.onFailure { xlog(it) }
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
    context(xposedModule: XposedModule)
    fun deferFaceUnlockUntilSwipe() = afterAttachTry(ONE_UI_VERSION >= 80500) {
        val monitorClass = classLoader.loadClass("com.android.keyguard.KeyguardSecUpdateMonitorImpl")

        // Members may be inherited from KeyguardUpdateMonitor.
        fun fieldOrNull(type: Class<*>, name: String): Field? = runCatching {
            type.getDeclaredField(name).apply { isAccessible = true }
        }.getOrNull()

        fun methodOrNull(type: Class<*>, name: String, vararg parameterTypes: Class<*>): Method? =
            runCatching { type.getDeclaredMethod(name, *parameterTypes) }.getOrNull()

        fun findField(name: String): Field? {
            var type: Class<*>? = monitorClass
            while (type != null) {
                fieldOrNull(type, name)?.let { return it }
                type = type.superclass
            }
            return null
        }

        fun findMethod(name: String, vararg parameterTypes: Class<*>): Method? {
            var type: Class<*>? = monitorClass
            while (type != null) {
                methodOrNull(type, name, *parameterTypes)?.let { return it }
                type = type.superclass
            }
            return null
        }

        val willShowField = findField("mPrimaryBouncerIsOrWillBeShowing")
        val fullyShownField = findField("mPrimaryBouncerFullyShown")
        val shouldListenForFaceMethod = findMethod("shouldListenForFace")
        val bouncerChangedMethod = findMethod(
            "handlePrimaryBouncerChanged",
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!
        )

        // Don't suppress face recognition permanently if the state is unavailable.
        if ((willShowField == null && fullyShownField == null) ||
            shouldListenForFaceMethod == null || bouncerChangedMethod == null
        ) {
            xlog(
                "deferFaceUnlockUntilSwipe: required members not found " +
                    "(fields=${willShowField != null}/${fullyShownField != null}, " +
                    "methods=${shouldListenForFaceMethod != null}/${bouncerChangedMethod != null})",
                priority = Log.WARN
            )
            return@afterAttachTry
        }

        val bouncerVisible = AtomicBoolean(false)

        fun readBouncerVisible(monitor: Any): Boolean {
            fun read(field: Field?): Boolean =
                field != null && runCatching { field.getBoolean(monitor) }.getOrDefault(false)
            return read(willShowField) || read(fullyShownField)
        }

        xposedModule.hook(shouldListenForFaceMethod).intercept { chain ->
            if (!bouncerVisible.get()) {
                bouncerVisible.set(readBouncerVisible(chain.thisObject))
            }
            if (bouncerVisible.get()) {
                chain.proceed()
            } else {
                false
            }
        }

        xposedModule.hook(bouncerChangedMethod).intercept { chain ->
            val isOrWillBeShowing = (chain.args.getOrNull(0) as? Int) == 1
            val fullyShown = (chain.args.getOrNull(1) as? Int) == 1
            val visible = isOrWillBeShowing || fullyShown
            bouncerVisible.set(visible)
            chain.proceed()
        }
    }
}
