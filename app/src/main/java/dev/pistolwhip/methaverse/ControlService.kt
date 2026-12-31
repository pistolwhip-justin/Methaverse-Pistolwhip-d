package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.service.quicksettings.TileService
import java.util.concurrent.ConcurrentHashMap

class ControlService : Service() {
    companion object {
        const val ACTION_START = "dev.pistolwhip.methaverse.CONTROL_START"
        const val ACTION_TOGGLE_STOP = "dev.pistolwhip.methaverse.CONTROL_STOP"
        private const val CHANNEL = "methaverse_control"
        private const val NOTIFICATION_ID = 72
        private const val SEARCHING = "searching"
        private const val ACTIVE = "active"
        private const val STOPPING = "stopping"
        private const val IDLE = "idle"
        private const val PREFS = "methaverse_control"
        private const val KEY_STATE = "state"

        fun isRunning(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STATE, IDLE) != IDLE
        fun isSearching(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STATE, IDLE) == SEARCHING
        private fun setState(context: Context, state: String) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_STATE, state).apply()
            try { TileService.requestListeningState(context, android.content.ComponentName(context, ControlTileService::class.java)) } catch (_: Exception) { }
        }
    }

    private val clients = ConcurrentHashMap<String, BluetoothGatt>()
    private val active = ConcurrentHashMap.newKeySet<String>()
    private val connecting = ConcurrentHashMap.newKeySet<String>()
    private val seen = ConcurrentHashMap.newKeySet<String>()
    private val pendingCommands = ConcurrentHashMap<BluetoothGatt, BluetoothGattCharacteristic>()
    private val main = Handler(Looper.getMainLooper())
    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var stopRequested = false
    private var hadReceiver = false
    private val discoveryGrace = Runnable {
        if (active.isEmpty() && connecting.isEmpty() && hadReceiver && !stopRequested) stopSession("All discovered receivers stopped; discovery window completed.")
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) = handleResult(result)
        override fun onBatchScanResults(results: MutableList<ScanResult>) { results.forEach(::handleResult) }
        override fun onScanFailed(errorCode: Int) { stopSession("Bluetooth scan failed ($errorCode).") }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification("Starting Methaverse Control"),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE else 0)
        if (intent?.action == ACTION_TOGGLE_STOP) {
            requestStopAll()
            return START_NOT_STICKY
        }
        val wasReceiverEnabled = DeviceRegistry.isReceiverEnabled(this)
        DeviceRegistry.setReceiverEnabled(this, false)
        if (wasReceiverEnabled) startService(Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_STOP))
        startScanning()
        return START_STICKY
    }

    private fun startScanning() {
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            stopSession("Grant Nearby Devices permissions before using Control.")
            return
        }
        val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) {
            stopSession("Bluetooth is unavailable or turned off.")
            return
        }
        scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            stopSession("Bluetooth LE scanning is unavailable.")
            return
        }
        setState(this, SEARCHING)
        updateNotification("Searching for remembered Methaverse phones…")
        try {
            scanner?.startScan(null, ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                .build(), scanCallback)
        } catch (e: Exception) {
            stopSession("Could not start BLE scan: ${e.message}")
        }
    }

    private fun handleResult(result: ScanResult) {
        val address = try { result.device.address } catch (_: Exception) { return }
        if (!DeviceRegistry.contains(this, address) || !seen.add(address)) return
        hadReceiver = true
        connecting.add(address)
        main.removeCallbacks(discoveryGrace)
        setState(this, if (stopRequested) STOPPING else SEARCHING)
        connect(result.device)
    }

    private fun connect(device: BluetoothDevice) {
        try {
            val address = device.address
            val gatt = device.connectGatt(this, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        clients.remove(address)
                        connecting.remove(address)
                        g.close()
                        scheduleRetry(address)
                        updateAggregate()
                        return
                    }
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        clients[address] = g
                        g.discoverServices()
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        clients.remove(address)
                        pendingCommands.remove(g)
                        connecting.remove(address)
                        g.close()
                        if (active.contains(address)) scheduleRetry(address)
                        else updateAggregate()
                    }
                }

                override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    val service = g.getService(CommandProtocol.SERVICE_UUID) ?: run { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    val state = service.getCharacteristic(CommandProtocol.STATE_UUID) ?: run { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    val command = service.getCharacteristic(CommandProtocol.COMMAND_UUID) ?: run { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    if (!g.setCharacteristicNotification(state, true)) { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    val descriptor = state.getDescriptor(CommandProtocol.CCCD_UUID) ?: run { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    @Suppress("DEPRECATION")
                    descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    @Suppress("DEPRECATION")
                    if (g.writeDescriptor(descriptor)) pendingCommands[g] = command else { connecting.remove(address); scheduleRetry(address); updateAggregate() }
                }

                override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS) { connecting.remove(address); scheduleRetry(address); updateAggregate(); return }
                    val command = pendingCommands.remove(g) ?: return
                    val requested = if (stopRequested) CommandProtocol.STOP_ALARM else CommandProtocol.START_ALARM
                    if (writeCommand(g, command, requested)) {
                        connecting.remove(address)
                        if (requested == CommandProtocol.START_ALARM) active.add(address)
                        updateAggregate()
                    } else {
                        connecting.remove(address)
                        scheduleRetry(address)
                        updateAggregate()
                    }
                }

                @Deprecated("Deprecated callback retained for older Android versions")
                override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
                    handleState(address, characteristic.value)
                }

                override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
                    handleState(address, value)
                }

                override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
                    if (status != BluetoothGatt.GATT_SUCCESS && characteristic.uuid == CommandProtocol.COMMAND_UUID) {
                        scheduleRetry(address)
                    } else if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == CommandProtocol.COMMAND_UUID &&
                        characteristic.value?.firstOrNull()?.toInt() == CommandProtocol.STOP_ALARM) {
                        val state = g.getService(CommandProtocol.SERVICE_UUID)?.getCharacteristic(CommandProtocol.STATE_UUID)
                        if (state != null) {
                            @Suppress("DEPRECATION")
                            g.readCharacteristic(state)
                        }
                    }
                }

                @Deprecated("Deprecated callback retained for older Android versions")
                override fun onCharacteristicRead(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == CommandProtocol.STATE_UUID)
                        handleState(address, characteristic.value)
                }

                override fun onCharacteristicRead(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray, status: Int) {
                    if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == CommandProtocol.STATE_UUID)
                        handleState(address, value)
                }
            }, BluetoothDevice.TRANSPORT_LE)
            clients[address] = gatt
        } catch (_: Exception) { scheduleRetry(device.address) }
    }

    private fun handleState(address: String, value: ByteArray?) {
        val state = value?.firstOrNull()?.toInt() ?: return
        if (state == CommandProtocol.ALERT_ACTIVE) active.add(address)
        else if (state == CommandProtocol.ALERT_STOPPED) active.remove(address)
        updateAggregate()
    }

    private fun scheduleRetry(address: String) {
        main.postDelayed({
            if (active.contains(address) && stopRequested) {
                try {
                    val device = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter?.getRemoteDevice(address)
                    if (device != null) connect(device)
                } catch (_: Exception) { }
            } else {
                seen.remove(address)
            }
        }, 2200L)
    }

    private fun writeCommand(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, command: Int): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 33) {
                gatt.writeCharacteristic(characteristic, byteArrayOf(command.toByte()),
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == android.bluetooth.BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                characteristic.value = byteArrayOf(command.toByte())
                @Suppress("DEPRECATION")
                gatt.writeCharacteristic(characteristic)
            }
        } catch (_: Exception) { false }
    }

    private fun requestStopAll() {
        stopRequested = true
        stopScanning()
        setState(this, STOPPING)
        if (clients.isEmpty() && active.isEmpty() && connecting.isEmpty()) { stopSession("Control stopped; no receiver was connected."); return }
        clients.forEach { (address, gatt) ->
            val command = gatt.getService(CommandProtocol.SERVICE_UUID)?.getCharacteristic(CommandProtocol.COMMAND_UUID)
            if (command != null) writeCommand(gatt, command, CommandProtocol.STOP_ALARM)
            else if (!active.contains(address)) clients.remove(address)
        }
        main.postDelayed({
            if (active.isEmpty() && connecting.isEmpty()) stopSession("All receiver alerts stopped.")
            else {
                setState(this, STOPPING)
                clients.forEach { (_, gatt) ->
                    val command = gatt.getService(CommandProtocol.SERVICE_UUID)?.getCharacteristic(CommandProtocol.COMMAND_UUID)
                    if (command != null) writeCommand(gatt, command, CommandProtocol.STOP_ALARM)
                }
                main.postDelayed({ if (active.isEmpty() && connecting.isEmpty()) stopSession("All receiver alerts stopped.") else if (active.isNotEmpty() || connecting.isNotEmpty()) requestStopAll() }, 1800L)
            }
        }, 1800L)
    }

    private fun updateAggregate() {
        main.removeCallbacks(discoveryGrace)
        if (active.isNotEmpty()) {
            hadReceiver = true
            setState(this, if (stopRequested) STOPPING else ACTIVE)
            updateNotification("Alerting ${active.size} Methaverse receiver(s)")
        } else if (hadReceiver && stopRequested && connecting.isEmpty()) {
            stopSession("Every receiver in this session confirmed stop.")
        } else if (hadReceiver && stopRequested) {
            setState(this, STOPPING)
        } else if (hadReceiver) {
            setState(this, SEARCHING)
            updateNotification("Checking for additional paired receivers…")
            main.postDelayed(discoveryGrace, 5000L)
        } else {
            setState(this, SEARCHING)
        }
    }

    private fun stopSession(message: String) {
        main.removeCallbacks(discoveryGrace)
        stopScanning()
        clients.values.forEach { try { it.disconnect(); it.close() } catch (_: Exception) { } }
        clients.clear(); active.clear(); connecting.clear(); pendingCommands.clear()
        setState(this, IDLE)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopScanning() {
        try { scanner?.stopScan(scanCallback) } catch (_: Exception) { }
        scanner = null
    }

    private fun notification(message: String): Notification {
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return b.setSmallIcon(android.R.drawable.ic_menu_search).setContentTitle("Methaverse Control")
            .setContentText(message).setOngoing(true).build()
    }
    private fun updateNotification(message: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).notify(NOTIFICATION_ID, notification(message))
    }
    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(NotificationChannel(CHANNEL, "Methaverse Control", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onDestroy() {
        main.removeCallbacksAndMessages(null)
        stopScanning()
        clients.values.forEach { try { it.close() } catch (_: Exception) { } }
        clients.clear()
        setState(this, IDLE)
        super.onDestroy()
    }
    override fun onBind(intent: Intent?) = null
}
