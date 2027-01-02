package dev.tidytv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.MoreInfo
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.Check
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.Mood
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.NumberedStep
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TvCard
import dev.tidytv.core.flow.ConnectEvent
import dev.tidytv.core.flow.ConnectMachine
import dev.tidytv.core.flow.ConnectState
import dev.tidytv.core.flow.FoundTv

@Composable
fun ConnectScreen(state: ConnectState, onEvent: (ConnectEvent) -> Unit, onShareLogs: () -> Unit) {
    when (state) {
        is ConnectState.Scanning -> Scanning(state, onEvent)
        is ConnectState.NothingFound -> NothingFound(state, onEvent)
        is ConnectState.Connecting -> Waiting(state.tv, "Conectando à ${state.tv.title}…")
        is ConnectState.PressAllow -> PressAllow(state, onEvent)
        is ConnectState.Connected -> ScreenFrame {
            HeroMascot(mood = Mood.HAPPY)
            Bubble("TV encontrada!", color = Tidy.GreenSoft, textColor = Tidy.GreenInk) { Check(Tidy.Green, 30.dp) }
            TvCard(state.tv.title, state.tv.subtitle)
        }
        is ConnectState.Pairing -> Pairing(state, onEvent)
        is ConnectState.TurnOnDebugging -> Help(
            "Ative a Depuração sem fio",
            "${state.tv.title} respondeu, mas a depuração pela rede está desligada.",
            listOf(
                "Na TV: Configurações › Sistema › Opções do desenvolvedor.",
                "Ative Depuração sem fio (ou Depuração de rede / ADB pela rede).",
                "Está cinza? A TV pode estar no cabo de rede. Ligue o Wi-Fi dela na mesma rede do celular e ative a depuração.",
                "Volte aqui e toque em Tentar novamente.",
            ),
            onEvent,
        )
        is ConnectState.Unreachable -> Help(
            "Não foi possível alcançar ${state.tv.host}",
            "Nada respondeu nesse endereço IP.",
            listOf(
                "Confira se a TV está ligada (fora do modo de espera) e conectada à rede.",
                "Confira se o celular está no mesmo Wi-Fi (não use dados móveis nem rede de visitantes).",
                "Veja o IP da TV em Configurações › Rede e Internet.",
            ),
            onEvent,
        )
        is ConnectState.Denied -> Help(
            "A TV recusou a conexão",
            "Alguém tocou em Negar na TV ou o aviso fechou.",
            listOf("Toque em Tentar novamente.", "Na TV, marque Sempre permitir a partir deste computador e toque em Permitir."),
            onEvent,
        )
        is ConnectState.Failed -> ScreenFrame(bottom = {
            BigButton("Tentar novamente", { onEvent(ConnectEvent.Retry) })
            Row { TextLink("Compartilhar logs", onShareLogs); dev.tidytv.app.ui.ReportProblemLink("connect") }
        }) {
            HeroMascot(worried = true)
            Title("Não deu certo")
            Body(state.message)
            TextLink("Escolher outra TV", { onEvent(ConnectEvent.Back) })
        }
    }
}

@Composable
private fun Scanning(state: ConnectState.Scanning, onEvent: (ConnectEvent) -> Unit) {
    var typing by rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = typing) { typing = false }
    ScreenFrame(bottom = {
        if (state.done) TextLink("Procurar novamente", { onEvent(ConnectEvent.StartScan) })
    }) {
        HeroMascot(mood = Mood.SEARCH)
        Bubble(
            when {
                state.lookingFor != null -> "Procurando ${state.lookingFor}…"
                state.found.isEmpty() -> "Procurando sua TV…"
                else -> "Toque na sua TV"
            },
        ) { if (!state.done) Spinner(26.dp) }
        if (state.lookingFor != null) Body("Sua TV pode estar com outro IP. O TidyTV está buscando de novo.")
        for (tv in state.found) TvCard(tv.title, tv.subtitle, onClick = { onEvent(ConnectEvent.Pick(tv)) })
        if (state.done || state.found.isNotEmpty()) {
            if (typing) IpField(false, onEvent) else TextLink("Não apareceu? Digitar o IP da TV", { typing = true })
        }
    }
}

@Composable
private fun NothingFound(state: ConnectState.NothingFound, onEvent: (ConnectEvent) -> Unit) {
    ScreenFrame(bottom = { TextLink("Procurar novamente", { onEvent(ConnectEvent.StartScan) }) }) {
        HeroMascot(worried = true)
        Title("Nenhuma TV encontrada ainda")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Digite o endereço IP da sua TV.", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted, modifier = Modifier.weight(1f))
            MoreInfo("Mesma rede?") {
                Body("Você encontra o IP na TV em Configurações › Rede e Internet (nome do Wi-Fi ou Ethernet).", color = Tidy.Ink)
                Body("Celular e TV precisam estar na mesma rede doméstica. Redes de visitantes e dados móveis não encontram a TV.", color = Tidy.Ink)
            }
        }
        IpField(state.badIp, onEvent)
    }
}

