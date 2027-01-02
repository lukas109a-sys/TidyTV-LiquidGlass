package dev.tidytv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tidytv.app.CheckState
import dev.tidytv.app.ui.AppIcon
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.MoreInfo
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.Mood
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.SafetyBanner
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TopBar
import dev.tidytv.core.lists.AppLabels

/** Check my TV: compares the TV with what TidyTV turned off, and offers to turn things off again. */
@Composable
fun CheckScreen(
    s: CheckState,
    tvName: String?,
    labels: Map<String, String>,
    onRetidy: () -> Unit,
    onRebootTest: () -> Unit,
    onRecheck: () -> Unit,
    onBack: () -> Unit,
    onTurnOnRemoteHelper: (String) -> Unit = {},
    onRepairHome: () -> Unit = {},
) {
    val report = s.report
    val busy = s.rebooting != null || s.running
    ScreenFrame(
        top = { TopBar(back = "Minha TV", onBack = onBack, tvName = tvName) },
        bottom = {
            if (s.rebooting == null) {
                if (report?.repairableHome != null) BigButton(
                    if (s.repairingHome) "Restaurando…" else "Restaurar minha tela inicial", onRepairHome, color = Tidy.Blue, enabled = !s.repairingHome && !busy,
                )
                if (report != null && report.toTidy.isNotEmpty()) {
                    BigButton(
                        if (s.retidying) "Desativando…" else "Desativar de novo",
                        onRetidy, color = Tidy.Green, enabled = !s.retidying,
                    )
                }
                if (!busy) {
                    BigButton("Reiniciar a TV e verificar", onRebootTest, color = Tidy.SecondaryBg, textColor = Tidy.Ink,
                        leading = { Icon(Icons.Rounded.RestartAlt, null, tint = Tidy.Ink) })
                    Text("Confere se tudo continua desativado. Cerca de 2 minutos.", style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
                }
                if (report != null && report.toTidy.isEmpty() && !busy) TextLink("Verificar novamente", onRecheck)
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Title("Verificar minha TV", Modifier.weight(1f))
            MoreInfo("Verificar minha TV") {
                Body("Atualizações da TV às vezes reativam apps. Isto compara sua TV com o que o TidyTV desativou.", color = Tidy.Ink)
                Body("Reiniciar confirma se tudo continua desativado após reiniciar. Leva cerca de 2 minutos.", color = Tidy.Ink)
            }
        }
        if (s.rebooting != null) {
            HeroMascot(mood = Mood.SEARCH, height = 120.dp)
            Bubble(s.rebooting, leading = { Spinner() })
            return@ScreenFrame
        }
        if (s.running) Bubble("Verificando sua TV…", leading = { Spinner() })
        if (report != null) {
            if (report.allGood) {
                ResultCard(Mood.HAPPY, "Tudo limpo", "${report.stillOff} ainda desativados", Tidy.GreenSoft, Tidy.GreenInk)
            } else {
                val back = report.backOn.size + report.newOnList.size
                ResultCard(
                    Mood.WORRIED,
                    if (back == 0) "Tela inicial alterada" else if (back == 1) "1 app para desativar" else "$back apps para desativar",
                    "${report.stillOff} ainda desativados", Tidy.Amber, Tidy.AmberInk,
                )
                if (report.backOn.isNotEmpty()) PackageCard("Reativados pela TV", "Geralmente após reiniciar ou atualizar a TV.", report.backOn, labels)
                if (report.newOnList.isNotEmpty()) PackageCard("Novos desde a última limpeza", null, report.newOnList, labels)
                if (report.homeChanged) {
                    Note(if (report.repairableHome != null) "A tela inicial original da TV assumiu de novo, geralmente após reiniciar. Toque em Restaurar minha tela inicial." else "A tela inicial antiga da TV assumiu de novo. Abra Tela inicial em Minha TV para trocar de volta.")
                }
            }
        }
        if (report != null && report.remoteOff.isNotEmpty()) Outline {
            Text("Recursos do controle desativados", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
            Text("Estão desativados, então o microfone ou botões de atalho do controle podem não funcionar. Reative para recuperar.", style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
            Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (pkg in report.remoteOff) Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(labels[pkg] ?: dev.tidytv.core.lists.AppLabels.label(pkg), style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink)
                        dev.tidytv.core.lists.AllApps.TRADE_OFFS[pkg]?.let { Text(dev.tidytv.app.ui.tradeOffPt(pkg, it), style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted) }
                    }
                    if (busy) Spinner() else TextLink("Reativar", { onTurnOnRemoteHelper(pkg) })
                }
            }
        }
        s.message?.let { if (it.ok) SafetyBanner(it.message) else Note(it.message) }
    }
}

/** The answer first: a mascot, a big line and a small one. */
@Composable
private fun ResultCard(mood: Mood, title: String, sub: String, color: Color, ink: Color) {
    CardBox(color = color) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(mood.res), mood.description, Modifier.size(72.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineMedium, color = ink)
                Text(sub, style = MaterialTheme.typography.titleMedium, color = ink)
            }
        }
    }
}

@Composable
private fun PackageCard(title: String, note: String?, pkgs: List<String>, labels: Map<String, String>) {
    Outline {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
        if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
        Spacer(Modifier.heightIn(min = 10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (pkg in pkgs) {
                val label = labels[pkg] ?: AppLabels.label(pkg)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(pkg, label, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.titleMedium, color = Tidy.Ink, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
