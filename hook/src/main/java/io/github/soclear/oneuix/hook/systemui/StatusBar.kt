package io.github.soclear.oneuix.hook.systemui

import android.annotation.SuppressLint
import android.content.Context
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.ONE_UI_VERSION
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

@SuppressLint("PrivateApi")
object StatusBar {
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setStatusBarPaddingDp(left: Float?, right: Float?) {
        if (param.packageName != Package.SYSTEMUI ||
            (left == null && right == null)
        ) {
            return
        }
        try {
            afterAttach {
                // One UI 8.5 picks the IndicatorGardenAlgorithm implementation from the display's
                // cutout type (IndicatorGardenAlgorithmFactory.makeAlgorithm):
                //   CenterCutout      -> center hole-punch displays
                //   NoCutout          -> no cutout (tablets, ...)
                //   SidelingCenterCutout -> fold inner display / Sideling layout
                // Each of them overrides the side padding calculation, so all three must be patched.
                val classNames = listOf(
                    "com.android.systemui.statusbar.phone.IndicatorGardenAlgorithmCenterCutout",
                    "com.android.systemui.statusbar.phone.IndicatorGardenAlgorithmNoCutout",
                    "com.android.systemui.statusbar.phone.IndicatorGardenAlgorithmSidelingCenterCutout",
                )
                val targets = buildList {
                    if (left != null) add("calculateLeftPadding" to left)
                    if (right != null) add("calculateRightPadding" to right)
                }
                val hooked = mutableListOf<String>()
                val logged = AtomicBoolean(false)
                classNames.forEach { className ->
                    val clazz = try {
                        classLoader.loadClass(className)
                    } catch (_: Throwable) {
                        return@forEach
                    }
                    val simpleName = className.substringAfterLast('.')
                    targets.forEach { (methodName, dp) ->
                        try {
                            val method = clazz.getDeclaredMethod(methodName)
                            xposedModule.hook(method).intercept { chain ->
                                val inputProperties = chain.thisObject.reflect["inputProperties"]
                                val density = inputProperties?.reflect?.get("density") as? Float ?: 1f
                                val value = (dp * density).roundToInt()
                                if (logged.compareAndSet(false, true)) {
                                    xlog("statusBarPadding: active=$simpleName.$methodName -> ${value}px (density=$density)")
                                }
                                value
                            }
                            hooked += "$simpleName.$methodName"
                        } catch (t: Throwable) {
                            xlog("statusBarPadding: $simpleName.$methodName failed", t)
                        }
                    }
                }
                xlog("statusBarPadding hooked: ${hooked.joinToString()}")
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setBatteryIconScale(
        widthScale: Float?,
        heightScale: Float?
    ) {
        if (param.packageName != Package.SYSTEMUI || (widthScale == null && heightScale == null)) return
        try {
            val clazz = param.classLoader.loadClass("com.android.systemui.battery.BatteryMeterView")
            val method = clazz.getDeclaredMethod("scaleBatteryMeterViewsLegacy")
            xposedModule.hook(method).intercept { chain ->
                val result = chain.proceed()
                try {
                    val mBatteryIconView = chain.thisObject.reflect["mBatteryIconView"] as? ImageView
                    if (mBatteryIconView != null) {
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }


    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hideBatteryPercentageSign() {
        if (param.packageName != Package.SYSTEMUI ||
            Build.VERSION.SDK_INT > Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) {
            return
        }
        afterAttach {
            try {
                val batterMeterFormat = "status_bar_settings_${
                    if (Build.VERSION.SDK_INT == Build.VERSION_CODES.UPSIDE_DOWN_CAKE) "uniform_"
                    else ""
                }battery_meter_format"

                @SuppressLint("DiscouragedApi")
                val targetId = resources.getIdentifier(batterMeterFormat, "string", Package.SYSTEMUI)
                if (targetId != 0) {
                    val resourcesClass = param.classLoader.loadClass("android.content.res.Resources")
                    resourcesClass.declaredMethods
                        .filter { it.name == "getString" && it.parameterTypes.firstOrNull() == Int::class.javaPrimitiveType }
                        .forEach { method ->
                            xposedModule.hook(method).intercept { chain ->
                                if (chain.args.firstOrNull() == targetId) "%d" else chain.proceed()
                            }
                        }
                }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun updateStatusBarClockEverySecond() {
        if (param.packageName != Package.SYSTEMUI) return
        // 每秒更新
        try {
            val helperClass = param.classLoader.loadClass(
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
            val controllerClass = param.classLoader.loadClass(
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

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setStatusBarClockTextScale(scale: Float) {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val controllerClass = param.classLoader.loadClass(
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setStatusBarClockFormat(format: String) {
        if (param.packageName != Package.SYSTEMUI) return
        val dateTimeFormatter = try {
            DateTimeFormatter.ofPattern(format)
        } catch (_: Throwable) {
            DateTimeFormatter.ofPattern("HH:mm")
        }
        setStatusBarClockText {
            dateTimeFormatter.format(LocalDateTime.now())
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun setStatusBarClockText(block: () -> String) = afterAttach {
        if (param.packageName != Package.SYSTEMUI) return@afterAttach
        try {
            val clockClass = param.classLoader.loadClass(
                "com.android.systemui.statusbar.policy.QSClockIndicatorView"
            )
            val qsClockBellSoundClass = param.classLoader.loadClass(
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hideSecureFolderStatusBarIcon() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val controllerImplClass = param.classLoader.loadClass(
                    "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
                )
                val holderClass = param.classLoader.loadClass(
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
                val controllerImplClass = param.classLoader.loadClass(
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun restoreBluetoothStatusBarIcon() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val controllerImplClass = param.classLoader.loadClass(
                "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
            )
            val iconManagerClass = param.classLoader.loadClass(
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showBluetoothConnectedIcon() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val className =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) "com.android.systemui.statusbar.phone.ui.StatusBarIconControllerImpl"
                else "com.android.systemui.statusbar.phone.StatusBarIconControllerImpl"
            val clazz = runCatching { param.classLoader.loadClass(className) }.getOrNull() ?: return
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
    private const val MIN_PLAUSIBLE_UA = 10_000L      // 10 mA
    private const val MAX_PLAUSIBLE_UA = 20_000_000L  // 20 A
    private val CURRENT_SUFFIX = Regex("\\n\\d+ ${CURRENT_UNIT}$")
    private val CURRENT_PROPERTIES = intArrayOf(
        BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE,
        BatteryManager.BATTERY_PROPERTY_CURRENT_NOW,
    )

    private var lastCurrentLogBase: String? = null
    private var lastRejectLog: String? = null

    // At most one refresh loop per view: every append used to spawn a loop
    // that never died, and their 4s storms froze the lockscreen.
    private val currentLoops =
        java.util.Collections.synchronizedMap(java.util.WeakHashMap<View, Boolean>())

    /**
     * Magnitude of the battery current in microamperes, or null if no reading
     * is available at all. Prefers plausible values but displays rather than
     * hides: mA-range readings pass through, larger ones scale as microamperes.
     */
    private fun readChargingUa(bm: BatteryManager, onReject: (String) -> Unit): Long? {
        val readings = CURRENT_PROPERTIES.map { prop ->
            prop to runCatching { bm.getIntProperty(prop) }.getOrNull()
        }
        val valid = readings.firstOrNull { (_, raw) -> raw != null && raw != Int.MIN_VALUE }
        if (valid == null) {
            onReject("all unsupported")
            return null
        }
        val a = kotlin.math.abs(valid.second!!.toLong())
        return if (a < 20000) a * 1000L else a
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun showChargingCurrent(offsetMa: Int = 0) {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            // Remaining-time view by resource id (stable across AOD updates,
            // unlike sibling order).
            fun findAodTimeView(anchor: View): TextView? {
                val id = runCatching {
                    anchor.resources.getIdentifier(
                        "common_charging_info_remaining_time_text_view",
                        "id",
                        "com.samsung.android.app.aodservice"
                    )
                }.getOrNull()?.takeIf { it != 0 } ?: return null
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
                    if (!bm.isCharging) {
                        // A full battery reports isCharging=false while still
                        // plugged; keep showing (trickle) instead of silence.
                        val status = runCatching {
                            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
                        }.getOrNull()
                        if (status != BatteryManager.BATTERY_STATUS_FULL) {
                            currentLoops.remove(view)
                            return
                        }
                    }
                    val cur = view.text?.toString()
                    if (cur == null) {
                        currentLoops.remove(view)
                        return
                    }
                    // Strip our own stale suffix so system text updates are picked up.
                    val stripped = cur.replace(CURRENT_SUFFIX, "")
                    if (!force && !stripped.contains("%")) {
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
                        if (lastCurrentLogBase != stripped) {
                            lastCurrentLogBase = stripped
                            xlog("charging current: $ma $CURRENT_UNIT on '${stripped.take(40)}'")
                        }
                        view.text = want
                    }
                    reschedule(8)
                } catch (t: Throwable) {
                    currentLoops.remove(view)
                    xlog(t)
                }
            }

            val viewClass = runCatching {
                param.classLoader.loadClass(
                    "com.android.systemui.statusbar.phone.KeyguardIndicationTextView"
                )
            }.getOrNull() ?: return

            var clockRulePluginHooked = false
            var aodBatteryHooked = false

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
                }.onFailure {
                    xlog("charging current: clock rule MISSING ($tag): $it")
                }
            }

            hookClockRule(param.classLoader, "systemui")

            // The clockpack/AOD renderers arrive with the facewidget plugin,
            // long after process start. Hook the rule then too.
            runCatching {
                val wrapperClass = param.classLoader.loadClass(
                    "com.android.systemui.facewidget.plugin.FaceWidgetContainerWrapper"
                )
                wrapperClass.declaredMethods
                    .filter { it.name == "initPlugin" && it.parameterCount == 3 }
                    .forEach { method ->
                        xposedModule.hook(method).intercept { chain ->
                            val result = chain.proceed()
                            try {
                                if (!clockRulePluginHooked) {
                                    clockRulePluginHooked = true
                                    (chain.args.getOrNull(0)?.javaClass?.classLoader)?.let {
                                        hookClockRule(it, "plugin")
                                    }
                                }
                                if (!aodBatteryHooked) {
                                    aodBatteryHooked = true
                                    // AOD battery view: the % TextView is framework-owned
                                    // (loader gates can never match it), so resolve the
                                    // owning class via DexKit (owns getBatteryTextView)
                                    // and hook its stable setBatteryLevel entry, plus
                                    // the BatteryData updater when present.
                                    val pluginLoader = chain.args.getOrNull(0)?.javaClass?.classLoader
                                    if (pluginLoader != null) {
                                        fun hookBatteryUpdate(method: java.lang.reflect.Method) {
                                            xposedModule.hook(method).intercept { c2 ->
                                                val r2 = c2.proceed()
                                                try {
                                                    val batteryView = runCatching {
                                                        method.declaringClass.cast(chain.thisObject)
                                                            ?.let {
                                                                it.reflect.call("getBatteryTextView") as? TextView
                                                            }
                                                    }.getOrNull() ?: return@intercept r2
                                                    findAodTimeView(batteryView)?.let {
                                                        appendCurrent(it, 30, true)
                                                    }
                                                } catch (t: Throwable) {
                                                    xlog(t)
                                                }
                                                r2
                                            }
                                        }
                                        runCatching {
                                            org.luckypray.dexkit.DexKitBridge.create(pluginLoader, true).use { bridge ->
                                                val found = bridge.findClass {
                                                    matcher {
                                                        methods {
                                                            add { name = "getBatteryTextView" }
                                                        }
                                                    }
                                                }
                                                xlog("charging current: AOD battery owner candidates=${found.size}")
                                                val viewClass = found.singleOrNull()?.let { pluginLoader.loadClass(it.name) }
                                                    ?: return@use
                                                viewClass.declaredMethods
                                                    .filter { m ->
                                                        (m.name == "setBatteryLevel" &&
                                                            m.parameterCount == 1 &&
                                                            m.parameterTypes[0] == Int::class.javaPrimitiveType) ||
                                                            (m.parameterCount == 1 &&
                                                                (m.parameterTypes[0].name?.contains("BatteryData") == true))
                                                    }
                                                    .forEach(::hookBatteryUpdate)
                                                xlog("charging current: AOD battery updater hooked")
                                            }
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

            // AOD battery text lives in plugin-loaded views: catch any
            // % text set on them regardless of view class or caller.
            // Samsung sets indication text via switchIndication, not setText.
            // Belt and braces: also catch plain text sets on the indication
            // views themselves (no stack walk, just a type check).
            runCatching {
                val setText = android.widget.TextView::class.java.getDeclaredMethod(
                    "setText", CharSequence::class.java,
                    android.widget.TextView.BufferType::class.java
                )
                xposedModule.hook(setText).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val v = chain.thisObject as? TextView
                        if (v != null && viewClass.isInstance(v)) {
                            appendCurrent(v)
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
            runCatching {
                val indicationClass = param.classLoader.loadClass(
                    "com.android.systemui.keyguard.KeyguardIndication"
                )
                val switchMethod = viewClass.getDeclaredMethod(
                    "switchIndication", CharSequence::class.java, indicationClass
                )
                xposedModule.hook(switchMethod).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        (chain.thisObject as? TextView)?.let(::appendCurrent)
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
            // Doze/AOD fallback: whatever view shows a % text while the screen
            // is off and charging gets the value. Screen-on paths above stay
            // precise; this only fires when nothing else could own the text.
            runCatching {
                val setText = android.widget.TextView::class.java.getDeclaredMethod(
                    "setText", CharSequence::class.java,
                    android.widget.TextView.BufferType::class.java
                )
                xposedModule.hook(setText).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val v = chain.thisObject as? TextView ?: return@intercept result
                        val pm = v.context.getSystemService(PowerManager::class.java)
                            ?: return@intercept result
                        if (pm.isInteractive) return@intercept result
                        // Put the value under the estimated time view only.
                        findAodTimeView(v)?.let {
                            appendCurrent(it, 30, true)
                        }
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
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
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun suppressSlowChargingText() {
        if (param.packageName != Package.SYSTEMUI) return
        afterAttach {
            try {
                val id = resources.getIdentifier(
                    "config_chargingSlowlyThreshold", "integer", Package.SYSTEMUI
                )
                if (id == 0) {
                    xlog("slow charging: threshold id not found")
                    return@afterAttach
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
                val wrapperClass = param.classLoader.loadClass(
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

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun doubleTapStatusBarToSleep() = afterAttach {
        var lastTapTime = 0L

        fun lockScreen(context: Context) {
            val powerManager = context.getSystemService(PowerManager::class.java)
            powerManager?.reflect?.call("goToSleep", SystemClock.uptimeMillis())
        }

        try {
            val viewClass = param.classLoader.loadClass(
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hideLockscreenStatusBar() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val viewClass = param.classLoader.loadClass(
                "com.android.systemui.statusbar.phone.KeyguardStatusBarView"
            )
            val method = viewClass.getDeclaredMethod("setVisibility", Int::class.javaPrimitiveType)
            xposedModule.hook(method).intercept { chain ->
                val newArgs = chain.args.toTypedArray()
                newArgs[0] = View.GONE
                chain.proceed(newArgs)
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setCustomCarrierName(carrierName: String) {
        if (param.packageName != Package.SYSTEMUI) return
        afterAttach {
            try {
                val managerClass = param.classLoader.loadClass(
                    "com.android.keyguard.CarrierTextManager"
                )
                val callbackInfoClass = param.classLoader.loadClass(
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
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    @SuppressLint("SetTextI18n")
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun addBatteryLevelText(
        hidePercentSign: Boolean,
        hideChargingIcon: Boolean,
    ) {
        if (param.packageName != Package.SYSTEMUI || ONE_UI_VERSION < 70000) return
        val batteryMeterViewClass = runCatching {
            param.classLoader.loadClass("com.android.systemui.battery.BatteryMeterView")
        }.getOrNull() ?: return

        val viewId = View.generateViewId()

        try {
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
        } catch (t: Throwable) {
            xlog(t)
        }

        try {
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
        } catch (t: Throwable) {
            xlog(t)
        }
    }
}
