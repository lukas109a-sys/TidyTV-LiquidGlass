package com.tidytv.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class InstalledTvApp(
    val packageName: String,
    val label: String
)

class TvLauncherActivity : ComponentActivity() {

    private var currentMode by mutableStateOf("simple") // simple | appletv | aura | compact

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyModeFromIntent(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TvHomeRoot(
                    mode = currentMode,
                    onModeChange = { saveMode(it) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        applyModeFromIntent(intent)
    }

    private fun applyModeFromIntent(intent: Intent?) {
        val prefs = getSharedPreferences("tidytv_launcher", Context.MODE_PRIVATE)
        val extra = intent?.getStringExtra("launcher_mode")
        if (extra != null) {
            prefs.edit().putString("mode", extra).apply()
            currentMode = extra
        } else {
            currentMode = prefs.getString("mode", "simple") ?: "simple"
        }
    }

    private fun saveMode(mode: String) {
        getSharedPreferences("tidytv_launcher", Context.MODE_PRIVATE)
            .edit().putString("mode", mode).apply()
        currentMode = mode
    }
}

@Composable
fun TvHomeRoot(mode: String, onModeChange: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("tidytv_launcher", Context.MODE_PRIVATE) }

    var wallpaperIdx by remember { mutableIntStateOf(prefs.getInt("wallpaper", 0)) }
    var showAddApps by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var focusedAppName by remember { mutableStateOf("Seus Aplicativos") }

    val allApps = remember { loadLaunchableTvApps(context) }
    var hiddenPkgs by remember {
        mutableStateOf(prefs.getStringSet("hidden_pkgs", emptySet())?.toSet() ?: emptySet())
    }
    val visibleApps = allApps.filter { it.packageName !in hiddenPkgs }

    val wallpapers = listOf(
        Brush.linearGradient(listOf(Color(0xFF0B1120), Color(0xFF1E293B), Color(0xFF064E3B))),
        Brush.linearGradient(listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF0D9488))),
        Brush.linearGradient(listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF831843))),
        Brush.linearGradient(listOf(Color(0xFF18181B), Color(0xFF27272A))),
        Brush.linearGradient(listOf(Color(0xFF082F49), Color(0xFF0C4A6E), Color(0xFF1D4ED8)))
    )

    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember { SimpleDateFormat("EEEE, d MMM", Locale("pt", "BR")).format(Date()) }

    val headerLabel = when (mode) {
        "appletv" -> "TidyTV • Apple TV Style"
        "aura" -> "TidyTV • Liquid Glass"
        "compact" -> "TidyTV • Minimal Compact"
        else -> "TidyTV • Simple Clean"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(wallpapers[wallpaperIdx % wallpapers.size])
            .padding(horizontal = 40.dp, vertical = 26.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(headerLabel, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Icon(Icons.Default.Wifi, contentDescription = "Wi-Fi", tint = Color.White.copy(alpha = 0.85f))
                    Text(timeText, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            Spacer(Modifier.height(18.dp))

            // 4 Distinct Launcher Layouts
            when (mode) {
                "appletv" -> {
                    // Apple TV Style: Hero banner + bottom glass shelf
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.padding(top = 18.dp)) {
                            Text("EM FOCO", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(focusedAppName, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                            Text(dateText, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                        ) {
                            LazyRow(
                                modifier = Modifier.padding(18.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(visibleApps, key = { it.packageName }) { app ->
                                    AppTile(
                                        app = app,
                                        width = 156.dp,
                                        height = 104.dp,
                                        corner = 18.dp,
                                        accent = Color.White,
                                        onFocus = { focusedAppName = app.label },
                                        onClick = { launchTvApp(context, app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }

                "aura" -> {
                    // Aura Glass: Big clock hero + translucent floating grid
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(22.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(timeText, color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                                    Text(dateText, color = Color(0xFF99F6E4), fontSize = 14.sp)
                                }
                                Text(
                                    focusedAppName,
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(5),
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(visibleApps, key = { it.packageName }) { app ->
                                AppTile(
                                    app = app,
                                    height = 108.dp,
                                    corner = 20.dp,
                                    accent = Color(0xFF38BDF8),
                                    onFocus = { focusedAppName = app.label },
                                    onClick = { launchTvApp(context, app.packageName) }
                                )
                            }
                        }
                    }
                }

                "compact" -> {
                    // Minimal Compact: Ultra-fast 4-column pill list for low-RAM TVs
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(visibleApps, key = { it.packageName }) { app ->
                            var focused by remember { mutableStateOf(false) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (focused) Color(0xFF10B981) else Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .height(58.dp)
                                    .onFocusChanged {
                                        focused = it.isFocused
                                        if (it.isFocused) focusedAppName = app.label
                                    }
                                    .focusable()
                                    .clickable { launchTvApp(context, app.packageName) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (focused) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        app.label,
                                        color = if (focused) Color.Black else Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Simple Clean (Default): 6-column clean grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(visibleApps, key = { it.packageName }) { app ->
                            AppTile(
                                app = app,
                                height = 112.dp,
                                corner = 16.dp,
                                accent = Color(0xFF34D399),
                                onFocus = { focusedAppName = app.label },
                                onClick = { launchTvApp(context, app.packageName) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom Dock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvDockButton("Adicionar Apps", Icons.Default.Add) { showAddApps = true }
                    TvDockButton("Play Store", Icons.Default.Shop) { launchTvApp(context, "com.android.vending") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvDockButton("Trocar Launcher / Tema", Icons.Default.Palette) { showSettings = true }
                    TvDockButton("Config. TV", Icons.Default.Settings) {
                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                    }
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Escolher Launcher e Visual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("4 Launchers Embutidas", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onModeChange("simple") }) { Text("Simple") }
                        Button(onClick = { onModeChange("appletv") }) { Text("Apple TV") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onModeChange("aura") }) { Text("Liquid Glass") }
                        Button(onClick = { onModeChange("compact") }) { Text("Compact") }
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = {
                        wallpaperIdx = (wallpaperIdx + 1) % wallpapers.size
                        prefs.edit().putInt("wallpaper", wallpaperIdx).apply()
                    }) { Text("Trocar papel de fundo") }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("Fechar") }
            }
        )
    }

    if (showAddApps) {
        AlertDialog(
            onDismissRequest = { showAddApps = false },
            title = { Text("Mostrar / Ocultar Apps") },
            text = {
                Column {
                    allApps.take(12).forEach { app ->
                        val shown = app.packageName !in hiddenPkgs
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    hiddenPkgs = if (shown) hiddenPkgs + app.packageName else hiddenPkgs - app.packageName
                                    prefs.edit().putStringSet("hidden_pkgs", hiddenPkgs).apply()
                                }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.label)
                            Checkbox(checked = shown, onCheckedChange = null)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddApps = false }) { Text("Concluir") }
            }
        )
    }
}

@Composable
private fun AppTile(
    app: InstalledTvApp,
    width: androidx.compose.ui.unit.Dp? = null,
    height: androidx.compose.ui.unit.Dp,
    corner: androidx.compose.ui.unit.Dp,
    accent: Color,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val sizeMod = if (width != null) Modifier.width(width).height(height) else Modifier.fillMaxWidth().height(height)
    Surface(
        shape = RoundedCornerShape(corner),
        color = if (focused) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
        modifier = sizeMod
            .clip(RoundedCornerShape(corner))
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(corner)
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Apps, contentDescription = app.label, tint = Color.White, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                app.label,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvDockButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (focused) Color(0xFF10B981) else Color.White.copy(alpha = 0.14f),
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = if (focused) Color.Black else Color.White, modifier = Modifier.size(18.dp))
            Text(label, color = if (focused) Color.Black else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

private fun loadLaunchableTvApps(context: Context): List<InstalledTvApp> {
    val pm = context.packageManager
    val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return (pm.queryIntentActivities(leanback, 0) + pm.queryIntentActivities(standard, 0))
        .distinctBy { it.activityInfo.packageName }
        .filter { it.activityInfo.packageName != context.packageName }
        .map { InstalledTvApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .sortedBy { it.label.lowercase() }
}

private fun launchTvApp(context: Context, pkg: String) {
    val pm: PackageManager = context.packageManager
    val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
