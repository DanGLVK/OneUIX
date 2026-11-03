package io.github.soclear.oneuix.common

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalSerializationApi::class)
class PreferenceRoundTripTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `AOD edge lighting fields round trip`() {
        val original = Preference(
            systemUI = Preference.SystemUI(
                aod = Preference.SystemUI.AOD(
                    edgeLightingDoubleTapToOpenApp = true,
                    edgeLightingShowBrightWhenOffScreen = false,
                )
            )
        )
        val out = ByteArrayOutputStream()
        json.encodeToStream(original, out)
        val decoded = json.decodeFromStream<Preference>(ByteArrayInputStream(out.toByteArray()))
        assertEquals(true, decoded.systemUI.aod.edgeLightingDoubleTapToOpenApp)
        assertEquals(false, decoded.systemUI.aod.edgeLightingShowBrightWhenOffScreen)
    }

    @Test
    fun `unknown keys are ignored (forward compat)`() {
        val jsonWithExtra = """{"systemUI":{"aod":{"hideAODStatusBar":true,"edgeLightingDoubleTapToOpenApp":true,"futureField":42}}}"""
        val decoded = json.decodeFromString<Preference>(jsonWithExtra)
        assertEquals(true, decoded.systemUI.aod.hideAODStatusBar)
        assertEquals(true, decoded.systemUI.aod.edgeLightingDoubleTapToOpenApp)
    }

    @Test
    fun `default values when fields absent`() {
        val minimal = """{}"""
        val decoded = json.decodeFromString<Preference>(minimal)
        assertEquals(false, decoded.systemUI.aod.edgeLightingDoubleTapToOpenApp)
        assertEquals(false, decoded.systemUI.aod.edgeLightingShowBrightWhenOffScreen)
    }
}
