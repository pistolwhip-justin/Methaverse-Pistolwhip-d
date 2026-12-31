package dev.pistolwhip.methaverse

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

abstract class MethaverseTileService : TileService() {
    protected fun launchGate(action: String) {
        val intent = Intent(this, TilePermissionActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(TilePermissionActivity.EXTRA_ACTION, action)
        val request = if (action == ReceiverService.ACTION_START) 301 else 302
        val pending = PendingIntent.getActivity(this, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= 34) startActivityAndCollapse(pending)
        else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
    protected fun refresh(component: Class<out TileService>) {
        TileService.requestListeningState(this, ComponentName(this, component))
    }
}

class ReceiverTileService : MethaverseTileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = if (DeviceRegistry.isReceiverEnabled(this@ReceiverTileService)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Methaverse Receiver"
            icon = Icon.createWithResource(this@ReceiverTileService, R.drawable.ic_tile_receiver)
            updateTile()
        }
    }
    override fun onClick() {
        super.onClick()
        if (DeviceRegistry.isReceiverEnabled(this)) {
            DeviceRegistry.setReceiverEnabled(this, false)
            startService(Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_STOP))
            refresh(ReceiverTileService::class.java)
        } else launchGate(ReceiverService.ACTION_START)
    }
}

class ControlTileService : MethaverseTileService() {
    private val handler = Handler(Looper.getMainLooper())
    private var blink = false
    private val blinkTask = object : Runnable {
        override fun run() {
            if (!ControlService.isSearching(this@ControlTileService)) return
            blink = !blink
            qsTile?.apply {
                icon = Icon.createWithResource(this@ControlTileService,
                    if (blink) R.drawable.ic_tile_control_blink else R.drawable.ic_tile_control)
                updateTile()
            }
            handler.postDelayed(this, 550L)
        }
    }
    override fun onStartListening() {
        super.onStartListening()
        update()
        if (ControlService.isSearching(this)) handler.post(blinkTask)
    }
    override fun onStopListening() {
        handler.removeCallbacks(blinkTask)
        super.onStopListening()
    }
    override fun onClick() {
        super.onClick()
        if (ControlService.isRunning(this)) startService(Intent(this, ControlService::class.java).setAction(ControlService.ACTION_TOGGLE_STOP))
        else launchGate(ControlService.ACTION_START)
        update()
    }
    private fun update() {
        qsTile?.apply {
            state = if (ControlService.isRunning(this@ControlTileService)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Methaverse Control"
            icon = Icon.createWithResource(this@ControlTileService, R.drawable.ic_tile_control)
            updateTile()
        }
    }
}
