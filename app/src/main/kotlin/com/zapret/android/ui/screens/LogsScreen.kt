package com.zapret.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapret.android.ui.theme.*
import com.zapret.android.ui.viewmodel.MainViewModel

@Composable
fun LogsScreen(vm: MainViewModel) {
    val logLines by vm.logLines.collectAsState()
    val listState = rememberLazyListState()

    LaunchedEffect(logLines.size) {
        if (logLines.isNotEmpty()) {
            listState.animateScrollToItem(logLines.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        SectionLabel("ЛОГИ TPWS  [${logLines.size}]")
        Spacer(Modifier.height(8.dp))

        Box(
            Modifier
                .fillMaxSize()
                .background(BgCard)
                .padding(8.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                items(logLines) { line ->
                    Text(
                        text = line,
                        color = logLineColor(line),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

private fun logLineColor(line: String) = when {
    line.contains("✗") || line.contains("error", ignoreCase = true) -> LogError
    line.contains("↺") || line.contains("Watchdog") -> LogWarn
    line.contains("→") || line.contains("✓") -> LogSuccess
    line.contains("■") -> TextSecondary
    else -> LogInfo
}
