package dev.tidytv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsInputHdmi
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tidytv.app.data.FeedbackKind
import dev.tidytv.app.data.KnownTv
import dev.tidytv.app.data.UpdateCheck
import dev.tidytv.app.data.UpdateInfo
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.ChipRow
import dev.tidytv.app.ui.ChoiceButton
import dev.tidytv.app.ui.FeedbackRequest
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.InfoChip
import dev.tidytv.app.ui.InfoSheet
import dev.tidytv.app.ui.LocalAppActions
import dev.tidytv.app.ui.MoreInfo
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.NumberedStep
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TvCard
import dev.tidytv.core.flow.Mode
import dev.tidytv.core.flow.TvKind

@Composable
fun WelcomeScreen(
    onChoose: (TvKind) -> Unit,
    onRestore: () -> Unit,
    update: UpdateInfo? = null,
    onDismissUpdate: () -> Unit = {},
    savedTvs: List<KnownTv> = emptyList(),
    onSavedTv: (KnownTv) -> Unit = {},
    onRescue: (KnownTv) -> Unit = {},
    online: Set<String> = emptySet(),
    onConnect: () -> Unit = { onChoose(TvKind.ANDROID_TV) },
) {
    var otherKinds by rememberSaveable { mutableStateOf(false) }
    @Composable fun ConnectBlock() {
        BigButton(
            if (savedTvs.isNotEmpty()) "Conectar outra TV" else "Conectar sua TV",
            onConnect,
            color = Tidy.Blue,
            leading = { Icon(Icons.Rounded.Tv, null, tint = Color.White) },
        )
        TextLink("Fire TV, Samsung, LG ou não sabe?", { otherKinds = true }, color = Tidy.Muted, small = true)
        if (otherKinds) InfoSheet("Qual o tipo da sua TV?", { otherKinds = false }) {
            ChoiceButton("Android TV / Google TV", Icons.Rounded.Tv, Tidy.Blue) { otherKinds = false; onChoose(TvKind.ANDROID_TV) }
            ChoiceButton("Amazon Fire TV", Icons.Rounded.SettingsInputHdmi, Tidy.Orange, badge = "Só limpeza") { otherKinds = false; onChoose(TvKind.FIRE_TV) }
            ChoiceButton("Samsung ou LG", Icons.Rounded.DesktopWindows, Tidy.Purple) { otherKinds = false; onChoose(TvKind.SAMSUNG_LG) }
            ChoiceButton("Não sei", Icons.AutoMirrored.Rounded.HelpOutline, Tidy.Grey, textColor = Tidy.Ink) { otherKinds = false; onChoose(TvKind.NOT_SURE) }
        }
    }
    ScreenFrame(top = {
        val actions = LocalAppActions.current
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextLink("Feedback", { actions.feedback(FeedbackRequest(FeedbackKind.FEATURE, "welcome")) }, color = Tidy.Muted)
            dev.tidytv.app.ui.ThemeToggleButton()
            TextLink("Restaurar TV", onRestore, icon = Icons.Rounded.Restore)
        }
    }) {
        if (update != null) UpdateBanner(update, onDismissUpdate)
        if (savedTvs.isNotEmpty()) {
            Text("Suas TVs", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                savedTvs.take(5).forEach { tv ->
                    TvCard(tv.title, savedSubtitle(tv), onClick = { onSavedTv(tv) }, trailing = {
                        val up = tv.host in online
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(10.dp).background(if (up) Tidy.Green else Tidy.Muted.copy(alpha = 0.4f), CircleShape)
                                    .semantics { contentDescription = if (up) "Na rede" else "Não encontrada na rede" },
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Rounded.ChevronRight, null, Modifier.size(28.dp), tint = Tidy.Muted)
                        }
                    })
                }
            }
            ConnectBlock()
            var pick by remember { mutableStateOf(false) }
            TextLink("TV travou após alguma alteração?", { if (savedTvs.size == 1) onRescue(savedTvs[0]) else pick = true }, color = Tidy.Muted)
            if (pick) AlertDialog(
                onDismissRequest = { pick = false },
                title = { Text("Qual TV travou?") },
                text = {
                    Column {
                        savedTvs.forEach { tv ->
                            TextButton({ pick = false; onRescue(tv) }) { Text(tv.title) }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton({ pick = false }) { Text("Cancelar") } },
            )
            HeroMascot(height = 96.dp)
        } else {
            HeroMascot(height = 120.dp)
            Bubble("Oi! Vamos deixar sua TV limpa e rápida.")
        }
        if (savedTvs.isEmpty()) ConnectBlock()
        ChipRow(center = true) {
            InfoChip(Icons.Rounded.Favorite, "Grátis")
            InfoChip(Icons.Rounded.Shield, "Nunca apaga")
            InfoChip(Icons.Rounded.Backup, "Backup antes")
        }
    }
}

