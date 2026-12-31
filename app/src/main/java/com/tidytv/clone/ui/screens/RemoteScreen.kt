package com.tidytv.clone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.model.KnownTvPackages
import com.tidytv.clone.ui.TvViewModel
import com.tidytv.clone.ui.theme.TidyColors
import com.tidytv.clone.ui.theme.dottedGridBackground
import com.tidytv.clone.ui.theme.liquidGlassCard
import com.tidytv.clone.ui.theme.liquidGlassTintCard
import kotlin.math.abs

@Composable
fun RemoteScreen(vm: TvViewModel) {
    var mode by remember { mutableStateOf("dpad") } // dpad | touchpad
    var showKeyboardDialog by remember { mutableStateOf(false) }
    var textInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar matching video frame 11:12
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Power button
            Surface(
                shape = CircleShape,
                color = Color(0xFFFEE2E2),
                modifier = Modifier
                    .size(42.dp)
                    .clickable { vm.sendKey(26) } // KEYCODE_POWER
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Power", tint = Color(0xFFDC2626))
                }
            }

            // Back to dashboard / TV name pill
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.clickable { vm.navigate(AppScreen.DASHBOARD) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        vm.deviceInfo?.model?.take(12) ?: "TV",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Keyboard & Apps shortcut icons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDBEAFE),
                    modifier = Modifier.size(40.dp).clickable { showKeyboardDialog = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Keyboard, contentDescription = "Teclado", tint = TidyColors.CardTidyBlue)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDBEAFE),
                    modifier = Modifier.size(40.dp).clickable { vm.navigate(AppScreen.APPS) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.GridView, contentDescription = "Apps", tint = TidyColors.CardTidyBlue)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Segmented toggle: D-pad | Touchpad
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xFFE2E8F0),
            modifier = Modifier.width(240.dp)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf("dpad" to "D-pad", "touchpad" to "Touchpad").forEach { (key, label) ->
                    val selected = mode == key
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) Color.White else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { mode = key }
                    ) {
                        Text(
                            label,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = if (selected) TidyColors.InkDark else TidyColors.InkMuted,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // Main D-Pad OR Touchpad (faithful to frames 11:12 and 11:14)
        if (mode == "dpad") {
            Box(
                modifier = Modifier
                    .size(254.dp)
                    .liquidGlassTintCard(TidyColors.CardTidyBlue, cornerRadius = 127.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = { vm.sendKey(19) }, // DPAD_UP
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp).size(56.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Cima", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                IconButton(
                    onClick = { vm.sendKey(20) }, // DPAD_DOWN
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).size(56.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Baixo", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                IconButton(
                    onClick = { vm.sendKey(21) }, // DPAD_LEFT
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).size(56.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Esquerda", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                IconButton(
                    onClick = { vm.sendKey(22) }, // DPAD_RIGHT
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(56.dp)
                ) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Direita", tint = Color.White, modifier = Modifier.size(34.dp))
                }

                // White center OK button
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(92.dp)
                        .clickable { vm.sendKey(23) } // DPAD_CENTER
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("OK", color = TidyColors.CardTidyBlue, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                    }
                }
            }
        } else {
            var dragX by remember { mutableFloatStateOf(0f) }
            var dragY by remember { mutableFloatStateOf(0f) }
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White.copy(alpha = 0.85f),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { vm.sendKey(23) },
                            onLongPress = { vm.sendKey(4) }
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { dragX = 0f; dragY = 0f },
                            onDrag = { _, dragAmount ->
                                dragX += dragAmount.x
                                dragY += dragAmount.y
                            },
                            onDragEnd = {
                                if (abs(dragX) > abs(dragY) && abs(dragX) > 45f) {
                                    vm.sendKey(if (dragX > 0) 22 else 21)
                                } else if (abs(dragY) > 45f) {
                                    vm.sendKey(if (dragY > 0) 20 else 19)
                                }
                            }
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                    Text(
                        "Swipe to move · Tap to select · Press and hold to go back",
                        color = TidyColors.InkMuted,
                        textAlign = TextAlign.Center,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Back / Home / Menu row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RemoteNavPill("Back", Icons.AutoMirrored.Filled.ArrowBack, Modifier.weight(1f)) { vm.sendKey(4) }
            RemoteNavPill("Home", Icons.Default.Home, Modifier.weight(1f)) { vm.sendKey(3) }
            RemoteNavPill("Menu", Icons.Default.Menu, Modifier.weight(1f)) { vm.sendKey(82) }
        }

        Spacer(Modifier.height(14.dp))

        // Volume & Media Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Vertical volume + mute
            Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.sendKey(25) }) { Icon(Icons.Default.Remove, "Vol -") }
                    IconButton(onClick = { vm.sendKey(164) }) { Icon(Icons.AutoMirrored.Filled.VolumeUp, "Mute", tint = TidyColors.CardTidyBlue) }
                    IconButton(onClick = { vm.sendKey(24) }) { Icon(Icons.Default.Add, "Vol +") }
                }
            }

            // Media buttons
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { vm.sendKey(89) }) { Icon(Icons.Default.FastRewind, "Voltar") }
                    Surface(
                        shape = CircleShape,
                        color = TidyColors.CardTidyBlue,
                        modifier = Modifier.size(44.dp).clickable { vm.sendKey(85) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, "Play/Pause", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { vm.sendKey(90) }) { Icon(Icons.Default.FastForward, "Avançar") }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Favorite Shortcuts Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(vm.favoritePackages) { pkg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.clickable { vm.launchApp(pkg) }
                ) {
                    Text(
                        text = KnownTvPackages.friendlyName(pkg),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TidyColors.InkDark,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (showKeyboardDialog) {
        AlertDialog(
            onDismissRequest = { showKeyboardDialog = false },
            title = { Text("Digitar na TV") },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Digite o texto...") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.sendText(textInput)
                    textInput = ""
                    showKeyboardDialog = false
                }) { Text("Enviar") }
            },
            dismissButton = {
                TextButton(onClick = { showKeyboardDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun RemoteNavPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.dp,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = TidyColors.CardTidyBlue, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TidyColors.InkDark)
        }
    }
}
