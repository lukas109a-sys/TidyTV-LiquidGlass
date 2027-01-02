package dev.tidytv.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.tidytv.app.HomeAction
import dev.tidytv.app.HomeState
import dev.tidytv.app.LookId
import dev.tidytv.app.TidyState
import dev.tidytv.app.ui.AppIcon
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.Bubble
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.Check
import dev.tidytv.app.ui.ChoiceCard
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.InfoChip
import dev.tidytv.app.ui.Mood
import dev.tidytv.app.ui.MoreInfo
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.Outline
import dev.tidytv.app.ui.ProgressBar
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.core.lists.HomeApp
import dev.tidytv.core.ops.PkgResult

@Composable
fun TidyingScreen(s: TidyState, onRestore: () -> Unit, onContinue: () -> Unit, onShareLogs: () -> Unit) {
    val stopped = s.stopReason != null
    ScreenFrame(bottom = if (!stopped) null else { {
        BigButton("Restaurar tudo", onRestore, color = Tidy.Green, leading = { Icon(Icons.Rounded.Restore, null, tint = Color.White) })
        TextLink("Manter alterações e continuar", onContinue)
        Row { TextLink("Compartilhar logs", onShareLogs); dev.tidytv.app.ui.ReportProblemLink("tidy") }
    } }) {
        if (stopped) {
            HeroMascot(worried = true)
            Title("O TidyTV parou por segurança")
            Note(s.stopReason!!)
            Body("Sua TV está segura. ${s.disabledCount} apps foram desativados antes da pausa; Restaurar tudo liga todos de volta.")
        } else {
            Bubble(if (s.saving) "Salvando backup, mantenha a TV ligada" else "Limpando sua TV…") { Spinner(26.dp) }
            ProgressBar(if (s.order.isEmpty()) 0f else s.results.size / s.order.size.toFloat(), Tidy.Green)
            if (s.reconnecting) Note("O Wi-Fi caiu. Reconectando e continuando de onde parou…", color = Tidy.BlueSoft, textColor = Tidy.Ink)
        }
        Outline {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (c in s.order) Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(c.pkg, c.label, 34.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(c.label, style = MaterialTheme.typography.titleMedium, color = Tidy.Ink, modifier = Modifier.weight(1f))
                    Status(s.results[c.pkg], running = !stopped && !s.finished)
                }
            }
        }
    }
}

@Composable
private fun Status(r: PkgResult?, running: Boolean) {
    when (r) {
        is PkgResult.Disabled -> Check(Tidy.Green, 26.dp)
        is PkgResult.Removed -> Small(if (r.yours) "desinstalado" else "removido da TV", Tidy.GreenInk)
        is PkgResult.AlreadyOff -> Small("já desativado")
        is PkgResult.NotInstalled -> Small("não está nesta TV")
        is PkgResult.Skipped -> Small("mantido ativo")
        is PkgResult.Failed -> Small("não desativou", Tidy.Red)
        null -> if (running) Spinner(20.dp, Tidy.Line) else Small("não alterado")
    }
}

@Composable
private fun Small(t: String, color: Color = Tidy.Muted) =
    Text(t, style = MaterialTheme.typography.labelMedium, color = color)

