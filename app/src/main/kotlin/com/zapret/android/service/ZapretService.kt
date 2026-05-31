package com.zapret.android.service

import android.app.*
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.zapret.android.MainActivity
import com.zapret.android.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import javax.inject.Inject

@AndroidEntryPoint
class ZapretService : Service() {

    @Inject lateinit var processManager: ProcessManager

    private val binder = LocalBinder()
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    inner class LocalBinder : Binder() {
        fun getService(): ZapretService = this@ZapretService
    }

    companion object {
        const val ACTION_STOP = "com.zapret.android.STOP"
        const val ACTION_START = "com.zapret.android.START"
        const val EXTRA_STRATEGY_ID = "strategy_id"
        private const val CHANNEL_ID = "zapret_service"
        private const val NOTIF_ID = 1
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        scope.launch {
            processManager.status.collectLatest { status ->
                val strategy = processManager.currentStrategy.value
                val text = when (status) {
                    ProcessManager.Status.RUNNING -> "Работает: ${strategy?.name ?: ""}"
                    ProcessManager.Status.STARTING -> "Запуск..."
                    ProcessManager.Status.ERROR -> "Ошибка — проверьте root"
                    ProcessManager.Status.STOPPED -> "Остановлен"
                }
                updateNotification(text)
            }
        }

        startForeground(NOTIF_ID, buildNotification("Инициализация..."))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                scope.launch {
                    processManager.stop()
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent): IBinder = binder

    override fun onDestroy() {
        scope.launch {
            processManager.stop()
            processManager.release()
        }
        scope.cancel()
        super.onDestroy()
    }

    // Keep running when user swipes app from recents
    override fun onTaskRemoved(rootIntent: Intent?) = Unit

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Zapret Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setShowBadge(false)
            setSound(null, null)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(statusText: String): Notification {
        val openPi = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopPi = PendingIntent.getService(
            this, 1,
            Intent(this, ZapretService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Zapret")
            .setContentText(statusText)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(openPi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Стоп", stopPi)
            .build()
    }

    private fun updateNotification(statusText: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIF_ID, buildNotification(statusText))
    }
}
