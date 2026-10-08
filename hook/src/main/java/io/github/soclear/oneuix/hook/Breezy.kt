package io.github.soclear.oneuix.hook

import android.app.job.JobParameters
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Handler
import android.os.Looper
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import io.github.soclear.oneuix.common.Package
import io.github.soclear.oneuix.hook.util.currentContext
import io.github.soclear.oneuix.hook.util.xlog
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

object Breezy {
    /** Action carrying parsed Breezy Weather data from the Breezy process to SystemUI. */
    const val ACTION_WEATHER_UPDATE = "io.github.soclear.oneuix.action.WEATHER_UPDATE"
    /** SystemUI asks Breezy to re-push, e.g. right after SystemUI restarted. */
    const val ACTION_WEATHER_REQUEST = "io.github.soclear.oneuix.action.WEATHER_REQUEST"
    const val EXTRA_DESCRIPTION = "description"
    const val EXTRA_WEATHER_CODE = "weatherCode"
    const val EXTRA_TEMPERATURE = "temperature"
    const val EXTRA_USE_CELSIUS = "useCelsius"

    private const val INITIAL_PUSH_DELAY_MS = 15_000L
    private const val SELECT_CURRENT = "id=CURRENT_POSITION"
    private val providerUri = Uri.parse("content://org.breezyweather.provider.weather/weather")
    private val executor = Executors.newSingleThreadExecutor()
    private var lastPushed: String? = null

    /**
     * Weather data flows from Breezy to SystemUI, not the other way around.
     *
     * Breezy's WeatherContentProvider is gated by `org.breezyweather.READ_PROVIDER`
     * (protectionLevel dangerous). SystemUI never declares that permission, so the
     * framework denies a pull twice: AMS throws at provider acquire
     * (ContentProviderHelper.checkContentProviderPermission — SystemUI's uid is not
     * SYSTEM_UID, so no bypass), and ContentProvider.Transport would deny again
     * inside the Breezy process. Breezy also never calls notifyChange() on its own
     * URI, so a ContentObserver would never fire either. Pulling is impossible.
     *
     * Instead this hook runs inside Breezy: its own provider query is same-uid and
     * always allowed (ContentProvider.enforceReadPermissionInner returns GRANTED for
     * UserHandle.isSameApp). After every update job it parses the gzip JSON blob and
     * broadcasts the fields to SystemUI, where Other.useBreezyWeather feeds them into
     * KeyguardUpdateMonitor's callback funnel for the lockscreen clock.
     *
     * Trigger: every Breezy refresh runs through WorkManager, and androidx.work's
     * SystemJobService calls the framework JobService.jobFinished() once the work —
     * and therefore the weather save — has completed. Framework class and method,
     * never renamed by R8.
     */
    context(xposedModule: XposedModule, param: XposedModuleInterface.PackageReadyParam)
    fun pushWeatherOnUpdate() {
        if (param.packageName != Package.BREEZY_WEATHER) return
        try {
            xposedModule.hook(
                JobService::class.java.getDeclaredMethod(
                    "jobFinished",
                    JobParameters::class.java,
                    Boolean::class.javaPrimitiveType!!
                )
            ).intercept { chain ->
                val result = chain.proceed()
                val context = chain.thisObject as? Context
                if (context != null) {
                    executor.execute { pushWeather(context.applicationContext) }
                }
                result
            }

            // Initial push shortly after the process starts: covers SystemUI
            // restarts and the first run after enabling the toggle.
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching {
                    val context = currentContext()
                    executor.execute { pushWeather(context) }
                }.onFailure { xlog(it) }
            }, INITIAL_PUSH_DELAY_MS)

            // Forced re-push when SystemUI (re)starts and asks for the current
            // weather — the dedup above would otherwise suppress unchanged data.
            // Posted: the Application context may not exist yet at PackageReady.
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    val context = currentContext()
                    val requestReceiver = object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context, intent: Intent) {
                            executor.execute { pushWeather(ctx.applicationContext, force = true) }
                        }
                    }
                    context.registerReceiver(
                        requestReceiver,
                        IntentFilter(ACTION_WEATHER_REQUEST),
                        Context.RECEIVER_EXPORTED
                    )
                }.onFailure { xlog(it) }
            }
        } catch (t: Throwable) {
            xlog(t)
        }
    }

    context(xposedModule: XposedModule)
    private fun pushWeather(context: Context, force: Boolean = false) {
        try {
            context.contentResolver
                .query(providerUri, null, SELECT_CURRENT, null, null)
                ?.use { cursor ->
                    if (!cursor.moveToFirst()) return
                    var index = cursor.getColumnIndex("weather")
                    if (index == -1 && cursor.columnCount > 18) index = 18
                    if (index == -1) return
                    val blob = cursor.getBlob(index) ?: return
                    val json = JSONObject(
                        GZIPInputStream(ByteArrayInputStream(blob))
                            .bufferedReader(Charsets.UTF_8)
                            .use { it.readText() }
                    )
                    val current = json.optJSONObject("current") ?: return
                    val weatherCode = current.optString("weatherCode", "clear")
                    val description = current.optString("weatherText", "")
                    var temperature = 0
                    var useCelsius = true
                    current.optJSONObject("temperature")
                        ?.optJSONObject("temperature")
                        ?.let { value ->
                            temperature = value.optDouble("value", 0.0).roundToInt()
                            useCelsius = value.optString("unit", "c").equals("c", ignoreCase = true)
                        }
                    // The executor serializes pushes, so a plain field check is enough.
                    val key = "$description|$weatherCode|$temperature|$useCelsius"
                    if (!force && key == lastPushed) return
                    lastPushed = key
                    context.sendBroadcast(
                        Intent(ACTION_WEATHER_UPDATE)
                            .setPackage(Package.SYSTEMUI)
                            .putExtra(EXTRA_DESCRIPTION, description)
                            .putExtra(EXTRA_WEATHER_CODE, weatherCode)
                            .putExtra(EXTRA_TEMPERATURE, temperature)
                            .putExtra(EXTRA_USE_CELSIUS, useCelsius)
                    )
                }
        } catch (t: Throwable) {
            xlog(t)
        }
    }
}
