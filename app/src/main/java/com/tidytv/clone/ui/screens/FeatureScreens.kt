package com.tidytv.clone.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.model.CleanCategory
import com.tidytv.clone.ui.TvViewModel
import com.tidytv.clone.ui.theme.TidyColors
import com.tidytv.clone.ui.theme.dottedGridBackground

@Composable
fun TidyUpScreen(vm: TvViewModel) {
    val candidates = vm.getCleanCandidates()
    val streamingApps = vm.packages.filter { it.category == CleanCategory.STREAMING && it.isEnabled }
    var expandStreaming by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar("Tidy up (Limpeza)", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFECFDF5),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Backup automático ativo. Os apps são apenas desativados e podem ser restaurados a qualquer momento.",
                fontSize = 12.sp,
                color = Color(0xFF065F46),
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        listOf(
            CleanCategory.ADS,
            CleanCategory.PREINSTALLED,
            CleanCategory.VOICE,
            CleanCategory.FIRMWARE
        ).forEach { cat ->
            val count = vm.packages.count { it.category == cat && it.isEnabled }
            val checked = cat in vm.selectedCleanCategories
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable { vm.toggleCleanCategory(cat) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${cat.title} ($count)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(cat.subtitle, fontSize = 12.sp, color = TidyColors.InkMuted)
                    }
                    Checkbox(checked = checked, onCheckedChange = { vm.toggleCleanCategory(cat) })
                }
            }
        }

        // Expandable Streaming Apps
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { expandStreaming = !expandStreaming },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Streaming apps (${streamingApps.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Desmarque os que você usa (ex: YouTube Music)", fontSize = 12.sp, color = TidyColors.InkMuted)
                    }
                    Icon(
                        if (expandStreaming) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
                if (expandStreaming) {
                    Spacer(Modifier.height(8.dp))
                    streamingApps.forEach { app ->
                        val sel = app.packageName in vm.selectedStreamingToDisable
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.toggleStreamingPackage(app.packageName) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(app.label, fontSize = 13.sp)
                            Checkbox(checked = sel, onCheckedChange = { vm.toggleStreamingPackage(app.packageName) })
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { vm.runTidyUpClean() },
            enabled = candidates.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardTidyBlue)
        ) {
            Text("Desativar ${candidates.size} aplicativos", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
fun HomeScreenSetupScreen(vm: TvViewModel) {
    var selected by remember { mutableStateOf("simple") }

    val options = listOf(
        Triple("simple", "1. Simple (Recomendado)", "Layout limpo em grade, ultraleve e sem anúncios"),
        Triple("appletv", "2. Apple TV Style", "Visual moderno com cards amplos e banner do app em foco"),
        Triple("aura", "3. Liquid Glass (TV)", "Launcher estilo Liquid Glass com cápsulas de vidro translúcido e brilho especular"),
        Triple("compact", "4. Minimal Compact", "Foco máximo em velocidade para TVs com pouca memória RAM")
    )

    val homePreviewApps = vm.packages.filter {
        it.isEnabled && it.category == CleanCategory.STREAMING
    }.take(8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar("Home screen (4 Launchers)", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(10.dp))

        options.forEach { (id, title, desc) ->
            val active = selected == id
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (active) Color(0xFFEFF6FF) else Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clickable { selected = id }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = active, onClick = { selected = id })
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(desc, fontSize = 12.sp, color = TidyColors.InkMuted)
                    }
                }
            }
        }

        // "Apps on your home screen" preview card
        if (homePreviewApps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Apps on your home screen", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    homePreviewApps.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { app ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF1F5F9),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        app.label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { vm.applyBundledLauncher(selected) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardTidyBlue)
        ) {
            val btnLabel = when (selected) {
                "simple" -> "Usar Simple Launcher"
                "appletv" -> "Usar Apple TV Style"
                "aura" -> "Usar Liquid Glass TV"
                else -> "Usar Minimal Compact"
            }
            Text(btnLabel, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { vm.openLauncherInStore("com.spocky.projengmenu", "Projectivy Launcher") },
            modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Extra: Abrir Projectivy na Play Store da TV", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = { vm.restoreOriginalLauncher() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Restaurar para a tela inicial padrão", color = TidyColors.CardHomeGreen, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SendFilesScreen(vm: TvViewModel) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.sendFileUri(uri)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar("Send files", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(12.dp))
        Text(
            "Envie fotos, vídeos, músicas, documentos ou APKs direto para /sdcard/Download/ da Smart TV.",
            fontSize = 13.sp,
            color = TidyColors.InkMuted
        )
        Spacer(Modifier.height(16.dp))

        val buttons = listOf(
            Triple("Fotos", "image/*", TidyColors.CardTidyBlue),
            Triple("Vídeos", "video/*", TidyColors.CardRemotePurple),
            Triple("Músicas", "audio/*", TidyColors.CardHomeGreen),
            Triple("Documentos / APK", "*/*", TidyColors.CardSendOrange)
        )
        buttons.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, mime, color) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = color,
                        modifier = Modifier
                            .weight(1f)
                            .height(100.dp)
                            .clickable { picker.launch(arrayOf(mime)) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                            Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        if (vm.sentFilesLog.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Enviados recentemente", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            vm.sentFilesLog.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    Text(item, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
fun AppsManagerScreen(vm: TvViewModel) {
    var showSystem by remember { mutableStateOf(false) }
    val filtered = vm.packages.filter { it.isSystem == showSystem }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .padding(18.dp)
    ) {
        SubScreenTopBar("Apps (${filtered.size})", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !showSystem, onClick = { showSystem = false }, label = { Text("Instalados") })
            FilterChip(selected = showSystem, onClick = { showSystem = true }, label = { Text("Pré-instalados") })
        }

        Spacer(Modifier.height(10.dp))
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            filtered.forEach { app ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(app.packageName, fontSize = 11.sp, color = TidyColors.InkMuted)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { vm.setPackageEnabled(app.packageName, !app.isEnabled) }) {
                                Text(
                                    if (app.isEnabled) "Turn off" else "Turn on",
                                    color = if (app.isEnabled) TidyColors.CardSendOrange else TidyColors.CardHomeGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!app.isSystem) {
                                IconButton(onClick = { vm.uninstallPackage(app.packageName) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Desinstalar", tint = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheckTvScreen(vm: TvViewModel) {
    val info = vm.deviceInfo
    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar("Check my TV", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(12.dp))
        listOf(
            "Modelo" to (info?.model ?: "--"),
            "Fabricante" to (info?.manufacturer ?: "--"),
            "Android TV" to (info?.androidVersion?.ifBlank { "--" } ?: "--"),
            "Endereço IP" to (info?.ip ?: "--"),
            "Armazenamento livre" to (info?.freeStorageText ?: "--"),
            "Memória RAM livre" to (info?.freeRamText ?: "--"),
            "Total de pacotes" to "${vm.packages.size}",
            "Apps desativados" to "${vm.disabledPackagesCount}",
            "Bloqueio DNS Ads" to if (vm.dnsAdBlockEnabled) "Ativado" else "Desativado"
        ).forEach { (k, v) ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(k, color = TidyColors.InkMuted, fontSize = 13.sp)
                    Text(v, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TidyColors.InkDark)
                }
            }
        }
    }
}

@Composable
fun FreeUpScreen(vm: TvViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .padding(18.dp)
    ) {
        SubScreenTopBar("Free up (Cache)", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(18.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.AutoDelete, contentDescription = null, tint = TidyColors.CardFreeTeal, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(10.dp))
                Text(vm.deviceInfo?.freeStorageText ?: "--", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Remove arquivos temporários de cache dos aplicativos sem apagar seus logins.",
                    fontSize = 13.sp,
                    color = TidyColors.InkMuted
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { vm.freeUpCache() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardFreeTeal)
                ) {
                    Text("Limpar cache agora", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BlockAdsScreen(vm: TvViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .padding(18.dp)
    ) {
        SubScreenTopBar("Block ads", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (vm.dnsAdBlockEnabled) TidyColors.CardHomeGreen else TidyColors.CardBlockLavender,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    if (vm.dnsAdBlockEnabled) "Bloqueio DNS Ativo" else "Bloqueio DNS Desativado",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("dns.adguard-dns.com", fontSize = 12.sp, color = TidyColors.InkMuted)
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { vm.toggleAdBlockDns() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (vm.dnsAdBlockEnabled) TidyColors.CardRestoreSlate else TidyColors.CardTidyBlue
                    )
                ) {
                    Text(if (vm.dnsAdBlockEnabled) "Desbloquear (DNS padrão)" else "Bloquear anúncios", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFFFFBEB), modifier = Modifier.fillMaxWidth()) {
            Text(
                "Nota: O bloqueio via DNS remove rastreadores e anúncios de apps em geral, mas não bloqueia anúncios oficiais dentro de plataformas como YouTube.",
                fontSize = 12.sp,
                color = Color(0xFF92400E),
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}

@Composable
fun RestoreScreen(vm: TvViewModel) {
    val disabled = vm.packages.filter { !it.isEnabled }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar("Restore", onBack = { vm.navigate(AppScreen.DASHBOARD) })
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = { vm.restoreAll() },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardTidyBlue)
        ) {
            Text("Restaurar tudo ao padrão", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(16.dp))
        Text("Apps turned off (${disabled.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))

        disabled.forEach { app ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(app.packageName, fontSize = 11.sp, color = TidyColors.InkMuted)
                    }
                    TextButton(onClick = { vm.setPackageEnabled(app.packageName, true) }) {
                        Text("Turn on", color = TidyColors.CardTidyBlue, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
