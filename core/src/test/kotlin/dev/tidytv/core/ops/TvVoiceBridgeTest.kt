package dev.tidytv.core.ops

import dev.tidytv.core.testing.FakeTv
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvVoiceBridgeTest {

    private val googleAssistant = "com.google.android.katniss/com.google.android.apps.gsa.voiceinteraction.hotword.HotwordAudioService"
    private val googleRecognizer = "com.google.android.katniss/com.google.android.voicesearch.serviceapi.GoogleRecognitionService"
    private val cleanYourTvHomeKey = "com.gathin.tvhome/.HomeKeyService"

    @Test
    fun installAndEnableSetsAssistantPreservesRecognizerAndExistingA11y() = runTest {
        val tv = FakeTv.googleTv(sdk = 31).apply {
            installed += "org.smarttube.stable"
            settings["secure/assistant"] = googleAssistant
            settings["secure/voice_interaction_service"] = googleAssistant
            settings["secure/voice_recognition_service"] = googleRecognizer
            settings["secure/enabled_accessibility_services"] = cleanYourTvHomeKey
            settings["secure/accessibility_enabled"] = "1"
        }
        val log = MemoryActionLog()
        val bridge = TvVoiceBridge(tv, log)

        val outcome = bridge.installAndEnable("fake-apk".toByteArray(), sdk = 31)
        assertTrue(outcome is TvVoiceOutcome.Enabled)
        val state = (outcome as TvVoiceOutcome.Enabled).state
        assertTrue(state.installed)
        assertTrue(state.assistantActive)
        assertTrue(state.a11yActive)
        assertTrue(state.active)
        assertEquals(VoiceTargetKind.SMARTTUBE, state.voiceTarget?.kind)

        assertEquals(TvVoiceBridge.PKG, tv.assistantRole)
        assertEquals(TvVoiceBridge.ASSIST_COMPONENT, tv.settings["secure/assistant"])
        assertEquals(TvVoiceBridge.ASSIST_COMPONENT, tv.settings["secure/voice_interaction_service"])
        // Speech recognizer MUST remain untouched so Google PT-BR STT + remote Bluetooth mic keep working.
        assertEquals(googleRecognizer, tv.settings["secure/voice_recognition_service"])
        assertEquals("$cleanYourTvHomeKey:${TvVoiceBridge.A11Y_COMPONENT}", tv.settings["secure/enabled_accessibility_services"])
    }

    @Test
    fun disableAndRestoreReturnsGoogleAssistantAndKeepsOtherA11yServices() = runTest {
        val tv = FakeTv.googleTv(sdk = 31).apply {
            settings["secure/assistant"] = googleAssistant
            settings["secure/voice_interaction_service"] = googleAssistant
            settings["secure/voice_recognition_service"] = googleRecognizer
            settings["secure/enabled_accessibility_services"] = cleanYourTvHomeKey
            settings["secure/accessibility_enabled"] = "1"
        }
        val log = MemoryActionLog()
        val bridge = TvVoiceBridge(tv, log)

        bridge.installAndEnable("fake-apk".toByteArray(), sdk = 31)
        val off = bridge.disableAndRestore(sdk = 31)
        assertTrue(off is TvVoiceOutcome.Disabled)
        val state = (off as TvVoiceOutcome.Disabled).state
        assertFalse(state.installed)
        assertFalse(state.active)

        assertEquals("com.google.android.katniss", tv.assistantRole)
        assertEquals(googleAssistant, tv.settings["secure/assistant"])
        assertEquals(googleAssistant, tv.settings["secure/voice_interaction_service"])
        assertEquals(googleRecognizer, tv.settings["secure/voice_recognition_service"])
        assertEquals(cleanYourTvHomeKey, tv.settings["secure/enabled_accessibility_services"])
    }

    @Test
    fun fullRestorerRemovesVoiceHelperAndRestoresAssistant() = runTest {
        val tv = FakeTv.googleTv(sdk = 31).apply {
            settings["secure/assistant"] = googleAssistant
            settings["secure/voice_interaction_service"] = googleAssistant
            settings["secure/voice_recognition_service"] = googleRecognizer
        }
        val log = MemoryActionLog()
        val bridge = TvVoiceBridge(tv, log)
        bridge.installAndEnable("fake-apk".toByteArray(), sdk = 31)

        val result = Restorer(tv, log).run()
        assertTrue(result is RestoreOutcome.Done)
        assertFalse(TvVoiceBridge.PKG in tv.installed)
        assertEquals("com.google.android.katniss", tv.assistantRole)
        assertEquals(googleAssistant, tv.settings["secure/assistant"])
        assertEquals(googleAssistant, tv.settings["secure/voice_interaction_service"])
        assertEquals(googleRecognizer, tv.settings["secure/voice_recognition_service"])
    }

    @Test
    fun testOnTvLaunchesVoiceRouterActivity() = runTest {
        val tv = FakeTv.googleTv(sdk = 31)
        val bridge = TvVoiceBridge(tv, MemoryActionLog())
        assertTrue(bridge.testOnTv())
        assertEquals(listOf(TvVoiceBridge.ROUTER_ACTIVITY), tv.launched)
    }
}
