package com.zapret.android.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import androidx.core.app.NotificationCompat
import com.zapret.android.MainActivity
import com.zapret.android.binary.BinaryManager
import com.zapret.android.model.Strategy
import com.zapret.android.model.StrategyRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class ZapretVpnService : VpnService() {

    @Inject lateinit var binaryManager: BinaryManager
    @Inject lateinit var strategyRepository: StrategyRepository

    companion object {
        const val ACTION_START = "com.zapret.android.VPN_START"
        const val ACTION_STOP = "com.zapret.android.VPN_STOP"
        const val EXTRA_STRATEGY_ID = "strategy_id"
        const val SOCKS_PORT = 1090
        const val CHANNEL_ID = "zapret_vpn"
        const val NOTIF_ID = 2

        val isRunning = MutableStateFlow(false)
        val logLine = MutableSharedFlow<String>(replay = 500, extraBufferCapacity = 200)
        val watchdogRestarts = MutableStateFlow(0)
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var vpnFd: ParcelFileDescriptor? = null
    private var tpwsProcess: Process? = null
    private var tunBridge: TunBridge? = null
    private var currentStrategy: Strategy? = null
    private var watchdogEnabled = true
    private var watchdogJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(NOTIF_ID, buildNotification("Запуск..."))
                val strategyId = intent.getStringExtra(EXTRA_STRATEGY_ID) ?: "combo"
                val strategy = strategyRepository.getById(strategyId) ?: strategyRepository.getAll().first()
                scope.launch {
                    try {
                        startVpn(strategy)
                    } catch (e: Exception) {
                        android.util.Log.e("ZapretVpnService", "startVpn error", e)
                        emit("✗ Ошибка запуска: ${e.message}")
                        stopSelf()
                    }
                }
            }
            ACTION_STOP -> scope.launch { stopVpn() }
        }
        return START_STICKY
    }

    private suspend fun startVpn(strategy: Strategy) {
        stopVpn()
        currentStrategy = strategy
        watchdogRestarts.value = 0

        emit("→ Запуск: ${strategy.name}")

        // Extract binaries
        if (!binaryManager.isExtracted()) {
            emit("→ Распаковка бинарников...")
            withContext(Dispatchers.IO) { binaryManager.extractAll() }
        }

        // Start tpws SOCKS5 proxy
        if (!startTpws(strategy)) {
            emit("✗ Не удалось запустить tpws")
            stopSelf()
            return
        }

        // Wait for tpws to start
        delay(500)

        // Create VPN tunnel
        val fd = buildVpnInterface()
        if (fd == null) {
            emit("✗ Не удалось создать VPN интерфейс")
            stopVpn()
            stopSelf()
            return
        }
        vpnFd = fd

        // Start TUN bridge
        tunBridge = TunBridge(
            vpnFd = fd,
            socksPort = SOCKS_PORT,
            protect = { sock -> protect(sock) },
            onLog = { line -> scope.launch { emit(line) } }
        )
        tunBridge!!.start()

        isRunning.value = true
        emit("✓ VPN активен (${binaryManager.currentAbi()})")
        updateNotification("РАБОТАЕТ • ${strategy.name}")

        // Watchdog
        watchdogJob = scope.launch { watchdogLoop() }
    }

    private suspend fun startTpws(strategy: Strategy): Boolean {
        return try {
            val tpwsPath = binaryManager.tpwsFile.absolutePath
            val args = strategy.args.toMutableList()
            // Replace nfqws-style args with tpws SOCKS5 mode
            val cmdArgs = mutableListOf(
                tpwsPath,
                "--socks",
                "--port=$SOCKS_PORT",
                "--bind-addr=127.0.0.1"
            ) + args.filter { !it.startsWith("--qnum") }

            emit("$ tpws ${args.take(3).joinToString(" ")} ...")

            val pb = ProcessBuilder(cmdArgs).redirectErrorStream(true)
            tpwsProcess = pb.start()
            scope.launch { readTpwsLog(tpwsProcess!!) }
            true
        } catch (e: Exception) {
            emit("✗ tpws ошибка: ${e.message}")
            false
        }
    }

    private suspend fun readTpwsLog(process: Process) {
        try {
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    emit("[tpws] ${line!!}")
                }
            }
        } catch (_: Exception) {}
    }

    private suspend fun watchdogLoop() {
        while (true) {
            try {
                val proc = tpwsProcess ?: break
                val exit = withContext(Dispatchers.IO) { proc.waitFor() }
                if (!isRunning.value) break
                emit("! tpws завершился (код $exit)")
                val strategy = currentStrategy
                if (!watchdogEnabled || strategy == null) break
                if (watchdogRestarts.value >= 10) {
                    emit("✗ Watchdog: превышен лимит перезапусков (10). Остановка.")
                    scope.launch { stopVpn() }
                    break
                }
                watchdogRestarts.value++
                emit("↺ Watchdog: перезапуск #${watchdogRestarts.value} через 1.5с")
                delay(1500)
                if (!isRunning.value) break
                startTpws(strategy)
            } catch (_: CancellationException) { break }
            catch (e: Exception) {
                emit("✗ Watchdog ошибка: ${e.message}")
                break
            }
        }
    }

    private fun buildVpnInterface(): ParcelFileDescriptor? {
        return try {
            Builder()
                .setSession("ZapretPro")
                .addAddress("10.33.33.1", 24)
                .addRoute("0.0.0.0", 0)
                .addDnsServer("1.1.1.1")
                .setMtu(1500)
                .establish()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun stopVpn() {
        watchdogJob?.cancel()
        watchdogJob = null
        isRunning.value = false
        tunBridge?.stop()
        tunBridge = null
        try { tpwsProcess?.destroy() } catch (_: Exception) {}
        tpwsProcess = null
        try { vpnFd?.close() } catch (_: Exception) {}
        vpnFd = null
        currentStrategy = null
        emit("■ VPN остановлен")
    }

    override fun onDestroy() {
        scope.launch { stopVpn() }
        scope.cancel()
        super.onDestroy()
    }

    override fun onRevoke() {
        scope.launch { stopVpn() }
    }

    private suspend fun emit(line: String) {
        val msg = "[${timeFmt.format(Date())}] $line"
        logLine.emit(msg)
    }

    private fun createNotificationChannel() {
        val chan = NotificationChannel(CHANNEL_ID, "ZapretPro VPN", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(chan)
    }

    private fun buildNotification(status: String): Notification {
        val stopIntent = PendingIntent.getService(
            this, 0,
            Intent(this, ZapretVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ZapretPro")
            .setContentText(status)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .addAction(0, "Стоп", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(status: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(status))
    }
}
