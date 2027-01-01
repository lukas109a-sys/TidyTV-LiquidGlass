package com.tidytv.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.util.Log

class AssistService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        isReady = true
        Log.i(TAG, "TidyTV Voice AssistService ready")
    }

    override fun onShutdown() {
        isReady = false
        Log.i(TAG, "TidyTV Voice AssistService stopped")
        super.onShutdown()
    }

    companion object {
        private const val TAG = "TidyTvVoice"
        @Volatile
        var isReady: Boolean = false
    }
}

class AssistSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = AssistSession(this)
}

class AssistSession(context: Context) : VoiceInteractionSession(context) {
    override fun onCreate() {
        super.onCreate()
        setUiEnabled(false)
    }

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        current = this
        val intent = Intent(context, VoiceRouterActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startAssistantActivity(intent)
        } catch (_: Throwable) {
            runCatching { context.startActivity(intent) }
        }
    }

    override fun onHide() {
        super.onHide()
        if (current === this) current = null
    }

    companion object {
        @Volatile
        var current: AssistSession? = null

        fun close() {
            runCatching { current?.hide() }
        }
    }
}
