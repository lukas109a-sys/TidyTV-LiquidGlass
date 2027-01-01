package com.tidytv.voice

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Liquid Glass translucent voice pill on the TV:
 * listens via the TV's built-in SpeechRecognizer (pt-BR) using the remote's mic and opens
 * SmartTube directly (falling back to YouTube only when SmartTube is absent, or SmartTube's
 * built-in search screen if speech recognition is unavailable).
 */
class VoiceRouterActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var target: ResolvedTarget? = null
    private var titleView: TextView? = null
    private var transcriptView: TextView? = null
    private var hintView: TextView? = null
    private var micDot: View? = null
    private var finished = false

    private val timeoutRunnable = Runnable {
        if (!finished) {
            fallbackToDirectSearch("Tempo esgotado — abrindo busca…")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchMs < 500L && activeInstance != null && activeInstance !== this) {
            finish()
            return
        }
        lastLaunchMs = now
        activeInstance = this

        target = VoiceTargetResolver.resolve(this)
        if (target == null) {
            Toast.makeText(this, "SmartTube ou YouTube não encontrado nesta TV.", Toast.LENGTH_LONG).show()
            finishClean()
            return
        }

        buildLiquidGlassUi(target!!)
        startListening()
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()

    private fun buildLiquidGlassUi(target: ResolvedTarget) {
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        // Translucent iOS 26 Liquid Glass capsule at bottom-center of the TV
        val pillBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xD8202B3D.toInt(), 0xCC111827.toInt(), 0xD81E293B.toInt()),
        ).apply {
            cornerRadius = dp(32f).toFloat()
            setStroke(dp(1.5f), 0xB8FFFFFF.toInt())
        }

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg
            elevation = dp(18f).toFloat()
            setPadding(dp(26f), dp(18f), dp(30f), dp(18f))
        }

        val dotBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0xFFFF3B30.toInt(), 0xFF8B5CF6.toInt()),
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(dp(1.5f), 0xCCFFFFFF.toInt())
        }

        micDot = TextView(this).apply {
            text = "🎙"
            textSize = 20f
            gravity = Gravity.CENTER
            background = dotBg
        }
        pill.addView(micDot, LinearLayout.LayoutParams(dp(50f), dp(50f)).apply {
            marginEnd = dp(18f)
        })

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        titleView = TextView(this).apply {
            text = "Ouvindo para o ${target.kind.label}…"
            setTextColor(Color.WHITE)
            textSize = 20f
            setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        col.addView(titleView)

        transcriptView = TextView(this).apply {
            text = "Fale uma música ou vídeo no microfone do controle"
            setTextColor(0xD9E2E8F0.toInt())
            textSize = 16f
            setPadding(0, dp(3f), 0, 0)
        }
        col.addView(transcriptView)

        hintView = TextView(this).apply {
            text = "OK: busca no ${target.kind.label}  •  Voltar: cancelar"
            setTextColor(0x99CBD5E1.toInt())
            textSize = 12f
            setPadding(0, dp(5f), 0, 0)
        }
        col.addView(hintView)

        pill.addView(col)

        val params = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL,
        ).apply {
            bottomMargin = dp(44f)
            marginStart = dp(32f)
            marginEnd = dp(32f)
        }
        root.addView(pill, params)
        setContentView(root)
    }

    private fun findSystemRecognizer(): ComponentName? {
        val secure = runCatching {
            Settings.Secure.getString(contentResolver, "voice_recognition_service")
        }.getOrNull()
        val parsed = secure?.let { ComponentName.unflattenFromString(it) }
        if (parsed != null && parsed.packageName != packageName) {
            return parsed
        }
        val services = runCatching {
            @Suppress("DEPRECATION")
            packageManager.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), 0)
        }.getOrDefault(emptyList())
            .map { ComponentName(it.serviceInfo.packageName, it.serviceInfo.name) }
            .filter { it.packageName != packageName }

        val preferredOrder = listOf(
            "com.google.android.katniss",
            "com.google.android.googlequicksearchbox",
            "com.google.android.tts",
        )
        for (pkg in preferredOrder) {
            services.firstOrNull { it.packageName == pkg }?.let { return it }
        }
        return services.firstOrNull()
    }

    private fun startListening() {
        val component = findSystemRecognizer()
        if (component == null) {
            fallbackToDirectSearch("Abrindo busca do ${target?.kind?.label ?: "SmartTube"}…")
            return
        }

        val sr = runCatching {
            SpeechRecognizer.createSpeechRecognizer(this, component)
        }.getOrNull()
        if (sr == null) {
            fallbackToDirectSearch("Abrindo busca do ${target?.kind?.label ?: "SmartTube"}…")
            return
        }
        recognizer = sr

        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                transcriptView?.text = "Pode falar agora…"
            }

            override fun onBeginningOfSpeech() {
                titleView?.text = "Captando sua voz…"
            }

            override fun onRmsChanged(rmsdB: Float) {
                val scale = (1f + ((rmsdB.coerceIn(0f, 10f)) / 40f))
                micDot?.scaleX = scale
                micDot?.scaleY = scale
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                titleView?.text = "Processando…"
            }

            override fun onError(error: Int) {
                if (finished) return
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        titleView?.text = "Não consegui ouvir"
                        transcriptView?.text = "Aperte OK para abrir a busca ou fale novamente"
                        handler.postDelayed({ finishClean() }, 2200L)
                    }
                    else -> {
                        fallbackToDirectSearch("Abrindo busca direta no ${target?.kind?.label ?: "SmartTube"}…")
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (finished) return
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (spoken.isEmpty()) {
                    fallbackToDirectSearch("Abrindo busca no ${target?.kind?.label ?: "SmartTube"}…")
                    return
                }
                val cleaned = VoiceTargetResolver.cleanQuery(spoken)
                transcriptView?.text = "\"$cleaned\""
                titleView?.text = "Abrindo no ${target?.kind?.label ?: "SmartTube"}…"
                val opened = VoiceTargetResolver.openSearch(this@VoiceRouterActivity, spoken)
                if (opened == null) {
                    VoiceTargetResolver.openDirectSearchUi(this@VoiceRouterActivity, target)
                }
                finishClean()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim()
                if (!partial.isNullOrEmpty()) {
                    transcriptView?.text = "\"$partial\""
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }

        handler.postDelayed(timeoutRunnable, 12_000L)
        val started = runCatching {
            sr.startListening(intent)
            true
        }.getOrDefault(false)
        if (!started) {
            fallbackToDirectSearch("Abrindo busca no ${target?.kind?.label ?: "SmartTube"}…")
        }
    }

    private fun fallbackToDirectSearch(message: String) {
        if (finished) return
        titleView?.text = message
        VoiceTargetResolver.openDirectSearchUi(this, target)
        finishClean()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_BACK -> {
                finishClean()
                true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SEARCH -> {
                fallbackToDirectSearch("Abrindo busca no ${target?.kind?.label ?: "SmartTube"}…")
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    private fun finishClean() {
        if (finished) return
        finished = true
        handler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
        AssistSession.close()
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
        if (activeInstance === this) activeInstance = null
        AssistSession.close()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var lastLaunchMs: Long = 0L
        @Volatile
        private var activeInstance: VoiceRouterActivity? = null
    }
}
