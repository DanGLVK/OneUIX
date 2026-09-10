package io.github.soclear.oneuix.hook

import android.app.NotificationChannel
import android.content.Context
import android.os.Bundle
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement.DO_NOTHING
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedBridge.hookAllConstructors
import de.robv.android.xposed.XposedBridge.hookAllMethods
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.setBooleanField
import de.robv.android.xposed.XposedHelpers.setStaticBooleanField
import de.robv.android.xposed.XposedHelpers.setStaticIntField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.Package


object Android {
    private var lastMarsLogTime = 0L
    private var lastAlarmLogTime = 0L
    private const val LOG_THROTTLE_MS = 60_000L // 1 minute

    fun disableWritingToolkitGlobally(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.ANDROID) return

        val galaxyAiRestrictionsPackage = "com.samsung.android.knox.galaxyai"
        val writingToolkitKey = "key_writing_toolkit"
        val grayoutKey = "grayout"

        try {
            val proxyClass = findClassIfExists(
                "com.android.server.enterprise.EDMProxyService",
                loadPackageParam.classLoader
            ) ?: return

            hookAllMethods(
                proxyClass,
                "getApplicationRestrictions",
                object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (param.hasThrowable()) return
                        if (param.args.getOrNull(0) != galaxyAiRestrictionsPackage) return

                        val restrictions = Bundle(param.result as? Bundle ?: Bundle.EMPTY)
                        val writingToolkit = Bundle(
                            restrictions.getBundle(writingToolkitKey) ?: Bundle.EMPTY
                        )
                        writingToolkit.putBoolean(grayoutKey, true)
                        restrictions.putBundle(writingToolkitKey, writingToolkit)
                        param.result = restrictions
                    }
                }
            )
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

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

    fun setMARsAdjustRestrictionMatch(
        loadPackageParam: LoadPackageParam,
        disableAll: Boolean,
        whitelistGms: Boolean,
        enableLogging: Boolean
    ) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        try {
            val clazz = findClass(
                "com.android.server.am.mars.database.MARsVersionManager",
                loadPackageParam.classLoader
            )
            hookAllMethods(clazz, "isAdjustRestrictionMatch", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (disableAll) {
                        param.result = false
                        if (enableLogging) {
                            val now = System.currentTimeMillis()
                            if (now - lastMarsLogTime > LOG_THROTTLE_MS) {
                                XposedBridge.log("[OneUIX] MARS: Disabled AdjustRestrictionMatch check (throttled)")
                                lastMarsLogTime = now
                            }
                        }
                        return
                    }

                    if (whitelistGms) {
                        val callee = param.args[1] as? String
                        val caller = param.args[2] as? String
                        if (callee == "com.google.android.gms" || caller == "com.google.android.gms") {
                            param.result = false
                            if (enableLogging) {
                                val now = System.currentTimeMillis()
                                if (now - lastMarsLogTime > LOG_THROTTLE_MS) {
                                    XposedBridge.log("[OneUIX] MARS: Whitelisted GMS from AdjustRestrictionMatch (callee=$callee, caller=$caller) (throttled)")
                                    lastMarsLogTime = now
                                }
                            }
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }

    fun grantGmsExactAlarm(loadPackageParam: LoadPackageParam, enableLogging: Boolean) {
        if (loadPackageParam.packageName != Package.ANDROID) return
        try {
            val ams = findClass(
                "com.android.server.alarm.AlarmManagerService",
                loadPackageParam.classLoader
            )

            val gmsHook = object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val pkg = param.args[1] as? String
                    if (pkg == "com.google.android.gms") {
                        param.result = true
                        if (enableLogging) {
                            val now = System.currentTimeMillis()
                            if (now - lastAlarmLogTime > LOG_THROTTLE_MS) {
                                XposedBridge.log("[OneUIX] Alarm: Granted exact alarm permission to GMS via package check (${param.method.name}) (throttled)")
                                lastAlarmLogTime = now
                            }
                        }
                    }
                }
            }

            hookAllMethods(ams, "hasUseExactAlarmInternal", gmsHook)
            hookAllMethods(ams, "hasScheduleExactAlarmInternal", gmsHook)

            hookAllMethods(ams, "isExemptFromExactAlarmPermissionNoLock", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val uid = param.args[0] as Int
                    val context = XposedHelpers.callMethod(param.thisObject, "getContext") as? Context
                    val packageManager = context?.packageManager
                    val packages = packageManager?.getPackagesForUid(uid)
                    if (packages?.contains("com.google.android.gms") == true) {
                        param.result = true
                        if (enableLogging) {
                            val now = System.currentTimeMillis()
                            if (now - lastAlarmLogTime > LOG_THROTTLE_MS) {
                                XposedBridge.log("[OneUIX] Alarm: Granted exact alarm exemption to GMS UID $uid (throttled)")
                                lastAlarmLogTime = now
                            }
                        }
                    }
                }
            })
        } catch (t: Throwable) {
            XposedBridge.log(t)
        }
    }
}
