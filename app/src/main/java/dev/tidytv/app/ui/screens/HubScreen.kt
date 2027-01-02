package dev.tidytv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tidytv.app.TvSummary
import dev.tidytv.app.ui.Check
import dev.tidytv.app.ui.HeroMascot
import dev.tidytv.app.ui.Mood
import dev.tidytv.app.ui.Note
import dev.tidytv.app.ui.ScreenFrame
import dev.tidytv.app.ui.TextLink
import dev.tidytv.app.ui.Tidy
import dev.tidytv.app.ui.TvCard
import dev.tidytv.app.ui.launchVoiceSearch
import dev.tidytv.app.ui.rememberVoiceSearchLauncher
import dev.tidytv.core.ops.VoiceTargetKind

private class HubItem(val icon: ImageVector, val title: String, val bg: Color, val fg: Color, val badge: String? = null, val onClick: () -> Unit)

/** Central Minha TV em PT-BR com busca por voz direta no SmartTube (fallback YouTube). */
@Composable
fun HubScreen(
    tv: TvSummary?,
    appsOff: Int,
    fireTv: Boolean,
    onTidy: () -> Unit,
    onRemote: () -> Unit,
    onFiles: () -> Unit,
    onHomeScreen: () -> Unit,
    onRestore: () -> Unit,
    onBack: () -> Unit,
    onCheck: () -> Unit = {},
    onSpace: () -> Unit = {},
    onAds: () -> Unit = {},
    onApps: () -> Unit = {},
    onVoiceButton: () -> Unit = {},
    voiceButtonActive: Boolean = false,
    onLinuxDesktop: () -> Unit = {},
    linuxDesktopReady: Boolean = false,
    facts: dev.tidytv.app.HubFacts = dev.tidytv.app.HubFacts(),
    voiceTarget: VoiceTargetKind? = null,
    voiceStatus: String? = null,
    onVoiceSearch: (String) -> Unit = {},
    onVoiceUnavailable: () -> Unit = {},
    onClearVoiceStatus: () -> Unit = {},
) {
    var voiceTextSheet by remember { mutableStateOf(false) }
    val voiceLauncher = rememberVoiceSearchLauncher(
        onResult = onVoiceSearch,
        onUnavailable = {
            onVoiceUnavailable()
            voiceTextSheet = true
        },
    )
    val voiceBadge = when (voiceTarget) {
        VoiceTargetKind.SMARTTUBE -> "SmartTube"
        VoiceTargetKind.YOUTUBE -> "YouTube"
        null -> "SmartTube → YouTube"
    }

    val items = buildList {
        add(HubItem(Icons.Rounded.CleaningServices, "Limpar TV", Tidy.Blue, Color.White, if (appsOff > 0) (if (appsOff == 1) "1 desat." else "$appsOff desat.") else null, onTidy))
        add(HubItem(Icons.Rounded.SettingsRemote, "Controle", Tidy.Purple, Color.White, onClick = onRemote))
        add(HubItem(Icons.Rounded.SettingsVoice, "Botão de voz", Color(0xFFDC2626), Color.White, if (voiceButtonActive) "Ativo" else null, onVoiceButton))
        if (!fireTv) add(HubItem(Icons.Rounded.Home, "Tela inicial", Tidy.Green, Color.White, onClick = onHomeScreen))
        add(HubItem(Icons.Rounded.DesktopWindows, "Linux Desktop", Color(0xFF0F766E), Color.White, if (linuxDesktopReady) "Pronto" else "PC na TV", onLinuxDesktop))
        add(HubItem(Icons.Rounded.Upload, "Enviar arquivos", Tidy.Orange, Color.White, onClick = onFiles))
        add(HubItem(Icons.Rounded.Apps, "Aplicativos", Tidy.Blue, Color.White, onClick = onApps))
        add(HubItem(Icons.Rounded.TaskAlt, "Verificar TV", Tidy.Yellow, Tidy.Ink, onClick = onCheck))
        add(HubItem(Icons.Rounded.Storage, "Liberar espaço", Tidy.Green, Color.White, onClick = onSpace))
        add(HubItem(Icons.Rounded.Shield, "Bloquear anúncios", Tidy.Purple, Color.White, onClick = onAds))
        add(HubItem(Icons.Rounded.Restore, "Restaurar", Tidy.Grey, Tidy.Ink, onClick = onRestore))
    }
    ScreenFrame(top = {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextLink("Trocar TV", onBack, icon = Icons.AutoMirrored.Rounded.ArrowBack)
            dev.tidytv.app.ui.ThemeToggleButton()
        }
    }) {
        HeroMascot(mood = Mood.HAPPY, height = 84.dp)
        if (tv != null) TvCard(tv.title, tv.model)
        if (facts.any) dev.tidytv.app.ui.ChipRow(center = true) {
            facts.freeStorageMb?.let { dev.tidytv.app.ui.InfoChip(Icons.Rounded.Storage, "${gbOrMb(it)} livres", color = Tidy.BlueSoft, textColor = Tidy.Ink) }
            facts.freeRamMb?.let { dev.tidytv.app.ui.InfoChip(Icons.Rounded.Memory, "${gbOrMb(it)} RAM livre", color = Tidy.GreenSoft, textColor = Tidy.GreenInk) }
        }
        // Botão de destaque: Busca por Áudio -> SmartTube (fallback YouTube)
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFF7C3AED))))
                .clickable(role = Role.Button) {
                    launchVoiceSearch(voiceLauncher, voiceTarget) {
                        onVoiceUnavailable()
                        voiceTextSheet = true
                    }
                }
                .semantics { contentDescription = "Busca por voz no $voiceBadge" }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(Icons.Rounded.Mic, null, Modifier.size(32.dp), tint = Color.White)
            Column(Modifier.weight(1f)) {
                Text("Busca por voz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Peça músicas ou vídeos direto na TV", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.88f))
            }
            Text(
                voiceBadge,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        if (voiceStatus != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Note(voiceStatus, color = Tidy.BlueSoft, textColor = Tidy.Ink)
            }
            TextLink("Fechar aviso", onClearVoiceStatus, color = Tidy.Muted, small = true)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (pair.size == 2) {
                        HubTile(pair[0]); HubTile(pair[1])
                    } else {
                        HubTile(pair[0])
                    }
                }
            }
        }
    }
    if (voiceTextSheet) {
        var typed by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { voiceTextSheet = false },
            containerColor = Tidy.Card,
            title = { Text("Buscar no $voiceBadge", style = MaterialTheme.typography.titleLarge, color = Tidy.Ink) },
            text = {
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    singleLine = true,
                    placeholder = { Text("Música ou vídeo…", color = Tidy.Muted) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val q = typed.trim()
                        if (q.isNotEmpty()) {
                            onVoiceSearch(q)
                            voiceTextSheet = false
                        }
                    },
                    enabled = typed.isNotBlank(),
                ) { Text("Buscar", color = Tidy.Blue, style = MaterialTheme.typography.titleMedium) }
            },
            dismissButton = {
                TextButton({ voiceTextSheet = false }) { Text("Cancelar", color = Tidy.Muted, style = MaterialTheme.typography.titleMedium) }
            },
        )
    }
}

@Composable
private fun RowScope.HubTile(item: HubItem) {
    Column(
        Modifier.weight(1f).fillMaxHeight()
            .clip(RoundedCornerShape(22.dp)).background(item.bg)
            .semantics { contentDescription = if (item.badge != null) "${item.title}, ${item.badge}" else item.title }
            .clickable(role = Role.Button, onClick = item.onClick)
            .heightIn(min = 112.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(item.icon, null, Modifier.size(36.dp), tint = item.fg)
        Spacer(Modifier.weight(1f, fill = false))
        Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = item.fg)
        if (item.badge != null) Row(
            Modifier.clip(RoundedCornerShape(99.dp)).background(Tidy.BadgeBg).padding(start = 6.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Check(if (Tidy.isDark) Tidy.GreenInk else Tidy.Green, 16.dp)
            Spacer(Modifier.width(2.dp))
            Text(item.badge, style = MaterialTheme.typography.labelMedium, color = Tidy.GreenInk, maxLines = 1)
        }
    }
}

private fun gbOrMb(mb: Int) = if (mb >= 1024) String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.1f GB", mb / 1024.0) else "$mb MB"
