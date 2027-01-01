package com.tidytv.voice

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Backup key interceptor for TVs whose firmware blocks third-party VoiceInteractionService binding.
 * When AssistService IS bound, this service steps aside so Android wakes the Bluetooth remote mic natively.
 */
class RemoteKeyService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code != KeyEvent.KEYCODE_ASSIST && code != KeyEvent.KEYCODE_VOICE_ASSIST) {
            return false
        }
        if (AssistService.isReady) {
            return false
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val intent = Intent(this, VoiceRouterActivity::class.java).apply {
                action = Intent.ACTION_ASSIST
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { startActivity(intent) }
        }
        return true
    }
}
