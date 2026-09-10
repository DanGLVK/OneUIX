package io.github.soclear.oneuix.hook

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XC_MethodReplacement.returnConstant
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedBridge.hookAllConstructors
import de.robv.android.xposed.XposedBridge.hookAllMethods
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.XposedHelpers.callMethod
import de.robv.android.xposed.XposedHelpers.callStaticMethod
import de.robv.android.xposed.XposedHelpers.findAndHookConstructor
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.getIntField
import android.graphics.Rect
import de.robv.android.xposed.XposedHelpers.getObjectField
import de.robv.android.xposed.XposedHelpers.getStaticObjectField
import de.robv.android.xposed.XposedHelpers.setBooleanField
import de.robv.android.xposed.XposedHelpers.setFloatField
import de.robv.android.xposed.XposedHelpers.setIntField
import de.robv.android.xposed.XposedHelpers.setObjectField
import de.robv.android.xposed.XposedHelpers.setStaticBooleanField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.ONE_UI_VERSION
import io.github.soclear.oneuix.data.Package
import io.github.soclear.oneuix.hook.util.TraditionalChineseCalendar
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt


object SystemUI {
    private const val TAG_EXPANDED = 0x7f010099

    enum class QsBar {
        MediaPlayer,
        NearbyDevicesAndDeviceControl,
        SecurityFooter,
        DataUsage,
        SmartViewAndModes,
    }

