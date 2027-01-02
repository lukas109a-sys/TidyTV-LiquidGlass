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
import dev.tidytv.app.AdsState
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.SafetyBanner
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TopBar
import dev.tidytv.core.ops.AdBlockProvider

/** Block ads: Private DNS with AdGuard, and a plain list of what that does and doesn't stop. */
@Composable
fun AdBlockScreen(
    s: AdsState,
    tvName: String?,
    onBlock: (AdBlockProvider, Boolean) -> Unit,
    onUnblock: () -> Unit,
    onCancelReplace: () -> Unit,
    onBack: () -> Unit,
) {
    val on = s.dns?.provider
    ScreenFrame(
        top = { TopBar("Minha TV", onBack, tvName) },
        bottom = {
            if (!s.loading && s.supported) {
                if (on != null) BigButton(if (s.busy) "Desativando…" else "Desativar bloqueio de anúncios", onUnblock, color = Tidy.SecondaryBg, textColor = Tidy.Ink, enabled = !s.busy)
                else BigButton(if (s.busy) "Ativando…" else "Bloquear anúncios e rastreadores", { onBlock(AdBlockProvider.ADS, false) }, color = Tidy.Green, enabled = !s.busy)
            }
        },
    ) {
        Title("Bloquear anúncios")
        if (s.loading) Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Spinner(26.dp); Spacer(Modifier.width(12.dp))
            Text("Verificando sua TV…", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted)
        }
        s.message?.let { if (it.ok) SafetyBanner(it.message) else Note(it.message, color = Tidy.RedSoft, textColor = Tidy.Red) }
        if (!s.supported) {
            Note("Esta TV é antiga demais para o bloqueio de anúncios via DNS. Precisa do Android 9 ou mais novo.")
            return@ScreenFrame
        }
        if (s.loading) return@ScreenFrame
        if (on != null) SafetyBanner("Bloqueio de anúncios ativo (${if (on == AdBlockProvider.FAMILY) "AdGuard Família" else "AdGuard DNS"}). ")
        if (s.dns?.someoneElses == true) Note("Esta TV já usa um DNS privado (${s.dns.host}). Ativar aqui substitui esse DNS, e desativar restaura o anterior.")
        s.confirmReplace?.let { p ->
            Outline {
                Text("Substituir o DNS que esta TV já usa?", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BigButton("Substituir", { onBlock(p, true) }, Modifier.weight(1f), color = Tidy.Green)
                    BigButton("Manter", onCancelReplace, Modifier.weight(1f), color = Tidy.SecondaryBg, textColor = Tidy.Ink)
                }
            }
        }
        CardBox(color = Tidy.GreenSoft) {
            Text("O que ele bloqueia", style = MaterialTheme.typography.titleMedium, color = Tidy.GreenInk)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Banners e anúncios dentro de apps gratuitos",
                    "Rastreadores e telemetria de fabricantes",
                    "Sites maliciosos e de golpe",
                ).forEach { Text("✓  $it", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink) }
            }
        }
        CardBox(color = Tidy.Amber) {
            Text("O que ele não bloqueia", style = MaterialTheme.typography.titleMedium, color = Tidy.AmberInk)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Anúncios do YouTube oficial (use o SmartTube na busca por voz)",
                    "Anúncios servidos pelo próprio app de streaming",
                ).forEach { Text("✗  $it", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink) }
            }
            Text("Dica: com o SmartTube instalado, a busca por voz do TidyTV já abre direto nele sem anúncios.", style = MaterialTheme.typography.titleMedium, color = Tidy.AmberInk, modifier = Modifier.padding(top = 10.dp))
        }
        Body("Se algum app ou site parar de carregar, basta desativar o bloqueio de anúncios aqui em 1 toque.", color = Tidy.Muted)
        if (on == null && !s.busy) Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Também quer bloquear conteúdo adulto?", style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
            dev.tidytv.app.ui.TextLink("Usar versão Família (AdGuard Family)", { onBlock(AdBlockProvider.FAMILY, false) })
        }
    }
}
