package dev.pistolwhip.methaverse

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!DeviceRegistry.isReceiverEnabled(context)) return
        val service = Intent(context, ReceiverService::class.java).setAction(ReceiverService.ACTION_RESTORE)
        try {
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service)
            else context.startService(service)
        } catch (_: Exception) {
            // Keep the user's saved receiver intent; a later manual start can retry.
        }
    }
}
