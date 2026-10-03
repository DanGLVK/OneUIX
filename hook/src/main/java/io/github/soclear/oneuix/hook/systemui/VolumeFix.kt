package io.github.soclear.oneuix.hook.systemui

import android.bluetooth.BluetoothDevice
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.reflect
import io.github.soclear.oneuix.hook.util.xlog
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap

/**
 * Fix for laggy volume UI when a Bluetooth device is connected.
 *
 * Root cause (verified by decompiling SystemUI from
 * "/home/dan2/Downloads/IU do sist._16.apk" with jadx/apktool):
 *
 * 1. Worker thread storm (VolumeDialogControllerImpl.onVolumeChangedW):
 *    Every volume change calls BluetoothAdapterWrapper.getConnectedDevices(),
 *    getConnectedLeDevices()/getHearingAidDevices()/getOrderConnectedDevices(),
 *    BluetoothCommonUtil.mapNames() (semGetAliasName per device, binder IPC),
 *    updateStreamRoutedToBudsW() -> BluetoothIconUtil.isBuds()/isBuds3()
 *    (semGetManufacturerDeviceIconIndex binder IPC), plus isHomeMini()/
 *    isMusicFrame()/isNextBudsModel() (semGetManufacturerDeviceIconIndex +
 *    semGetMetadata + semGetManufacturerData binder IPCs), plus
 *    AudioManager.semGetFineVolume(device) AVRCP query.
 *    With speaker (no BT) all of these short-circuit on empty lists / null
 *    devices. With BT connected it is 10+ binder round-trips per volume tick,
 *    delaying STATE_UPDATE propagation so the slider visibly lags the finger.
 *
 * 2. UI thread binder per frame (VolumeRowView.updateBluetoothDeviceIcon and
 *    SubFullLayoutVolumeRowView.updateBluetoothDeviceIcon$1):
 *    Every STATE_UPDATE does LocalBluetoothManager.getInstance() x2 +
 *    getRemoteDevice() + findDevice() + CachedBluetoothDevice.getIconDrawable()
 *    on the main thread. Speaker path early-returns (non-BT iconType); BT path
 *    pays binder + drawable inflation per frame -> jank.
 *
 * 3. Spring fighting the finger (VolumeRowView.updateProgress and
 *    SubFullLayoutVolumeRowView.updateProgress$1):
 *    Every STATE_UPDATE_PROGRESS_BAR restarts a SpringAnimation
 *    (stiffness 450) towards the *system* volume. The BT AVRCP echo is delayed
 *    and coarse, so while dragging the spring constantly yanks the slider back
 *    towards a stale value (CHECK_IF_NEED_TO_SET_PROGRESS keeps emitting
 *    UPDATE_PROGRESS_BAR/UPDATE_PROGRESS_BAR_LATER within the 1000ms
 *    userAttempt window). Speaker echo is immediate/exact so no visible fight.
 *
 * Fix (always on, no toggle):
 *  A. Cache BT device-type probes in BluetoothIconUtil by device address.
 *     Device type never changes for a given address, so indefinite caching is
 *     safe and turns every tick after the first into a HashMap hit.
 *  B. Skip system-driven updateProgress while the user is dragging
 *     (seekBar.isTracking). Finger owns the slider during drag; the final
 *     value re-syncs on release via the existing 1000ms recheckCallback.
 *  C. Skip redundant updateBluetoothDeviceIcon when address+iconType unchanged.
 *  D. Coalesce BluetoothAdapterWrapper list/name queries (getConnectedDevices,
 *     getConnectedLeDevices, getHearingAidDevices, getActiveBTDeviceName, ...)
 *     with a short TTL. These are binder IPCs on the worker thread per volume
 *     tick; without this the system value still trails the finger by a frame
 *     or two on BT (the residual 2-3fps gap).
 *  E. Make SecRoundedCornerSeekBarDrawable.setShockColor idempotent per
 *     instance. Stock code appends a new animation update-listener on *every*
 *     STATE_UPDATE even when the value is unchanged, so listeners pile up and
 *     each frame re-runs onLevelChange N times (worse on BT which emits more
 *     updates). Skipping no-ops keeps it at most one animator run per change.
 */
object VolumeFix {
    // A: address -> cached probe results (device type is static per address)
    private val budsCache = ConcurrentHashMap<String, Boolean>()
    private val buds3Cache = ConcurrentHashMap<String, Boolean>()
    private val homeMiniCache = ConcurrentHashMap<String, Boolean>()
    private val musicFrameCache = ConcurrentHashMap<String, Boolean>()
    private val nextBudsCache = ConcurrentHashMap<String, Boolean>()
    private val iconIndexCache = ConcurrentHashMap<String, Short>()
    private val deviceIdCache = ConcurrentHashMap<String, Int>()