@Composable
private fun UpdateBanner(update: UpdateInfo, onDismiss: () -> Unit) {
    val actions = LocalAppActions.current
    Row(
        Modifier.fillMaxWidth()
            .background(Tidy.Yellow, RoundedCornerShape(18.dp))
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "TidyTV ${update.version} disponível", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink,
            modifier = Modifier.weight(1f),
        )
        TextLink("Baixar", { actions.openUrl(UpdateCheck.SITE_URL) })
        TextLink("Agora não", onDismiss, color = Tidy.Muted)
    }
}

@Composable
fun UnsupportedScreen(onBack: () -> Unit) {
    ScreenFrame(bottom = { BigButton("Voltar", onBack, color = Tidy.Blue) }) {
        HeroMascot(worried = true)
        Title("Samsung e LG não são compatíveis")
        Body("TVs Samsung usam Tizen e TVs LG usam webOS. Nenhuma delas permite que o celular desative apps como no Android TV.")
        Note("Se a sua Samsung ou LG tiver um Chromecast, Fire TV Stick ou Google TV conectado, escolha esse aparelho aqui.", color = Tidy.BlueSoft, textColor = Tidy.Ink)
    }
}

@Composable
fun GetReadyScreen(kind: TvKind?, mode: Mode, onReady: () -> Unit) {
    val fire = kind == TvKind.FIRE_TV
    ScreenFrame(bottom = { BigButton("Minha TV está pronta", onReady) }) {
        Title(if (mode == Mode.RESTORE) "Vamos reconectar à sua TV" else "Prepare sua TV")
        Body(if (mode == Mode.RESTORE) "TV ligada, mesmo Wi-Fi e depuração ainda ativa." else "Leva cerca de um minuto, e só na primeira vez.")
        Outline {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (fire) {
                    NumberedStep(1, "Toque 7 vezes no nome do Fire TV", "Configurações › Meu Fire TV › Sobre")
                    NumberedStep(2, "Ative a Depuração ADB", "Meu Fire TV › Opções do desenvolvedor")
                    NumberedStep(3, "Permita na TV", "Marque Sempre permitir e depois Permitir")
                } else {
                    NumberedStep(1, "Toque 7 vezes em Build / Versão", "Configurações › Sistema › Sobre › Build do SO do Android TV")
                    NumberedStep(2, "Ative a Depuração USB", "Opções do desenvolvedor. Ative também a Depuração sem fio, se houver.")
                    NumberedStep(3, "Permita na TV", "Marque Sempre permitir e toque em Permitir")
                }
            }
        }
        MoreInfo("Precisa de ajuda?", link = "Precisa de ajuda?") {
            Body("Deixe o celular na mesma rede Wi-Fi da TV.", color = Tidy.Ink)
            Note("Usa TV Box ou Stick alimentado pela porta USB da TV? Ligue na tomada durante o processo para não desligar no meio.")
            if (!fire) {
                Body("Em algumas TVs a Depuração sem fio aparece como Depuração de rede ou ADB pela rede. Quando ativada, o TidyTV pede apenas uma vez o código exibido na tela.", color = Tidy.Ink)
                Note(
                    "TV no cabo de rede? Em muitas TVs a Depuração sem fio fica cinza até conectar no Wi-Fi. Ligue o Wi-Fi da TV na mesma rede do celular, ative a depuração e depois pode voltar ao cabo.",
                    color = Tidy.BlueSoft, textColor = Tidy.Ink,
                )
            }
        }
    }
}

internal fun savedSubtitle(tv: KnownTv, now: Long = System.currentTimeMillis()): String {
    val mins = ((now - tv.lastSeen) / 60_000).coerceAtLeast(0)
    val ago = when {
        tv.lastSeen <= 1_000_000L -> null
        mins < 2 -> "usada agora há pouco"
        mins < 60 -> "usada há $mins min"
        mins < 60 * 24 -> "usada há ${mins / 60} h"
        mins < 60 * 24 * 60 -> "usada há ${mins / (60 * 24)} dias"
        else -> "usada há bastante tempo"
    }
    return listOfNotNull(tv.model.takeIf { it.isNotBlank() && it != tv.title }, tv.host.takeIf { it.isNotBlank() }, ago).joinToString("  ·  ")
}
