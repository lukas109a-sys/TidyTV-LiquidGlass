package com.tidytv.voice

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = VoiceTargetResolver.resolve(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(0xFF0A1222.toInt())
            setPadding(dp(48f), dp(36f), dp(48f), dp(36f))
        }

        val cardBg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(0x38FFFFFF, 0x18FFFFFF),
        ).apply {
            cornerRadius = dp(24f).toFloat()
            setStroke(dp(1.5f), 0x80FFFFFF.toInt())
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(dp(32f), dp(28f), dp(32f), dp(28f))
        }

        card.addView(TextView(this).apply {
            text = "TidyTV Voz — SmartTube"
            setTextColor(Color.WHITE)
            textSize = 26f
            setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
        })

        card.addView(TextView(this).apply {
            val targetLabel = when (target?.kind) {
                TargetKind.SMARTTUBE -> "SmartTube detectado (${target.pkg})"
                TargetKind.YOUTUBE -> "SmartTube não encontrado — usando YouTube (${target.pkg})"
                null -> "Nenhum SmartTube ou YouTube encontrado nesta TV"
            }
            val assistLabel = if (AssistService.isReady) "Assistente padrão ativo" else "Ativo via acessibilidade / assistente"
            text = "$targetLabel\n$assistLabel\n\nAperte o botão de voz (4 bolinhas) no controle para pesquisar."
            setTextColor(0xDCE2E8F0.toInt())
            textSize = 16f
            setPadding(0, dp(14f), 0, dp(22f))
        })

        val testBtn = Button(this).apply {
            text = "Testar busca por voz agora"
            setTextColor(Color.WHITE)
            textSize = 16f
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xFFDC2626.toInt(), 0xFF7C3AED.toInt()),
            ).apply { cornerRadius = dp(16f).toFloat() }
            setPadding(dp(24f), dp(14f), dp(24f), dp(14f))
            setOnClickListener {
                startActivity(Intent(this@SettingsActivity, VoiceRouterActivity::class.java))
            }
        }
        card.addView(testBtn)

        root.addView(card, LinearLayout.LayoutParams(dp(560f), LinearLayout.LayoutParams.WRAP_CONTENT))
        setContentView(root)
        testBtn.requestFocus()
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).toInt()
}
