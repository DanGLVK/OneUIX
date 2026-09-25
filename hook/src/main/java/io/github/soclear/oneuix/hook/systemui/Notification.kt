package io.github.soclear.oneuix.hook.systemui

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.PowerManager
import android.view.View
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.ONE_UI_VERSION
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.afterAttachTry
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("PrivateApi")
object Notification {
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun setStatusBarMaxNotificationIcons(max: Int) = afterAttach {
        if (param.packageName != Package.SYSTEMUI ||
            max < 0 ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM
        ) return@afterAttach

        if (ONE_UI_VERSION >= 80500) {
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
    fun disableNotificationGrouping() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            param.classLoader
                .loadClass("android.service.notification.StatusBarNotification")
                .getDeclaredMethod("isGroup")
                .let { xposedModule.hook(it) }
                .intercept { false }
        } catch (t: Throwable) {
            xlog(t)
        }
        // isGroup()=false lets children show individually, but the group summary
        // (FLAG_GROUP_SUMMARY) leaks through as a standalone entry whose dismissal
        // clears all the app's notifications. Filter it out of the shade list
        // while keeping it in NotifCollection so lifecycle events stay consistent.
        try {
            val notificationEntryClass = param.classLoader
                .loadClass("com.android.systemui.statusbar.notification.collection.NotificationEntry")
            xposedModule.hook(
                param.classLoader
                    .loadClass("com.android.systemui.statusbar.notification.collection.ShadeListBuilder")
                    .getDeclaredMethod(
                        "applyFilters",
                        notificationEntryClass,
                        Long::class.javaPrimitiveType,
                        List::class.java
                    )
            ).intercept { chain ->
                val result = chain.proceed()
                try {
                    val entry = chain.args[0] ?: return@intercept result
                    val sbn = entry.reflect["mSbn"] ?: return@intercept result
                    val notification = sbn.reflect.call("getNotification") ?: return@intercept result
                    if (notification.reflect.call("isGroupSummary") as Boolean) {
                        true
                    } else {
                        result
                    }
                } catch (t: Throwable) {
                    xlog(t)
                    result
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun hideOngoingActivityMedia(packages: Set<String>) {
        if (param.packageName != Package.SYSTEMUI || packages.isEmpty()) return
        try {
            // Only change visibility for Samsung's synthetic MediaOngoingActivity notification.
            // Keep the shared media pipeline and all player instances intact for QS playback.
            val listenerClass = param.classLoader.loadClass(
                $$"com.android.systemui.statusbar.phone.ongoingactivity.OngoingActivityController$mediaPanelVisibilityListener$1"
            )
            val method = listenerClass.getDeclaredMethod(
                "onMediaVisibilityChanged",
                Boolean::class.javaPrimitiveType
            )
            xposedModule.hook(method).intercept { chain ->
                try {
                    if (chain.args.firstOrNull() == true) {
                        val controller = chain.thisObject.reflect[$$"this$0"]
                        val context = controller?.reflect?.get("mContext") as? Context
                        // Only hide when nothing is actually playing: a live
                        // session keeps its chip, paused/stopped ones are hidden.
                        val playing = runCatching {
                            context?.getSystemService(MediaSessionManager::class.java)
                                ?.getActiveSessions(null).orEmpty().any { session ->
                                    session.packageName in packages &&
                                        (session.playbackState?.state == PlaybackState.STATE_PLAYING ||
                                            session.playbackState?.state == PlaybackState.STATE_BUFFERING)
                                }
                        }.getOrDefault(false)
                        if (playing) return@intercept chain.proceed()
                        val mediaHost = controller?.reflect?.get("mediaHost")
                        val mediaData = if (ONE_UI_VERSION >= 80500) {
                            // 8.5 shares and sorts media data across surfaces. The latest
                            // notification may belong to a different player.
                            val repository = mediaHost?.reflect?.get("mSecMediaDataRepository")
                            val data = repository?.reflect?.call("getMediaData") as? Map<*, *>
                            data?.values?.firstOrNull { value ->
                                value != null &&
                                    (value.reflect["packageName"] as? String) in packages
                            }
                        } else {
                            val currentData = mediaHost?.reflect?.get("mCurrentMediaData")
                            currentData?.reflect?.get("data")
                        }
                        val packageName = mediaData?.reflect?.get("packageName") as? String
                        if (packageName in packages) {
                            // Notifications survive a SystemUI restart, while isMediaVisible
                            // starts false. Cancel stale entries even if the callback returns early.
                            context?.getSystemService(NotificationManager::class.java)
                                ?.cancel(12030705)
                            // Let the original callback cancel an existing live activity
                            // and update its own isMediaVisible state normally.
                            val newArgs = chain.args.toTypedArray()
                            newArgs[0] = false
                            return@intercept chain.proceed(newArgs)
                        }
                    }
                } catch (t: Throwable) {
                    xlog(t)
                }
                chain.proceed()
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun autoExpandNotifications() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            xposedModule.hook(
                param.classLoader
                    .loadClass("com.android.systemui.statusbar.notification.row.ExpandableNotificationRow")
                    .getDeclaredMethod("isExpanded", Boolean::class.java)
            ).intercept { chain ->
                val result = chain.proceed()
                try {
                    val row = chain.thisObject
                    // 确保非分组展开开关被打开
                    row.reflect["mEnableNonGroupedNotificationExpand"] = true
                    // 1. 锁屏敏感隐私校验
                    val shouldShowPublic = row.reflect.call("shouldShowPublic") as Boolean
                    if (shouldShowPublic) {
                        // 锁屏隐藏敏感内容时不展开
                        return@intercept result
                    }
                    // 2. 锁屏状态与 keyguard 约束校验
                    val onKeyguard = row.reflect["mOnKeyguard"] as Boolean
                    val allowOnKeyguard = chain.args[0] as Boolean
                    if (onKeyguard && !allowOnKeyguard) {
                        return@intercept result
                    }
                    // 3. 用户手动折叠校验（若用户手动折叠了该单条通知，则不强制展开）
                    val hasUserChanged = row.reflect["mHasUserChangedExpansion"] as Boolean
                    if (!hasUserChanged) {
                        true
                    } else {
                        result
                    }
                } catch (t: Throwable) {
                    xlog(t)
                    result
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    // AOD -> lockscreen wake animates stack heights through the shelf line,
    // so a trailing notification blinks icon-only for a frame. Keep rows out
    // of the shelf while interactively on the keyguard (AOD untouched).
    context(xposedModule: XposedModule)
    fun showFullNotificationsOnLockscreen() = afterAttachTry {
        val algorithmClass = classLoader.loadClass(
            "com.android.systemui.statusbar.notification.stack.StackScrollAlgorithm"
        )
        val viewClass = classLoader.loadClass(
            "com.android.systemui.statusbar.notification.row.ExpandableView"
        )
        val stateClass = classLoader.loadClass(
            "com.android.systemui.statusbar.notification.stack.ExpandableViewState"
        )
        val method = algorithmClass.getDeclaredMethod(
            "updateViewWithShelf",
            viewClass,
            stateClass,
            Float::class.javaPrimitiveType,
            Float::class.javaPrimitiveType
        )
        xposedModule.hook(method).intercept { chain ->
            val result = chain.proceed()
            try {
                val view = chain.args[0] as? View ?: return@intercept result
                val km = view.context.getSystemService(KeyguardManager::class.java)
                    ?: return@intercept result
                val pm = view.context.getSystemService(PowerManager::class.java)
                    ?: return@intercept result
                if (km.isKeyguardLocked && pm.isInteractive) {
                    chain.args[1]?.reflect?.let {
                        it["hidden"] = false
                        it["inShelf"] = false
                    }
                }
            } catch (t: Throwable) {
                xlog(t)
            }
            result
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun disableNotificationShadows() {
        if (param.packageName != Package.SYSTEMUI) return
        try {
            val clazz = runCatching {
                param.classLoader.loadClass("com.android.systemui.statusbar.notification.row.ExpandableOutlineView")
            }.getOrNull() ?: return
            clazz.declaredConstructors.forEach {
                xposedModule.hook(it).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        chain.thisObject.reflect["mOutlineAlpha"] = 0.0f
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

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun enableNotificationExpansionAnimation() {
        if (param.packageName != Package.SYSTEMUI) return
        // Brief (edge-lighting) popup taps fire the intent with no transition.
        // Relaunch through the ghosted morph-view animator so the tap plays an
        // expansion animation. NOTE: the old shouldAnimateLaunch gate doesn't
        // exist on this SystemUI, and Controller.fromView /
        // startPendingIntentWithAction don't either — resolved against the
        // decompiled build (GhostedViewTransitionAnimatorController.fromView
        // + postStartActivityDismissingKeyguard).
        try {
            val clazz = runCatching {
                param.classLoader.loadClass("com.android.systemui.edgelighting.effect.container.NotificationEffect")
            }.getOrNull() ?: return
            xposedModule.hook(
                clazz.getDeclaredMethod("launchPendingIntent")
            ).intercept { chain ->
                try {
                    val effectView = chain.thisObject as? View ?: return@intercept chain.proceed()
                    val pendingIntent =
                        effectView.reflect["mPendingIntent"] as? PendingIntent
                            ?: return@intercept chain.proceed()
                    val morphView =
                        effectView.reflect["mMorphView"] as? View
                            ?: return@intercept chain.proceed()
                    val depClass = runCatching {
                        param.classLoader.loadClass("com.android.systemui.Dependency")
                    }.getOrNull() ?: return@intercept chain.proceed()
                    val actStarterClass = runCatching {
                        param.classLoader.loadClass("com.android.systemui.plugins.ActivityStarter")
                    }.getOrNull() ?: return@intercept chain.proceed()
                    val actStarter = depClass.reflect.call("get", actStarterClass)
                        ?: return@intercept chain.proceed()
                    val ghostClass = runCatching {
                        param.classLoader.loadClass(
                            $$"com.android.systemui.animation.ActivityTransitionAnimator$GhostedViewTransitionAnimatorController"
                        )
                    }.getOrNull() ?: return@intercept chain.proceed()
                    // Mirrors the synthetic fromView$default: (view, null, null, null, null, true).
                    val controller = ghostClass.reflect.call(
                        "fromView", morphView, null, null, null, null, true
                    ) ?: return@intercept chain.proceed()
                    actStarter.reflect.call(
                        "postStartActivityDismissingKeyguard",
                        pendingIntent,
                        controller
                    )
                    null
                } catch (t: Throwable) {
                    xlog("OneUIX: Failed to redirect Brief launch: $t")
                    try {
                        chain.proceed()
                    } catch (t2: Throwable) {
                        xlog(t2)
                        null
                    }
                }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }
}
