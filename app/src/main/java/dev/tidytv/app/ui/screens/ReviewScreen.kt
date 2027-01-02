package dev.tidytv.app.ui.screens

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tidytv.app.BackupStatus
import dev.tidytv.app.ReviewState
import dev.tidytv.app.ui.AppIcon
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.ChipRow
import dev.tidytv.app.ui.IconBadge
import dev.tidytv.app.ui.InfoChip
import dev.tidytv.app.ui.MoreInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.ui.graphics.vector.ImageVector
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.Toggle
import dev.tidytv.app.ui.titlePt
import dev.tidytv.core.lists.Candidate
import dev.tidytv.core.lists.Group

private fun Group.badge(): Pair<Color, ImageVector> = when (this) {
    Group.ADS_TRACKING -> Color(0xFFFF4F6D) to Icons.Rounded.Campaign
    Group.PRELOADED -> Tidy.Orange to Icons.Rounded.Apps
    Group.VOICE -> Tidy.Purple to Icons.Rounded.Mic
    Group.CASTING -> Color(0xFF16A3C9) to Icons.Rounded.Cast
    Group.UPDATES -> Color(0xFF6B7A99) to Icons.Rounded.SystemUpdate
    Group.STREAMING -> Tidy.Green to Icons.Rounded.PlayArrow
}

private fun Group.warning(): String? = when (this) {
    Group.VOICE -> "Desativa botão de voz"
    Group.CASTING -> "Sem espelhamento"
    Group.UPDATES -> "Pausa atualizações"
    Group.STREAMING -> "Só os que não usa"
    else -> null
}

private fun Group.help(): String? = when (this) {
    Group.VOICE -> "Se desligar, o botão de microfone do controle da TV para de funcionar."
    Group.CASTING -> "Se desligar, você não poderá transmitir a tela do celular para a TV."
    Group.UPDATES -> "Desativa atualizações automáticas. Reative antes de atualizar a TV."
    Group.STREAMING -> "Marque apenas os que você não usa. Seus logins voltam se reativar."
    else -> null
}

@Composable
fun ReviewScreen(
    s: ReviewState,
    onToggleApp: (String) -> Unit,
    onToggleGroup: (Group, Boolean) -> Unit,
    onStart: () -> Unit,
    onRetryBackup: () -> Unit,
    onDone: () -> Unit,
    onShowMore: () -> Unit = {},
    onAllApps: () -> Unit = {},
    onUninstall: (Boolean) -> Unit = {},
) {
    val n = s.selected.size
    ScreenFrame(bottom = {
        when {
            s.noList && s.extra.isEmpty() -> BigButton("Concluir", onDone, color = Tidy.Blue)
            else -> BigButton(
                if (n == 0) "Escolha apps para desativar" else "Desativar $n app${if (n == 1) "" else "s"}", onStart,
                color = Tidy.Green, enabled = s.backup == BackupStatus.Saved && n > 0,
            )
        }
    }) {
        if (s.backup != BackupStatus.Saved) { BackupHeader(s.backup, onRetryBackup); return@ScreenFrame }
        if (s.noList) {
            val actions = dev.tidytv.app.ui.LocalAppActions.current
            BackupHeader(s.backup, onRetryBackup)
            Title("Ainda não há lista testada para esta TV")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (s.extra.isEmpty()) "Nada será alterado." else "Nada vem marcado. Você escolhe.", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted, modifier = Modifier.weight(1f))
                MoreInfo("Sem lista testada") {
                    Body("Seu backup está salvo. O TidyTV só marca apps de uma lista testada no mesmo modelo, e ainda não há uma para a sua.", color = Tidy.Ink)
                    Body("Abaixo estão apps que outras TVs costumam desativar. Escolha apenas os que você conhece — Restaurar tudo liga todos de volta.", color = Tidy.Ink)
                }
            }
            if (s.extra.isNotEmpty()) MoreAppsCard(s.extra, s.selected, onToggleApp)
            TextLink("Enviar modelo da minha TV", {
                actions.feedback(dev.tidytv.app.ui.FeedbackRequest(dev.tidytv.app.data.FeedbackKind.FEATURE, "no-list", s.tvDetails))
            })
            AllAppsCard(onAllApps)
            return@ScreenFrame
        }
        ChipRow {
            BackupHeader(s.backup, onRetryBackup)
            if (!s.exact) Row(verticalAlignment = Alignment.CenterVertically) {
                InfoChip(Icons.Rounded.Info, "Modelo parecido", color = Tidy.Yellow, textColor = Tidy.Ink)
                MoreInfo("Modelo parecido", color = Tidy.Ink) {
                    Body(
                        "Esta lista é para ${s.listTitle ?: "um modelo parecido"}, ainda não testada em ${s.yourTv?.let { "sua $it" } ?: "sua TV"}. Os itens seguros vêm marcados; revise o resto.",
                        color = Tidy.Ink,
                    )
                    Body("Segure em qualquer app para ver o pacote.", color = Tidy.Muted)
                }
            }
        }
        if (s.fewFound) FewFoundCard(s.candidates.size, onShowMore)
        for (group in Group.entries) {
            val apps = s.candidates.filter { it.group == group }
            if (apps.isNotEmpty()) GroupCard(group, apps, s.selected, onToggleApp, onToggleGroup)
        }
        if (s.extra.isNotEmpty()) MoreAppsCard(s.extra, s.selected, onToggleApp)
        KeptCard(s.kept)
        AllAppsCard(onAllApps)
    }
}

