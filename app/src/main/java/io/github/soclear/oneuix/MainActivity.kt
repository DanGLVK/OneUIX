package io.github.soclear.oneuix

import android.annotation.SuppressLint
import android.app.Application
import android.os.Bundle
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
import kotlinx.coroutines.launch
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
        setSettingScreen()
        if (!XposedServiceManager.isModuleActive) {
            Toast.makeText(this, R.string.module_disabled_tip, Toast.LENGTH_LONG).show()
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
