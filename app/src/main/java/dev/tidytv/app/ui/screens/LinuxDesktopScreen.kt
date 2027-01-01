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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Instala e abre um ambiente de computador Linux real (XFCE4 + Termux:X11 + Firefox + Loja Linux) na TV. */
@Composable
fun LinuxDesktopScreen(
    s: LinuxDesktopUiState,
    tvName: String?,
    onInstall: () -> Unit,
    onLaunch: (legacyDrawing: Boolean) -> Unit,
    onRefresh: () -> Unit,
    onUninstall: () -> Unit,
    onBack: () -> Unit,
) {
    val st = s.state
    val ready = st?.readyToLaunch == true
    val partiallyInstalled = st != null && (st.termuxInstalled || st.x11Installed)

    ScreenFrame(
        top = { TopBar("Minha TV", onBack, tvName) },
        bottom = {
            if (!s.loading) {
                if (ready) {
                    BigButton(
                        if (s.busy) (s.progress ?: "Abrindo Linux Desktop…") else "Abrir Linux Desktop na TV",
                        { onLaunch(false) },
                        color = Color(0xFF0F766E),
                        enabled = !s.busy,
                    )
                    BigButton(
                        "Abrir em modo compatível (tela preta)",
                        { onLaunch(true) },
                        color = Color.White,
                        textColor = Tidy.Ink,
                        enabled = !s.busy,
                    )
                } else {
                    BigButton(
                        if (s.busy) (s.progress ?: "Instalando na TV…") else "Instalar Linux Desktop (XFCE)",
                        onInstall,
                        color = Color(0xFF0F766E),
                        enabled = !s.busy,
                    )
                    if (partiallyInstalled && !s.busy) {
                        BigButton(
                            "Já terminou na TV? Abrir Desktop agora",
                            { onLaunch(false) },
                            color = Color.White,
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
                    InfoChip(Icons.Rounded.Memory, "${formatMb(mb)} RAM", color = Tidy.BlueSoft, textColor = Tidy.Ink)
                }
            }

            if (st.lowStorage) {
                Note(
                    "Sua TV está com menos de 2 GB livres. Recomenda-se abrir 'Liberar espaço' no menu anterior antes de instalar o XFCE + Firefox.",
                    color = Tidy.Amber,
                    textColor = Tidy.AmberInk,
                )
            }

            CardBox(color = if (ready) Tidy.GreenSoft else Tidy.Card) {
                Text("Status na Smart TV", style = MaterialTheme.typography.titleMedium, color = if (ready) Tidy.GreenInk else Tidy.Ink)
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StatusLine("Termux (sistema Linux base)", st.termuxInstalled)
                    StatusLine("Termux:X11 (tela gráfica com janelas e mouse)", st.x11Installed)
                    StatusLine("Ambiente Desktop XFCE4 + Firefox", st.desktopInstalled)
                }
                if (!s.busy) {
                    Row(Modifier.padding(top = 8.dp)) {
                        TextLink("Atualizar status", onRefresh, small = true)
                    }
                }
            }
        }

        CardBox(color = Tidy.GreenSoft) {
            Text("O que você ganha na TV", style = MaterialTheme.typography.titleMedium, color = Tidy.GreenInk)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Área de trabalho completa (XFCE4) com barra de tarefas, menu Iniciar e janelas redimensionáveis",
                    "Suporte total a mouse e teclado USB ou Bluetooth ligados na TV",
                    "Navegador de computador (Firefox) com abas, WhatsApp Web, Google Docs, Canva e Office Online",
                    "Loja de Apps Linux no desktop para instalar GIMP, VLC, VS Code e até Debian + LibreOffice em 1 tecla",
                    "Ajuste automático do Android 12+ (Phantom Process Killer) para o Linux não fechar sozinho",
                ).forEach { Text("✓  $it", style = MaterialTheme.typography.bodyLarge, color = Tidy.Ink) }
            }
        }

        Body(
            "Dica: conecte um mouse e teclado (USB ou Bluetooth) na TV. Quando quiser abrir o Desktop direto pela TV sem o celular, adicione o Termux e o Termux:X11 na tela inicial Liquid Glass pela Biblioteca de Apps (no Termux, basta digitar 'pc').",
            color = Tidy.Muted,
        )

        if (partiallyInstalled && !s.busy) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
