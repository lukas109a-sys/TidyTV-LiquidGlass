package com.tidytv.voice

import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Minimal RecognitionService required by Android's voice-interaction-service metadata.
 * TidyTV deliberately leaves the TV's existing system voice_recognition_service (Google) intact,
 * so SpeechRecognizer uses Google's PT-BR engine and the remote's Bluetooth mic.
 */
class StubRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        runCatching { listener?.error(SpeechRecognizer.ERROR_CLIENT) }
    }

    override fun onCancel(listener: Callback?) = Unit

    override fun onStopListening(listener: Callback?) = Unit
}