@Composable
private fun BackupHeader(b: BackupStatus, onRetry: () -> Unit) {
    when (b) {
        BackupStatus.Running -> Bubble("Salvando backup…") { Spinner(26.dp) }
        BackupStatus.Saved -> InfoChip(Icons.Rounded.CheckCircle, "Backup salvo")
        is BackupStatus.Failed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Note("${b.message} O TidyTV não altera nada sem backup.", color = Tidy.RedSoft, textColor = Tidy.Red)
            TextLink("Tentar backup novamente", onRetry)
        }
    }
}

@Composable
private fun FewFoundCard(count: Int, onShowMore: () -> Unit) {
    CardBox(color = Tidy.BlueSoft) {
        Text(
            if (count == 1) "Encontramos 1 app seguro para desativar" else "Encontramos $count apps seguros para desativar",
            style = MaterialTheme.typography.titleMedium, color = Tidy.Ink,
        )
        Spacer(Modifier.heightIn(min = 10.dp))
        BigButton("Mostrar mais apps", onShowMore, color = Tidy.SecondaryBg, textColor = Tidy.Ink)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreAppsCard(apps: List<Candidate>, selected: Set<String>, onToggleApp: (String) -> Unit) {
    Outline {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.AddCircle, Tidy.Blue)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Mais apps (${apps.size})", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                Text("De listas de outras TVs", style = MaterialTheme.typography.labelMedium, color = Tidy.Muted)
            }
            MoreInfo("Mais apps") {
                Body("Estes apps vêm de listas de outros modelos. Eles estão instalados na sua TV, mas não foram testados especificamente nela.", color = Tidy.Ink)
                Body("Nenhum vem marcado. Escolha apenas o que você conhece e não usa. Apps essenciais (Play Store, teclado, HDMI) nunca aparecem aqui.", color = Tidy.Ink)
                Body("Seu backup está salvo: Restaurar tudo liga tudo de volta.", color = Tidy.Ink)
            }
        }
        for (group in Group.entries) {
            val inGroup = apps.filter { it.group == group }
            if (inGroup.isEmpty()) continue
            ChipRow(Modifier.padding(top = 12.dp)) {
                Text(group.titlePt, style = MaterialTheme.typography.labelMedium, color = Tidy.Muted)
                group.warning()?.let { WarningChip(it) }
            }
            FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (a in inGroup) AppChip(a, a.pkg in selected) { onToggleApp(a.pkg) }
            }
        }
    }
}

@Composable
private fun WarningChip(text: String) =
    InfoChip(Icons.Rounded.WarningAmber, text, color = Tidy.Amber, textColor = Tidy.AmberInk)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupCard(group: Group, apps: List<Candidate>, selected: Set<String>, onToggleApp: (String) -> Unit, onToggleGroup: (Group, Boolean) -> Unit) {
    val on = apps.count { it.pkg in selected }
    val (color, icon) = group.badge()
    Outline {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, color)
            Spacer(Modifier.width(12.dp))
            Text("${group.titlePt} (${apps.size})", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink, modifier = Modifier.weight(1f))
            Toggle(on > 0, { onToggleGroup(group, it) }, group.titlePt)
        }
        group.warning()?.let { w ->
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                WarningChip(w)
                MoreInfo(group.titlePt, color = Tidy.AmberInk) { Body(group.help()!!, color = Tidy.Ink) }
            }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (a in apps) AppChip(a, a.pkg in selected) { onToggleApp(a.pkg) }
        }
    }
}

/** An app to pick: its real icon and its name on two lines. Long-press shows its package ID and what we know about it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppChipLayout(pkg: String, label: String, picked: Boolean, note: String = "", onClick: () -> Unit) {
    var details by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    if (details) dev.tidytv.app.ui.AppDetailsSheet(label, pkg, note) { details = false }
    Column(
        Modifier.width(80.dp).clip(RoundedCornerShape(14.dp))
            .combinedClickable(role = Role.Checkbox, onLongClickLabel = "Ver ID do pacote", onLongClick = { details = true }, onClick = onClick)
            .semantics { stateDescription = if (picked) "será desativado" else "continuará ativo" }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.alpha(if (picked) 1f else 0.4f)) { AppIcon(pkg, label, size = 46.dp) }
        Text(label, style = MaterialTheme.typography.labelMedium, color = if (picked) Tidy.Ink else Tidy.Muted, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun AppChip(c: Candidate, picked: Boolean, onClick: () -> Unit) = AppChipLayout(c.pkg, c.label, picked, c.note, onClick)

@Composable
private fun AllAppsCard(onClick: () -> Unit) {
    Outline(Modifier.clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Apps, Tidy.Blue)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Todos os apps desta TV", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                Text("Veja cada app com o consumo de RAM/espaço e desative ou desinstale o que quiser.", style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = Tidy.Muted)
        }
    }
}

@Composable
private fun KeptCard(kept: List<String>) {
    Outline {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Lock, Color(0xFF9AA3B8))
            Spacer(Modifier.width(12.dp))
            Text("Sempre mantidos", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
        }
        Text(
            (listOf("Play Store", "Google Play Services", "teclado", "controle e Bluetooth", "entradas HDMI e TV ao vivo") + kept.take(12)).joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted, modifier = Modifier.padding(top = 8.dp),
        )
    }
}
