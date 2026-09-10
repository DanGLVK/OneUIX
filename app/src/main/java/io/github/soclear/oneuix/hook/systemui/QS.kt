package io.github.soclear.oneuix.hook.systemui

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.provider.Settings
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XC_MethodReplacement.returnConstant
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers.callMethod
import de.robv.android.xposed.XposedHelpers.callStaticMethod
import de.robv.android.xposed.XposedHelpers.findAndHookConstructor
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.getIntField
import de.robv.android.xposed.XposedHelpers.getObjectField
import de.robv.android.xposed.XposedHelpers.setObjectField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.ONE_UI_VERSION
import io.github.soclear.oneuix.data.Package
import io.github.soclear.oneuix.hook.util.TraditionalChineseCalendar
import kotlin.math.roundToInt

object QS {
    private const val TAG_EXPANDED = 0x7f010099

    enum class QsBar {
        MediaPlayer,
        NearbyDevicesAndDeviceControl,
        SecurityFooter,
        DataUsage,
        SmartViewAndModes,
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
                        XposedBridge.hookAllMethods(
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
                        XposedBridge.hookAllMethods(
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
                            "DeviceControl" -> nearbyDevicesAndDeviceControl
                            "custom(com.samsung.android.mydevice/.quicksettings.MyDeviceTileService)" -> nearbyDevicesAndDeviceControl
                            "custom(com.samsung.android.smartmirroring/.tile.SmartMirroringTile)" -> smartViewAndModes
                            "custom(com.samsung.android.app.routines/.LifestyleModeTile)" -> smartViewAndModes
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

    fun supportOutdoorMode(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return

        fun outdoorModeRowTag() = "io.github.soclear.oneuix.outdoor_mode_row"

        fun isOutdoorModeEnabled(context: Context): Boolean {
            return (callStaticMethod(
                Settings.System::class.java,
                "getIntForUser",
                context.contentResolver,
                "display_outdoor_mode",
                0,
                -2
            ) as Int) != 0
        }

        fun setOutdoorModeEnabled(context: Context, enabled: Boolean) {
            callStaticMethod(
                Settings.System::class.java,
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
            val switchPreferenceClass = findClass(
                "com.android.systemui.qs.SecQSSwitchPreference",
                loadPackageParam.classLoader
            )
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
                    override fun replaceHookedMethod(param: MethodHookParam): Any? {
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
}
