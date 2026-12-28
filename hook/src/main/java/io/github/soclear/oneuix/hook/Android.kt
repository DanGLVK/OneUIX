package io.github.soclear.oneuix.hook

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.content.Context
import android.os.Build
import android.os.Bundle
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("PrivateApi")
object Android {
    private var lastMarsLogTime = 0L
    private var lastAlarmLogTime = 0L
    private const val LOG_THROTTLE_MS = 60_000L // 1 minute


    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun disableWritingToolkitGlobally() {
        val galaxyAiRestrictionsPackage = "com.samsung.android.knox.galaxyai"
        val writingToolkitKey = "key_writing_toolkit"
        val grayoutKey = "grayout"

        val classLoader = param.classLoader

        try {
            val proxyClass = classLoader.loadClass("com.android.server.enterprise.EDMProxyService")
            proxyClass.declaredMethods.filter {
                it.name == "getApplicationRestrictions"
            }.forEach {
                xposedModule.hook(it).intercept { chain ->
                    val result = chain.proceed()
                    if (chain.args.getOrNull(0) != galaxyAiRestrictionsPackage) {
                        result
                    } else {
                        val restrictions = Bundle(result as? Bundle ?: Bundle.EMPTY)
                        val writingToolkit = Bundle(restrictions.getBundle(writingToolkitKey) ?: Bundle.EMPTY)
                        writingToolkit.putBoolean(grayoutKey, true)
                        restrictions.putBundle(writingToolkitKey, writingToolkit)
                        restrictions
                    }
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    @SuppressLint("BlockedPrivateApi")
    context(xposedModule: XposedModule)
    fun setBlockableNotificationChannel() {
        try {
            val notificationChannelClass = NotificationChannel::class.java

            notificationChannelClass.declaredConstructors.forEach {
                xposedModule.hook(it).intercept { chain ->
                    val result = chain.proceed()
                    chain.thisObject.reflect["mBlockableSystem"] = true
                    chain.thisObject.reflect["mImportanceLockedByOEM"] = false
                    chain.thisObject.reflect["mImportanceLockedDefaultApp"] = false
                    result
                }
            }

            notificationChannelClass
                .getDeclaredMethod("setBlockable", Boolean::class.javaPrimitiveType)
                .let { xposedModule.hook(it) }
                .intercept { chain ->
                    val newArgs = chain.args.toTypedArray()
                    newArgs[0] = true
                    chain.proceed(newArgs)
                }

            notificationChannelClass
                .getDeclaredMethod("setImportanceLockedByOEM", Boolean::class.javaPrimitiveType)
                .let { xposedModule.hook(it) }
                .intercept { chain ->
                    val newArgs = chain.args.toTypedArray()
                    newArgs[0] = false
                    chain.proceed(newArgs)
                }

            notificationChannelClass
                .getDeclaredMethod("setImportanceLockedByCriticalDeviceFunction", Boolean::class.javaPrimitiveType)
                .let { xposedModule.hook(it) }
                .intercept { chain ->
                    val newArgs = chain.args.toTypedArray()
                    newArgs[0] = false
                    chain.proceed(newArgs)
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }


    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun setMaxNeverKilledAppNum(num: Int) {
        try {
            param.classLoader.loadClass("com.android.server.am.DynamicHiddenApp").reflect["MAX_NEVERKILLEDAPP_NUM"] =
                num
        } catch (t: Throwable) {
            xlog(t)
        }
    }


    // 解除国行/港版对 GMS（含 FCM 推送）的网络限制
    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun liftFcmNetworkLimit() {
        try {
            param.classLoader
                .loadClass("com.android.server.alarm.GmsAlarmManager")
                .constructors
                .forEach {
                    xposedModule.hook(it).intercept { chain ->
                        val result = chain.proceed()
                        chain.thisObject.reflect["isChinaMode"] = false
                        chain.thisObject.reflect["isHongKongMode"] = false
                        result
                    }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    // 禁用每 72 小时验证锁屏密码
    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun disablePinVerifyPer72h() {
        try {
            param.classLoader
                .loadClass("com.android.server.locksettings.LockSettingsStrongAuth")
                .declaredMethods
                .filter { it.name == "rescheduleStrongAuthTimeoutAlarm" }
                .forEach {
                    xposedModule.hook(it).intercept { null }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun disableLowBatteryDimming() {
        for (name in listOf("DisplayPowerController", "DisplayPowerController2")) {
            val controller = runCatching {
                param.classLoader.loadClass("com.android.server.display.$name")
            }.getOrNull() ?: continue
            // Newer One UI already exposes auto_dim_screen in Battery settings.
            if (controller.declaredFields.any { it.name == "mForceDimSettingEnabled" }) continue

            try {
                val method = controller.declaredMethods.first { it.name == "requestPowerState" }
                val requestClass = method.parameterTypes[0]
                val copyConstructor = requestClass.getConstructor(requestClass)
                val critical = requestClass.getField("batteryLevelCritical")
                xposedModule.hook(method).intercept { chain ->
                    val request = chain.args[0]
                    if (critical.getBoolean(request)) {
                        val copy = copyConstructor.newInstance(request)
                        critical.setBoolean(copy, false)
                        val args = chain.args.toTypedArray()
                        args[0] = copy
                        chain.proceed(args)
                    } else {
                        chain.proceed()
                    }
                }
            } catch (t: Throwable) {
                xlog(t)
            }
        }
    }

    // 移除充电器时禁止亮屏
    // PowerManagerService.updateIsPoweredLocked 在插拔充电器时会调用 wakePowerGroupLocked 点亮屏幕，
    // 唤醒理由字符串为 "android.server.power:PLUGGED:" + mIsPowered。
    // 拔出充电器时 mIsPowered 为 false，插入时为 true；两者都不唤醒。
    // Restores all three layers of the pre-102 implementation (the port had
    // kept only the reason filter, which is why plug-in started waking again):
    // reason filter + Samsung static flag + AOSP config flag.
    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun disableScreenWakeOnPowerUnplugged() {
        try {
            val pmsClass = param.classLoader.loadClass("com.android.server.power.PowerManagerService")
            pmsClass.declaredMethods
                .filter { it.name == "wakePowerGroupLocked" }
                .forEach {
                    xposedModule.hook(it).intercept { chain ->
                        val details = chain.args.getOrNull(3) as? String
                        if (details != null && details.contains("PLUGGED")) {
                            null
                        } else if (details == "android.server.power:POWER" &&
                            Thread.currentThread().stackTrace.any { frame ->
                                frame.className.contains("WirelessChargerMotionDetector")
                            }
                        ) {
                            null
                        } else {
                            chain.proceed()
                        }
                    }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
        try {
            val utilClass = param.classLoader.loadClass("com.android.server.power.PowerManagerUtil")
            utilClass.reflect["SEC_FEATURE_WAKEUP_WHEN_PLUG_CHANGED"] = false
        } catch (t: Throwable) {
            xlog(t)
        }
        try {
            val pmsClass = param.classLoader.loadClass("com.android.server.power.PowerManagerService")
            pmsClass.declaredMethods
                .filter { it.name == "readConfigurationLocked" }
                .forEach {
                    xposedModule.hook(it).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            chain.thisObject.reflect["mWakeUpWhenPluggedOrUnpluggedConfig"] = false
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

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun setMARsAdjustRestrictionMatch(
        disableAll: Boolean,
        whitelistGms: Boolean,
        enableLogging: Boolean
    ) {
        try {
            param.classLoader
                .loadClass("com.android.server.am.mars.database.MARsVersionManager")
                .declaredMethods
                .filter { it.name == "isAdjustRestrictionMatch" }
                .forEach {
                    xposedModule.hook(it).intercept { chain ->
                        if (disableAll) {
                            if (enableLogging) {
                                val now = System.currentTimeMillis()
                                if (now - lastMarsLogTime > LOG_THROTTLE_MS) {
                                    xlog("[OneUIX] MARS: Disabled AdjustRestrictionMatch check (throttled)")
                                    lastMarsLogTime = now
                                }
                            }
                            false
                        } else if (whitelistGms) {
                            val callee = chain.args.getOrNull(1) as? String
                            val caller = chain.args.getOrNull(2) as? String
                            if (callee == "com.google.android.gms" || caller == "com.google.android.gms") {
                                if (enableLogging) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastMarsLogTime > LOG_THROTTLE_MS) {
                                        xlog("[OneUIX] MARS: Whitelisted GMS from AdjustRestrictionMatch (callee=$callee, caller=$caller) (throttled)")
                                        lastMarsLogTime = now
                                    }
                                }
                                false
                            } else {
                                chain.proceed()
                            }
                        } else {
                            chain.proceed()
                        }
                    }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun grantGmsExactAlarm(enableLogging: Boolean) {
        try {
            val ams = param.classLoader.loadClass("com.android.server.alarm.AlarmManagerService")

            listOf("hasUseExactAlarmInternal", "hasScheduleExactAlarmInternal").forEach { name ->
                ams.declaredMethods
                    .filter { it.name == name }
                    .forEach {
                        xposedModule.hook(it).intercept { chain ->
                            val pkg = chain.args.getOrNull(1) as? String
                            if (pkg == "com.google.android.gms") {
                                if (enableLogging) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastAlarmLogTime > LOG_THROTTLE_MS) {
                                        xlog("[OneUIX] Alarm: Granted exact alarm permission to GMS via package check ($name) (throttled)")
                                        lastAlarmLogTime = now
                                    }
                                }
                                true
                            } else {
                                chain.proceed()
                            }
                        }
                    }
            }

            ams.declaredMethods
                .filter { it.name == "isExemptFromExactAlarmPermissionNoLock" }
                .forEach {
                    xposedModule.hook(it).intercept { chain ->
                        try {
                            val uid = chain.args.getOrNull(0) as? Int ?: return@intercept chain.proceed()
                            val context =
                                chain.thisObject.reflect.call("getContext") as? Context
                            val packages = context?.packageManager?.getPackagesForUid(uid)
                            if (packages?.contains("com.google.android.gms") == true) {
                                if (enableLogging) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastAlarmLogTime > LOG_THROTTLE_MS) {
                                        xlog("[OneUIX] Alarm: Granted exact alarm exemption to GMS UID $uid (throttled)")
                                        lastAlarmLogTime = now
                                    }
                                }
                                true
                            } else {
                                chain.proceed()
                            }
                        } catch (t: Throwable) {
                            xlog(t)
                            chain.proceed()
                        }
                    }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun disableSafeMediaVolume() {
        try {
            val helper = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                param.classLoader.loadClass("com.android.server.audio.SoundDoseHelper")
            } else {
                param.classLoader.loadClass("com.android.server.audio.AudioService")
            }
            // 三星在蓝牙重连时单独检查蓝牙状态。仅修改内存，不覆盖系统保存的状态。
            val states = helper.declaredFields.filter {
                it.name == "mSafeMediaVolumeState" || it.name == "mSafeMediaVolumeStateForBlueTooth"
            }.onEach { it.isAccessible = true }

            // 部分 One UI 8.5 固件将构造逻辑内联到 AudioService$Lifecycle，两个状态赋值后才调用 initCsd。
            val initializers = helper.declaredConstructors.toList().ifEmpty {
                listOf(helper.getDeclaredMethod("initCsd"))
            }
            initializers.forEach { initializer ->
                xposedModule.hook(initializer).intercept { chain ->
                    val result = chain.proceed()
                    states.forEach { it.setInt(chain.thisObject, 1) } // SAFE_MEDIA_VOLUME_DISABLED
                    result
                }
            }

            helper.declaredMethods
                .filter { it.name == "updateSafeMediaVolume_l" || it.name == "onConfigureSafeVolume" }
                .forEach { xposedModule.hook(it).intercept { null } }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.SystemServerStartingParam)
    fun removeAasaInstallRestriction() {
        try {
            param.classLoader
                .loadClass("com.android.server.asks.ASKSManagerService")
                .declaredMethods
                .filter { it.name == "verifyToken" }
                .forEach {
                    xposedModule.hook(it).intercept { chain -> 0 }
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }
}