    // C: view -> last icon key (address|iconType|dualView). Weak so rows can GC.
    private val iconKeyCache: MutableMap<Any, String> =
        Collections.synchronizedMap(WeakHashMap<Any, String>())

    // D: short-TTL coalescing for worker-thread binder queries (system-global state).
    private data class TimedEntry(val at: Long, val value: Any?)
    private val timedCache = ConcurrentHashMap<String, TimedEntry>()
    private const val ADAPTER_TTL_MS = 500L
    @Volatile private var lastVolumeBarAt: Long = 0L

    // E: drawable -> last setShockColor / animateButton value. Weak so drawables
    // can GC. Stock code appends a new animation update-listener on *every*
    // call of either method even when the value is unchanged (verified in
    // smali: unconditional addUpdateListener, zero removeUpdateListener in
    // SecRoundedCornerSeekBarDrawable), so listeners pile up and each frame
    // re-runs onLevelChange N times. Skipping no-ops keeps at most one
    // animator run per change.
    private val shockCache: MutableMap<Any, Boolean> =
        Collections.synchronizedMap(WeakHashMap<Any, Boolean>())
    private val buttonCache: MutableMap<Any, Boolean> =
        Collections.synchronizedMap(WeakHashMap<Any, Boolean>())

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun apply() {
        if (param.packageName != Package.SYSTEMUI) return
        hookBluetoothIconUtil()
        hookVolumeRowViewProgress()
        hookVolumeRowViewBtIcon()
        hookVolumeRowViewOnChanged()
        hookSubFullVolumeRowView()
        hookBluetoothAdapterWrapper()
        hookShockColor()
        hookUpdateVolumeBar()
        hookAliasNames()
        with(xposedModule) { xlog("VolumeFix: applied") }
    }

