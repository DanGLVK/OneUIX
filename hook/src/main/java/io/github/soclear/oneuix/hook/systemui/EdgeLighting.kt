package io.github.soclear.oneuix.hook.systemui

import android.annotation.SuppressLint
import android.provider.Settings
import io.github.libxposed.api.XposedModule
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("PrivateApi")
object EdgeLighting {
    /**
     * "Double tap to open app": when enabled, single-tap on an edge-lighting
     * notification is disabled, so the user must double-tap to open the app.
     * Ported from Samsung's edge-lighting-plus "popup_single_tab_preference".
     */
    context(xposedModule: XposedModule)
    fun setDoubleTapToOpenApp(enabled: Boolean) {
        if (!enabled) return
        try {
            afterAttach {
                val dialogClass = classLoader.loadClass("com.android.systemui.edgelighting.effect.container.EdgeLightingDialog")
                val effectInfoClass = classLoader.loadClass("com.android.systemui.edgelighting.effect.data.EdgeEffectInfo")
                val method = dialogClass.getDeclaredMethod("makeEffectType", effectInfoClass, Boolean::class.javaPrimitiveType)
                xposedModule.hook(method).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        result?.reflect?.set("mIsSingleTapDisabledForEdgeLightingPlus", true)
                    } catch (t: Throwable) {
                        xlog("EdgeLighting: failed to set mIsSingleTapDisabledForEdgeLightingPlus", t)
                    }
                    result
                }
                xlog("EdgeLighting: double-tap-to-open-app hooked")
            }
        } catch (t: Throwable) {
            xlog("EdgeLighting: setDoubleTapToOpenApp failed", t)
        }
    }

    /**
     * "Show bright on when off screen": sets the global setting
     * edge_lighting_aod_brightness so edge lighting shows at full brightness
     * while the screen is off. Ported from Samsung's edge-lighting-plus
     * "aod_brightness_preference".
     */
    context(xposedModule: XposedModule)
    fun setShowBrightWhenOffScreen(enabled: Boolean) {
        try {
            afterAttach {
                try {
                    Settings.Global.putInt(this.contentResolver, "edge_lighting_aod_brightness", if (enabled) 1 else 0)
                    xlog("EdgeLighting: edge_lighting_aod_brightness set to ${if (enabled) 1 else 0}")
                } catch (t: Throwable) {
                    xlog("EdgeLighting: failed to set edge_lighting_aod_brightness", t)
                }
            }
        } catch (t: Throwable) {
            xlog("EdgeLighting: setShowBrightWhenOffScreen failed", t)
        }
    }
}