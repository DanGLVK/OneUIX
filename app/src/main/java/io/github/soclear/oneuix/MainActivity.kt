package io.github.soclear.oneuix

import android.annotation.SuppressLint
import android.app.Application
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.dataStoreFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.github.soclear.oneuix.ui.SettingScreen
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.theme.OneUIXTheme
import io.github.soclear.oneuix.common.IgnoreUnknownKeysJson
import io.github.soclear.oneuix.common.Preference
import io.github.soclear.oneuix.ui.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File
import kotlin.getValue


class MainActivity : ComponentActivity() {
    private val preferenceFile: File by lazy { dataStoreFile("preference.json") }
    private val sharedPrefsDir: File by lazy { File(applicationInfo.dataDir, "shared_prefs") }
    private val modulePreferenceFile: File by lazy { File(sharedPrefsDir, "preference.json") }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            if (!sharedPrefsDir.exists()) sharedPrefsDir.mkdirs()
            sharedPrefsDir.setExecutable(true, false)
            sharedPrefsDir.setReadable(true, false)
            sharedPrefsDir.setWritable(true, false)

            setWorldReadable()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        syncToModule()

        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )
        // Migrate any pre-102 local preferences into the libxposed remote file
        // before the UI reads them, so updates never lose settings.
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { migrateLocalPreferencesToRemote() }
            withContext(Dispatchers.Main) {
                setSettingScreen()
                if (!XposedServiceManager.isModuleActive) {
                    Toast.makeText(this@MainActivity, R.string.module_disabled_tip, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * One-time migration: 1.7.x builds stored prefs in a local DataStore file
     * ("preference.json") while the 102 hook reads the libxposed remote file.
     * If the remote file is empty but a local copy exists, remap legacy keys
     * (notification settings moved from systemUI.other to systemUI.notification)
     * and push it to remote.
     */
    private suspend fun migrateLocalPreferencesToRemote() {
        val service = withTimeoutOrNull(8000) {
            while (XposedServiceManager.xposedService == null) delay(100)
            XposedServiceManager.xposedService
        } ?: return

        try {
            val remotePfd = service.openRemoteFile(Preference.FILE_NAME)
            val remoteEmpty = ParcelFileDescriptor.AutoCloseInputStream(remotePfd).use {
                it.channel.size() == 0L
            }
            if (!remoteEmpty) return

            val localJson = listOf(
                preferenceFile,
                modulePreferenceFile
            ).firstOrNull { it.exists() && it.length() > 0 }?.readText()?.takeIf { it.isNotBlank() }
                ?: return

            val remapped = remapLegacyPreferenceJson(localJson)
            // Validate before pushing so a corrupt file can never wipe remote.
            IgnoreUnknownKeysJson.decodeFromString(Preference.serializer(), remapped)

            val writePfd = service.openRemoteFile(Preference.FILE_NAME)
            ParcelFileDescriptor.AutoCloseOutputStream(writePfd).use { out ->
                out.channel.truncate(0)
                out.write(remapped.toByteArray())
                out.channel.force(true)
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "migrateLocalPreferencesToRemote", e)
        }
    }

    private fun remapLegacyPreferenceJson(raw: String): String {
        return try {
            val root = IgnoreUnknownKeysJson.parseToJsonElement(raw).jsonObject.toMutableMap()
            val systemUI = (root["systemUI"] as? JsonObject)?.toMutableMap() ?: return raw
            val other = systemUI["other"] as? JsonObject
            val notification = (systemUI["notification"] as? JsonObject)?.toMutableMap() ?: mutableMapOf()
            var changed = false
            for (key in listOf(
                "disableNotificationGrouping",
                "autoExpandNotifications",
                "hideOngoingActivityMedia",
                "hideOngoingActivityMediaPackages"
            )) {
                if (!notification.containsKey(key) && other?.containsKey(key) == true) {
                    notification[key] = other[key]!!
                    changed = true
                }
            }
            if (!changed) return raw
            systemUI["notification"] = JsonObject(notification)
            root["systemUI"] = JsonObject(systemUI)
            Json.encodeToString(JsonObject.serializer(), JsonObject(root))
        } catch (_: Exception) {
            raw
        }
    }

    private fun syncToModule() {
        lifecycleScope.launch(Dispatchers.IO) {
            dataStore.data.collect { pref ->
                try {
                    val json = IgnoreUnknownKeysJson.encodeToString(Preference.serializer(), pref)
                    val current = if (modulePreferenceFile.exists()) modulePreferenceFile.readText() else ""
                    if (json != current) {
                        modulePreferenceFile.writeText(json)
                        modulePreferenceFile.setReadable(true, false)
                        modulePreferenceFile.setWritable(true, false)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    @SuppressLint("SetWorldReadable")
    override fun onPause() {
        super.onPause()
        setWorldReadable()
    }

    @SuppressLint("SetWorldReadable")
    private fun setWorldReadable(): Boolean {
        sharedPrefsDir.setExecutable(true, false)
        sharedPrefsDir.setReadable(true, false)
        sharedPrefsDir.setWritable(true, false)
        modulePreferenceFile.setReadable(true, false)
        modulePreferenceFile.setWritable(true, false)
        return preferenceFile.setReadable(true, false)
    }

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    private fun setSettingScreen() {
        val viewModel: SettingViewModel by viewModels {
            SettingViewModelFactory(this.application)
        }

        setContent {
            OneUIXTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    SettingScreen(
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

private class SettingViewModelFactory(private val application: Application) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return SettingViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
