package com.tidytv.clone.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.ui.TvViewModel
import com.tidytv.clone.ui.theme.TidyColors
import com.tidytv.clone.ui.theme.dottedGridBackground
import com.tidytv.clone.ui.theme.liquidGlassCard
import com.tidytv.clone.ui.theme.liquidGlassTintCard

@Composable
fun DashboardScreen(vm: TvViewModel) {
    val info = vm.deviceInfo
    val disabledCount = vm.disabledPackagesCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .dottedGridBackground()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top row: <- Change TV
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { vm.disconnect() }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Change TV",
                    tint = TidyColors.CardTidyBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Change TV",
                    color = TidyColors.CardTidyBlue,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
            }
            IconButton(onClick = { vm.refreshTvState() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Atualizar", tint = TidyColors.InkMuted)
            }
        }

        // Cute Blue TV Mascot (matches video top illustration)
        TidyMascot(modifier = Modifier.size(64.dp))

        Spacer(Modifier.height(6.dp))

        // TV Info Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Mini colorful TV screen badge
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFFF59E0B))
                        )
                    )
                    .border(2.dp, TidyColors.InkDark, RoundedCornerShape(6.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = info?.model ?: "GoogleTV",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TidyColors.InkDark
                )
                Text(
                    text = "${info?.manufacturer ?: "Smart TV"} • ${info?.ip ?: ""}",
                    fontSize = 12.sp,
                    color = TidyColors.InkMuted
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Storage & RAM pills
        StatusPill(
            icon = Icons.Default.Storage,
            text = info?.freeStorageText ?: "-- GB free",
            tint = TidyColors.InkMuted
        )
        Spacer(Modifier.height(6.dp))
        StatusPill(
            icon = Icons.Default.Memory,
            text = info?.freeRamText ?: "-- MB RAM free",
            tint = TidyColors.CardHomeGreen
        )

        Spacer(Modifier.height(18.dp))

        // 2-Column Colorful Grid (exact order & colors from video)
        val tiles = listOf(
            DashboardTile(
                title = "Tidy up",
                icon = Icons.Default.CleaningServices,
                bg = TidyColors.CardTidyBlue,
                fg = Color.White,
                badge = if (disabledCount > 0) "✓ $disabledCount off" else null,
                target = AppScreen.TIDY_UP
            ),
            DashboardTile(
                title = "Remote",
                icon = Icons.Default.SettingsRemote,
                bg = TidyColors.CardRemotePurple,
                fg = Color.White,
                target = AppScreen.REMOTE
            ),
            DashboardTile(
                title = "Send files",
                icon = Icons.Default.Upload,
                bg = TidyColors.CardSendOrange,
                fg = Color.White,
                target = AppScreen.SEND_FILES
            ),
            DashboardTile(
                title = "Home\nscreen",
                icon = Icons.Default.Home,
                bg = TidyColors.CardHomeGreen,
                fg = Color.White,
                target = AppScreen.HOME_SCREEN
            ),
            DashboardTile(
                title = "Apps",
                icon = Icons.Default.GridView,
                bg = TidyColors.CardAppsBlue,
                fg = Color.White,
                target = AppScreen.APPS
            ),
            DashboardTile(
                title = "Check my\nTV",
                icon = Icons.Default.CheckCircleOutline,
                bg = TidyColors.CardCheckYellow,
                fg = TidyColors.InkDark,
                target = AppScreen.CHECK_TV
            ),
            DashboardTile(
                title = "Free up",
                icon = Icons.Default.AutoDelete,
                bg = TidyColors.CardFreeTeal,
                fg = Color.White,
                target = AppScreen.FREE_UP
            ),
            DashboardTile(
                title = "Block ads",
                icon = Icons.Default.Shield,
                bg = TidyColors.CardBlockLavender,
                fg = Color.White,
                badge = if (vm.dnsAdBlockEnabled) "ON" else null,
                target = AppScreen.BLOCK_ADS
            )
        )

        tiles.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { tile ->
                    TidyTileCard(
                        tile = tile,
                        modifier = Modifier.weight(1f),
                        onClick = { vm.navigate(tile.target) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Restore full-width button at bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .liquidGlassTintCard(TidyColors.CardRestoreSlate, cornerRadius = 22.dp)
                .clickable { vm.navigate(AppScreen.RESTORE) }
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Restore, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Restore",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
                Text(
                    if (disabledCount > 0) "$disabledCount alterados" else "Padrão",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

private data class DashboardTile(
    val title: String,
    val icon: ImageVector,
    val bg: Color,
    val fg: Color,
    val badge: String? = null,
    val target: AppScreen
)

@Composable
private fun TidyTileCard(
    tile: DashboardTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(134.dp)
            .liquidGlassTintCard(tile.bg, cornerRadius = 24.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = tile.icon,
                contentDescription = tile.title,
                tint = tile.fg,
                modifier = Modifier.size(28.dp)
            )
            Column {
                Text(
                    text = tile.title,
                    color = tile.fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 20.sp
                )
                if (tile.badge != null) {
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = tile.badge,
                            color = tile.fg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(icon: ImageVector, text: String, tint: Color) {
    Box(
        modifier = Modifier.liquidGlassCard(cornerRadius = 50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TidyColors.InkDark)
        }
    }
}

@Composable
fun TidyMascot(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Rounded blue TV body
        drawRoundRect(
            color = Color(0xFF3B82F6),
            topLeft = Offset(w * 0.15f, h * 0.18f),
            size = Size(w * 0.70f, h * 0.62f),
            cornerRadius = CornerRadius(14f, 14f)
        )
        // Inner lighter screen
        drawRoundRect(
            color = Color(0xFF60A5FA),
            topLeft = Offset(w * 0.23f, h * 0.26f),
            size = Size(w * 0.54f, h * 0.44f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        // Eyes
        drawCircle(Color.White, radius = w * 0.055f, center = Offset(w * 0.40f, h * 0.44f))
        drawCircle(Color.White, radius = w * 0.055f, center = Offset(w * 0.60f, h * 0.44f))
        drawCircle(Color(0xFF0F172A), radius = w * 0.025f, center = Offset(w * 0.40f, h * 0.44f))
        drawCircle(Color(0xFF0F172A), radius = w * 0.025f, center = Offset(w * 0.60f, h * 0.44f))
        // Legs
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.38f, h * 0.80f), Offset(w * 0.34f, h * 0.94f), strokeWidth = 6f)
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.62f, h * 0.80f), Offset(w * 0.66f, h * 0.94f), strokeWidth = 6f)
    }
}
