package com.zapret.android

import android.Manifest
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapret.android.ui.screens.HomeScreen
import com.zapret.android.ui.screens.LogsScreen
import com.zapret.android.ui.screens.SettingsScreen
import com.zapret.android.ui.theme.*
import com.zapret.android.ui.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val notifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* ignore result */ }

    private val vpnPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* VPN permission handled by ViewModel */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Request VPN permission if needed
        VpnService.prepare(this)?.let { vpnPermission.launch(it) }

        setContent {
            ZapretTheme {
                ZapretApp(viewModel)
            }
        }
    }
}

@Composable
private fun ZapretApp(vm: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        Tab(Icons.Filled.Home, "ГЛАВНАЯ"),
        Tab(Icons.Filled.List, "ЛОГИ"),
        Tab(Icons.Filled.Settings, "НАСТРОЙКИ")
    )

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(
                containerColor = BgCard,
                tonalElevation = 0.dp
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(20.dp)) },
                        label = {
                            Text(tab.label, fontSize = 8.sp, letterSpacing = 1.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentGreen,
                            selectedTextColor = AccentGreen,
                            unselectedIconColor = TextDimmed,
                            unselectedTextColor = TextDimmed,
                            indicatorColor = BgCardElevated
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selectedTab) {
                0 -> HomeScreen(vm)
                1 -> LogsScreen(vm)
                2 -> SettingsScreen(vm)
            }
        }
    }
}

private data class Tab(val icon: ImageVector, val label: String)
