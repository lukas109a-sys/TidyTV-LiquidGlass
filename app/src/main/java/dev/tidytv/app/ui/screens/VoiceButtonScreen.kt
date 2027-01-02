package dev.tidytv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.tidytv.app.VoiceButtonState
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.SafetyBanner
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TopBar
import dev.tidytv.core.ops.VoiceTargetKind

/** Configura o botão de voz físico do controle remoto da TV para buscar direto no SmartTube (fallback YouTube). */
@Composable
fun VoiceButtonScreen(
    s: VoiceButtonState,
    tvName: String?,
    onEnable: () -> Unit,
    onDisable: () -> Unit,
    onTest: () -> Unit,
    onBack: () -> Unit,
) {
    val active = s.state?.active == true
    val targetLabel = when (s.state?.voiceTarget?.kind) {
        VoiceTargetKind.SMARTTUBE -> "SmartTube detectado na TV"
        VoiceTargetKind.YOUTUBE -> "YouTube detectado (SmartTube não encontrado)"
        null -> "SmartTube (ou YouTube se não estiver instalado)"
    }

    ScreenFrame(
        top = { TopBar("Minha TV", onBack, tvName) },
        bottom = {
            if (!s.loading) {
                if (active) {
                    BigButton(
                        if (s.busy) "Testando na TV…" else "Testar busca por voz agora na TV",
                        onTest,
                        color = Tidy.Blue,
                        enabled = !s.busy,
                    )
                    BigButton(
                        if (s.busy) "Restaurando…" else "Voltar ao Google Assistente original",
                        onDisable,
                        color = Tidy.SecondaryBg,
                        textColor = Tidy.Ink,
                        enabled = !s.busy,
                    )
                } else {
                    BigButton(
                        if (s.busy) "Ativando no controle da TV…" else "Ativar botão de voz → SmartTube",
                        onEnable,
                        color = Tidy.Green,
                        enabled = !s.busy,
                    )
                }
            }
        },
    ) {
        Title("Botão de voz do controle")
        if (s.loading) {
            Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Spinner(26.dp)
                Spacer(Modifier.width(12.dp))
                Text("Verificando assistente da TV…", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted)
            }
            return@ScreenFrame
        }

        s.message?.let {
            if (it.ok) SafetyBanner(it.message)
            else Note(it.message, color = Tidy.RedSoft, textColor = Tidy.Red)
        }

        if (active) {
            SafetyBanner("Botão de voz do controle ativo! Ao apertar o botão de voz do controle remoto, sua TV busca direto no SmartTube.")
        }

        CardBox(color = Tidy.BlueSoft) {
            Text("Destino configurado", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
            Text(
                targetLabel,
                style = MaterialTheme.typography.bodyLarge,
                color = Tidy.Ink,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (s.state?.voiceTarget?.kind == VoiceTargetKind.YOUTUBE) {
                Text(
                    "Instale o SmartTube na TV quando quiser: o botão de voz passa a priorizá-lo automaticamente.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Tidy.Muted,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        CardBox(color = Tidy.GreenSoft) {
            Text("Como funciona no controle da TV", style = MaterialTheme.typography.titleMedium, color = Tidy.GreenInk)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Instala o módulo leve TidyTV Voz direto na TV via Wi-Fi (sem mexer nos seus apps)",
                    "Mantém o reconhecimento de voz em português do Google intacto para o microfone do controle funcionar",
                    "Ao apertar o botão do Google Assistente (4 bolinhas / microfone), fala e abre direto no SmartTube",
                    "Se o SmartTube não estiver instalado, abre no YouTube automaticamente",
                ).forEach { Text("✓  $it", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink) }
            }
        }

        Body(
            "100% reversível: você pode voltar para o Google Assistente a qualquer momento por aqui ou pelo menu Restaurar.",
            color = Tidy.Muted,
        )
        if (!active && !s.busy && s.state?.installed == true) {
            Column(Modifier.fillMaxWidth()) {
                TextLink("Remover módulo de voz da TV", onDisable, color = Tidy.Muted, small = true)
            }
        }
    }
}
