package io.github.soclear.oneuix.hook.systemui.statusbar

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.BatteryManager
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.DrawableWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.ONE_UI_VERSION
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.afterAttachTry
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import java.lang.reflect.Modifier
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@SuppressLint("PrivateApi")
object StatusBar {
    context(xposedModule: XposedModule)
    fun alignContentToTop() = afterAttachTry {
        val clazz = classLoader.loadClass("com.android.systemui.statusbar.phone.IndicatorBasicGardener")
        val method = clazz.declaredMethods.single { it.name == "updateGarden" }
        xposedModule.hook(method).intercept { chain ->
            val result = chain.proceed()
            if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
                chain.thisObject.reflect["gardenName"] == "PhoneStatusBarViewController"
            ) {
                val params = chain.thisObject.reflect.call("getCameraTopMarginContainerMarginLayoutParams")
                    as? ViewGroup.MarginLayoutParams
                params?.topMargin = 0
            }
            result
        }
    }

    context(xposedModule: XposedModule)
    fun reverseLayout() = afterAttachTry {
        val reverse = XposedInterface.Hooker { chain ->
            val result = chain.proceed()
            val view = chain.thisObject as View
            val isRtl = view.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            view.layoutDirection = if (isRtl) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
            result
        }
        for (name in listOf("PhoneStatusBarView", "KeyguardStatusBarView")) {
            val clazz = classLoader.loadClass("com.android.systemui.statusbar.phone.$name")
            xposedModule.hook(clazz.getDeclaredMethod("onFinishInflate")).intercept(reverse)
            xposedModule.hook(clazz.getDeclaredMethod("onConfigurationChanged", Configuration::class.java)).intercept(reverse)
        }

        // Samsung calculates cutout clearance from the system direction, not the view direction.
        val properties = classLoader.loadClass("com.android.systemui.statusbar.phone.IndicatorGardenInputProperties")
        xposedModule.hook(properties.getDeclaredMethod("isRTL")).intercept { chain ->
            !(chain.proceed() as Boolean)
        }
    }

    context(xposedModule: XposedModule)
    fun setStatusBarPaddingDp(left: Float?, right: Float?) = afterAttachTry(left != null || right != null) {
        val classes = listOf(
            "IndicatorGardenAlgorithmCenterCutout",
            "IndicatorGardenAlgorithmNoCutout",
            "IndicatorGardenAlgorithmSidelingCenterCutout"
        ).mapNotNull { name ->
            runCatching { classLoader.loadClass("com.android.systemui.statusbar.phone.$name") }.getOrNull()
        }
        for ((name, padding) in listOf("calculateLeftPadding" to left, "calculateRightPadding" to right)) {
            if (padding == null) continue
            classes.mapNotNull { clazz ->
                runCatching { clazz.getMethod(name) }.getOrNull()
            }.distinct().forEach { method ->
                xposedModule.hook(method).intercept { chain ->
                    val inputProperties = chain.thisObject.reflect["inputProperties"]
                    val density = inputProperties?.reflect?.get("density") as? Float ?: 1f
                    (padding * density).roundToInt()
                }
            }
        }
    }

    context(xposedModule: XposedModule)
    fun setBatteryIconScale(
        widthScale: Float?,
        heightScale: Float?
    ) = afterAttachTry(widthScale != null || heightScale != null) {
        if (ONE_UI_VERSION >= 90000) {
            val clazz = classLoader.loadClass("androidx.compose.ui.platform.AbstractComposeView")
            xposedModule.hook(clazz.declaredMethods.single { it.name == "onLayout" }).intercept { chain ->
                val result = chain.proceed()
                val view = chain.thisObject as View
                val parent = view.parent as? ViewGroup
                // The Compose battery replaces a hidden BatteryMeterView in the same container.
                if (parent != null && (0 until parent.childCount).any {
                        parent.getChildAt(it).javaClass.name == "com.android.systemui.battery.BatteryMeterView"
                    }) {
                    view.scaleX = widthScale ?: 1f
                    view.scaleY = heightScale ?: 1f
                    view.pivotX = if (view.layoutDirection == View.LAYOUT_DIRECTION_RTL) view.width.toFloat() else 0f
                    view.pivotY = view.height / 2f
                    val params = view.layoutParams as ViewGroup.MarginLayoutParams
                    val margin = (view.width * (view.scaleX - 1f)).roundToInt()
                    if (params.marginEnd != margin) {
                        params.marginEnd = margin
                        view.layoutParams = params
                    }
                }
                result
            }
            return@afterAttachTry
        }
        if (ONE_UI_VERSION >= 70000) {
            val drawableClass = classLoader.loadClass("com.android.systemui.battery.SamsungBatteryMeterDrawable")
            xposedModule.hook(drawableClass.getDeclaredMethod("draw", Canvas::class.java)).intercept { chain ->
                val drawable = chain.thisObject as Drawable
                val canvas = chain.args[0] as Canvas
                val saveCount = canvas.save()
                try {
                    canvas.scale(
                        drawable.bounds.width().toFloat() / drawable.intrinsicWidth,
                        drawable.bounds.height().toFloat() / drawable.intrinsicHeight
                    )
                    chain.proceed()
                } finally {
                    canvas.restoreToCount(saveCount)
                }
            }
        }
        val clazz = classLoader.loadClass("com.android.systemui.battery.BatteryMeterView")
        val method = clazz.getDeclaredMethod("scaleBatteryMeterViewsLegacy")
        xposedModule.hook(method).intercept { chain ->
            val result = chain.proceed()
            try {
                val mBatteryIconView = chain.thisObject.reflect["mBatteryIconView"] as? ImageView
                if (mBatteryIconView != null) {
                    mBatteryIconView.scaleType = ImageView.ScaleType.FIT_XY
                    mBatteryIconView.layoutParams = mBatteryIconView.layoutParams.apply {
                        if (widthScale != null) {
                            width = (width * widthScale).roundToInt()
                        }
                        if (heightScale != null) {
                            height = (height * heightScale).roundToInt()
                        }
                    }
                }
            } catch (t: Throwable) {
                xlog(t)
            }
            result
        }
    }


    context(xposedModule: XposedModule)
    fun hideBatteryPercentageSign() = afterAttachTry(Build.VERSION.SDK_INT <= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val batterMeterFormat = "status_bar_settings_${
            if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) "uniform_"
            else ""
        }battery_meter_format"

        @SuppressLint("DiscouragedApi")
        val targetId = resources.getIdentifier(batterMeterFormat, "string", Package.SYSTEMUI)
        if (targetId != 0) {
            val resourcesClass = classLoader.loadClass("android.content.res.Resources")
            // Keep the formatting overload intact so it can substitute the battery level.
            val method = resourcesClass.getDeclaredMethod("getString", Int::class.javaPrimitiveType)
            xposedModule.hook(method).intercept { chain ->
                if (chain.args.firstOrNull() == targetId) "%d" else chain.proceed()
            }
        }
    }

    context(xposedModule: XposedModule)
    fun updateStatusBarClockEverySecond() = afterAttachTry {
        if (ONE_UI_VERSION >= 90000) {
            val towerClass = classLoader.loadClass("com.android.systemui.statusbar.policy.QSClockBellTower")
            xposedModule.hook(towerClass.declaredConstructors.single()).intercept { chain ->
                val result = chain.proceed()
                try {
                    val tower = chain.thisObject
                    val handler = tower.reflect["mHandler"] as Handler
                    val updateTime = tower.reflect["mUpdateNotifyNewClockTime"] as Runnable
                    // Use the clock's own update task, independently of QuickStar's panel state.
                    handler.post(object : Runnable {
                        override fun run() {
                            updateTime.run()
                            handler.postAtTime(this, SystemClock.uptimeMillis() + 1000 - System.currentTimeMillis() % 1000)
                        }
                    })
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }

            val clockClass = classLoader.loadClass("com.android.systemui.statusbar.policy.QSClockIndicatorView")
            xposedModule.hook(clockClass.getDeclaredMethod("onAttachedToWindow")).intercept { chain ->
                val result = chain.proceed()
                (chain.thisObject as TextView).fontFeatureSettings = "tnum"
                result
            }
        } else {
            // 每秒更新
            try {
                val helperClass = classLoader.loadClass(
                    "com.android.systemui.statusbar.policy.QSClockQuickStarHelper"
                )
                val method = helperClass.getDeclaredMethod("updateSecondsClockHandler")
                xposedModule.hook(method).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val mSecondsHandler = chain.thisObject.reflect["mSecondsHandler"]
                        if (mSecondsHandler == null) {
                            val looper = Looper.myLooper()
                            if (looper != null) {
                                val handler = Handler(looper)
                                chain.thisObject.reflect["mSecondsHandler"] = handler
                                val mSecondTick = chain.thisObject.reflect["mSecondTick"] as? Runnable
                                if (mSecondTick != null) {
                                    handler.post(mSecondTick)
                                }
                            }
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            } catch (t: Throwable) {
                xlog(t)
            }

            // 数字字体等宽
            try {
                val controllerClass = classLoader.loadClass(
                    "com.android.systemui.statusbar.policy.QSClockIndicatorViewController"
                )
                val onViewAttachedMethod = controllerClass.getDeclaredMethod("onViewAttached")
                xposedModule.hook(onViewAttachedMethod).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val clockTextView = chain.thisObject.reflect["view"] as? TextView
                        clockTextView?.fontFeatureSettings = "tnum"
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    context(xposedModule: XposedModule)
    fun setStatusBarClockTextScale(scale: Float) = afterAttachTry {
        if (ONE_UI_VERSION >= 90000) {
            val controllerClass = classLoader.loadClass(
                "com.android.systemui.statusbar.policy.QSClockIndicatorViewController"
            )
            val pending = mutableMapOf<TextView, Runnable>()
            val method = controllerClass.getDeclaredMethod("onDensityOrFontScaleChanged")
            xposedModule.hook(method).intercept { chain ->
                val result = chain.proceed()
                try {
                    val view = chain.thisObject.reflect["view"] as TextView
                    pending.remove(view)?.let { view.removeCallbacks(it) }
                    val task = Runnable {
                        pending.remove(view)
                        view.setTextSize(TypedValue.COMPLEX_UNIT_PX, view.textSize * scale)
                    }
                    pending[view] = task
                    // One UI 9 posts its size update; scale afterward, once per pending update.
                    view.post(task)
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }
        } else {
            val controllerClass = classLoader.loadClass(
                "com.android.systemui.statusbar.policy.QSClockIndicatorViewController"
            )
            val method = controllerClass.getDeclaredMethod("onDensityOrFontScaleChanged")
            xposedModule.hook(method).intercept { chain ->
                val result = chain.proceed()
                try {
                    val clockView = chain.thisObject.reflect["view"] as? TextView
                    clockView?.setTextSize(TypedValue.COMPLEX_UNIT_PX, clockView.textSize * scale)
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }
        }
    }

    context(xposedModule: XposedModule)
    fun setStatusBarClockFormat(format: String) {
        val dateTimeFormatter = try {
            DateTimeFormatter.ofPattern(format)
        } catch (_: Throwable) {
            DateTimeFormatter.ofPattern("HH:mm")
        }
        setStatusBarClockText {
            dateTimeFormatter.format(LocalDateTime.now())
        }
    }

    context(xposedModule: XposedModule)
    private fun setStatusBarClockText(block: () -> String) = afterAttachTry {
        val clockClass = classLoader.loadClass(
            "com.android.systemui.statusbar.policy.QSClockIndicatorView"
        )
        val qsClockBellSoundClass = classLoader.loadClass(
            "com.android.systemui.statusbar.policy.QSClockBellSound"
        )
        val method = clockClass.getDeclaredMethod("notifyTimeChanged", qsClockBellSoundClass)
        xposedModule.hook(method).intercept { chain ->
            val clockTextView = chain.thisObject as? TextView
            val dateTime = block()
            clockTextView?.text = dateTime
            clockTextView?.contentDescription = dateTime
            null
        }
    }

    context(xposedModule: XposedModule)
    fun hideSecureFolderStatusBarIcon() = afterAttachTry {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val controllerImplClass = classLoader.loadClass(
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
            )
            val holderClass = classLoader.loadClass(
                "com.android.systemui.statusbar.phone.StatusBarIconHolder"
            )
            val setIconMethod = controllerImplClass.getDeclaredMethod(
                "setIcon",
                String::class.java,
                holderClass
            )
            xposedModule.hook(setIconMethod).intercept { chain ->
                val slot = chain.args[0] as? String
                if (slot == "managed_profile" || slot == "secure_folder") {
                    null
                } else {
                    chain.proceed()
                }
            }
        } else {
            val controllerImplClass = classLoader.loadClass(
                "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
            )
            val setIconMethod = controllerImplClass.getDeclaredMethod(
                "setIcon",
                String::class.java,
                Int::class.javaPrimitiveType,
                CharSequence::class.java
            )
            xposedModule.hook(setIconMethod).intercept { chain ->
                val slot = chain.args[0] as? String
                if (slot == "managed_profile" || slot == "secure_folder") {
                    null
                } else {
                    chain.proceed()
                }
            }
        }
    }

    context(xposedModule: XposedModule)
    fun restoreBluetoothStatusBarIcon() = afterAttachTry {
        val controllerImplClass = classLoader.loadClass(
            "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
        )
        val iconManagerClass = classLoader.loadClass(
            "com.android.systemui.statusbar.phone.ui.IconManager"
        )
        val method = controllerImplClass.getDeclaredMethod(
            "hideBySimplification",
            iconManagerClass,
            String::class.java
        )
        xposedModule.hook(method).intercept { chain ->
            val slot = chain.args.getOrNull(1) as? String
            if (slot == "bluetooth" || slot == "bluetooth_connected") {
                false
            } else {
                chain.proceed()
            }
        }
    }

    context(xposedModule: XposedModule)
    fun doubleTapStatusBarToSleep() {
        var lastTapTime = 0L

        fun lockScreen(context: Context) {
            val powerManager = context.getSystemService(PowerManager::class.java)
            powerManager?.reflect?.call("goToSleep", SystemClock.uptimeMillis())
        }

        afterAttachTry {
            val viewClass = classLoader.loadClass(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView"
            )
            val method = viewClass.getDeclaredMethod("onTouchEvent", MotionEvent::class.java)
            xposedModule.hook(method).intercept { chain ->
                val event = chain.args[0] as MotionEvent
                if (event.action != MotionEvent.ACTION_DOWN) {
                    chain.proceed()
                } else {
                    val currentTime = System.nanoTime()
                    val interval = currentTime - lastTapTime
                    if (interval in 40_000_000L..300_000_000L) {
                        lastTapTime = 0L
                        val view = chain.thisObject as View
                        lockScreen(view.context)
                        true
                    } else {
                        lastTapTime = currentTime
                        chain.proceed()
                    }
                }
            }
        }
    }

    context(xposedModule: XposedModule)
    fun hideLockscreenStatusBar() = afterAttachTry {
        val viewClass = classLoader.loadClass(
            "com.android.systemui.statusbar.phone.KeyguardStatusBarView"
        )
        val method = viewClass.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType)
        xposedModule.hook(method).intercept { chain ->
            val newArgs = chain.args.toTypedArray()
            newArgs[0] = View.GONE
            chain.proceed(newArgs)
        }
    }

    context(xposedModule: XposedModule)
    fun setCustomCarrierName(carrierName: String) = afterAttachTry {
        val managerClass = classLoader.loadClass(
            "com.android.keyguard.CarrierTextManager"
        )
        val callbackInfoClass = classLoader.loadClass(
            $$"com.android.keyguard.CarrierTextManager$CarrierTextCallbackInfo"
        )
        val method = managerClass.getDeclaredMethod("postToCallback", callbackInfoClass)
        xposedModule.hook(method).intercept { chain ->
            val carrierTextCallbackInfo = chain.args[0]
            if (carrierTextCallbackInfo != null) {
                runCatching { carrierTextCallbackInfo.reflect["carrierText"] = carrierName }
                runCatching { carrierTextCallbackInfo.reflect["carrierTextShort"] = carrierName }
            }
            chain.proceed()
        }
    }

    @SuppressLint("SetTextI18n")
    context(xposedModule: XposedModule)
    fun addBatteryLevelText(
        hidePercentSign: Boolean,
        hideChargingIcon: Boolean,
    ) = afterAttachTry(ONE_UI_VERSION >= 70000) {
        val batteryMeterViewClass = classLoader.loadClass("com.android.systemui.battery.BatteryMeterView")
        val viewId = View.generateViewId()

        val scaleMethod = batteryMeterViewClass.getDeclaredMethod("scaleBatteryMeterViewsLegacy")
        xposedModule.hook(scaleMethod).intercept { chain ->
            val result = chain.proceed()
            try {
                val batteryMeterView = chain.thisObject as ViewGroup
                var textView = batteryMeterView.findViewById<TextView>(viewId)
                if (textView == null) {
                    textView = TextView(batteryMeterView.context).apply {
                        id = viewId
                        gravity = Gravity.CENTER
                    }
                    batteryMeterView.addView(
                        textView, LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    )
                }
                val level = batteryMeterView.reflect["mLevel"] as? Int ?: 0
                val percent = if (hidePercentSign) "$level" else "$level%"
                val isCharging = batteryMeterView.reflect.call("isCharging") as? Boolean ?: false
                val suffix = if (isCharging && !hideChargingIcon) "\u26A1\uFE0E" else ""
                textView.text = "$percent$suffix"
                val textColor = batteryMeterView.reflect["mTextColor"] as? Int ?: 0
                textView.setTextColor(textColor)
            } catch (t: Throwable) {
                xlog(t)
            }
            result
        }

        batteryMeterViewClass.declaredMethods
            .filter { it.name == "updateColors" }
            .forEach { method ->
                xposedModule.hook(method).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val view = chain.thisObject as ViewGroup
                        val textView = view.findViewById<TextView>(viewId)
                        val textColor = view.reflect["mTextColor"] as? Int ?: 0
                        textView?.setTextColor(textColor)
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
    }

    @SuppressLint("DiscouragedApi")
    context(xposedModule: XposedModule)
    fun showColoredNotificationIcons() = afterAttachTry {
        class ColoredNotificationIcon(icon: Drawable, private val size: Int) : DrawableWrapper(icon) {
            override fun getIntrinsicWidth() = size
            override fun getIntrinsicHeight() = size
            override fun setColorFilter(colorFilter: ColorFilter?) = Unit
            override fun setTintList(tint: ColorStateList?) = Unit
            override fun setTintBlendMode(blendMode: BlendMode?) = Unit
        }

        val containerId = resources.getIdentifier("notificationIcons", "id", Package.SYSTEMUI)
        val iconSizeId = resources.getIdentifier("status_bar_icon_size", "dimen", Package.SYSTEMUI)
        if (containerId == 0 || iconSizeId == 0) return@afterAttachTry

        val iconView = classLoader.loadClass("com.android.systemui.statusbar.StatusBarIconView")
        val getIcon = iconView.reflect.findMethodExact("getIcon", "com.android.internal.statusbar.StatusBarIcon")
        xposedModule.hook(getIcon).intercept { chain ->
            val view = chain.thisObject as ImageView
            if ((view.parent as? View)?.id != containerId) return@intercept chain.proceed()
            val notification = view.reflect.getAs<StatusBarNotification>("mNotification")
                ?: return@intercept chain.proceed()
            val app = notification.reflect.call("getPackageContext", view.context) as? Context
                ?: return@intercept chain.proceed()
            val info = app.applicationInfo
            if (info.packageName != notification.packageName || info.icon == 0) return@intercept chain.proceed()
            val icon = app.packageManager.getDrawable(info.packageName, info.icon, info)
                ?: return@intercept chain.proceed()
            ColoredNotificationIcon(icon, view.resources.getDimensionPixelSize(iconSizeId))
        }

        // One UI 9 already reloads the drawable after adding the view.
        if (ONE_UI_VERSION >= 90000) return@afterAttachTry
        val container = classLoader.loadClass("com.android.systemui.statusbar.phone.NotificationIconContainer")
        xposedModule.hook(container.getDeclaredMethod("onViewAdded", View::class.java)).intercept { chain ->
            val result = chain.proceed()
            val view = chain.args[0]
            if ((chain.thisObject as View).id == containerId && iconView.isInstance(view) &&
                (view as ImageView).drawable !is ColoredNotificationIcon
            ) {
                view.reflect.call("updateDrawable", true)
            }
            result
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setStatusBarMaxNotificationIcons(max: Int) = afterAttach {
        if (param.packageName != Package.SYSTEMUI ||
            max < 0 ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) return@afterAttach

        if (ONE_UI_VERSION >= 80500) {
            setLockscreenMaxNotificationIcons(max)
            try {
                val notificationIconContainerClass = param.classLoader
                    .loadClass("com.android.systemui.statusbar.phone.NotificationIconContainer")
                xposedModule.hook(
                    notificationIconContainerClass.getDeclaredMethod(
                        "shouldForceOverflow",
                        Int::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType
                    )
                ).intercept { chain ->
                    val newArgs = chain.args.toTypedArray()
                    newArgs[2] = max
                    chain.proceed(newArgs)
                }
            } catch (t: Throwable) {
                xlog(t)
            }

            try {
                param.classLoader
                    .loadClass("com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerStatusBarViewModel")
                    .declaredConstructors
                    .forEach {
                        xposedModule.hook(it).intercept { chain ->
                            val result = chain.proceed()
                            chain.thisObject.reflect["maxIcons"] = Int.MAX_VALUE
                            result
                        }
                    }
            } catch (t: Throwable) {
                xlog(t)
            }
            return@afterAttach
        }
        try {
            val notificationIconContainerClass = param.classLoader
                .loadClass("com.android.systemui.statusbar.phone.NotificationIconContainer")
            xposedModule.hook(
                notificationIconContainerClass.getDeclaredMethod(
                    "shouldForceOverflow",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType
                )
            ).intercept { chain ->
                val newArgs = chain.args.toTypedArray()
                newArgs[3] = max
                chain.proceed(newArgs)
            }

            xposedModule.hook(
                notificationIconContainerClass.getDeclaredMethod("initResources")
            ).intercept { chain ->
                val result = chain.proceed()
                chain.thisObject.reflect["mMaxStaticIcons"] = Int.MAX_VALUE
                result
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun setLockscreenMaxNotificationIcons(max: Int) {
        try {
            val hookedLoaders = mutableSetOf<ClassLoader>()
            xposedModule.hook(
                param.classLoader
                    .loadClass("com.android.systemui.facewidget.plugin.FaceWidgetNotificationControllerWrapper")
                    .getDeclaredMethod(
                        "initPlugin",
                        param.classLoader.loadClass("com.android.systemui.plugins.keyguardstatusview.PluginNotificationController"),
                        Context::class.java
                    )
            ).intercept { chain ->
                val result = chain.proceed()
                val loader = (chain.args[1] as? Context)?.classLoader ?: return@intercept result
                if (loader in hookedLoaders) return@intercept result
                try {
                    val controllerClass = loader
                        .loadClass("com.samsung.android.app.facewidget.nio.FaceWidgetKeyguardNIOController")
                        .superclass ?: return@intercept result
                    // The base controller is obfuscated; its icon update signature is not.
                    val updateIcons = controllerClass.declaredMethods.single {
                        Modifier.isStatic(it.modifiers) && it.returnType == Void.TYPE &&
                                it.parameterTypes.contentEquals(arrayOf(controllerClass, ArrayList::class.java))
                    }
                    val containerField = controllerClass.getDeclaredField("mNotificationContainer")
                        .apply { isAccessible = true }
                    val thresholdField = controllerClass.getDeclaredField("mLockStarThreshold")
                        .apply { isAccessible = true }
                    val activeContainer = ThreadLocal<Any>()
                    val getType = loader
                        .loadClass("com.samsung.android.uniform.widget.notification.NotificationIconsOnlyContainer")
                        .getDeclaredMethod("getNIOType")
                    xposedModule.hook(getType).intercept { typeChain ->
                        val type = typeChain.proceed()
                        if (activeContainer.get() === typeChain.thisObject) 5 else type
                    }
                    xposedModule.hook(updateIcons).intercept update@{ updateChain ->
                        val controller = updateChain.args[0] ?: return@update updateChain.proceed()
                        val container = containerField.get(controller)
                        val type = container?.reflect?.call("getNIOType")
                        // Keep the dot and preview styles intact. Only borrow LockStar's
                        // configurable cap while rendering icons, never change the real type.
                        if (type != 0 && type != 2 && type != 3 && type != 5) {
                            return@update updateChain.proceed()
                        }
                        val threshold = thresholdField.getInt(controller)
                        thresholdField.setInt(controller, max)
                        activeContainer.set(container)
                        try {
                            updateChain.proceed()
                        } finally {
                            activeContainer.remove()
                            thresholdField.setInt(controller, threshold)
                        }
                    }
                    hookedLoaders.add(loader)
                } catch (t: Throwable) {
                    xlog(t)
                }
                result
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule)
    fun showBluetoothConnectedIcon() = afterAttachTry {
        try {
            val className =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
                else "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
            val clazz = runCatching { classLoader.loadClass(className) }.getOrNull() ?: return@afterAttachTry
            clazz.declaredConstructors.forEach { ctor ->
                xposedModule.hook(ctor).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        @Suppress("UNCHECKED_CAST")
                        val list =
                            chain.thisObject.reflect["mSystemIconsAllowList"] as? ArrayList<String>
                        if (list != null && !list.contains("bluetooth_connected")) {
                            list.add("bluetooth_connected")
                        }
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

    // Charging current via the platform BatteryManager.
    //
    // Per the BatteryManager docs, BATTERY_PROPERTY_CURRENT_AVERAGE and
    // BATTERY_PROPERTY_CURRENT_NOW both return MICROAMPERES as an Int, positive =
    // net current flowing into the battery. That is a current (mA), not a capacity
    // (mAh), so the on-screen unit is CURRENT_UNIT.
    //
    // The average is preferred (the original author reported instantaneous readings
    // being unreliable on Samsung charging ICs; that is an observation, not
    // something the docs state). CURRENT_NOW is only a fallback when the average is
    // unsupported or outside the plausible range.
    private const val CURRENT_UNIT = "mA"
    private val CURRENT_SUFFIX = Regex("\\n\\d+ ${CURRENT_UNIT}$")
    private val CURRENT_PROPERTIES = intArrayOf(
        BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE,
        BatteryManager.BATTERY_PROPERTY_CURRENT_NOW,
    )

    // One confirmation line per process; the base text changes every minute
    // (countdown), so logging per distinct text bloats the module log.
    private var loggedAppend = false
    private var lastRejectLog: String? = null

    // At most one refresh loop per view: every append used to spawn a loop
    // that never died, and their 4s storms froze the lockscreen.
    private val currentLoops =
        java.util.Collections.synchronizedMap(java.util.WeakHashMap<View, Boolean>())

    /**
     * Magnitude of the battery current in microamperes, or null if no reading
     * is available at all. Prefers non-zero readings (falling back to 0 when
     * valid) and scales mA-range values to microamperes.
     */
    private fun readChargingUa(bm: BatteryManager, onReject: (String) -> Unit): Long? {
        val readings = CURRENT_PROPERTIES.map { prop ->
            prop to runCatching { bm.getIntProperty(prop) }.getOrNull()
        }
        val valid = readings.firstOrNull { (_, raw) -> raw != null && raw != Int.MIN_VALUE && raw != 0 }
            ?: readings.firstOrNull { (_, raw) -> raw != null && raw != Int.MIN_VALUE }
        if (valid == null) {
            onReject("all unsupported")
            return null
        }
        val a = kotlin.math.abs(valid.second!!.toLong())
        return if (a < 20000) a * 1000L else a
    }

    private fun isChargingOrPlugged(bm: BatteryManager, isPlugged: () -> Boolean): Boolean {
        if (bm.isCharging) return true
        val status = runCatching {
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
        }.getOrNull()
        if (status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        ) {
            return true
        }
        // Battery status / isCharging can flap between 2 and 3 while plugged in
        // on Samsung devices; fall back to cached ACTION_BATTERY_CHANGED plugged state.
        return isPlugged()
    }

    context(xposedModule: XposedModule)
    fun showChargingCurrent(offsetMa: Int = 0) = afterAttachTry {
        try {
            val oneShotLogs = java.util.Collections.synchronizedSet(mutableSetOf<String>())
            fun logOnce(key: String, msg: String) {
                if (oneShotLogs.add(key)) xlog("charging current: $msg")
            }

            // Cache plugged state via a single sticky receiver on Application context
            // so appendCurrent never performs binder IPC on the UI thread.
            val cachedPlugged = java.util.concurrent.atomic.AtomicBoolean(false)
            val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val initialBattery = runCatching {
                registerReceiver(
                    object : android.content.BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            cachedPlugged.set(
                                (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
                            )
                        }
                    },
                    batteryFilter
                )
            }.getOrNull()
            cachedPlugged.set(
                (initialBattery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            )

            // Remaining-time view by resource id (stable across AOD updates,
            // unlike sibling order). Resolved once: the id lookup would otherwise
            // run on every call.
            var aodTimeViewId = -1
            fun resolveAodTimeViewId(res: android.content.res.Resources): Int {
                if (aodTimeViewId > 0) return aodTimeViewId
                val id = runCatching {
                    res.getIdentifier(
                        "common_charging_info_remaining_time_text_view",
                        "id",
                        "com.samsung.android.app.aodservice"
                    )
                }.getOrDefault(0)
                if (id > 0) aodTimeViewId = id
                return id
            }

            fun findAodTimeView(anchor: View): TextView? {
                val id = resolveAodTimeViewId(anchor.resources)
                if (id <= 0) return null
                if (anchor is ViewGroup) {
                    anchor.findViewById<TextView>(id)?.let { return it }
                }
                var p = anchor.parent as? View
                repeat(6) {
                    val group = p as? ViewGroup ?: return null
                    group.findViewById<TextView>(id)?.let { return it }
                    p = group.parent as? View
                }
                return null
            }

            fun appendCurrent(view: TextView, retriesLeft: Int = 30, force: Boolean = false) {
                fun reschedule(retries: Int, delayMs: Long = 4000) {
                    if (retries <= 0) {
                        currentLoops.remove(view)
                        return
                    }
                    if (currentLoops.putIfAbsent(view, true) != null) return
                    view.postDelayed({
                        currentLoops.remove(view)
                        try {
                            appendCurrent(view, retries - 1, force)
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                    }, delayMs)
                }
                try {
                    // Detach is transient on AOD (burn-in shifts, doze transitions):
                    // keep polling for reattach instead of dying here.
                    if (!view.isAttachedToWindow) {
                        reschedule(retriesLeft - 1, 1500)
                        return
                    }
                    val bm = view.context.getSystemService(BatteryManager::class.java)
                    if (bm == null) {
                        currentLoops.remove(view)
                        return
                    }
                    if (!isChargingOrPlugged(bm) { cachedPlugged.get() }) {
                        val status = runCatching {
                            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
                        }.getOrNull()
                        logOnce(
                            "gate",
                            "gate rejected (force=$force isCharging=${bm.isCharging} status=$status plugged=${cachedPlugged.get()})"
                        )
                        currentLoops.remove(view)
                        return
                    }
                    val curText = view.text
                    if (curText == null) {
                        currentLoops.remove(view)
                        return
                    }
                    val cur = curText.toString()
                    // Strip our own stale suffix so system text updates are picked up.
                    val stripped = cur.replace(CURRENT_SUFFIX, "")
                    if (stripped.isEmpty()) {
                        if (force) {
                            // watchText will re-trigger when non-empty text arrives.
                            currentLoops.remove(view)
                        } else {
                            reschedule(retriesLeft - 1, 500)
                        }
                        return
                    }
                    if (!force && !stripped.contains("%")) {
                        logOnce("append-no-pct", "append skipped (no '%'): '${stripped.take(40)}'")
                        reschedule(retriesLeft - 1, 500)
                        return
                    }
                    val ua = readChargingUa(bm) { reason ->
                        if (reason != lastRejectLog) {
                            lastRejectLog = reason
                            xlog("charging current: no plausible reading ($reason)")
                        }
                    }
                    if (ua == null) {
                        reschedule(retriesLeft - 1, 500)
                        return
                    }
                    val ma = maxOf(0, (ua / 1000.0).roundToInt() + offsetMa)
                    val want = "$stripped\n$ma $CURRENT_UNIT"
                    if (cur != want) {
                        if (!loggedAppend) {
                            loggedAppend = true
                            xlog("charging current: $ma $CURRENT_UNIT on '${stripped.take(40)}'")
                        }
                        val suffixMatch = CURRENT_SUFFIX.find(cur)
                        val nextText: CharSequence = if (curText is android.text.Spanned) {
                            android.text.SpannableStringBuilder(curText).apply {
                                if (suffixMatch != null) {
                                    delete(suffixMatch.range.first, length)
                                }
                                append("\n$ma $CURRENT_UNIT")
                            }
                        } else {
                            want
                        }
                        view.text = nextText
                    }
                    reschedule(8)
                } catch (t: Throwable) {
                    currentLoops.remove(view)
                    xlog(t)
                }
            }

            // Attach once per view. The watcher fires only when that view's text
            // actually changes, so unrelated text sets never reach this feature.
            val watchedViews =
                java.util.Collections.synchronizedMap(java.util.WeakHashMap<TextView, Boolean>())
            fun watchText(
                view: TextView,
                requirePercent: Boolean = true,
                force: Boolean = false,
                source: String = "unknown",
            ) {
                if (watchedViews.containsKey(view)) return
                watchedViews[view] = true
                logOnce("watch:$source:$force", "watcher attached via $source (force=$force)")
                view.addTextChangedListener(object : android.text.TextWatcher {
                    override fun beforeTextChanged(
                        s: CharSequence?,
                        start: Int,
                        count: Int,
                        after: Int,
                    ) = Unit

                    override fun onTextChanged(
                        s: CharSequence?,
                        start: Int,
                        before: Int,
                        count: Int,
                    ) = Unit

                    override fun afterTextChanged(s: android.text.Editable?) {
                        val text = s?.toString() ?: return
                        if (text.isEmpty()) return
                        if (requirePercent && text.indexOf('%') < 0) {
                            logOnce(
                                "watcher-no-pct:$source",
                                "watcher($source) skipped (no '%'): '${text.take(40)}'"
                            )
                            return
                        }
                        if (CURRENT_SUFFIX.containsMatchIn(text)) return
                        logOnce(
                            "watcher-hit:$source",
                            "watcher($source) matched: '${text.take(40)}'"
                        )
                        // Never re-enter setText from inside the watcher.
                        view.post { runCatching { appendCurrent(view, force = force) } }
                    }
                })
            }

            val viewClass = runCatching {
                classLoader.loadClass(
                    "com.android.systemui.statusbar.phone.KeyguardIndicationTextView"
                )
            }.getOrNull() ?: return@afterAttachTry

            var clockRulePluginHooked = false
            var aodBatteryHooked = false
            val hookedChargingInfoClasses = java.util.Collections.synchronizedSet(mutableSetOf<Class<*>>())

            fun hookChargingInfoView(loader: ClassLoader, tag: String) {
                runCatching {
                    val infoClass = loader.loadClass(
                        "com.samsung.android.uniform.widget.charginginfo.ChargingInfoView"
                    )
                    if (!hookedChargingInfoClasses.add(infoClass)) return
                    xposedModule.hook(infoClass.getDeclaredMethod("onFinishInflate")).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            val root = chain.thisObject as? View
                            if (root != null) {
                                findAodTimeView(root)?.let { tv ->
                                    watchText(tv, requirePercent = false, force = true, source = "ChargingInfoView/$tag")
                                    if (!tv.text.isNullOrEmpty()) {
                                        appendCurrent(tv, 30, true)
                                    }
                                } ?: logOnce("aod-time-missing:$tag", "ChargingInfoView($tag) time view not found")
                            }
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                        result
                    }
                    xlog("charging current: ChargingInfoView hooked ($tag)")
                }.onFailure { t ->
                    // The container class lives in the clock/AOD plugin on this
                    // build; a miss on the base classloader is expected.
                    if (t !is ClassNotFoundException && t !is NoClassDefFoundError) {
                        xlog("charging current: ChargingInfoView MISSING ($tag): $t")
                    }
                }
            }

            fun hookClockRule(loader: ClassLoader, tag: String) {
                runCatching {
                    val ruleClass = loader.loadClass(
                        "com.samsung.android.sdk.clockface.rule.ViewTextBatteryRule"
                    )
                    val onApply = ruleClass.getDeclaredMethod(
                        "onApply", android.widget.TextView::class.java
                    )
                    xposedModule.hook(onApply).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            if (result == true) {
                                val tv = chain.args[0] as? TextView
                                tv?.let { watchText(it, source = "ViewTextBatteryRule/$tag") }
                                val off = tv?.context?.getSystemService(PowerManager::class.java)
                                    ?.let { !it.isInteractive } ?: false
                                if (!off) {
                                    tv?.let(::appendCurrent)
                                }
                            }
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                        result
                    }
                    xlog("charging current: clock rule hooked ($tag)")
                }.onFailure { t ->
                    // ViewTextBatteryRule is not part of this build's SystemUI
                    // (One UI 8); the plugin path (FaceWidget/AOD) covers the
                    // battery text. An expected absence is not a failure, so
                    // this stays silent instead of logging an ERROR box.
                    if (t !is ClassNotFoundException && t !is NoClassDefFoundError) {
                        xlog("charging current: clock rule MISSING ($tag): $t")
                    }
                }
            }

            hookClockRule(classLoader, "systemui")

            // Hook PluginAODManager.setAODPlugin so ChargingInfoView is hooked as soon as
            // the AOD plugin loads (even before FaceWidgetContainerWrapper.initPlugin).
            runCatching {
                val pluginAodManager = classLoader.loadClass(
                    "com.android.systemui.doze.PluginAODManager"
                )
                val pluginAodInterface = classLoader.loadClass(
                    "com.android.systemui.plugins.aod.PluginAOD"
                )
                xposedModule.hook(
                    pluginAodManager.getDeclaredMethod("setAODPlugin", pluginAodInterface)
                ).intercept { chain ->
                    try {
                        chain.args.getOrNull(0)?.javaClass?.classLoader?.let { loader ->
                            hookChargingInfoView(loader, "PluginAOD")
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    chain.proceed()
                }
            }.onFailure { xlog("charging current: PluginAODManager hook failed: $it") }

            // The clockpack/AOD renderers arrive with the facewidget plugin,
            // long after process start. Hook the rule then too.
            runCatching {
                val wrapperClass = classLoader.loadClass(
                    "com.android.systemui.facewidget.plugin.FaceWidgetContainerWrapper"
                )
                wrapperClass.declaredMethods
                    .filter { it.name == "initPlugin" && it.parameterCount == 3 }
                    .forEach { method ->
                        xposedModule.hook(method).intercept { chain ->
                            val result = chain.proceed()
                            try {
                                val pluginLoader = chain.args.getOrNull(0)?.javaClass?.classLoader
                                if (pluginLoader != null) {
                                    if (!clockRulePluginHooked) {
                                        clockRulePluginHooked = true
                                        hookClockRule(pluginLoader, "plugin")
                                        hookChargingInfoView(pluginLoader, "FaceWidget")
                                    }
                                    if (!aodBatteryHooked) {
                                        aodBatteryHooked = true
                                        // AOD battery view: the % TextView is framework-owned
                                        // (loader gates can never match it), so resolve the
                                        // owning class via DexKit (owns getBatteryTextView &
                                        // setBatteryLevel) and hook its stable setBatteryLevel
                                        // entry plus the BatteryData updater when present.
                                        fun hookBatteryUpdate(m: java.lang.reflect.Method) {
                                            xposedModule.hook(m).intercept { c2 ->
                                                val r2 = c2.proceed()
                                                try {
                                                    val batteryView = runCatching {
                                                        m.declaringClass.cast(c2.thisObject)
                                                            ?.let {
                                                                it.reflect.call("getBatteryTextView") as? TextView
                                                            }
                                                    }.onFailure {
                                                        logOnce("aod-bv-err:${m.name}", "hookBatteryUpdate(${m.name}) failed: $it")
                                                    }.getOrNull() ?: return@intercept r2
                                                    findAodTimeView(batteryView)?.let {
                                                        // Estimated-time text has no '%', and is
                                                        // appended to unconditionally.
                                                        watchText(
                                                            it,
                                                            requirePercent = false,
                                                            force = true,
                                                            source = "AODBattery/${m.name}",
                                                        )
                                                        appendCurrent(it, 30, true)
                                                    }
                                                } catch (t: Throwable) {
                                                    xlog(t)
                                                }
                                                r2
                                            }
                                        }
                                        runCatching {
                                            // DexKit's native library is not loaded by SystemUI itself.
                                            System.loadLibrary("dexkit")
                                            org.luckypray.dexkit.DexKitBridge.create(pluginLoader, true).use { bridge ->
                                                val found = bridge.findClass {
                                                    matcher {
                                                        methods {
                                                            add { name = "getBatteryTextView" }
                                                            add { name = "setBatteryLevel" }
                                                        }
                                                    }
                                                }
                                                xlog("charging current: AOD battery owner candidates=${found.size} (${found.joinToString { it.name }})")
                                                val ownerClasses = found.mapNotNull {
                                                    runCatching { pluginLoader.loadClass(it.name) }.getOrNull()
                                                }.filter { cls ->
                                                    runCatching {
                                                        val getter = cls.getDeclaredMethod("getBatteryTextView")
                                                        TextView::class.java.isAssignableFrom(getter.returnType)
                                                    }.getOrDefault(false)
                                                }
                                                if (ownerClasses.isEmpty()) {
                                                    xlog("charging current: no AOD battery owner class survived filter")
                                                    return@use
                                                }
                                                var totalUpdaters = 0
                                                ownerClasses.forEach { ownerClass ->
                                                    val updaters = ownerClass.declaredMethods
                                                        .filter { m ->
                                                            (m.name == "setBatteryLevel" &&
                                                                m.parameterCount == 1 &&
                                                                m.parameterTypes[0] == Int::class.javaPrimitiveType) ||
                                                                (m.parameterCount == 1 &&
                                                                    m.parameterTypes[0].name.contains("BatteryData"))
                                                        }
                                                    updaters.forEach(::hookBatteryUpdate)
                                                    totalUpdaters += updaters.size
                                                }
                                                xlog("charging current: AOD battery updater hooked (classes=${ownerClasses.size}, methods=$totalUpdaters)")
                                            }
                                        }.onFailure {
                                            xlog("charging current: AOD battery DexKit failed: $it")
                                        }
                                    }
                                }
                            } catch (t: Throwable) {
                                xlog(t)
                            }
                            result
                        }
                    }
            }

            // The indication view writes its text once per indication. Watch that
            // view instead of hooking TextView.setText process-wide, which would
            // deoptimize a method every text set in SystemUI goes through.
            runCatching {
                xposedModule.hook(viewClass.getDeclaredMethod("onFinishInflate")).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        (chain.thisObject as? TextView)?.let {
                            watchText(it, source = "onFinishInflate")
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }.onFailure { xlog(it) }

            // Samsung sets indication text via switchIndication, which animates out and
            // later commits the text in setNextIndication(). Hook both class-specific
            // methods so we catch programmatically constructed views too.
            runCatching {
                val indicationClass = classLoader.loadClass(
                    "com.android.systemui.keyguard.KeyguardIndication"
                )
                val switchMethod = viewClass.getDeclaredMethod(
                    "switchIndication", CharSequence::class.java, indicationClass
                )
                xposedModule.hook(switchMethod).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        (chain.thisObject as? TextView)?.let {
                            watchText(it, source = "switchIndication")
                            appendCurrent(it)
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }.onFailure { xlog(it) }

            runCatching {
                val nextMethod = viewClass.getDeclaredMethod("setNextIndication")
                xposedModule.hook(nextMethod).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        (chain.thisObject as? TextView)?.let {
                            watchText(it, source = "setNextIndication")
                            appendCurrent(it)
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }.onFailure { xlog(it) }

            xlog("charging current hooks registered")
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    // Kills every slow-charging classification at the source: with the
    // slowly-threshold forced to zero, no wattage qualifies as slow, so the
    // lockscreen text, toasts, dialogs and icons never trigger — including
    // plugin-rendered AOD paths that read the same resource. Samsung also
    // flags slowness directly from the battery service (mSlowCharger == 2),
    // which bypasses the resource entirely and is cleared here too.
    context(xposedModule: XposedModule)
    fun suppressSlowChargingText() = afterAttachTry {
        try {
            val id = resources.getIdentifier(
                "config_chargingSlowlyThreshold", "integer", Package.SYSTEMUI
            )
            if (id == 0) {
                xlog("slow charging: threshold id not found")
                return@afterAttachTry
            }
            val method = android.content.res.Resources::class.java.getDeclaredMethod(
                "getInteger", Int::class.javaPrimitiveType
            )
            xposedModule.hook(method).intercept { chain ->
                if (chain.args[0] == id) 0 else chain.proceed()
            }
            xlog("slow charging warnings suppressed")
        } catch (t: Throwable) {
            xlog(t)
        }
        try {
            val statusClass = classLoader.loadClass(
                "com.android.systemui.statusbar.KeyguardBatteryStatus"
            )
            statusClass.declaredConstructors.forEach { ctor ->
                xposedModule.hook(ctor).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        chain.thisObject.reflect["mSlowCharger"] = 0
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
        // AOD picks its slow text when BatteryData.getBatteryChargingType()
        // returns 8. Those classes arrive with the facewidget plugin, so
        // resolve them lazily off its classloader.
        var aodSlowHooked = false
        runCatching {
            val wrapperClass = classLoader.loadClass(
                "com.android.systemui.facewidget.plugin.FaceWidgetContainerWrapper"
            )
            wrapperClass.declaredMethods
                .filter { it.name == "initPlugin" && it.parameterCount == 3 }
                .forEach { method ->
                    xposedModule.hook(method).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            if (!aodSlowHooked) {
                                aodSlowHooked = true
                                val pluginLoader =
                                    chain.args.getOrNull(0)?.javaClass?.classLoader
                                val batteryDataClass = pluginLoader?.loadClass(
                                    "com.samsung.android.uniform.widget.battery.BatteryData"
                                )
                                val getter = batteryDataClass?.getDeclaredMethod("getBatteryChargingType")
                                if (getter != null) {
                                    xposedModule.hook(getter).intercept { c2 ->
                                        val r2 = c2.proceed()
                                        if ((r2 as? Int) == 8) 0 else r2
                                    }
                                    xlog("slow charging: AOD battery type hooked")
                                }
                            }
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                        result
                    }
                }
        }
    }
}
