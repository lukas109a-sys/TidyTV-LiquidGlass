package com.tidytv.clone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.ui.TvViewModel
import com.tidytv.clone.ui.theme.TidyColors
import com.tidytv.clone.ui.theme.dottedGridBackground

@Composable
fun ConnectScreen(vm: TvViewModel) {
    LaunchedEffect(Unit) {
        if (vm.discoveredTvs.isEmpty() && !vm.isScanning) {
            vm.scanNetwork()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        TidyMascot(modifier = Modifier.size(84.dp))
        Spacer(Modifier.height(10.dp))
        Text(
            "TidyTV",
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TidyColors.InkDark
        )
        Text(
            "Otimize sua Android TV ou Google TV pelo celular",
            fontSize = 13.sp,
            color = TidyColors.InkMuted
        )

        Spacer(Modifier.height(20.dp))

        // Step-by-step guide card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFEFF6FF),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(16.dp))
                .clickable { vm.navigate(AppScreen.GUIDE) }
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Primeiro uso? Ative o Modo Desenvolvedor na TV",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TidyColors.CardTidyBlue
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Toque aqui para ver o passo a passo de Depuração USB e IP.",
                    fontSize = 12.sp,
                    color = TidyColors.InkMuted
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Discovered TVs header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "TVs na rede Wi-Fi",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = TidyColors.InkDark
            )
            TextButton(onClick = { vm.scanNetwork() }, enabled = !vm.isScanning) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (vm.isScanning) "Procurando..." else "Procurar")
            }
        }

        if (vm.isScanning) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)))
            Spacer(Modifier.height(10.dp))
        }

        vm.discoveredTvs.forEach { tv ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { vm.connectToTv(tv.ip) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFDBEAFE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Tv, contentDescription = null, tint = TidyColors.CardTidyBlue)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(tv.label, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${tv.ip}:${tv.port}", fontSize = 12.sp, color = TidyColors.InkMuted)
                        }
                    }
                    Text("Conectar", color = TidyColors.CardTidyBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Manual IP Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Conectar pelo endereço IP",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TidyColors.InkDark
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = vm.manualIp,
                    onValueChange = { vm.manualIp = it },
                    placeholder = { Text("Ex: 192.168.0.66") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.connectToTv(vm.manualIp) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardTidyBlue)
                ) {
                    Text("Conectar na TV", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GuideScreen(vm: TvViewModel) {
    val steps = listOf(
        "1. Abra as Configurações da TV" to "Aperte na engrenagem do controle e depois na engrenagem ao lado do avatar.",
        "2. Sistema → Sobre" to "Role até o final em 'Build do SO do Android TV' e aperte OK várias vezes até aparecer 'Você agora é um desenvolvedor'.",
        "3. Ative a Depuração USB" to "Volte em Sistema → Opções do desenvolvedor e ative 'Depuração USB'.",
        "4. Veja o IP da TV" to "Vá em Configurações → Internet → rede conectada e anote o IP (ex: 192.168.0.66).",
        "5. Aceite na tela da TV" to "Ao conectar pelo celular, marque 'Sempre permitir' e clique em Permitir na televisão."
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        SubScreenTopBar(title = "Ativar Modo Desenvolvedor", onBack = { vm.navigate(AppScreen.CONNECT) })
        Spacer(Modifier.height(12.dp))
        steps.forEach { (title, desc) ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TidyColors.InkDark)
                    Spacer(Modifier.height(4.dp))
                    Text(desc, fontSize = 13.sp, color = TidyColors.InkMuted)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { vm.navigate(AppScreen.CONNECT) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = TidyColors.CardTidyBlue)
        ) {
            Text("Já ativei — Continuar", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = TidyColors.InkDark)
        }
        Text(
            text = title,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = TidyColors.InkDark
        )
    }
}
