package io.github.soclear.oneuix.hook

import android.app.NotificationChannel
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement.DO_NOTHING
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedBridge.hookAllConstructors
import de.robv.android.xposed.XposedBridge.hookAllMethods
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.setBooleanField
import de.robv.android.xposed.XposedHelpers.setStaticBooleanField
import de.robv.android.xposed.XposedHelpers.setStaticIntField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.Package


object Android {
    fun setBlockableNotificationChannel() {
        try {
            val notificationChannelClass = NotificationChannel::class.java

            hookAllConstructors(notificationChannelClass, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    setBooleanField(param.thisObject, "mBlockableSystem", true)
                    setBooleanField(param.thisObject, "mImportanceLockedByOEM", false)
                    setBooleanField(param.thisObject, "mImportanceLockedDefaultApp", false)
                }
            })

            findAndHookMethod(
                notificationChannelClass,
                "setBlockable",
                Boolean::class.javaPrimitiveType,
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        param.args[0] = true
                    }
                }
            )

            val unlockHook = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    param.args[0] = false
                }
            }

            findAndHookMethod(
                notificationChannelClass,
                "setImportanceLockedByOEM",
                Boolean::class.javaPrimitiveType,
                unlockHook
            )

            findAndHookMethod(
                notificationChannelClass,
                "setImportanceLockedByCriticalDeviceFunction",
                Boolean::class.javaPrimitiveType,
                unlockHook
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }


    fun setMaxNeverKilledAppNum(loadPackageParam: LoadPackageParam, num: Int) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        try {
            val clazz = findClass(
                "com.android.server.am.DynamicHiddenApp",
                loadPackageParam.classLoader
            )
            setStaticIntField(clazz, "MAX_NEVERKILLEDAPP_NUM", num)
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    // 解除国行/港版对 GMS（含 FCM 推送）的网络限制
    fun liftFcmNetworkLimit(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        val clazz = findClassIfExists(
            "com.android.server.alarm.GmsAlarmManager",
            loadPackageParam.classLoader
        ) ?: return
        try {
            hookAllConstructors(clazz, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    setBooleanField(param.thisObject, "isChinaMode", false)
                    setBooleanField(param.thisObject, "isHongKongMode", false)
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    // 禁用每 72 小时验证锁屏密码
    fun disablePinVerifyPer72h(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        try {
            hookAllMethods(
                findClass(
                    "com.android.server.locksettings.LockSettingsStrongAuth",
                    loadPackageParam.classLoader
                ),
                "rescheduleStrongAuthTimeoutAlarm",
                DO_NOTHING
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    // 移除充电器时禁止亮屏
    // 包含两种方案的组合：
    // 1. 拦截 wakePowerGroupLocked：针对拔出充电器或无线充电断开时的唤醒理由进行拦截。
    // 2. 修改系统标志（三星专用）：禁用 SEC_FEATURE_WAKEUP_WHEN_PLUG_CHANGED 和 mWakeUpWhenPluggedOrUnpluggedConfig。
    fun disableScreenWakeOnPowerUnplugged(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        try {
            val pmsClass = findClass(
                "com.android.server.power.PowerManagerService",
                loadPackageParam.classLoader
            )

            // 方案 1：拦截具体的唤醒调用
            hookAllMethods(
                pmsClass,
                "wakePowerGroupLocked",
                object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val details = param.args.getOrNull(3) as? String ?: return

                        // 拦截拔出充电器 (PLUGGED:false)
                        if (details.contains("PLUGGED") && (details.endsWith("false") || details.endsWith("0"))) {
                            param.result = null
                            return
                        }

                        // 拦截无线充电断开
                        if (details == "android.server.power:POWER") {
                            if (isCallerWirelessChargerDetector()) {
                                param.result = null
                            }
                        }
                    }

                    private fun isCallerWirelessChargerDetector(): Boolean {
                        return Thread.currentThread().stackTrace.any {
                            it.className.contains("WirelessChargerMotionDetector")
                        }
                    }
                }
            )

            // 方案 2：修改底层配置标志（三星专用）
            val utilClass = findClassIfExists(
                "com.android.server.power.PowerManagerUtil",
                loadPackageParam.classLoader
            )
            if (utilClass != null) {
                setStaticBooleanField(utilClass, "SEC_FEATURE_WAKEUP_WHEN_PLUG_CHANGED", false)
            }

            findAndHookMethod(pmsClass, "readConfigurationLocked", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    setBooleanField(param.thisObject, "mWakeUpWhenPluggedOrUnpluggedConfig", false)
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }
}
