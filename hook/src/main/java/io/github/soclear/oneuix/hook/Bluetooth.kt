package io.github.soclear.oneuix.hook

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothDevice
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.afterAttach
import io.github.soclear.oneuix.hook.util.xlog

@SuppressLint("MissingPermission")
object Bluetooth {
    private const val HEADSET_SERVICE_CLASS = "com.android.bluetooth.hfp.HeadsetService"

    // HeadsetStateMachine states
    private const val STATE_DISCONNECTED = 0

    // HeadsetService posts its battery notification as
    // notify(HeadsetService.TAG, device.hashCode(), notification),
    // where TAG is the simple class name.
    private const val FALLBACK_NOTIFICATION_TAG = "HeadsetService"

    // The Bluetooth app only ever knows one aggregated level per device, so there is
    // nothing to disambiguate here: HFP is the profile that carries the level and the
    // only one that can go down while a notification for that device is still live.
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun dismissBatteryNotificationOnDisconnect() {
        if (param.packageName != Package.BLUETOOTH) return

        afterAttach {
            try {
                val headsetServiceClass = classLoader.loadClass(HEADSET_SERVICE_CLASS)

                val notificationTag = runCatching {
                    headsetServiceClass.getDeclaredField("TAG")
                        .apply { isAccessible = true }
                        .get(null) as? String
                }.getOrNull() ?: FALLBACK_NOTIFICATION_TAG

                xposedModule.hook(
                    headsetServiceClass.getDeclaredMethod(
                        "onConnectionStateChangedFromStateMachine",
                        BluetoothDevice::class.java,
                        Int::class.javaPrimitiveType,
                        Int::class.javaPrimitiveType
                    )
                ).intercept { chain ->
                    val result = chain.proceed()
                    try {
                        val newState = chain.args.getOrNull(1) as? Int
                        if (newState == STATE_DISCONNECTED) {
                            val device = chain.args.getOrNull(0) as? BluetoothDevice
                            // HeadsetService bails out of addBatteryNotification() for
                            // unknown levels, so a disconnect (-1) never clears the
                            // notification on its own and it lingers in the shade.
                            // addBatteryNotification() only re-posts while the device is
                            // connecting or connected, so nothing comes back after this.
                            if (device != null) {
                                getSystemService(NotificationManager::class.java)
                                    ?.cancel(notificationTag, device.hashCode())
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
    }
}