@Composable
private fun IpField(bad: Boolean, onEvent: (ConnectEvent) -> Unit) {
    var ip by rememberSaveable { mutableStateOf("") }
    val valid = ConnectMachine.isIp(ip)
    val bad = bad || (ip.count { it == '.' } == 3 && !valid)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = ip, onValueChange = { ip = it.filter { c -> c.isDigit() || c == '.' }.take(15) },
            label = { Text("IP da TV, ex.: 192.168.1.42") }, singleLine = true, isError = bad,
            supportingText = if (bad) { { Text("Esse endereço IP não parece válido.") } } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (valid) onEvent(ConnectEvent.TypedIp(ip)) }),
            modifier = Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.titleLarge,
        )
        BigButton("Conectar", { onEvent(ConnectEvent.TypedIp(ip)) }, enabled = valid)
    }
}

@Composable
private fun Waiting(tv: FoundTv, text: String) {
    ScreenFrame {
        HeroMascot()
        Bubble(text) { Spinner(26.dp) }
        TvCard(tv.title, tv.subtitle)
    }
}

@Composable
private fun PressAllow(state: ConnectState.PressAllow, onEvent: (ConnectEvent) -> Unit) {
    ScreenFrame(bottom = {
        if (state.canRetry) BigButton("Tentar novamente", { onEvent(ConnectEvent.Retry) })
        TextLink("Escolher outra TV", { onEvent(ConnectEvent.Back) })
    }) {
        HeroMascot()
        Bubble("Toque em Permitir na sua TV") { Spinner(26.dp) }
        AllowDialogPicture()
        Body("Marque Sempre permitir primeiro, para não pedir de novo.")
        if (state.canRetry) Note("Sem resposta? Se o aviso sumiu da TV, toque em Tentar novamente.")
        MoreInfo("Pedindo toda vez?") {
            Body("Se você não marcou Sempre permitir, a TV pergunta sempre. Conecte novamente e marque a opção.", color = Tidy.Ink)
            Body("Continua pedindo? Nas Opções do desenvolvedor da TV, ative \"Desativar tempo limite de autorização ADB\" e mantenha a Depuração sem fio ligada.", color = Tidy.Ink)
        }
    }
}

@Composable
private fun AllowDialogPicture() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF1A1026)).padding(18.dp)
            .semantics { contentDescription = "A TV exibe: Permitir depuração USB? com Sempre permitir e Permitir" },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Permitir depuração USB?", style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(22.dp).clip(RoundedCornerShape(5.dp)).background(Tidy.Blue), contentAlignment = Alignment.Center) { Check(androidx.compose.ui.graphics.Color.White, 16.dp) }
            Spacer(Modifier.width(10.dp))
            Text("Sempre permitir a partir deste computador", style = MaterialTheme.typography.bodyMedium, color = androidx.compose.ui.graphics.Color.White)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text("CANCELAR", style = MaterialTheme.typography.labelMedium, color = androidx.compose.ui.graphics.Color(0xFFB8C2E0), modifier = Modifier.padding(10.dp))
            Text("PERMITIR", style = MaterialTheme.typography.labelMedium, color = Tidy.Ink,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Tidy.Yellow).padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun Pairing(state: ConnectState.Pairing, onEvent: (ConnectEvent) -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf("") }
    val submit = { onEvent(ConnectEvent.SubmitCode(code, port.toIntOrNull())) }
    ScreenFrame(bottom = {
        BigButton(if (state.busy) "Conectando…" else "Conectar", submit, enabled = !state.busy && code.length == 6)
        TextLink("Escolher outra TV", { onEvent(ConnectEvent.Back) })
    }) {
        TvCard(state.tv.title, state.tv.subtitle)
        Title("Digite o código exibido na TV", align = TextAlign.Center)
        Body("Na TV: Opções do desenvolvedor › Depuração sem fio › Parear dispositivo com código.", align = TextAlign.Center)
        CodeBoxes(code) { code = it }
        if (state.tv.pairPort == null) OutlinedTextField(
            value = port, onValueChange = { port = it.filter(Char::isDigit).take(5) },
            label = { Text("Porta") }, singleLine = true,
            supportingText = { Text("O número após os dois-pontos na TV, ex.: 37155") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
        )
        state.error?.let { Note(it, color = Tidy.RedSoft, textColor = Tidy.Red) }
        if (state.busy) Row(verticalAlignment = Alignment.CenterVertically) { Spinner(); Spacer(Modifier.width(10.dp)); Body("Pareando…") }
    }
}

@Composable
private fun CodeBoxes(code: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = code, onValueChange = { onChange(it.filter(Char::isDigit).take(6)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Código de pareamento, 6 dígitos" },
        decorationBox = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until 6) {
                    Box(
                        Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(12.dp))
                            .background(Tidy.Grey)
                            .border(2.dp, if (i == code.length) Tidy.Blue else Tidy.Line, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(code.getOrNull(i)?.toString() ?: "–", style = MaterialTheme.typography.headlineMedium,
                            color = if (i < code.length) Tidy.Ink else Tidy.Muted)
                    }
                }
            }
        },
    )
}

@Composable
private fun Help(title: String, intro: String, steps: List<String>, onEvent: (ConnectEvent) -> Unit) {
    ScreenFrame(bottom = {
        BigButton("Tentar novamente", { onEvent(ConnectEvent.Retry) })
        TextLink("Escolher outra TV", { onEvent(ConnectEvent.Back) })
    }) {
        HeroMascot(worried = true)
        Title(title)
        Body(intro)
        MoreInfo(title, link = "Como resolver") {
            steps.forEachIndexed { i, s -> NumberedStep(i + 1, s) }
        }
    }
}
