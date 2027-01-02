package dev.tidytv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.tidytv.app.LinuxDesktopUiState
import dev.tidytv.app.ui.BigButton
import dev.tidytv.app.ui.Body
import dev.tidytv.app.ui.CardBox
import dev.tidytv.app.ui.ChipRow
import dev.tidytv.app.ui.InfoChip
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.SafetyBanner
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.Spinner
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.Title
import dev.tidytv.app.ui.TopBar
import dev.tidytv.core.ops.DesktopProfile

/** Instala, otimiza e abre o Linux Desktop Ultra-Leve (Openbox/XFCE 720p + Modo Foco Total) na TV Box. */
@Composable
fun LinuxDesktopScreen(
    s: LinuxDesktopUiState,
    tvName: String?,
    onInstall: () -> Unit,
    onInstallUltraLight: () -> Unit,
    onLaunch: (profile: DesktopProfile, focusMode: Boolean, legacyDrawing: Boolean) -> Unit,
    onExitPc: () -> Unit,
    onRefresh: () -> Unit,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
) {
    var focusMode by rememberSaveable { mutableStateOf(true) }
    val st = s.state
    val ready = st?.readyToLaunch == true
    val hasOpenbox = st?.ultraLightInstalled == true
    val partiallyInstalled = st != null && (st.termuxInstalled || st.x11Installed)

    ScreenFrame(
        top = { TopBar("Minha TV", onBack, tvName) },
        bottom = {
            if (!s.loading) {
                if (ready) {
                    if (hasOpenbox) {
                        BigButton(
                            if (s.busy) (s.progress ?: "Abrindo Modo Ultra-Leve…") else "Abrir Modo Ultra-Leve (Openbox 720p)",
                            { onLaunch(DesktopProfile.ULTRA_LIGHT, focusMode, false) },
                            color = Color(0xFF0F766E),
                            enabled = !s.busy,
                        )
                        BigButton(
                            "Abrir XFCE Otimizado (720p sem sombras)",
                            { onLaunch(DesktopProfile.XFCE_OPTIMIZED, focusMode, false) },
                            color = Tidy.SecondaryBg,
                            textColor = Tidy.Ink,
                            enabled = !s.busy,
                        )
                    } else {
                        BigButton(
                            if (s.busy) (s.progress ?: "Ativando Modo Ultra-Leve…") else "Ativar Modo Ultra-Leve (Openbox + 720p, ~20s)",
                            onInstallUltraLight,
                            color = Color(0xFF0F766E),
                            enabled = !s.busy,
                        )
                        BigButton(
                            "Abrir XFCE Otimizado (720p sem sombras)",
                            { onLaunch(DesktopProfile.XFCE_OPTIMIZED, focusMode, false) },
                            color = Tidy.SecondaryBg,
                            textColor = Tidy.Ink,
                            enabled = !s.busy,
                        )
                    }
                    BigButton(
                        "Sair do Modo PC e liberar TV",
                        onExitPc,
                        color = Tidy.Grey,
                        textColor = Tidy.Ink,
                        enabled = !s.busy,
                    )
                } else {
                    BigButton(
                        if (s.busy) (s.progress ?: "Instalando na TV…") else "Instalar Linux Desktop Ultra-Leve",
                        onInstall,
                        color = Color(0xFF0F766E),
                        enabled = !s.busy,
                    )
                    if (partiallyInstalled && !s.busy) {
                        BigButton(
                            "Já terminou na TV? Abrir Desktop agora",
                            { onLaunch(if (hasOpenbox) DesktopProfile.ULTRA_LIGHT else DesktopProfile.XFCE_OPTIMIZED, focusMode, false) },
                            color = Tidy.SecondaryBg,
                            textColor = Tidy.Ink,
                        )
                    }
                }
            }
        },
    ) {
        Title("Linux Desktop (PC na TV)")
        if (s.loading) {
            Row(Modifier.padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Spinner(26.dp)
                Spacer(Modifier.width(12.dp))
                Text("Verificando compatibilidade da TV…", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted)
            }
            return@ScreenFrame
        }

        if (s.busy && s.progress != null) {
            CardBox(color = Tidy.BlueSoft) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spinner(22.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.progress, style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                }
            }
        }

        s.message?.let {
            if (it.ok) SafetyBanner(it.message)
            else Note(it.message, color = Tidy.RedSoft, textColor = Tidy.Red)
        }

        if (st != null) {
            ChipRow {
                InfoChip(Icons.Rounded.DesktopWindows, "CPU ${st.abi}", color = Tidy.BlueSoft, textColor = Tidy.Ink)
                st.freeStorageMb?.let { mb ->
                    InfoChip(
                        Icons.Rounded.Storage,
                        "${formatMb(mb)} livres",
                        color = if (st.lowStorage) Tidy.Amber else Tidy.GreenSoft,
                        textColor = if (st.lowStorage) Tidy.AmberInk else Tidy.GreenInk,
                    )
                }
                st.freeRamMb?.let { mb ->
                    InfoChip(Icons.Rounded.Memory, "${formatMb(mb)} RAM livre", color = Tidy.BlueSoft, textColor = Tidy.Ink)
                }
            }

            if (st.lowStorage) {
                Note(
                    "Sua TV está com menos de 2 GB livres. Recomenda-se abrir 'Liberar espaço' no menu anterior antes de instalar pacotes novos.",
                    color = Tidy.Amber,
                    textColor = Tidy.AmberInk,
                )
            }

            // Modo Foco Total: congela/fecha o resto da TV Box enquanto o PC está aberto
            CardBox(color = Tidy.BlueSoft) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Modo Foco Total (congelar resto da TV)", style = MaterialTheme.typography.titleMedium, color = Tidy.Ink)
                        Text(
                            "Encerra apps em segundo plano (YouTube, Netflix, Play Store, Assistente, launcher), pausa animações e dedica 100% da RAM ao PC.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Tidy.Muted,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Switch(checked = focusMode, onCheckedChange = { focusMode = it }, enabled = !s.busy)
                }
            }

            CardBox(color = if (ready) Tidy.GreenSoft else Tidy.Card) {
                Text("Status na Smart TV", style = MaterialTheme.typography.titleMedium, color = if (ready) Tidy.GreenInk else Tidy.Ink)
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StatusLine("Termux (sistema Linux base)", st.termuxInstalled)
                    StatusLine("Termux:X11 (tela gráfica 720p HD)", st.x11Installed)
                    StatusLine("Modo Ultra-Leve (Openbox + barra Tint2, ~60 MB RAM)", st.ultraLightInstalled)
                    StatusLine("Ambiente XFCE4 + Navegador", st.desktopInstalled)
                }
                if (!s.busy) {
                    Row(Modifier.padding(top = 8.dp)) {
                        TextLink("Atualizar status", onRefresh, small = true)
                    }
                }
            }
        }

        CardBox(color = Tidy.GreenSoft) {
            Text("Como ficou muito mais leve na v2.3.0", style = MaterialTheme.typography.titleMedium, color = Tidy.GreenInk)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Modo Foco Total encerra apps da TV em segundo plano e libera centenas de MB de RAM antes de abrir o PC",
                    "Modo Ultra-Leve (Openbox + barra Tint2) usa só ~60 MB de RAM em vez de ~300 MB do XFCE",
                    "Resolução travada em 1280×720 HD esticada em tela cheia (2x a 9x menos pixels para a TV Box desenhar)",
                    "Compositor e sombras do XFCE desativados + dieta de RAM automática no Firefox + navegador super leve Falkon",
                    "Botão 'Sair do Modo PC' fecha tudo e devolve 100% da memória para a TV na hora",
                ).forEach { Text("✓  $it", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink) }
            }
        }

        Body(
            "Dica: no Modo Ultra-Leve, clique com o botão direito do mouse na área de trabalho para abrir o Menu Iniciar, ou use os atalhos na barra de tarefas embaixo.",
            color = Tidy.Muted,
        )

        if (partiallyInstalled && !s.busy) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextLink(
                    "Ficou tela preta? Abrir em modo compatível",
                    { onLaunch(if (hasOpenbox) DesktopProfile.ULTRA_LIGHT else DesktopProfile.XFCE_OPTIMIZED, focusMode, true) },
                    color = Tidy.Blue,
                    small = true,
                )
                if (ready) {
                    TextLink("Reinstalar / atualizar pacotes Linux", onInstall, color = Tidy.Blue, small = true)
                }
                TextLink("Desinstalar Linux Desktop da TV (libera espaço)", onUninstall, color = Tidy.Red, small = true)
            }
        }
    }
}

@Composable
private fun StatusLine(label: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (ok) {
            androidx.compose.material3.Icon(Icons.Rounded.CheckCircle, null, tint = Tidy.Green)
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink)
        } else {
            Text("○  $label", style = MaterialTheme.typography.bodyLarge, color = Tidy.Muted)
        }
    }
}

private fun formatMb(mb: Int): String =
    if (mb >= 1024) String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f GB", mb / 1024.0) else "$mb MB"
