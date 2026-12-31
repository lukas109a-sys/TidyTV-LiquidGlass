package dev.tidytv.app.ui

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import dev.tidytv.core.lists.Group
import dev.tidytv.core.ops.VoiceTargetKind

val Group.titlePt: String get() = when (this) {
    Group.ADS_TRACKING -> "Anúncios e rastreamento"
    Group.PRELOADED -> "Apps pré-instalados"
    Group.VOICE -> "Assistente de voz"
    Group.CASTING -> "Espelhamento e transmissão"
    Group.UPDATES -> "Atualizações de sistema"
    Group.STREAMING -> "Apps de streaming"
}

val TURN_OFF_STEPS_PT = listOf(
    "Na TV, abra Configurações › Sistema › Opções do desenvolvedor.",
    "Desative a Depuração USB e a Depuração de rede (ou Depuração sem fio).",
    "Volte aqui e toque em Verificar se desligou.",
)

fun reasonPt(reason: String): String = when {
    reason.contains("needed by Android", true) -> "essencial para o Android"
    reason.contains("in use by your TV", true) -> "em uso pela sua TV agora"
    reason.contains("list for this TV", true) -> "a lista desta TV recomenda manter"
    reason.contains("TV inputs", true) -> "necessário para entradas HDMI, controle ou teclado"
    else -> reason
}

@Composable
fun rememberVoiceSearchLauncher(
    onResult: (String) -> Unit,
    onUnavailable: () -> Unit,
): ManagedActivityResultLauncher<Intent, ActivityResult> = rememberLauncherForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
) { res ->
    if (res.resultCode == Activity.RESULT_OK) {
        val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        if (!spoken.isNullOrEmpty()) onResult(spoken)
    }
}

fun launchVoiceSearch(
    launcher: ManagedActivityResultLauncher<Intent, ActivityResult>,
    target: VoiceTargetKind?,
    onUnavailable: () -> Unit,
) {
    val label = if (target == VoiceTargetKind.YOUTUBE) "YouTube" else "SmartTube"
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR")
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale uma música ou vídeo para buscar no $label…")
    }
    try {
        launcher.launch(intent)
    } catch (_: ActivityNotFoundException) {
        onUnavailable()
    }
}

fun originTitlePt(origin: dev.tidytv.core.lists.Origin): String = when (origin) {
    dev.tidytv.core.lists.Origin.YOURS -> "Apps que você instalou"
    dev.tidytv.core.lists.Origin.PREINSTALLED -> "Pré-instalados"
}

fun feedbackKindLabelPt(kind: dev.tidytv.app.data.FeedbackKind): String = when (kind) {
    dev.tidytv.app.data.FeedbackKind.BUG -> "Algo deu errado"
    dev.tidytv.app.data.FeedbackKind.PRAISE -> "Funcionou muito bem"
    dev.tidytv.app.data.FeedbackKind.FEATURE -> "Uma ideia"
    dev.tidytv.app.data.FeedbackKind.QUESTION -> "Uma dúvida"
}

fun tradeOffPt(pkg: String, fallback: String): String = when (pkg) {
    "com.google.android.katniss", "com.google.android.tv.assistant" -> "O botão de microfone do controle para de funcionar."
    "com.google.android.tv.remote.service" -> "O microfone e o controle Google TV no celular param de funcionar."
    "com.google.android.apps.mediashell" -> "O espelhamento (Chromecast) para esta TV para de funcionar."
    "com.tcl.ttvs" -> "Para o rastreamento da TCL, mas também desativa atualizações de firmware da TCL."
    "com.google.android.youtube.tvmusic" -> "O YouTube Music não vai abrir."
    "com.google.android.apps.nbu.smartconnect.tv" -> "O compartilhamento do celular para a TV para de funcionar."
    "com.tcl.keyhelp" -> "Alguns botões de atalho do controle podem parar de abrir seus apps."
    "com.tcl.micmanager" -> "O microfone do controle pode parar de funcionar."
    "com.tcl.suspension" -> "O botão flutuante de atalho da TCL desaparece."
    "com.google.android.videos" -> "A loja Google TV e suas fileiras de TV ao vivo somem."
    else -> fallback
}

fun appNotePt(pkg: String, note: String): String {
    val clean = note.removePrefix("This TV's list keeps it on. ")
    return when {
        clean.contains("Your TV's home screen", true) -> "Tela inicial da sua TV. Altere em Tela inicial."
        clean.contains("Uninstalling is permanent", true) -> "Desinstalar é permanente. Baixe de novo na Google Play."
        clean.contains("tested list keeps it on", true) -> "A lista testada desta TV mantém este app ativo."
        clean.contains("leave it alone", true) -> "Listas de outras TVs recomendam não mexer."
        clean.contains("Not on any tested list", true) -> "Não está em nenhuma lista testada. Pesquise antes de desativar."
        clean.contains("Other TVs turn it off", true) -> "Outras TVs desativam; só desligue se você não usar."
        note.startsWith("This TV's list keeps it on. ") -> tradeOffPt(pkg, clean)
        else -> reasonPt(clean)
    }
}

