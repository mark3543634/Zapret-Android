package com.zapret.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapret.android.ui.theme.*
import com.zapret.android.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val autostart by vm.autostart.collectAsState()
    val watchdog by vm.watchdogEnabled.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(16.dp))
        SectionLabel("НАСТРОЙКИ")
        Spacer(Modifier.height(16.dp))

        SettingToggle(
            title = "Автозапуск",
            subtitle = "Запускать при включении устройства",
            checked = autostart,
            onCheckedChange = { vm.setAutostart(it) }
        )

        Spacer(Modifier.height(8.dp))

        SettingToggle(
            title = "Watchdog",
            subtitle = "Перезапускать tpws при падении",
            checked = watchdog,
            onCheckedChange = { vm.setWatchdog(it) }
        )

        Spacer(Modifier.height(24.dp))
        SectionLabel("ИНФОРМАЦИЯ")
        Spacer(Modifier.height(8.dp))

        InfoCard(
            items = listOf(
                "Движок" to "tpws v72.12",
                "Механизм" to "VpnService + SOCKS5",
                "Root" to "Не требуется"
            )
        )

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ZapretCard {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontSize = 13.sp)
                Text(subtitle, color = TextDimmed, fontSize = 10.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = BgDark,
                    checkedTrackColor = AccentGreen,
                    uncheckedThumbColor = TextDimmed,
                    uncheckedTrackColor = BgCardElevated
                )
            )
        }
    }
}

@Composable
private fun InfoCard(items: List<Pair<String, String>>) {
    ZapretCard {
        Column(Modifier.padding(12.dp)) {
            items.forEachIndexed { i, (key, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(key, color = TextDimmed, fontSize = 11.sp)
                    Text(value, color = TextSecondary, fontSize = 11.sp)
                }
                if (i < items.size - 1) {
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = BorderColor, thickness = 0.5.dp)
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}