    // ---- A: cache BluetoothIconUtil probes ----
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookBluetoothIconUtil() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.util.BluetoothIconUtil")
        }.getOrNull() ?: run {
            xlog("VolumeFix: BluetoothIconUtil MISSING")
            return
        }
        fun hookBoolean(name: String, cache: ConcurrentHashMap<String, Boolean>) {
            runCatching {
                val m = clazz.declaredMethods.firstOrNull {
                    it.name == name && it.parameterCount == 1 &&
                        it.parameterTypes[0] == BluetoothDevice::class.java
                } ?: return
                xposedModule.hook(m).intercept { chain ->
                    val dev = chain.args.getOrNull(0) as? BluetoothDevice
                        ?: return@intercept chain.proceed()
                    val addr = runCatching { dev.address }.getOrNull()
                        ?: return@intercept chain.proceed()
                    cache[addr]?.let { return@intercept it }
                    val res = chain.proceed() as? Boolean ?: false
                    if (cache.size > 512) cache.clear()
                    cache[addr] = res
                    res
                }
            }.onFailure { xlog(it) }
        }
        hookBoolean("isBuds", budsCache)
        hookBoolean("isBuds3", buds3Cache)
        hookBoolean("isHomeMini", homeMiniCache)
        hookBoolean("isMusicFrame", musicFrameCache)
        hookBoolean("isNextBudsModel", nextBudsCache)

        runCatching {
            val m = clazz.declaredMethods.firstOrNull {
                it.name == "semIconIndex" && it.parameterCount == 1 &&
                    it.parameterTypes[0] == BluetoothDevice::class.java
            } ?: return
            xposedModule.hook(m).intercept { chain ->
                val dev = chain.args.getOrNull(0) as? BluetoothDevice
                    ?: return@intercept chain.proceed()
                val addr = runCatching { dev.address }.getOrNull()
                    ?: return@intercept chain.proceed()
                iconIndexCache[addr]?.let { return@intercept it }
                val res = chain.proceed() as? Short ?: (-1).toShort()
                if (iconIndexCache.size > 512) iconIndexCache.clear()
                iconIndexCache[addr] = res
                res
            }
        }.onFailure { xlog(it) }

        runCatching {
            val m = clazz.declaredMethods.firstOrNull {
                it.name == "getDeviceId" && it.parameterCount == 1 &&
                    it.parameterTypes[0] == BluetoothDevice::class.java
            } ?: return
            xposedModule.hook(m).intercept { chain ->
                val dev = chain.args.getOrNull(0) as? BluetoothDevice
                    ?: return@intercept chain.proceed()
                val addr = runCatching { dev.address }.getOrNull()
                    ?: return@intercept chain.proceed()
                deviceIdCache[addr]?.let { return@intercept it }
                val res = chain.proceed() as? Int ?: -1
                if (deviceIdCache.size > 512) deviceIdCache.clear()
                deviceIdCache[addr] = res
                res
            }
        }.onFailure { xlog(it) }
        xlog("VolumeFix: BluetoothIconUtil cached")
    }

    private fun isTracking(view: Any?): Boolean {
        if (view == null) return false
        return try {
            val seekBar = view.reflect["seekBar"] ?: return false
            seekBar.reflect["isTracking"] as? Boolean ?: false
        } catch (_: Throwable) {
            false
        }
    }

    private fun isStateUpdate(state: Any?): Boolean {
        return try {
            val t = state?.reflect?.call("getStateType") ?: return false
            t.toString() == "STATE_UPDATE"
        } catch (_: Throwable) {
            false
        }
    }

    // ---- F: drop echo-driven full rebinds while dragging ----
    // STATE_UPDATE carries the (delayed, coarse, on BT) AVRCP echo. While the
    // finger is down it only churns UI thread work per tick: progressDrawable
    // re-resolve, content-description strings + a11y events, enable state, and
    // another CHECK_IF_NEED_TO_SET_PROGRESS dispatch that feeds the loop.
    // Finger owns the visuals during drag; release re-syncs via recheckCallback.
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookVolumeRowViewOnChanged() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.view.VolumeRowView")
        }.getOrNull() ?: return
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "onChanged" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        if (isTracking(chain.thisObject) && isStateUpdate(chain.args.getOrNull(0))) {
                            return@intercept null
                        }
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
    }

    // ---- B+C: main volume rows ----
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookVolumeRowViewProgress() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.view.VolumeRowView")
        }.getOrNull() ?: run {
            xlog("VolumeFix: VolumeRowView MISSING")
            return
        }
        // B: finger wins while dragging; skip spring restart on system echo.
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "updateProgress" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        if (isTracking(chain.thisObject)) return@intercept null
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookVolumeRowViewBtIcon() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.view.VolumeRowView")
        }.getOrNull() ?: return
        // C: binder + drawable reload only when the BT identity actually changed.
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "updateBluetoothDeviceIcon" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val row = chain.args.getOrNull(0)
                        val key = runCatching {
                            val iconType = row?.reflect?.call("getIconType") as? Int ?: -1
                            val addr = row?.reflect?.call("getDualBtDeviceAddress") as? String
                            val dual = chain.thisObject.reflect["isDualViewEnabled"] as? Boolean ?: false
                            "$iconType|$addr|$dual"
                        }.getOrNull()
                        if (key != null) {
                            val last = iconKeyCache[chain.thisObject]
                            if (last == key) return@intercept null
                            val res = chain.proceed()
                            iconKeyCache[chain.thisObject] = key
                            return@intercept res
                        }
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
        xlog("VolumeFix: VolumeRowView hooked")
    }

    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookSubFullVolumeRowView() {
        val clazz = runCatching {
            param.classLoader.loadClass(
                "com.android.systemui.volume.view.subscreen.full.SubFullLayoutVolumeRowView"
            )
        }.getOrNull() ?: return
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "updateProgress\$1" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        if (isTracking(chain.thisObject)) return@intercept null
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "onChanged" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        if (isTracking(chain.thisObject) && isStateUpdate(chain.args.getOrNull(0))) {
                            return@intercept null
                        }
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "updateBluetoothDeviceIcon\$1" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val row = chain.args.getOrNull(0)
                        val key = runCatching {
                            val iconType = row?.reflect?.call("getIconType") as? Int ?: -1
                            val addr = row?.reflect?.call("getDualBtDeviceAddress") as? String
                            val dual = chain.thisObject.reflect["isDualViewEnabled"] as? Boolean ?: false
                            "$iconType|$addr|$dual"
                        }.getOrNull()
                        if (key != null) {
                            val last = iconKeyCache[chain.thisObject]
                            if (last == key) return@intercept null
                            val res = chain.proceed()
                            iconKeyCache[chain.thisObject] = key
                            return@intercept res
                        }
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
    }

    // ---- D: coalesce worker-thread BT binder queries ----
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookBluetoothAdapterWrapper() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.util.BluetoothAdapterWrapper")
        }.getOrNull() ?: run {
            xlog("VolumeFix: BluetoothAdapterWrapper MISSING")
            return
        }
        fun cached(key: String, ttlMs: Long = ADAPTER_TTL_MS, compute: () -> Any?): Any? {
            val now = android.os.SystemClock.uptimeMillis()
            timedCache[key]?.let { e ->
                if (now - e.at < ttlMs) return e.value
            }
            val v = compute()
            if (timedCache.size > 64) timedCache.clear()
            timedCache[key] = TimedEntry(now, v)
            return v
        }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "getConnectedDevices" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val arg = chain.args.getOrNull(0) as? Boolean ?: false
                        cached("connected:$arg") { chain.proceed() } as? List<*> ?: emptyList<Any>()
                    }
                }
        }.onFailure { xlog(it) }
        listOf("getConnectedLeDevices", "getHearingAidDevices", "getConnectedLeHearingAidDevice").forEach { name ->
            runCatching {
                clazz.declaredMethods
                    .filter { it.name == name && it.parameterCount == 0 }
                    .forEach { m ->
                        xposedModule.hook(m).intercept { chain ->
                            cached("list:$name") { chain.proceed() } as? List<*> ?: emptyList<Any>()
                        }
                    }
            }.onFailure { xlog(it) }
        }
        listOf("getActiveBTDeviceName", "getBtCallDeviceName").forEach { name ->
            runCatching {
                clazz.declaredMethods
                    .filter { it.name == name && it.parameterCount == 0 }
                    .forEach { m ->
                        xposedModule.hook(m).intercept { chain ->
                            cached("name:$name") { chain.proceed() } ?: ""
                        }
                    }
            }.onFailure { xlog(it) }
        }
        xlog("VolumeFix: BluetoothAdapterWrapper coalesced")
    }

    // ---- E: animator-listener idempotence (verified pile-up) ----
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookShockColor() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.view.SecRoundedCornerSeekBarDrawable")
        }.getOrNull() ?: run {
            xlog("VolumeFix: SecRoundedCornerSeekBarDrawable MISSING")
            return
        }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "setShockColor" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val want = chain.args.getOrNull(0) as? Boolean ?: return@intercept chain.proceed()
                        val last = shockCache[chain.thisObject]
                        if (last == want) return@intercept null
                        val res = chain.proceed()
                        shockCache[chain.thisObject] = want
                        res
                    }
                }
        }.onFailure { xlog(it) }
        // animateButton(Z) has the identical flaw: unconditional
        // addUpdateListener per invocation (smali-verified, no removal path),
        // fired on every seekbar touch down/up via animateSeekBarButton.
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "animateButton" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val want = chain.args.getOrNull(0) as? Boolean ?: return@intercept chain.proceed()
                        val last = buttonCache[chain.thisObject]
                        if (last == want) return@intercept null
                        val res = chain.proceed()
                        buttonCache[chain.thisObject] = want
                        res
                    }
                }
        }.onFailure { xlog(it) }
    }

    // ---- G: throttle SoundCraft sync (OTA volume query per tick) ----
    // VolumeDialogControllerImpl.updateVolumeBar() runs on every volume change
    // and, when a BT device is active, issues AudioManager.semGetFineVolume(device)
    // over AVRCP plus a SoundCraft VolumeManager push. It only feeds the
    // secondary SoundCraft box, never the slider state, so serving it at ~2Hz
    // during bursts is invisible and removes an OTA round-trip per tick.
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookUpdateVolumeBar() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.VolumeDialogControllerImpl")
        }.getOrNull() ?: run {
            xlog("VolumeFix: VolumeDialogControllerImpl MISSING")
            return
        }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "updateVolumeBar" && it.parameterCount == 0 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        val now = android.os.SystemClock.uptimeMillis()
                        if (now - lastVolumeBarAt < ADAPTER_TTL_MS) return@intercept null
                        lastVolumeBarAt = now
                        chain.proceed()
                    }
                }
        }.onFailure { xlog(it) }
    }

    // ---- H: cache BT alias lookups (binder IPC per device per tick) ----
    // BluetoothCommonUtil.mapNames() calls semGetAliasName() per connected
    // device on every onVolumeChangedW. Names only change on rename/reconnect,
    // so a short TTL keyed by the address set is safe (<=500ms stale label).
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    private fun hookAliasNames() {
        val clazz = runCatching {
            param.classLoader.loadClass("com.android.systemui.volume.util.BluetoothCommonUtil")
        }.getOrNull() ?: run {
            xlog("VolumeFix: BluetoothCommonUtil MISSING")
            return
        }
        runCatching {
            clazz.declaredMethods
                .filter { it.name == "mapNames" && it.parameterCount == 1 }
                .forEach { m ->
                    xposedModule.hook(m).intercept { chain ->
                        @Suppress("UNCHECKED_CAST")
                        val list = chain.args.getOrNull(0) as? List<*> ?: return@intercept chain.proceed()
                        val key = runCatching {
                            "aliases:" + list.joinToString(",") {
                                (it as? BluetoothDevice)?.address ?: "?"
                            }
                        }.getOrNull() ?: return@intercept chain.proceed()
                        val now = android.os.SystemClock.uptimeMillis()
                        timedCache[key]?.let { e ->
                            if (now - e.at < ADAPTER_TTL_MS) return@intercept e.value
                        }
                        val v = chain.proceed()
                        if (timedCache.size > 64) timedCache.clear()
                        timedCache[key] = TimedEntry(now, v)
                        v
                    }
                }
        }.onFailure { xlog(it) }
    }
}