private data class HomeChoiceItem(
    val app: HomeApp,
    val presetLook: LookId?,
    val title: String,
    val tag: String?,
    val benefit: String,
    val themePreviewId: String? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreenStep(
    s: HomeState,
    disabledCount: Int,
    onToggle: (String) -> Unit,
    onChoose: (HomeApp, LookId?) -> Unit,
    onInstall: () -> Unit,
    onSkip: () -> Unit,
    onAction: (HomeAction, Boolean) -> Unit,
    onContinue: () -> Unit,
    onShareLogs: () -> Unit,
    onCancelPlayStore: () -> Unit = {},
    onOpenLook: () -> Unit = {},
    onCloseLook: () -> Unit = {},
    onApplyLook: (LookId) -> Unit = {},
    onApplyPhoto: (dev.tidytv.app.PickedFile) -> Unit = {},
    onSharp: (Boolean) -> Unit = {},
) {
    when (s) {
        is HomeState.Offer -> if (s.untested) ScreenFrame(bottom = { BigButton("OK", onSkip) }) {
            if (disabledCount > 0) InfoChip(Icons.Rounded.CheckCircle, "$disabledCount apps desativados")
            UntestedHomeCard()
        } else {
            val choices = buildList {
                if (HomeApp.STYLED in s.available) {
                    add(
                        HomeChoiceItem(
                            app = HomeApp.STYLED,
                            presetLook = LookId.LIQUID_GLASS,
                            title = "Liquid Glass",
                            tag = "Estilo iPhone",
                            benefit = "Vidro líquido cristalino estilo iPhone (iOS 26), bordas especulares, dock flutuante e opção Liquid Glass direto na TV",
                            themePreviewId = "liquid-glass",
                        ),
                    )
                    add(
                        HomeChoiceItem(
                            app = HomeApp.STYLED,
                            presetLook = LookId.NOVA_1,
                            title = "Minimalista Claro · Nova 1",
                            tag = "Nova 1",
                            benefit = "Visual claro estilo estúdio: fundo branco suave, relógio fino escuro, dock flutuante branco e foco limpo",
                            themePreviewId = "nova-1",
                        ),
                    )
                    add(
                        HomeChoiceItem(
                            app = HomeApp.STYLED,
                            presetLook = LookId.NOVA_2,
                            title = "Curvas de Luz · Nova 2",
                            tag = "Nova 2",
                            benefit = "Ondas neon roxo e azul elétrico, destaque do app no topo, dock em vidro translúcido e ícones coloridos",
                            themePreviewId = "nova-2",
                        ),
                    )
                    add(
                        HomeChoiceItem(
                            app = HomeApp.STYLED,
                            presetLook = LookId.GLASS,
                            title = "Vidro",
                            tag = "Vidro fosco",
                            benefit = "Dock em vidro fosco, luz suave e halo na cor de cada app",
                            themePreviewId = "glass",
                        ),
                    )
                }
                if (HomeApp.SIMPLE in s.available) {
                    add(
                        HomeChoiceItem(
                            app = HomeApp.SIMPLE,
                            presetLook = null,
                            title = "Simples",
                            tag = null,
                            benefit = "Tela limpa e ultraleve (54 KB), só com seus apps e relógio",
                        ),
                    )
                }
                if (HomeApp.PROJECTIVY in s.available) {
                    add(
                        HomeChoiceItem(
                            app = HomeApp.PROJECTIVY,
                            presetLook = null,
                            title = "Projectivy",
                            tag = "Popular",
                            benefit = "Fileiras personalizáveis pela Play Store da TV",
                        ),
                    )
                }
            }
            val selectedTitle = choices.firstOrNull { it.app == s.app && it.presetLook == s.presetLook }?.title ?: s.app.title

            ScreenFrame(bottom = {
                BigButton("Usar $selectedTitle", onInstall)
                TextLink("Manter minha tela inicial atual", onSkip, color = Tidy.Muted)
            }) {
                if (disabledCount > 0) InfoChip(Icons.Rounded.CheckCircle, "$disabledCount apps desativados")
                if (s.styledIsHome) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Launcher de vidro ativa", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink, modifier = Modifier.weight(1f))
                    TextLink("Mais visuais", onOpenLook, icon = Icons.Rounded.Palette)
                }
                s.ourHome?.let { own -> Outline {
                    Text("Organizar apps da sua tela inicial", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                    Text(own.tip, style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
                } }
                Title("Escolha sua nova tela inicial")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Só seus aplicativos, sem anúncios.", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted, modifier = Modifier.weight(1f))
                    MoreInfo("Telas iniciais") {
                        Body("Sem anúncios e sem recomendações patrocinadas. Sua tela original volta em 1 toque pelo botão Restaurar.", color = Tidy.Ink)
                        for (app in s.available) {
                            Text(app.title, style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                            Body(app.blurb)
                        }
                    }
                }
                for (item in choices) ChoiceCard(
                    item.title,
                    selected = item.app == s.app && item.presetLook == s.presetLook,
                    onClick = { onChoose(item.app, item.presetLook) },
                    tag = item.tag,
                    line = item.benefit,
                    preview = { HomeChoicePreview(item) },
                )
                if (s.options.isNotEmpty() && s.app != HomeApp.PROJECTIVY) Outline {
                    Text("Apps no dock da tela inicial", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (o in s.options) AppChipLayout(o.pkg, o.label, o.pkg in s.chosen) { onToggle(o.pkg) }
                    }
                }
            }
        }
        is HomeState.WaitingForPlayStore -> ScreenFrame(bottom = {
            TextLink("Escolher outra tela inicial", onCancelPlayStore)
        }) {
            HeroMascot(mood = Mood.SEARCH, height = 130.dp)
            Title("Toque em Instalar na TV")
            Body("Use o controle da TV para instalar. O TidyTV continua sozinho logo em seguida.")
            Bubble("Aguardando instalação…") { Spinner(26.dp) }
        }
        HomeState.Running -> ScreenFrame {
            HeroMascot()
            Bubble("Instalando e aplicando sua nova tela inicial…") { Spinner(26.dp) }
            Body("Leva cerca de 30 segundos. Não pressione o controle agora.")
        }
        is HomeState.Look -> LookScreen(s.look, onCloseLook, onApplyLook, onApplyPhoto, onSharp)
        is HomeState.Installed -> ScreenFrame(bottom = {
            if (s.app == HomeApp.STYLED) BigButton("Mais visuais (Galeria de Vidro, Aurora, Sua foto…)", onOpenLook, color = Tidy.BlueSoft, textColor = Tidy.Ink)
            BigButton("Continuar", onContinue)
        }) {
            HeroMascot(mood = Mood.HAPPY)
            Bubble("Nova tela inicial ativada!", color = Tidy.GreenSoft, textColor = Tidy.GreenInk) { Check(Tidy.Green, 30.dp) }
            HomePreview(s.app)
            Body(s.app.tip)
            Body("Algumas TVs voltam para a tela antiga após reiniciar. Se isso ocorrer, abra Verificar TV e toque em Restaurar minha tela inicial.", color = Tidy.Muted)
        }
        is HomeState.Problem -> {
            var ethernet by rememberSaveable { mutableStateOf(false) }
            ScreenFrame(bottom = {
                when (s.action) {
                    HomeAction.REPLACE_COPY -> BigButton("Substituir", { onAction(HomeAction.REPLACE_COPY, false) })
                    HomeAction.TURN_OFF_SETUP_APP -> BigButton("Tentar novamente", { onAction(HomeAction.TURN_OFF_SETUP_APP, ethernet) })
                    HomeAction.RETRY -> BigButton("Tentar novamente", { onAction(HomeAction.RETRY, false) })
                    null -> Unit
                }
                TextLink(if (s.action == null) "Continuar" else "Pular e manter tela atual", onContinue)
                Row { TextLink("Compartilhar logs", onShareLogs); if (s.worried) dev.tidytv.app.ui.ReportProblemLink("tidy") }
            }) {
                HeroMascot(worried = s.worried)
                Title(if (s.worried) "Precisamos dar uma olhada" else "Tela inicial não alterada")
                Body(s.message)
                if (s.action == HomeAction.TURN_OFF_SETUP_APP) Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(ethernet, { ethernet = it })
                    Text("Minha TV usa cabo de rede, não Wi-Fi", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink)
                }
                if (s.rescue.isNotEmpty()) Outline {
                    Text("Se a TV ficar estranha, estes comandos restauram (pelo computador):", style = MaterialTheme.typography.bodyMedium, color = Tidy.Muted)
                    for (c in s.rescue) Text(c, style = MaterialTheme.typography.labelMedium, color = Tidy.Ink)
                }
            }
        }
    }
}

val HomeApp.title: String get() = when (this) {
    HomeApp.SIMPLE -> "Simples"
    HomeApp.STYLED -> "Liquid Glass / Vidro"
    HomeApp.PROJECTIVY -> "Projectivy"
}

private val HomeApp.blurb: String get() = when (this) {
    HomeApp.SIMPLE -> "Uma tela calma e ultraleve (54 KB) só com seus apps, HDMI e relógio. Reorganize os apps direto pela TV. Dá para voltar à original a qualquer momento."
    HomeApp.STYLED -> "Launcher com visual Liquid Glass estilo iPhone (iOS 26), Minimalista Claro (Nova 1), Curvas de Luz (Nova 2), Vidro e seletor direto na TV."
    HomeApp.PROJECTIVY -> "Launcher gratuita popular com fileiras personalizáveis. Instalada direto pela Play Store da TV."
}

private val HomeApp.preview: Int? get() = when (this) {
    HomeApp.SIMPLE -> dev.tidytv.app.R.drawable.home_simple
    HomeApp.STYLED -> dev.tidytv.app.R.drawable.home_styled
    HomeApp.PROJECTIVY -> null
}

val HomeApp.tip: String get() = when (this) {
    HomeApp.SIMPLE -> "Aperte Início (Home) no controle para ver. Segure OK (ou Menu) em um app para mover, trocar ou remover."
    HomeApp.STYLED -> "Aperte Início (Home) no controle para ver. Segure OK em Configurações na TV para alternar entre Liquid Glass, Nova 1, Nova 2, Vidro e Padrão a qualquer hora."
    HomeApp.PROJECTIVY -> "Aperte Início (Home) no controle para ver. Personalize nas configurações do próprio Projectivy."
}

@Composable
private fun HomeChoicePreview(item: HomeChoiceItem) {
    val context = LocalContext.current
    val themeId = item.themePreviewId
    if (themeId != null) {
        val bitmap = remember(themeId) {
            runCatching {
                context.assets.open("themes/$themeId/screenshot.jpg").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                "Prévia ${item.title}",
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop,
            )
            return
        }
    }
    HomePreview(item.app)
}

@Composable
private fun HomePreview(app: HomeApp) {
    val res = app.preview
    if (res != null) Image(
        painterResource(res), "Tela inicial ${app.title}",
        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop,
    ) else Column(
        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1B1B3A)).padding(12.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Projectivy Launcher", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text("pela Google Play na sua TV", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
    }
}

@Composable
fun UntestedHomeCard() {
    CardBox(color = Tidy.Grey) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Home, null, tint = Tidy.Muted)
            Spacer(Modifier.width(10.dp))
            Text("A tela inicial da sua TV ainda não é suportada", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
        }
    }
}