    fun hookFloatingFeatures(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val classLoader = loadPackageParam.classLoader
            val semFloatingFeatureClass = findClassIfExists(
                "com.samsung.android.feature.SemFloatingFeature",
                classLoader
            ) ?: return
            findAndHookMethod(
                semFloatingFeatureClass,
                "getString",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        when (param.args[0] as? String) {
                            "SEC_FLOATING_FEATURE_LOCKSCREEN_CONFIG_WALLPAPER_STYLE" -> {
                                param.result = "MOTION,VIDEO,ROTATABLE"
                            }
                            "SEC_FLOATING_FEATURE_LOCKSCREEN_CONFIG_POLICY_LIST" -> {
                                param.result = "bio_unlock_booster,ENABLE_DEFAULT_ROTATION"
                            }
                        }
                    }
                }
            )
        } catch (ignored: Throwable) {
        }
    }

    fun setStatusBarPaddingDp(loadPackageParam: LoadPackageParam, left: Float?, right: Float?) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || (left == null && right == null)) {
            return
        }
        try {
            val clazz = findClassIfExists(
                "com.android.systemui.statusbar.phone.IndicatorGardenAlgorithmCenterCutout",
                loadPackageParam.classLoader
            ) ?: return
            if (left != null) {
                findAndHookMethod(
                    clazz,
                    "calculateLeftPadding",
                    object : XC_MethodReplacement() {
                        override fun replaceHookedMethod(param: MethodHookParam): Int {
                            val inputProperties =
                                getObjectField(param.thisObject, "inputProperties")
                            val density = getObjectField(inputProperties, "density") as Float
                            return (left * density).roundToInt()
                        }
                    }
                )
            }
            if (right != null) {
                findAndHookMethod(
                    clazz,
                    "calculateRightPadding",
                    object : XC_MethodReplacement() {
                        override fun replaceHookedMethod(param: MethodHookParam): Int {
                            val inputProperties =
                                getObjectField(param.thisObject, "inputProperties")
                            val density = getObjectField(inputProperties, "density") as Float
                            return (right * density).roundToInt()
                        }
                    }
                )
            }
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun setBatteryIconScale(
        loadPackageParam: LoadPackageParam,
        widthScale: Float?,
        heightScale: Float?
    ) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || (widthScale == null && heightScale == null)) return
        try {
            val batteryMeterViewClass = findClassIfExists(
                "com.android.systemui.battery.BatteryMeterView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                batteryMeterViewClass,
                "scaleBatteryMeterViewsLegacy",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val mBatteryIconView =
                            getObjectField(param.thisObject, "mBatteryIconView") as ImageView
                        mBatteryIconView.layoutParams = mBatteryIconView.layoutParams.apply {
                            if (widthScale != null) {
                                width = (width * widthScale).roundToInt()
                            }
                            if (heightScale != null) {
                                height = (height * heightScale).roundToInt()
                            }
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun hideBatteryPercentageSign(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            return
        }
        try {
            val batteryMeterViewClass = findClassIfExists(
                "com.android.systemui.battery.BatteryMeterView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                batteryMeterViewClass,
                "updatePercentText",
                object : XC_MethodHook() {
                    @SuppressLint("SetTextI18n")
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val textView =
                            getObjectField(param.thisObject, "mBatteryPercentView") as? TextView
                                ?: return
                        val level = getIntField(param.thisObject, "mLevel")
                        textView.text = level.toString()
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun showBluetoothConnectedIcon(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val className = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
            } else {
                "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
            }

            val clazz = findClassIfExists(className, loadPackageParam.classLoader) ?: return
            XposedBridge.hookAllConstructors(clazz, object : XC_MethodHook() {
                @Suppress("UNCHECKED_CAST")
                override fun afterHookedMethod(param: MethodHookParam) {
                    val mSystemIconsAllowList = getObjectField(param.thisObject, "mSystemIconsAllowList") as ArrayList<String>
                    if (!mSystemIconsAllowList.contains("bluetooth_connected")) {
                        mSystemIconsAllowList.add("bluetooth_connected")
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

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

    fun supportOutdoorMode(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return

        fun outdoorModeRowTag() = "io.github.soclear.oneuix.outdoor_mode_row"

        fun isOutdoorModeEnabled(context: Context): Boolean {
            return (callStaticMethod(
                android.provider.Settings.System::class.java,
                "getIntForUser",
                context.contentResolver,
                "display_outdoor_mode",
                0,
                -2
            ) as Int) != 0
        }

        fun setOutdoorModeEnabled(context: Context, enabled: Boolean) {
            callStaticMethod(
                android.provider.Settings.System::class.java,
                "putIntForUser",
                context.contentResolver,
                "display_outdoor_mode",
                if (enabled) 1 else 0,
                -2
            )
        }

        @SuppressLint("DiscouragedApi")
        fun addOutdoorModeRow(
            context: Context,
            detailView: ViewGroup,
            switchPreferenceClass: Class<*>
        ) {
            try {
                val outdoorContainer = callStaticMethod(
                    switchPreferenceClass,
                    "inflateSwitch",
                    context,
                    detailView
                ) as View
                outdoorContainer.tag = outdoorModeRowTag()

                val res = context.resources
                val titleId = res.getIdentifier(
                    "sec_brightness_outdoor_mode_title",
                    "string",
                    Package.SYSTEMUI
                )
                val summaryId = res.getIdentifier(
                    "sec_brightness_outdoor_mode_summary",
                    "string",
                    Package.SYSTEMUI
                )
                val titleViewId = res.getIdentifier("title", "id", Package.SYSTEMUI)
                val summaryViewId = res.getIdentifier("title_summary", "id", Package.SYSTEMUI)
                val switchViewId = res.getIdentifier("title_switch", "id", Package.SYSTEMUI)
                if (titleId == 0 || titleViewId == 0 || switchViewId == 0) return

                outdoorContainer.findViewById<TextView>(titleViewId)?.text =
                    res.getString(titleId)

                outdoorContainer.findViewById<TextView>(summaryViewId)?.apply {
                    text = if (summaryId != 0) res.getString(summaryId) else ""
                    visibility = if (summaryId != 0) View.VISIBLE else View.GONE
                }

                val outdoorSwitch: CompoundButton? = outdoorContainer.findViewById(switchViewId)
                outdoorSwitch?.isChecked = isOutdoorModeEnabled(context)
                outdoorSwitch?.setOnCheckedChangeListener { _, isChecked ->
                    setOutdoorModeEnabled(context, isChecked)
                }
                outdoorContainer.setOnClickListener {
                    val switch = outdoorSwitch ?: return@setOnClickListener
                    switch.isChecked = !switch.isChecked
                }

                // Keep the row directly below Samsung's Adaptive brightness row.
                val index = minOf(2, detailView.childCount)
                detailView.addView(outdoorContainer, index)
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        try {
            val switchPreferenceClass = findClassIfExists(
                "com.android.systemui.qs.SecQSSwitchPreference",
                loadPackageParam.classLoader
            ) ?: return
            (findClassIfExists(
                "com.android.systemui.settings.brightness.BrightnessDetailAdapter",
                loadPackageParam.classLoader
            ) ?: findClassIfExists(
                "com.android.systemui.settings.brightness.BrightnessDetail\$1",
                loadPackageParam.classLoader
            ))?.let { brightnessDetailClass ->
                findAndHookMethod(
                    brightnessDetailClass,
                    "createDetailView",
                    Context::class.java,
                    View::class.java,
                    ViewGroup::class.java,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val detailView = param.result as? ViewGroup ?: return
                            if (detailView.findViewWithTag<View>(outdoorModeRowTag()) != null) return
                            val context = param.args[0] as Context
                            addOutdoorModeRow(context, detailView, switchPreferenceClass)
                        }
                    }
                )
            }
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun hideDeviceControlQsTile(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT != Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) return
        try {
            val qsTileHostClass = findClassIfExists(
                "com.android.systemui.qs.QSTileHost",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                qsTileHostClass,
                "createTile",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (param.args[0] == "DeviceControl") {
                            param.result = null
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hideSmartViewQsTile(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT != Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) return
        try {
            val qsTileHostClass = findClassIfExists(
                "com.android.systemui.qs.QSTileHost",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                qsTileHostClass,
                "createTile",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (param.args[0] == "custom(com.samsung.android.smartmirroring/.tile.SmartMirroringTile)") {
                            param.result = null
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    // related classes: BarFactory BarController  BarOrderInteractor
    fun hideQsBar(loadPackageParam: LoadPackageParam, qsBarSet: Set<QsBar>) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            qsBarSet.isEmpty() ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) {
            return
        }

        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val view = getObjectField(param.thisObject, "mBarRootView") as View?
                view?.visibility = View.GONE
            }
        }

        if (QsBar.NearbyDevicesAndDeviceControl in qsBarSet && ONE_UI_VERSION < 80500) {
            try {
                if (loadPackageParam.appInfo.targetSdkVersion >= Build.VERSION_CODES.BAKLAVA) {
                    val bottomLargeTileBarClass = findClassIfExists(
                        "com.android.systemui.qs.bar.BottomLargeTileBar",
                        loadPackageParam.classLoader
                    ) ?: return
                    findAndHookMethod(
                        bottomLargeTileBarClass,
                        "showBar",
                        Boolean::class.javaPrimitiveType,
                        callback
                    )
                } else {
                    val largeTileBarClass = findClassIfExists(
                        "com.android.systemui.qs.bar.LargeTileBar",
                        loadPackageParam.classLoader
                    ) ?: return
                    findAndHookMethod(
                        largeTileBarClass,
                        "updateLayout",
                        LinearLayout::class.java,
                        object : XC_MethodHook() {
                            override fun afterHookedMethod(param: MethodHookParam) {
                                val string = getObjectField(param.thisObject, "TAG") as String
                                if (string == "BottomLargeTileBar") {
                                    val view =
                                        getObjectField(param.thisObject, "mBarRootView") as View?
                                    view?.visibility = View.GONE
                                }
                            }
                        }
                    )
                }
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        if (QsBar.MediaPlayer in qsBarSet && ONE_UI_VERSION < 80500) {
            try {
                val qsMediaPlayerBarClass = findClassIfExists(
                    "com.android.systemui.qs.bar.QSMediaPlayerBar",
                    loadPackageParam.classLoader
                ) ?: return
                findAndHookMethod(
                    qsMediaPlayerBarClass,
                    "inflateViews",
                    ViewGroup::class.java,
                    callback
                )
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        if (QsBar.SecurityFooter in qsBarSet) {
            try {
                if (ONE_UI_VERSION >= 80500) {
                    findClassIfExists(
                        "com.android.systemui.samsung.quicksetting.ui.banner.BottomBannerViewModel\$1\$1",
                        loadPackageParam.classLoader
                    )?.let { bottomBannerTransformClass ->
                        hookAllMethods(
                            bottomBannerTransformClass,
                            "invoke",
                            object : XC_MethodHook() {
                                override fun beforeHookedMethod(param: MethodHookParam) {
                                    if (param.args.getOrNull(1) is Boolean) {
                                        param.args[1] = false
                                    }
                                }
                            }
                        )
                    }
                } else if (loadPackageParam.appInfo.targetSdkVersion >= Build.VERSION_CODES.BAKLAVA) {
                    val barItemImplClass = findClassIfExists(
                        "com.android.systemui.qs.bar.BarItemImpl",
                        loadPackageParam.classLoader
                    ) ?: return
                    findAndHookMethod(
                        barItemImplClass,
                        "showBar",
                        Boolean::class.javaPrimitiveType,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                val tag = getObjectField(param.thisObject, "TAG")
                                if (tag == "SecurityFooterBar") {
                                    param.args[0] = false
                                }
                            }
                        }
                    )
                } else {
                    val securityFooterBarClass = findClassIfExists(
                        "com.android.systemui.qs.bar.SecurityFooterBar",
                        loadPackageParam.classLoader
                    ) ?: return
                    findAndHookMethod(
                        securityFooterBarClass,
                        "onVisibilityChanged",
                        Int::class.javaPrimitiveType,
                        callback
                    )
                }
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        if (QsBar.DataUsage in qsBarSet) {
            try {
                if (ONE_UI_VERSION >= 80500) {
                    findClassIfExists(
                        "com.android.systemui.samsung.quicksetting.ui.banner.BottomBannerViewModel\$1\$1",
                        loadPackageParam.classLoader
                    )?.let { bottomBannerTransformClass ->
                        hookAllMethods(
                            bottomBannerTransformClass,
                            "invoke",
                            object : XC_MethodHook() {
                                override fun beforeHookedMethod(param: MethodHookParam) {
                                    if (param.args.getOrNull(2) is Boolean) {
                                        param.args[2] = false
                                    }
                                }
                            }
                        )
                    }
                } else {
                    val dataUsageBarClass = findClassIfExists(
                        "com.android.systemui.qs.bar.DataUsageBar",
                        loadPackageParam.classLoader
                    ) ?: return
                    findAndHookMethod(
                        dataUsageBarClass,
                        "isAvailable",
                        returnConstant(false)
                    )
                }
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        if (QsBar.SmartViewAndModes in qsBarSet && ONE_UI_VERSION < 80500) {
            try {
                val barItemImplClass = findClassIfExists(
                    "com.android.systemui.qs.bar.BarItemImpl",
                    loadPackageParam.classLoader
                ) ?: return
                findAndHookMethod(
                    barItemImplClass,
                    "showBar",
                    Boolean::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val tag = getObjectField(param.thisObject, "TAG")
                            if (tag == "SmartViewLargeTileBar") {
                                param.args[0] = false
                            }
                        }
                    }
                )
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }

        // 横屏
        try {
            if (ONE_UI_VERSION >= 80500) return
            val nearbyDevicesAndDeviceControl = QsBar.NearbyDevicesAndDeviceControl in qsBarSet
            val smartViewAndModes = QsBar.SmartViewAndModes in qsBarSet
            if (!nearbyDevicesAndDeviceControl && !smartViewAndModes) {
                return
            }
            val topLargeTileBarClass = findClassIfExists(
                "com.android.systemui.qs.bar.TopLargeTileBar",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                topLargeTileBarClass,
                "addTile",
                "com.android.systemui.qs.SecQSPanelControllerBase\$TileRecord",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val tile = getObjectField(param.args[0], "tile")
                        val tileSpec = callMethod(tile, "getTileSpec")
                        val flag = when (tileSpec) {
                            "DeviceControl" if nearbyDevicesAndDeviceControl -> true
                            "custom(com.samsung.android.mydevice/.quicksettings.MyDeviceTileService)" if nearbyDevicesAndDeviceControl -> true
                            "custom(com.samsung.android.smartmirroring/.tile.SmartMirroringTile)" if smartViewAndModes -> true
                            "custom(com.samsung.android.app.routines/.LifestyleModeTile)" if smartViewAndModes -> true
                            else -> false
                        }
                        if (flag) {
                            param.result = null
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun alwaysExpandQsTileChunk(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM ||
            ONE_UI_VERSION >= 80500
        ) return
        try {
            val tileChunkLayoutBarClass = findClassIfExists(
                "com.android.systemui.qs.bar.TileChunkLayoutBar",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                tileChunkLayoutBarClass,
                "setContainerHeight",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = getObjectField(param.thisObject, "mContainerExpandedHeight")
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }

        try {
            val tileChunkLayoutBarClass = findClassIfExists(
                "com.android.systemui.qs.bar.TileChunkLayoutBar",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                tileChunkLayoutBarClass,
                "inflateViews",
                ViewGroup::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val scrollIndicator = getObjectField(
                            param.thisObject,
                            "mScrollIndicatorClickContainer"
                        ) as View
                        scrollIndicator.visibility = View.GONE
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun alwaysShowTimeDateOnQs(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM ||
            ONE_UI_VERSION >= 80500
        ) return
        try {
            // 单独
            val panelTransitionAnimatorClass = findClassIfExists(
                "com.android.systemui.qs.animator.PanelTransitionAnimator",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                panelTransitionAnimatorClass,
                "setQs",
                "com.android.systemui.plugins.qs.QS",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (loadPackageParam.appInfo.targetSdkVersion >= Build.VERSION_CODES.BAKLAVA) {
                            setObjectField(param.thisObject, "clockDateContainer", null)
                            return
                        }
                        val context = getObjectField(param.thisObject, "context") as Context
                        setObjectField(param.thisObject, "clockDateContainer", View(context))
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }

        try {
            // 两者
            val callback = object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    val mContext = getObjectField(param.thisObject, "mContext") as Context
                    setObjectField(param.thisObject, "mClockDateContainer", View(mContext))
                }
            }
            val legacyQsExpandAnimatorClass = findClassIfExists(
                "com.android.systemui.qs.animator.LegacyQsExpandAnimator",
                loadPackageParam.classLoader
            )
            val qsExpandAnimatorClass = findClassIfExists(
                "com.android.systemui.qs.animator.QsExpandAnimator",
                loadPackageParam.classLoader
            )

            if (loadPackageParam.appInfo.targetSdkVersion >= Build.VERSION_CODES.BAKLAVA) {
                legacyQsExpandAnimatorClass?.let {
                    findAndHookMethod(
                        it,
                        "updateViews\$2",
                        callback
                    )
                }
            } else {
                qsExpandAnimatorClass?.let {
                    findAndHookMethod(
                        it,
                        "updateViews",
                        callback
                    )
                }
            }
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun setQsClockStyle(
        loadPackageParam: LoadPackageParam,
        monospaced: Boolean,
        modifyTextSize: Boolean,
        textSize: Float
    ) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || (!monospaced && !modifyTextSize)) {
            return
        }
        // 布局见 res/layout/sec_qqs_date_buttons.xml
        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val clockView = getObjectField(param.thisObject, "mClockView") as TextView
                // 启用 tabular (等宽) 数字: 'tnum' 1
                // 禁用 proportional (不等宽) 数字: 'pnum' 0
                if (monospaced) {
                    clockView.fontFeatureSettings = "'tnum' 1, 'pnum' 0"
                }
                if (modifyTextSize) {
                    clockView.textSize = textSize

                    val density = clockView.context.resources.displayMetrics.density
                    // 15sp 到 70sp
                    val ratio = 0.00218181f * textSize * textSize + 0.16727272f * textSize
                    val padding = -(density * ratio).roundToInt()
                    clockView.apply {
                        setPadding(paddingLeft, padding, paddingRight, padding)
                    }
                }
            }
        }
        try {
            val secQuickStatusBarHeaderClass = findClassIfExists(
                "com.android.systemui.qs.SecQuickStatusBarHeader",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                secQuickStatusBarHeaderClass,
                "onFinishInflate",
                callback
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun updateStatusBarClockEverySecond(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        // 每秒更新
        val qsClockQuickStarHelperClass = findClassIfExists(
            "com.android.systemui.statusbar.policy.QSClockQuickStarHelper",
            loadPackageParam.classLoader
        )
        qsClockQuickStarHelperClass?.let {
            findAndHookMethod(
                it,
                "updateSecondsClockHandler",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val mSecondsHandler = getObjectField(param.thisObject, "mSecondsHandler")
                        if (mSecondsHandler != null) return
                        val looper = Looper.myLooper() ?: return
                        val handler = Handler(looper)
                        setObjectField(param.thisObject, "mSecondsHandler", handler)
                        val mSecondTick =
                            getObjectField(param.thisObject, "mSecondTick") as Runnable
                        handler.post(mSecondTick)
                    }
                }
            )
        }

        // 数字字体等宽
        val qsClockIndicatorViewControllerClass = findClassIfExists(
            "com.android.systemui.statusbar.policy.QSClockIndicatorViewController",
            loadPackageParam.classLoader
        )
        qsClockIndicatorViewControllerClass?.let {
            findAndHookMethod(
                it,
                "onViewAttached",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val clockTextView = getObjectField(param.thisObject, "view") as TextView
                        clockTextView.fontFeatureSettings = "tnum"
                    }
                }
            )
        }
    }

    fun setStatusBarClockFormat(loadPackageParam: LoadPackageParam, format: String) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        val dateTimeFormatter = try {
            DateTimeFormatter.ofPattern(format)
        } catch (_: Throwable) {
            DateTimeFormatter.ofPattern("HH:mm")
        }
        setStatusBarClockText(loadPackageParam) {
            dateTimeFormatter.format(LocalDateTime.now())
        }
    }

    fun setStatusBarClockText(loadPackageParam: LoadPackageParam, block: () -> String) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        val callback = object : XC_MethodReplacement() {
            override fun replaceHookedMethod(param: MethodHookParam): Any? {
                val clockTextView = param.thisObject as TextView
                val dateTime = block()
                clockTextView.text = dateTime
                clockTextView.contentDescription = dateTime
                return null
            }
        }
        try {
            val qsClockIndicatorViewClass = findClassIfExists(
                "com.android.systemui.statusbar.policy.QSClockIndicatorView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                qsClockIndicatorViewClass,
                "notifyTimeChanged",
                "com.android.systemui.statusbar.policy.QSClockBellSound",
                callback
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hideSecureFolderStatusBarIcon(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        val callback = object : XC_MethodHook() {
            override fun beforeHookedMethod(param: MethodHookParam) {
                if (param.args[0] == "managed_profile") {
                    param.result = null
                }
            }
        }

        try {
            val statusBarIconControllerImplClass = findClassIfExists(
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl",
                loadPackageParam.classLoader
            ) ?: findClassIfExists(
                "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl",
                loadPackageParam.classLoader
            ) ?: return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                findAndHookMethod(
                    statusBarIconControllerImplClass,
                    "setIcon",
                    String::class.java,
                    "com.android.systemui.statusbar.phone.StatusBarIconHolder",
                    callback
                )
            } else {
                findAndHookMethod(
                    statusBarIconControllerImplClass,
                    "setIcon",
                    String::class.java,
                    Int::class.javaPrimitiveType,
                    CharSequence::class.java,
                    callback
                )
            }
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun restoreBluetoothStatusBarIcon(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val statusBarIconControllerImplClass = findClassIfExists(
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl",
                loadPackageParam.classLoader
            ) ?: findClassIfExists(
                "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                statusBarIconControllerImplClass,
                "hideBySimplification",
                "com.android.systemui.statusbar.phone.ui.IconManager",
                String::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val slot = param.args[1] as? String ?: return
                        if (slot == "bluetooth" || slot == "bluetooth_connected") {
                            param.result = false
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun setStatusBarMaxNotificationIcons(loadPackageParam: LoadPackageParam, max: Int) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            max < 0 ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) return

        val notificationIconContainerClass = findClassIfExists(
            "com.android.systemui.statusbar.phone.NotificationIconContainer",
            loadPackageParam.classLoader
        )

        if (ONE_UI_VERSION >= 80500) {
            notificationIconContainerClass?.let {
                try {
                    findAndHookMethod(
                        it,
                        "shouldForceOverflow",
                        Int::class.javaPrimitiveType,
                        Float::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType,
                        object : XC_MethodHook() {
                            override fun beforeHookedMethod(param: MethodHookParam) {
                                param.args[2] = max
                            }
                        }
                    )
                } catch (t: Throwable) {
                    XposedBridge.log(t)
                }
            }

            try {
                val notificationIconContainerStatusBarViewModelClass = findClassIfExists(
                    "com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerStatusBarViewModel",
                    loadPackageParam.classLoader
                ) ?: return
                hookAllConstructors(
                    notificationIconContainerStatusBarViewModelClass,
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            setIntField(param.thisObject, "maxIcons", Int.MAX_VALUE)
                        }
                    }
                )
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
            return
        }
        notificationIconContainerClass?.let {
            try {
                findAndHookMethod(
                    it,
                    "shouldForceOverflow",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Float::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            param.args[3] = max
                        }
                    }
                )

                findAndHookMethod(
                    it,
                    "initResources",
                    object : XC_MethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            setIntField(param.thisObject, "mMaxStaticIcons", Int.MAX_VALUE)
                        }
                    }
                )
            } catch (t: Throwable) {
                XposedBridge.log(t)
            }
        }
    }


    fun doubleTapStatusBarToSleep(loadPackageParam: LoadPackageParam) {
        val callback = object : XC_MethodHook() {
            var lastTapTime = 0L

            override fun beforeHookedMethod(param: MethodHookParam) {
                val event = param.args[0] as MotionEvent
                if (event.action != MotionEvent.ACTION_DOWN) {
                    return
                }
                val currentTime = System.nanoTime()
                val interval = currentTime - lastTapTime
                if (interval in 40_000_000L..300_000_000L) {
                    lastTapTime = 0L
                    val view = param.thisObject as View
                    lockScreen(view.context)
                    param.result = true
                } else {
                    lastTapTime = currentTime
                }
            }

            fun lockScreen(context: Context) {
                val powerManager = context.getSystemService(PowerManager::class.java)
                callMethod(powerManager, "goToSleep", SystemClock.uptimeMillis())
            }
        }
        try {
            val phoneStatusBarViewClass = findClassIfExists(
                "com.android.systemui.statusbar.phone.PhoneStatusBarView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                phoneStatusBarViewClass,
                "onTouchEvent",
                MotionEvent::class.java,
                callback
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun hideLockscreenStatusBar(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val keyguardStatusBarViewClass = findClassIfExists(
                "com.android.systemui.statusbar.phone.KeyguardStatusBarView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                keyguardStatusBarViewClass,
                "setVisibility",
                Int::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = View.GONE
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun showTraditionalChineseDateOnQS(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) return
        try {
            val qsShortenDateClass = findClassIfExists(
                "com.android.systemui.statusbar.policy.QSShortenDate",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookConstructor(
                qsShortenDateClass,
                Context::class.java,
                AttributeSet::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val textView = param.thisObject as TextView
                        textView.apply {
                            isSingleLine = false
                            setLines(2)
                            ellipsize = null
                            setPadding(paddingLeft, -10, paddingRight, -10)
                            setLineSpacing(0f, 0.8f)
                            val density = context.resources.displayMetrics.density
                            translationY = -10 * density
                        }
                    }
                }
            )
            findAndHookMethod(
                qsShortenDateClass,
                "notifyTimeChanged",
                "com.android.systemui.statusbar.policy.QSClockBellSound",
                object : XC_MethodReplacement() {
                    var previousDate = ""
                    var result = ""
                    override fun replaceHookedMethod(param: MethodHookParam): Any? {
                        val shortDateText = getObjectField(param.args[0], "ShortDateText") as String
                        if (shortDateText != previousDate) {
                            previousDate = shortDateText
                            result = "$shortDateText\n${TraditionalChineseCalendar.getMonthAndDay()}"
                        }
                        val dateTextView = param.thisObject as TextView
                        if (dateTextView.text != result) {
                            dateTextView.text = result
                        }
                        return null
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun addVolumeProgressToQsBar(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM ||
            ONE_UI_VERSION >= 80500
        ) return
        var textView: TextView? = null

        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                try {
                    val slider = getObjectField(param.thisObject, "mSlider") as View
                    val sliderParent = slider.parent as FrameLayout
                    textView = TextView(sliderParent.context).apply {
                        setTextColor(Color.WHITE)
                        val volumeSeekBar = getObjectField(param.thisObject, "mVolumeSeekBar")
                        val progress = getIntField(volumeSeekBar, "progress")
                        text = progress.toString()
                    }
                    val layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                        marginEnd = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP,
                            8.0f,
                            sliderParent.context.resources.displayMetrics
                        ).roundToInt()
                    }
                    sliderParent.addView(textView, layoutParams)
                } catch (t: Throwable) {
                    XposedBridge.log(t)
                }
            }
        }

        try {
            val volumeBarClass = findClassIfExists(
                "com.android.systemui.qs.bar.VolumeBar",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                volumeBarClass,
                "inflateViews",
                ViewGroup::class.java,
                callback
            )
            val volumeSeekbarChangeListenerClass = findClassIfExists(
                "com.android.systemui.qs.bar.VolumeToggleSeekBar\$VolumeSeekbarChangeListener",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                volumeSeekbarChangeListenerClass,
                "onProgressChanged",
                SeekBar::class.java,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        textView?.text = param.args[1].toString()
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun addBrightnessProgressToQsBar(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM ||
            ONE_UI_VERSION >= 80500
        ) return
        val textViewList = mutableListOf<TextView>()

        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                try {
                    val view = getObjectField(param.thisObject, "mView")
                    val slider = getObjectField(view, "mSlider") as View
                    val frameLayout = slider.parent as FrameLayout

                    val textView = TextView(frameLayout.context).apply {
                        setTextColor(Color.WHITE)
                    }
                    val layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                        marginEnd = TypedValue.applyDimension(
                            TypedValue.COMPLEX_UNIT_DIP,
                            8.0f,
                            frameLayout.context.resources.displayMetrics
                        ).roundToInt()
                    }
                    textViewList.add(textView)
                    frameLayout.addView(textView, layoutParams)
                } catch (t: Throwable) {
                    XposedBridge.log(t)
                }
            }
        }

        try {
            val brightnessSliderControllerClass = findClassIfExists(
                "com.android.systemui.settings.brightness.BrightnessSliderController",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                brightnessSliderControllerClass,
                "onViewAttached",
                callback
            )

            val brightnessSliderController2Class = findClassIfExists(
                "com.android.systemui.settings.brightness.BrightnessSliderController\$2",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                brightnessSliderController2Class,
                "onProgressChanged",
                SeekBar::class.java,
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val progress = param.args[1].toString()
                        textViewList.forEach {
                            it.text = progress
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hideAODStatusBar(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) {
            return
        }
        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                try {
                    val batteryView = getObjectField(param.thisObject, "mView") as View
                    if (batteryView.tag == "PluginFaceWidgetManager") {
                        val parentView = batteryView.parent.parent as View
                        parentView.visibility = View.GONE
                    }
                } catch (t: Throwable) {
                    XposedBridge.log(t)
                }
            }
        }
        try {
            val batteryMeterViewControllerClass = findClassIfExists(
                "com.android.systemui.battery.BatteryMeterViewController",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                batteryMeterViewControllerClass,
                "onViewAttached",
                callback
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun aodLockSupportLunar(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return

        val callback = object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (param.args[0] == "CscFeature_Calendar_EnableLocalHolidayDisplay") {
                    param.result = "CHINA"
                }
            }
        }

        try {
            findAndHookMethod(
                "com.samsung.android.feature.SemCscFeature",
                loadPackageParam.classLoader,
                "getString",
                String::class.java,
                String::class.java,
                callback
            )

            findAndHookMethod(
                "com.samsung.android.feature.SemCscFeature",
                loadPackageParam.classLoader,
                "getString",
                String::class.java,
                callback
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun disableNotificationGrouping(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val statusBarNotificationClass = findClassIfExists(
                "android.service.notification.StatusBarNotification",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                statusBarNotificationClass,
                "isGroup",
                returnConstant(false)
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
        // isGroup()=false lets children show individually, but the group summary
        // (FLAG_GROUP_SUMMARY) leaks through as a standalone entry whose dismissal
        // clears all the app's notifications. Filter it out of the shade list
        // while keeping it in NotifCollection so lifecycle events stay consistent.
        try {
            val shadeListBuilderClass = findClassIfExists(
                "com.android.systemui.statusbar.notification.collection.ShadeListBuilder",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                shadeListBuilderClass,
                "applyFilters",
                "com.android.systemui.statusbar.notification.collection.NotificationEntry",
                Long::class.javaPrimitiveType,
                List::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val entry = param.args[0] ?: return
                            val sbn = getObjectField(entry, "mSbn") ?: return
                            val notification = callMethod(sbn, "getNotification") ?: return
                            if (callMethod(notification, "isGroupSummary") as Boolean) {
                                param.result = true
                            }
                        } catch (t: Throwable) {
                            XposedBridge.log(t)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hideOngoingActivityMedia(loadPackageParam: LoadPackageParam, packages: Set<String>) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || packages.isEmpty()) return
        try {
            val legacyMediaDataManagerImplClass = findClassIfExists(
                "com.android.systemui.media.controls.domain.pipeline.LegacyMediaDataManagerImpl",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                legacyMediaDataManagerImplClass,
                "onNotificationAdded",
                String::class.java,
                "android.service.notification.StatusBarNotification",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        try {
                            val sbn = param.args[1] ?: return
                            val packageName = callMethod(sbn, "getPackageName") as String
                            if (packageName in packages) {
                                param.result = null
                            }
                        } catch (t: Throwable) {
                            XposedBridge.log(t)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun setCustomCarrierName(loadPackageParam: LoadPackageParam, carrierName: String) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val carrierTextManagerClass = findClassIfExists(
                "com.android.keyguard.CarrierTextManager",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                carrierTextManagerClass,
                "postToCallback",
                "com.android.keyguard.CarrierTextManager\$CarrierTextCallbackInfo",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val carrierTextCallbackInfo = param.args[0] ?: return
                        runCatching { setObjectField(carrierTextCallbackInfo, "carrierText", carrierName) }
                        runCatching { setObjectField(carrierTextCallbackInfo, "carrierTextShort", carrierName) }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun hookQSCarrierText(loadPackageParam: LoadPackageParam, customLabel: String) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return

        try {
            val shadeCarrierClass = findClassIfExists(
                "com.android.systemui.shade.carrier.ShadeCarrier",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                shadeCarrierClass,
                "setCarrierText",
                CharSequence::class.java,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val view = param.thisObject as View
                        val context = view.context

                        val isAirplaneMode = Settings.Global.getInt(
                            context.contentResolver,
                            Settings.Global.AIRPLANE_MODE_ON, 0
                        ) != 0

                        if (isAirplaneMode) {
                            param.args[0] = "$customLabel (Offline)"
                        } else {
                            param.args[0] = customLabel
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log("QS ShadeCarrier Hook Error: ${t.message}")
        }
    }

    fun hideQsLabels(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val qsPanelHostClass = findClassIfExists(
                "com.android.systemui.qs.QSPanelHost",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                qsPanelHostClass,
                "createTileView",
                "com.android.systemui.plugins.qs.QSTile",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val mType = getIntField(param.thisObject, "mType")
                        if (mType == 0) { // Expanded panel
                            val tileView = param.result as View?
                            tileView?.setTag(TAG_EXPANDED, true)
                        }
                    }
                }
            )

            val secQSCommonTileViewClass = findClassIfExists(
                "com.android.systemui.qs.tileimpl.SecQSCommonTileView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                secQSCommonTileViewClass,
                "handleStateChanged",
                "com.android.systemui.plugins.qs.QSTile\$State",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val parentView = getObjectField(param.thisObject, "parentView") as View?

                        if (parentView == null || parentView.getTag(TAG_EXPANDED) == null) return

                        val className = parentView.javaClass.name
                        if (className.contains("LargeTileView")) {
                            return
                        }

                        val label = getObjectField(param.thisObject, "label") as TextView?
                        label?.visibility = View.GONE

                        val secondLine = getObjectField(param.thisObject, "secondLine") as TextView?
                        secondLine?.visibility = View.GONE

                        val labelContainer =
                            getObjectField(param.thisObject, "labelContainer") as View?
                        labelContainer?.apply {
                            visibility = View.GONE
                            layoutParams?.let { lp ->
                                lp.height = 0
                                layoutParams = lp
                            }
                        }

                        if (parentView is LinearLayout) {
                            parentView.gravity = Gravity.CENTER
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun disableDeviceControlUiOverride(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val controlsListingControllerImplClass = findClassIfExists(
                "com.android.systemui.controls.management.ControlsListingControllerImpl",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                controlsListingControllerImplClass,
                "updateServices",
                MutableList::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val list = param.args[0] as? List<*> ?: return
                        for (controlsServiceInfo in list) {
                            if (controlsServiceInfo == null) continue
                            setObjectField(controlsServiceInfo, "panelActivity", null)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun enableNotificationExpansionAnimation(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return

        try {
            val centralSurfacesImplClass = findClassIfExists(
                "com.android.systemui.statusbar.phone.CentralSurfacesImpl",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                centralSurfacesImplClass,
                "shouldAnimateLaunch",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodReplacement() {
                    override fun replaceHookedMethod(param: MethodHookParam): Any {
                        return true
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }

        try {
            val notificationEffectClass = findClassIfExists(
                "com.android.systemui.edgelighting.effect.container.NotificationEffect",
                loadPackageParam.classLoader
            )

            if (notificationEffectClass != null) {
                findAndHookMethod(
                    notificationEffectClass,
                    "launchPendingIntent",
                    object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val effectView = param.thisObject as View
                            val pendingIntent =
                                getObjectField(effectView, "mPendingIntent") as? PendingIntent
                                    ?: return
                            val morphView =
                                getObjectField(effectView, "mMorphView") as? View ?: return

                            try {
                                val dependencyClass = findClassIfExists(
                                    "com.android.systemui.Dependency",
                                    loadPackageParam.classLoader
                                ) ?: return
                                val activityStarterClass = findClassIfExists(
                                    "com.android.systemui.plugins.ActivityStarter",
                                    loadPackageParam.classLoader
                                ) ?: return

                                val activityStarter =
                                    callStaticMethod(dependencyClass, "get", activityStarterClass)

                                val controllerClass = findClassIfExists(
                                    "com.android.systemui.animation.ActivityTransitionAnimator\$Controller",
                                    loadPackageParam.classLoader
                                ) ?: return

                                val controller = callStaticMethod(
                                    controllerClass,
                                    "fromView",
                                    morphView,
                                    null
                                )

                                if (controller != null) {
                                    callMethod(
                                        activityStarter,
                                        "startPendingIntentWithAction",
                                        pendingIntent,
                                        null, // OnClick Runnable
                                        controller
                                    )
                                    param.result = null
                                }
                            } catch (e: Exception) {
                                XposedBridge.log("OneUIX: Failed to redirect Brief launch: $e")
                            }
                        }
                    })
            }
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
            val rendererClassStr =
                "com.android.systemui.media.audiovisseekbar.renderer.track.auto.MultiWaveAreaTrackRenderer"
            val rendererClass = findClassIfExists(rendererClassStr, loadPackageParam.classLoader) ?: return
            val configClass = findClassIfExists(
                "com.android.systemui.media.audiovisseekbar.config.AudioVisSeekBarConfig",
                loadPackageParam.classLoader
            )
            if (configClass == null) return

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

    fun hideCutoutInReversePortrait(loadPackageParam: LoadPackageParam) {
        try {
            val displayCutoutClass =
                findClass("android.view.DisplayCutout", loadPackageParam.classLoader)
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
                    val parserInfo =
                        getObjectField(param.thisObject, "mCutoutPathParserInfo") ?: return
                    val rotation = getIntField(parserInfo, "mRotation")
                    if (rotation == rotation180) {
                        when (param.method.name) {
                            "getSafeInsets" -> param.result = Rect()
                            "isEmpty" -> param.result = true
                            else -> param.result = 0 // getSafeInsetTop/Bottom/Left/Right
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

    fun disableNotificationShadows(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val expandableOutlineViewClass = findClassIfExists(
                "com.android.systemui.statusbar.notification.row.ExpandableOutlineView",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookConstructor(
                expandableOutlineViewClass,
                Context::class.java,
                AttributeSet::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        setFloatField(param.thisObject, "mOutlineAlpha", 0.0f)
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
                        val borderPaint =
                            getObjectField(param.thisObject, "trackBorderPaint") as? Paint
                        borderPaint?.color = Color.TRANSPARENT
                    }
                }
            )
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

    fun disableLockscreenWidgetBlur(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val pluginFaceWidgetManagerClass = findClassIfExists(
                "com.android.systemui.facewidget.plugin.PluginFaceWidgetManager",
                loadPackageParam.classLoader
            ) ?: return

            findAndHookMethod(
                pluginFaceWidgetManagerClass,
                "isBlurSupported",
                returnConstant(false)
            )

            findAndHookMethod(
                pluginFaceWidgetManagerClass,
                "isCapturedBlurSupported",
                returnConstant(false)
            )

            findAndHookMethod(
                pluginFaceWidgetManagerClass,
                "applyBlur",
                Float::class.javaPrimitiveType,
                XC_MethodReplacement.DO_NOTHING
            )

            findAndHookMethod(
                pluginFaceWidgetManagerClass,
                "applyBlur",
                Int::class.javaPrimitiveType,
                XC_MethodReplacement.DO_NOTHING
            )

            findAndHookMethod(
                pluginFaceWidgetManagerClass,
                "applyBlur",
                View::class.java,
                Int::class.javaPrimitiveType,
                XC_MethodReplacement.DO_NOTHING
            )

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
        for (element in Thread.currentThread().stackTrace) {
            val className = element.className
            if (className.contains("facewidget") || className.contains("keyguard")) {
                return true
            }
        }
        return false
    }

    fun enableExtraBrightnessOutdoorMode(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val classLoader = loadPackageParam.classLoader
            val extraBrightnessClassStr =
                "com.android.systemui.settings.brightness.QuickBarBrightnessExtraBrightness"
            val extraBrightnessClass =
                findClassIfExists(extraBrightnessClassStr, classLoader) ?: return
            val settingsSystemClass = findClassIfExists(
                "android.provider.Settings\$System",
                classLoader
            ) ?: return

            findAndHookMethod(
                "com.samsung.android.feature.SemFloatingFeature",
                classLoader,
                "getBoolean",
                String::class.java,
                object : XC_MethodReplacement() {
                    override fun replaceHookedMethod(param: MethodHookParam): Any {
                        if (param.args[0] == "SEC_FLOATING_FEATURE_LCD_SUPPORT_EXTRA_BRIGHTNESS") {
                            return true
                        }
                        return XposedBridge.invokeOriginalMethod(
                            param.method,
                            param.thisObject,
                            param.args
                        )
                    }
                }
            )

            findAndHookMethod(
                extraBrightnessClass,
                "setExtraBrightnessLayoutVisibilityLogic",
                Boolean::class.javaObjectType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = false
                    }
                }
            )

            findAndHookMethod(
                extraBrightnessClass,
                "access\$putExtraBrightness",
                extraBrightnessClass,
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val instance = param.args[0]
                        val context = getObjectField(
                            instance,
                            "context"
                        ) as Context
                        val enabled = param.args[1] as Boolean

                        val resolver = context.contentResolver

                        callStaticMethod(
                            settingsSystemClass,
                            "putIntForUser",
                            resolver,
                            "display_outdoor_mode",
                            if (enabled) 1 else 0,
                            -2
                        )
                        param.result = null
                    }
                }
            )

            val brightnessDetailAdapterClass = findClassIfExists(
                "com.android.systemui.settings.brightness.BrightnessDetailAdapter",
                classLoader
            ) ?: return
            findAndHookMethod(
                brightnessDetailAdapterClass,
                "createDetailView",
                Context::class.java,
                View::class.java,
                ViewGroup::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        val adapter = param.thisObject
                        val extraBrightness = getObjectField(
                            adapter,
                            "quickBarBrightnessExtraBrightness"
                        ) ?: return
                        val context = param.args[0] as Context
                        val sw = getObjectField(
                            extraBrightness,
                            "extraBrightnessSwitch"
                        ) ?: return

                        val isOutdoor = callStaticMethod(
                            settingsSystemClass,
                            "getIntForUser",
                            context.contentResolver,
                            "display_outdoor_mode",
                            0,
                            -2
                        ) as Int != 0

                        callMethod(sw, "setChecked", isOutdoor)
                        callMethod(sw, "setEnabled", true)
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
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
                Int::class.javaPrimitiveType, // slotId
                String::class.java,           // key
                Int::class.javaPrimitiveType, // defaultValue
                Boolean::class.javaPrimitiveType, // useCache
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
        val observer = object : android.database.ContentObserver(Handler(Looper.getMainLooper())) {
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
                if (weatherIndex == -1 && cursor.columnCount > 18) {
                    weatherIndex = 18
                }
                if (weatherIndex == -1) return

                val blob = cursor.getBlob(weatherIndex) ?: return
                val jsonString = decompress(blob)
                val json = org.json.JSONObject(jsonString)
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

                val stateId = mapWeatherCodeToId(weatherCode)

                val bundle = android.os.Bundle()
                bundle.putString("description", description)
                bundle.putInt("state", stateId)
                bundle.putString("temperature", tempValue.toString())
                bundle.putBoolean("use_celsius", useCelsius)

                val weatherDataClass = findClassIfExists("com.android.systemui.plugins.clocks.WeatherData", classLoader) ?: return
                val companion = getStaticObjectField(weatherDataClass, "Companion")
                val weatherData = callMethod(companion, "fromBundle", bundle)

                if (mKeyguardUpdateMonitor != null && weatherData != null) {
                    callMethod(mKeyguardUpdateMonitor, "onWeatherDataChanged", weatherData)
                }
            }
        } catch (t: Throwable) {
            XposedBridge.log("Error updating Breezy weather: ${t.message}")
        }
    }

    private fun mapWeatherCodeToId(code: String): Int {
        return when (code.lowercase()) {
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

    private fun decompress(compressed: ByteArray): String {
        return java.util.zip.GZIPInputStream(java.io.ByteArrayInputStream(compressed)).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun addBatteryLevelText(
        loadPackageParam: LoadPackageParam,
        hidePercentSign: Boolean,
        hideChargingIcon: Boolean,
    ) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || ONE_UI_VERSION < 70000) return
        val batteryMeterViewClass = findClassIfExists(
            "com.android.systemui.battery.BatteryMeterView",
            loadPackageParam.classLoader
        ) ?: return

        val viewId = View.generateViewId()

        try {
            findAndHookMethod(
                batteryMeterViewClass,
                "scaleBatteryMeterViewsLegacy",
                object : XC_MethodHook() {
                    @SuppressLint("SetTextI18n")
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val batteryMeterView = param.thisObject as ViewGroup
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
                            val level = getIntField(batteryMeterView, "mLevel")
                            val percent = if (hidePercentSign) "$level" else "$level%"
                            val isCharging = callMethod(batteryMeterView, "isCharging") as Boolean
                            val suffix = if (isCharging && !hideChargingIcon) "\u26A1\uFE0E" else ""
                            textView.text = "$percent$suffix"
                            textView.setTextColor(getIntField(batteryMeterView, "mTextColor"))
                        } catch (t: Throwable) {
                            XposedBridge.log(t)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }

        try {
            hookAllMethods(batteryMeterViewClass, "updateColors", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val view = param.thisObject as ViewGroup
                        val textView = view.findViewById<TextView>(viewId) ?: return
                        textView.setTextColor(getIntField(view, "mTextColor"))
                    } catch (t: Throwable) {
                        XposedBridge.log(t)
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun autoExpandNotifications(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val expandableNotificationRowClass = findClassIfExists(
                "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow",
                loadPackageParam.classLoader
            ) ?: return
            findAndHookMethod(
                expandableNotificationRowClass,
                "isExpanded",
                Boolean::class.java,
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        try {
                            val row = param.thisObject
                            // 确保非分组展开开关被打开
                            setBooleanField(row, "mEnableNonGroupedNotificationExpand", true)
                            // 1. 锁屏敏感隐私校验
                            val shouldShowPublic = callMethod(row, "shouldShowPublic") as Boolean
                            if (shouldShowPublic) {
                                // 锁屏隐藏敏感内容时不展开
                                return
                            }
                            // 2. 锁屏状态与 keyguard 约束校验
                            val onKeyguard = XposedHelpers.getBooleanField(row, "mOnKeyguard")
                            val allowOnKeyguard = param.args[0] as Boolean
                            if (onKeyguard && !allowOnKeyguard) {
                                return
                            }
                            // 3. 用户手动折叠校验（若用户手动折叠了该单条通知，则不强制展开）
                            val hasUserChanged =
                                XposedHelpers.getBooleanField(row, "mHasUserChangedExpansion")
                            if (!hasUserChanged) {
                                param.setResult(true)
                            }
                        } catch (t: Throwable) {
                            XposedBridge.log(t)
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }
}
