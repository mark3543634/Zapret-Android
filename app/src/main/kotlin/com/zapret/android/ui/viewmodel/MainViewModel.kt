package com.zapret.android.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zapret.android.model.Strategy
import com.zapret.android.model.StrategyRepository
import com.zapret.android.utils.PreferencesManager
import com.zapret.android.vpn.ZapretVpnService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val strategyRepository: StrategyRepository,
    private val prefs: PreferencesManager
) : ViewModel() {

    val strategies: List<Strategy> get() = strategyRepository.getAll()

    val isRunning = ZapretVpnService.isRunning.asStateFlow()

    val logLines: StateFlow<List<String>> = ZapretVpnService.logLine
        .runningFold(emptyList<String>()) { acc, line -> (acc + line).takeLast(1000) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val watchdogRestarts = ZapretVpnService.watchdogRestarts.asStateFlow()

    val autostart = prefs.autostart.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val watchdogEnabled = prefs.watchdog.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val favoriteStrategyId = prefs.favoriteStrategy.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _selectedStrategyId = MutableStateFlow("combo")
    val selectedStrategyId = _selectedStrategyId.asStateFlow()

    private val _pingYoutube = MutableStateFlow<Long?>(-1)
    val pingYoutube = _pingYoutube.asStateFlow()

    private val _pingDiscord = MutableStateFlow<Long?>(-1)
    val pingDiscord = _pingDiscord.asStateFlow()

    private val _autoDetectProgress = MutableStateFlow<AutoDetectState?>(null)
    val autoDetectProgress = _autoDetectProgress.asStateFlow()

    private var autoDetectJob: Job? = null

    data class AutoDetectState(
        val current: Strategy,
        val index: Int,
        val total: Int,
        val bestStrategy: Strategy? = null,
        val bestScore: Int = 0
    )

    init {
        viewModelScope.launch {
            prefs.savedStrategy.collect { id -> _selectedStrategyId.value = id }
        }
        startPingMonitor()
    }

    fun selectStrategy(id: String) {
        _selectedStrategyId.value = id
        viewModelScope.launch { prefs.setSavedStrategy(id) }
    }

    fun start() {
        val id = _selectedStrategyId.value
        context.startService(
            Intent(context, ZapretVpnService::class.java).apply {
                action = ZapretVpnService.ACTION_START
                putExtra(ZapretVpnService.EXTRA_STRATEGY_ID, id)
            }
        )
    }

    fun stop() {
        context.startService(
            Intent(context, ZapretVpnService::class.java).apply {
                action = ZapretVpnService.ACTION_STOP
            }
        )
    }

    fun setAutostart(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutostartSync(enabled) }
    }

    fun setWatchdog(enabled: Boolean) {
        viewModelScope.launch { prefs.setWatchdog(enabled) }
    }

    fun setFavorite(id: String?) {
        viewModelScope.launch { prefs.setFavoriteStrategy(id) }
    }

    fun startAutoDetect() {
        if (autoDetectJob?.isActive == true) return
        autoDetectJob = viewModelScope.launch { runAutoDetect() }
    }

    fun cancelAutoDetect() {
        autoDetectJob?.cancel()
        _autoDetectProgress.value = null
        stop()
    }

    private suspend fun runAutoDetect() {
        val all = strategies
        val results = mutableListOf<Pair<Strategy, Int>>()
        val probeUrls = listOf("https://www.youtube.com", "https://discord.com")

        for ((index, strategy) in all.withIndex()) {
            if (!currentCoroutineContext().isActive) break

            _autoDetectProgress.value = AutoDetectState(
                current = strategy, index = index, total = all.size,
                bestStrategy = results.maxByOrNull { it.second }?.first,
                bestScore = results.maxOfOrNull { it.second } ?: 0
            )

            context.startService(
                Intent(context, ZapretVpnService::class.java).apply {
                    action = ZapretVpnService.ACTION_START
                    putExtra(ZapretVpnService.EXTRA_STRATEGY_ID, strategy.id)
                }
            )
            delay(3500)

            val score = probeUrls.count { url ->
                try {
                    withContext(Dispatchers.IO) {
                        val conn = URL(url).openConnection() as HttpURLConnection
                        conn.connectTimeout = 3000
                        conn.readTimeout = 3000
                        conn.requestMethod = "HEAD"
                        val code = conn.responseCode
                        conn.disconnect()
                        code in 200..399
                    }
                } catch (e: Exception) { false }
            }

            results.add(strategy to score)
            stop()
            delay(500)
        }

        results.maxByOrNull { it.second }?.first?.let { best -> selectStrategy(best.id) }
        _autoDetectProgress.value = null
    }

    private fun startPingMonitor() {
        viewModelScope.launch {
            while (true) {
                delay(5000)
                if (isRunning.value) {
                    _pingYoutube.value = probe("https://www.youtube.com")
                    _pingDiscord.value = probe("https://discord.com")
                }
            }
        }
    }

    private suspend fun probe(url: String): Long? = withContext(Dispatchers.IO) {
        try {
            val t = System.currentTimeMillis()
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 3000; conn.readTimeout = 3000
            conn.requestMethod = "HEAD"; conn.responseCode
            conn.disconnect()
            System.currentTimeMillis() - t
        } catch (e: Exception) { null }
    }
}
