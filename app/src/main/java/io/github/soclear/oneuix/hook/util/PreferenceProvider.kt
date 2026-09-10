package io.github.soclear.oneuix.hook.util

import android.annotation.SuppressLint
import de.robv.android.xposed.XSharedPreferences
import io.github.soclear.oneuix.BuildConfig
import io.github.soclear.oneuix.data.IgnoreUnknownKeysJson
import io.github.soclear.oneuix.data.Preference
import java.io.File

object PreferenceProvider {
    private const val PREFERENCE_FILE_NAME = "preference.json"
    private const val DISCOVERY_FILE_NAME = "discovery.json"

    val preference: Preference?
        get() = try {
            val file = getPreferenceFile()
            if (file.exists()) {
                IgnoreUnknownKeysJson.decodeFromString<Preference>(file.readText())
            } else null
        } catch (_: Throwable) {
            null
        }

    fun getPreferenceFile(): File {
        return getFile(PREFERENCE_FILE_NAME)
    }

    fun getDiscoveryFile(): File {
        return getFile(DISCOVERY_FILE_NAME)
    }

    private fun getFile(fileName: String): File {
        val prefs = XSharedPreferences(BuildConfig.APPLICATION_ID)
        val path = if (prefs.file != null) {
            prefs.file.parentFile
        } else {
            val user0Path = File("/data/user/0/${BuildConfig.APPLICATION_ID}/shared_prefs")
            if (user0Path.exists()) user0Path else File("/data/data/${BuildConfig.APPLICATION_ID}/shared_prefs")
        }
        val file = File(path, fileName)

        if (!file.exists() && path != null) {
            try {
                if (!path.exists()) path.mkdirs()
                file.writeText("{}")
                @SuppressLint("SetWorldReadable")
                file.setReadable(true, false)
                @SuppressLint("SetWorldWritable")
                file.setWritable(true, false)
            } catch (_: Throwable) {
            }
        }

        return file
    }
}
