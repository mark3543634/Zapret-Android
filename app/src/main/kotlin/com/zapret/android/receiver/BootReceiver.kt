package com.zapret.android.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.zapret.android.vpn.ZapretVpnService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val receivedAction = intent.action ?: return
        if (receivedAction != Intent.ACTION_BOOT_COMPLETED && receivedAction != "android.intent.action.LOCKED_BOOT_COMPLETED") return

        val autostart = context
            .getSharedPreferences("zapret_boot", Context.MODE_PRIVATE)
            .getBoolean("autostart", false)

        if (autostart) {
            val serviceIntent = Intent(context, ZapretVpnService::class.java).also {
                it.action = ZapretVpnService.ACTION_START
            }
            ContextCompat.startForegroundService(context, serviceIntent)
        }
    }
}
