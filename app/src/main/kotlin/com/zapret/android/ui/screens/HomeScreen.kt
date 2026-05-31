package com.zapret.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zapret.android.ui.theme.*
import com.zapret.android.ui.viewmodel.MainViewModel

@Composable
fun HomeScreen(vm: MainViewModel) {
    val isRunning by vm.isRunning.collectAsState()
    val strategies = vm.strategies
    val selectedId by vm.selectedStrategyId.collectAsState()
    val watchdogRestarts by vm.watchdogRestarts.collectAsState()
    val pingYt by vm.pingYoutube.collectAsState()
    val pingDc by vm.pingDiscord.collectAsState()
    val autoDetectProgress by vm.autoDetectProgress.collectAsState()
    val favoriteId by vm.favoriteStrategyId.collectAsState()
    var showStrategyPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(16.dp))

        // Title
        SectionLabel("ZAPRET // DPI BYPASS")

        Spacer(Modifier.height(16.dp))

        // Status card
        StatusCard(isRunning, watchdogRestarts)

        Spacer(Modifier.height(12.dp))

        // Strategy selector
        SectionLabel("СТРАТЕГИЯ")
        Spacer(Modifier.height(6.dp))

        val selected = strategies.firstOrNull { it.id == selectedId }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        BorderStroke(1.dp, if (isRunning) BorderActive else BorderColor),
                        RoundedCornerShape(2.dp)
                    )
                    .clickable(enabled = !isRunning) { showStrategyPicker = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = selected?.name ?: "Выберите стратегию",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selected != null) {
                        Text(
                            text = selected.description,
                            color = TextDimmed,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Favorite button
            IconButton(
                onClick = {
                    vm.setFavorite(if (favoriteId == selectedId) null else selectedId)
                }
            ) {
                Icon(
                    imageVector = if (favoriteId == selectedId) Icons.Filled.Star else Icons.Outlined.Star,
                    contentDescription = "Избранное",
                    tint = if (favoriteId == selectedId) AccentGreen else TextDimmed
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Start/Stop button
        Button(
            onClick = { if (isRunning) vm.stop() else vm.start() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) BgCardElevated else AccentGreen,
                contentColor = if (isRunning) AccentGreen else BgDark
            ),
            border = if (isRunning) BorderStroke(1.dp, AccentGreen) else null
        ) {
            Text(
                text = if (isRunning) "[ СТОП ]" else "[ ЗАПУСТИТЬ ]",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        // Auto detect button
        OutlinedButton(
            onClick = {
                if (autoDetectProgress != null) vm.cancelAutoDetect()
                else vm.startAutoDetect()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(2.dp),
            border = BorderStroke(1.dp, BorderColor),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
        ) {
            Text(
                text = if (autoDetectProgress != null) "ОТМЕНА АВТОПОДБОРА" else "[ АВТОПОДБОР ]",
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
        }

        // AutoDetect progress
        autoDetectProgress?.let { progress ->
            Spacer(Modifier.height(12.dp))
            SectionLabel("АВТОПОДБОР")
            Spacer(Modifier.height(6.dp))
            ZapretCard {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "Тест ${progress.index + 1}/${progress.total}: ${progress.current.name}",
                        color = TextPrimary, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (progress.index + 1).toFloat() / progress.total },
                        modifier = Modifier.fillMaxWidth(),
                        color = AccentGreen,
                        trackColor = BorderColor
                    )
                    progress.bestStrategy?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Лучшая: ${it.name} (${progress.bestScore}/2)",
                            color = AccentGreenDim, fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Ping monitor (only when running)
        if (isRunning) {
            SectionLabel("МОНИТОР")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PingCard("YouTube", pingYt, Modifier.weight(1f))
                PingCard("Discord", pingDc, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }

        Spacer(Modifier.height(16.dp))
    }

    // Strategy picker sheet
    if (showStrategyPicker) {
        StrategyPickerSheet(
            strategies = strategies,
            selectedId = selectedId,
            favoriteId = favoriteId,
            onSelect = { id ->
                vm.selectStrategy(id)
                showStrategyPicker = false
            },
            onDismiss = { showStrategyPicker = false }
        )
    }
}

@Composable
private fun StatusCard(isRunning: Boolean, restarts: Int) {
    val color = if (isRunning) StatusRunning else StatusStopped
    ZapretCard {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(color, shape = RoundedCornerShape(4.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(text = if (isRunning) "РАБОТАЕТ" else "ОСТАНОВЛЕН", color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(text = if (isRunning) "VPN туннель активен" else "Нажмите Запустить", color = TextSecondary, fontSize = 11.sp)
            }
            if (restarts > 0) { Text(text = "↺$restarts", color = TextDimmed, fontSize = 11.sp) }
        }
    }
}

@Composable
private fun PingCard(label: String, pingMs: Long?, modifier: Modifier = Modifier) {
    ZapretCard(modifier) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, color = TextDimmed, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    pingMs == null -> "---"
                    pingMs < 0 -> "---"
                    else -> "${pingMs}ms"
                },
                color = when {
                    pingMs == null -> StatusError
                    pingMs < 0 -> TextDimmed
                    pingMs < 200 -> AccentGreen
                    pingMs < 500 -> Color(0xFFFFA500)
                    else -> StatusError
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StrategyPickerSheet(
    strategies: List<com.zapret.android.model.Strategy>,
    selectedId: String,
    favoriteId: String?,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(BorderColor, RoundedCornerShape(2.dp))
            )
        }
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            Text(
                "СТРАТЕГИЯ",
                color = TextDimmed,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            strategies.forEach { strategy ->
                val isSelected = strategy.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isSelected) BgCardElevated else Color.Transparent)
                        .border(
                            if (isSelected) BorderStroke(1.dp, BorderActive) else BorderStroke(0.dp, Color.Transparent),
                            RoundedCornerShape(2.dp)
                        )
                        .clickable { onSelect(strategy.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strategy.name,
                            color = if (isSelected) AccentGreen else TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = strategy.description,
                            color = TextDimmed,
                            fontSize = 10.sp
                        )
                    }
                    if (favoriteId == strategy.id) {
                        Icon(Icons.Filled.Star, null, tint = AccentGreenDim, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextDimmed,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp
    )
}

@Composable
fun ZapretCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, BorderColor), RoundedCornerShape(2.dp))
            .background(BgCard, RoundedCornerShape(2.dp))
    ) {
        content()
    }
}

