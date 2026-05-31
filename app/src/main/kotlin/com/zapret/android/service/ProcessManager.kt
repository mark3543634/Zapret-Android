package com.zapret.android.service

import android.util.Log
import com.zapret.android.binary.BinaryManager
import com.zapret.android.model.Strategy
import com.zapret.android.root.IptablesManager
import com.zapret.android.root.RootShell
import kotlinx.coroutines.*
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProcessManager @Inject constructor(
    private val binaryManager: BinaryManager,
    private val iptablesManager: IptablesManager,
    private val rootShell: RootShell
) {
    private val TAG = "ProcessManager"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private var nfqwsProcess: Process? = null
    private var watchdogJob: Job? = null
    private var logJob: Job? = null

    private val _isRunning = MutableStateFlow(false)
    val isRunning = _isRunning.asStateFlow()

    private val _currentStrategy = MutableStateFlow<Strategy?>(null)
    val currentStrategy = _currentStrategy.asStateFlow()

    // replay=500 keeps last 500 lines for new collectors (e.g. after screen rotation)
    private val _logLine = MutableSharedFlow<String>(replay = 500, extraBufferCapacity = 200)
    val logLine = _logLine.asSharedFlow()

    private val _watchdogRestarts = MutableStateFlow(0)
    val watchdogRestarts = _watchdogRestarts.asStateFlow()

    private val _status = MutableStateFlow(Status.STOPPED)
    val status = _status.asStateFlow()

    var watchdogEnabled = true

    enum class Status { STOPPED, STARTING, RUNNING, ERROR }

    suspend fun start(strategy: Strategy) {
        if (_isRunning.value) stop()

        _status.value = Status.STARTING
        _currentStrategy.value = strategy
        _watchdogRestarts.value = 0

        emit("→ Запуск: ${strategy.name}")

        if (!binaryManager.isExtracted()) {
            emit("→ Распаковка бинарников...")
            withContext(Dispatchers.IO) { binaryManager.extractAll() }
            emit("✓ Бинарники готовы (${binaryManager.currentAbi()})")
        }

        val hasRoot = rootShell.isRootAvailable()
        if (!hasRoot) {
            emit("✗ Root недоступен! Нужны права root (Magisk/KSU/APatch).")
            _status.value = Status.ERROR
            _currentStrategy.value = null
            return
        }

        iptablesManager.apply()
        emit("→ iptables: цепочка ZAPRET применена")

        spawnProcess(strategy)
    }

    suspend fun stop() {
        watchdogJob?.cancelAndJoin()
        logJob?.cancel()
        _isRunning.value = false
        killNfqws()
        iptablesManager.cleanup()
        _status.value = Status.STOPPED
        _currentStrategy.value = null
        emit("■ Остановлено")
    }

    suspend fun restart() {
        val strategy = _currentStrategy.value ?: return
        emit("↺ Перезапуск...")
        stop()
        delay(500)
        start(strategy)
    }

    private suspend fun spawnProcess(strategy: Strategy) {
        val nfqwsPath = binaryManager.nfqwsFile.absolutePath
        val argsStr = strategy.args.joinToString(" ")
        val fullCmd = "exec $nfqwsPath $argsStr"

        emit("$ nfqws ${strategy.args.take(4).joinToString(" ")} ...")

        try {
            val pb = ProcessBuilder("su", "-c", fullCmd)
                .redirectErrorStream(true)
            nfqwsProcess = pb.start()
            _isRunning.value = true
            _status.value = Status.RUNNING

            logJob = scope.launch { readOutput(nfqwsProcess!!) }
            watchdogJob = scope.launch { monitorProcess(strategy) }

        } catch (e: Exception) {
            emit("✗ Ошибка запуска: ${e.message}")
            _status.value = Status.ERROR
            _isRunning.value = false
        }
    }

    private suspend fun readOutput(process: Process) {
        try {
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    _logLine.emit("[${timeFmt.format(Date())}] ${line!!}")
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Log reader closed: ${e.message}")
        }
    }

    private suspend fun monitorProcess(strategy: Strategy) {
        try {
            val exitCode = withContext(Dispatchers.IO) { nfqwsProcess?.waitFor() ?: -1 }
            if (!currentCoroutineContext().isActive) return

            emit("! nfqws завершился (код $exitCode)")

            if (_isRunning.value && watchdogEnabled) {
                _watchdogRestarts.value++
                emit("↺ Watchdog: перезапуск #${_watchdogRestarts.value} через 1.5с")
                delay(1500)
                if (_isRunning.value) {
                    iptablesManager.apply()
                    spawnProcess(strategy)
                }
            } else {
                _isRunning.value = false
                _status.value = Status.STOPPED
            }
        } catch (_: CancellationException) {
            // normal on stop()
        } catch (e: Exception) {
            emit("✗ Watchdog ошибка: ${e.message}")
            _isRunning.value = false
            _status.value = Status.ERROR
        }
    }

    private suspend fun killNfqws() = withContext(Dispatchers.IO) {
        try {
            rootShell.exec("pkill -TERM nfqws 2>/dev/null || true")
            nfqwsProcess?.destroy()
            withTimeoutOrNull(3000) { nfqwsProcess?.waitFor() }
        } catch (e: Exception) {
            Log.e(TAG, "Kill error: ${e.message}")
        } finally {
            nfqwsProcess = null
        }
    }

    private suspend fun emit(line: String) {
        Log.d(TAG, line)
        _logLine.emit("[${timeFmt.format(Date())}] $line")
    }

    fun release() { scope.cancel() }
}
