package io.github.soclear.oneuix.hook.systemui

import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * System-wide SystemUI leak fixes (always on, no toggle).
 *
 * Each item below was verified against the decompiled SystemUI
 * (apktool smali) before hooking; ruled-out candidates are noted so nobody
 * re-investigates them.
 *
 * 1. QS customizer root view pinned statically.
 *    SecQSCustomizerAnimator.mainView is a static View assigned in
 *    QSCMainViewController.showViewWithFixRotation() and never cleared.
 *    After the customizer closes, the whole customizer hierarchy (plus its
 *    Context chain) stays rooted until the next open. All three readers in
 *    QSTileCustomizerController null-check it, so clearing on close() is safe.
 *    Fix: null the static after QSCMainViewController.close() proceeds.
 *
 * 2. One zombie thread per media-output dialog open.
 *    MediaOutputBaseDialog.<init> spawns Executors.newSingleThreadExecutor()
 *    per dialog instance; no shutdown() exists in MediaOutputBaseDialog,
 *    MediaOutputDialog or MediaOutputBroadcastDialog (verified: zero hits).
 *    MediaOutputDialogManager.createAndShow() builds a new dialog per open,
 *    so every output-switcher open leaks one idle non-daemon thread forever.
 *    The executor is otherwise unused except as the callback executor passed
 *    to LocalBluetoothLeBroadcastAssistant.registerServiceCallBack() in the
 *    broadcast-dialog start() path (which is symmetrically unregistered in
 *    stop(), so the dialog itself can still GC).
 *    Fix: swap in one shared daemon executor in the base constructor hook.
 *    ThreadPoolExecutor only spawns its worker on first task, so the
 *    per-dialog originals never even start a thread and are GC'd; broadcast
 *    callbacks keep dispatching through the shared instance.
 *
 * Ruled out (checked, symmetric/clean, no hook):
 * - VolumePanelStore observers: StoreInteractor.dispose() releases properly;
 *   rows dispose on both dismiss-complete and detach.
 * - SoundCraft RoutineHandlerThread and friends: singletons, no per-instance
 *   thread creation.
 * - SubscreenNotificationInfoManager static list: keyed add/remove pair.
 * - SoundCraft ToastUtil static Toast: callers pass manager/viewmodel-held
 *   contexts from app-scoped Dagger providers; activity pinning unconfirmed,
 *   so left alone.
 * - Static collections elsewhere in SystemUI: config/constant maps only.
 */
object SystemLeaks {
    private val sharedMediaExecutor: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { r ->
            Thread(r, "OneUIX-SharedMediaCb").apply { isDaemon = true }
        }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun apply() {
        if (param.packageName != Package.SYSTEMUI) return
        clearCustomizerMainView()
        shareMediaOutputExecutor()
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun clearCustomizerMainView() {
        val controllerClass = runCatching {
            param.classLoader.loadClass(
                "com.android.systemui.qs.customize.viewcontroller.QSCMainViewController"
            )
        }.getOrNull() ?: run {
            xlog("SystemLeaks: QSCMainViewController MISSING")
            return
        }
        val animatorClass = runCatching {
            param.classLoader.loadClass("com.android.systemui.qs.customize.SecQSCustomizerAnimator")
        }.getOrNull() ?: run {
            xlog("SystemLeaks: SecQSCustomizerAnimator MISSING")
            return
        }
        runCatching {
            controllerClass.declaredMethods
                .filter { it.name == "close" && it.parameterCount == 0 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val result = chain.proceed()
                        try {
                            animatorClass.reflect["mainView"] = null
                        } catch (t: Throwable) {
                            xlog(t)
                        }
                        result
                    }
                }
        }.onFailure { xlog(it) }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun shareMediaOutputExecutor() {
        val dialogClass = runCatching {
            param.classLoader.loadClass("com.android.systemui.media.dialog.MediaOutputBaseDialog")
        }.getOrNull() ?: run {
            xlog("SystemLeaks: MediaOutputBaseDialog MISSING")
            return
        }
        runCatching {
            dialogClass.declaredConstructors.forEach { ctor ->
                xposedModule.hook(ctor).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        chain.thisObject.reflect["mExecutor"] = sharedMediaExecutor
                    } catch (t: Throwable) {
                        xlog(t)
                    }
                    result
                }
            }
        }.onFailure { xlog(it) }
    }
}
