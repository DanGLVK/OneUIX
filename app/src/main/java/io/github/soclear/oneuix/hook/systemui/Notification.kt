package io.github.soclear.oneuix.hook.systemui

import android.app.PendingIntent
import android.os.Build
import android.view.View
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XC_MethodReplacement
import de.robv.android.xposed.XC_MethodReplacement.returnConstant
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedBridge.hookAllConstructors
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.XposedHelpers.callMethod
import de.robv.android.xposed.XposedHelpers.callStaticMethod
import de.robv.android.xposed.XposedHelpers.findAndHookMethod
import de.robv.android.xposed.XposedHelpers.findClass
import de.robv.android.xposed.XposedHelpers.findClassIfExists
import de.robv.android.xposed.XposedHelpers.getObjectField
import de.robv.android.xposed.XposedHelpers.setBooleanField
import de.robv.android.xposed.XposedHelpers.setFloatField
import de.robv.android.xposed.XposedHelpers.setIntField
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam
import io.github.soclear.oneuix.data.ONE_UI_VERSION
import io.github.soclear.oneuix.data.Package

object Notification {
    fun setStatusBarMaxNotificationIcons(loadPackageParam: LoadPackageParam, max: Int) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || max < 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        if (ONE_UI_VERSION >= 80500) {
            try {
                findAndHookMethod("com.android.systemui.statusbar.phone.NotificationIconContainer", loadPackageParam.classLoader, "shouldForceOverflow", Int::class.javaPrimitiveType, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType, object : XC_MethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) { param.args[2] = max }
                })
                hookAllConstructors(findClass("com.android.systemui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerStatusBarViewModel", loadPackageParam.classLoader), object : XC_MethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) { setIntField(param.thisObject, "maxIcons", Int.MAX_VALUE) }
                })
            } catch (t: Throwable) { XposedBridge.log(t) }
            return
        }
        try {
            findAndHookMethod("com.android.systemui.statusbar.phone.NotificationIconContainer", loadPackageParam.classLoader, "shouldForceOverflow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, Float::class.javaPrimitiveType, Int::class.javaPrimitiveType, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) { param.args[3] = max }
            })
            findAndHookMethod("com.android.systemui.statusbar.phone.NotificationIconContainer", loadPackageParam.classLoader, "initResources", object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) { setIntField(param.thisObject, "mMaxStaticIcons", Int.MAX_VALUE) }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }

    fun disableNotificationGrouping(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            findAndHookMethod("android.service.notification.StatusBarNotification", loadPackageParam.classLoader, "isGroup", returnConstant(false))
        } catch (t: Throwable) { XposedBridge.log(t) }
        try {
            findAndHookMethod("com.android.systemui.statusbar.notification.collection.ShadeListBuilder", loadPackageParam.classLoader, "applyFilters", "com.android.systemui.statusbar.notification.collection.NotificationEntry", Long::class.javaPrimitiveType, List::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val entry = param.args[0] ?: return
                        val sbn = getObjectField(entry, "mSbn") ?: return
                        val notification = callMethod(sbn, "getNotification") ?: return
                        if (callMethod(notification, "isGroupSummary") as Boolean) param.result = true
                    } catch (t: Throwable) { XposedBridge.log(t) }
                }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }

    fun hideOngoingActivityMedia(loadPackageParam: LoadPackageParam, packages: Set<String>) {
        if (loadPackageParam.packageName != Package.SYSTEMUI || packages.isEmpty()) return
        try {
            findAndHookMethod("com.android.systemui.media.controls.domain.pipeline.LegacyMediaDataManagerImpl", loadPackageParam.classLoader, "onNotificationAdded", String::class.java, "android.service.notification.StatusBarNotification", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    try {
                        val sbn = param.args[1] ?: return
                        val pkgName = callMethod(sbn, "getPackageName") as String
                        if (pkgName in packages) param.result = null
                    } catch (t: Throwable) { XposedBridge.log(t) }
                }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }

    fun autoExpandNotifications(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            findAndHookMethod("com.android.systemui.statusbar.notification.row.ExpandableNotificationRow", loadPackageParam.classLoader, "isExpanded", Boolean::class.java, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    try {
                        val row = param.thisObject
                        setBooleanField(row, "mEnableNonGroupedNotificationExpand", true)
                        if (callMethod(row, "shouldShowPublic") as? Boolean == true) return
                        val onKeyguard = XposedHelpers.getBooleanField(row, "mOnKeyguard")
                        val allowOnKeyguard = param.args[0] as Boolean
                        if (onKeyguard && !allowOnKeyguard) return
                        if (!XposedHelpers.getBooleanField(row, "mHasUserChangedExpansion")) param.result = true
                    } catch (t: Throwable) { XposedBridge.log(t) }
                }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }

    fun disableNotificationShadows(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val clazz = findClassIfExists("com.android.systemui.statusbar.notification.row.ExpandableOutlineView", loadPackageParam.classLoader) ?: return
            hookAllConstructors(clazz, object : XC_MethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) { setFloatField(param.thisObject, "mOutlineAlpha", 0.0f) }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }

    fun enableNotificationExpansionAnimation(loadPackageParam: LoadPackageParam) {
        if (loadPackageParam.packageName != Package.SYSTEMUI) return
        try {
            val clazz = findClassIfExists("com.android.systemui.statusbar.phone.CentralSurfacesImpl", loadPackageParam.classLoader) ?: return
            findAndHookMethod(clazz, "shouldAnimateLaunch", Boolean::class.javaPrimitiveType, object : XC_MethodReplacement() {
                override fun replaceHookedMethod(param: MethodHookParam): Any = true
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
        try {
            val clazz = findClassIfExists("com.android.systemui.edgelighting.effect.container.NotificationEffect", loadPackageParam.classLoader) ?: return
            findAndHookMethod(clazz, "launchPendingIntent", object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    val effectView = param.thisObject as View
                    val pendingIntent = getObjectField(effectView, "mPendingIntent") as? PendingIntent ?: return
                    val morphView = getObjectField(effectView, "mMorphView") as? View ?: return
                    try {
                        val depClass = findClassIfExists("com.android.systemui.Dependency", loadPackageParam.classLoader) ?: return
                        val actStarterClass = findClassIfExists("com.android.systemui.plugins.ActivityStarter", loadPackageParam.classLoader) ?: return
                        val actStarter = callStaticMethod(depClass, "get", actStarterClass)
                        val controllerClass = findClassIfExists("com.android.systemui.animation.ActivityTransitionAnimator\$Controller", loadPackageParam.classLoader) ?: return
                        val controller = callStaticMethod(controllerClass, "fromView", morphView, null)
                        if (controller != null) {
                            callMethod(actStarter, "startPendingIntentWithAction", pendingIntent, null, controller)
                            param.result = null
                        }
                    } catch (e: Exception) { XposedBridge.log("OneUIX: Failed to redirect Brief launch: $e") }
                }
            })
        } catch (t: Throwable) { XposedBridge.log(t) }
    }
}
