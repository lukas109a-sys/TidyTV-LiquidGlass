package com.tidytv.clone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tidytv.clone.model.AppScreen
import com.tidytv.clone.ui.TvViewModel
import com.tidytv.clone.ui.screens.*
import com.tidytv.clone.ui.theme.TidyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TidyTheme {
                TidyTvRoot()
            }
        }
    }
}

@Composable
fun TidyTvRoot(vm: TvViewModel = viewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm.statusToast) {
        val msg = vm.statusToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (vm.screen) {
                AppScreen.CONNECT -> ConnectScreen(vm)
                AppScreen.GUIDE -> GuideScreen(vm)
                AppScreen.DASHBOARD -> DashboardScreen(vm)
                AppScreen.TIDY_UP -> TidyUpScreen(vm)
                AppScreen.HOME_SCREEN -> HomeScreenSetupScreen(vm)
                AppScreen.REMOTE -> RemoteScreen(vm)
                AppScreen.SEND_FILES -> SendFilesScreen(vm)
                AppScreen.APPS -> AppsManagerScreen(vm)
                AppScreen.CHECK_TV -> CheckTvScreen(vm)
                AppScreen.FREE_UP -> FreeUpScreen(vm)
                AppScreen.BLOCK_ADS -> BlockAdsScreen(vm)
                AppScreen.RESTORE -> RestoreScreen(vm)
            }

            if (vm.isBusy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White, shadowElevation = 8.dp) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(14.dp))
                            Text(
                                vm.busyMessage.ifBlank { "Aguarde..." },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
