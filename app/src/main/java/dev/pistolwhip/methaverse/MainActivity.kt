package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.ParcelUuid
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private val serviceUuid = UUID.fromString("ad3f0001-6b6a-4e72-a8c1-7f6a0c9d1000")
    private val commandUuid = UUID.fromString("ad3f0002-6b6a-4e72-a8c1-7f6a0c9d1000")
    private val bluetoothManager by lazy { getSystemService(BLUETOOTH_SERVICE) as BluetoothManager }
    private val adapter: BluetoothAdapter? get() = bluetoothManager.adapter
    private var gatt: BluetoothGatt? = null
    private lateinit var status: TextView
    private lateinit var scanButton: Button
    private lateinit var ringButton: Button
    private lateinit var stopButton: Button
    private var connected = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        requestNeededPermissions()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 28)
        }
        root.addView(TextView(this).apply {
            text = "METHAVERSE"
            textSize = 27f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Offline Bluetooth phone finder"
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 28)
        })
        status = TextView(this).apply {
            text = "Choose how this phone will be used."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 24)
        }
        root.addView(status)
        root.addView(Button(this).apply {
            text = "MAKE THIS THE PHONE TO FIND"
            setOnClickListener { startReceiver() }
        }, match())
        scanButton = Button(this).apply {
            text = "FIND / CONNECT TO HER PHONE"
            setOnClickListener { startScan() }
        }
        root.addView(scanButton, match())
        ringButton = Button(this).apply {
            text = "SOUND ALARM"
            isEnabled = false
            setOnClickListener { sendCommand(1) }
        }
        root.addView(ringButton, match())
        stopButton = Button(this).apply {
            text = "STOP ALARM"
            isEnabled = false
            setOnClickListener { sendCommand(0) }
        }
        root.addView(stopButton, match())
        root.addView(TextView(this).apply {
            text = "Setup: install on both phones. On the phone you want to find, tap MAKE THIS THE PHONE TO FIND. On your controller, tap FIND / CONNECT. Keep Bluetooth enabled on both."
            textSize = 13f
            setPadding(0, 28, 0, 0)
        })
        setContentView(root)
    }

    private fun match() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        bottomMargin = 12
    }

    private fun requestNeededPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) needed += Manifest.permission.BLUETOOTH_SCAN
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) needed += Manifest.permission.BLUETOOTH_CONNECT
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 10)
    }

    private fun startReceiver() {
        if (!hasConnectPermission()) { requestNeededPermissions(); return }
        val intent = Intent(this, ReceiverService::class.java)
        intent.action = ReceiverService.ACTION_START
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            status.text = "This phone is now advertising as a findable device. Leave this service running."
            Toast.makeText(this, "Phone finder receiver enabled", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            status.text = "Could not start receiver: ${e.message}"
        }
    }

    private fun startScan() {
        if (!hasConnectPermission()) { requestNeededPermissions(); return }
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            status.text = "Turn on Bluetooth on this phone first."
            return
        }
        status.text = "Scanning for a Methaverse receiver…"
        scanButton.isEnabled = false
        val scanner = bt.bluetoothLeScanner
        try {
            scanner.startScan(object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val record = result.scanRecord ?: return
                    if (record.serviceUuids?.any { it.uuid == serviceUuid } == true) {
                        scanner.stopScan(this)
                        runOnUiThread {
                            status.text = "Receiver found. Connecting…"
                            connect(result.device)
                        }
                    }
                }
                override fun onScanFailed(errorCode: Int) {
                    runOnUiThread {
                        status.text = "Bluetooth scan failed ($errorCode)."
                        scanButton.isEnabled = true
                    }
                }
            }.also { scanCallback = it })
        } catch (e: SecurityException) {
            status.text = "Bluetooth permission required."
            scanButton.isEnabled = true
        }
    }

    private var scanCallback: ScanCallback? = null

    private fun connect(device: BluetoothDevice) {
        try {
            gatt?.close()
            gatt = device.connectGatt(this, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
                    runOnUiThread {
                        if (newState == BluetoothProfile.STATE_CONNECTED) {
                            connected = true
                            status.text = "Connected to receiver. Ready."
                            ringButton.isEnabled = true
                            stopButton.isEnabled = true
                            scanButton.isEnabled = true
                            g.discoverServices()
                        } else {
                            connected = false
                            ringButton.isEnabled = false
                            stopButton.isEnabled = false
                            scanButton.isEnabled = true
                            status.text = "Disconnected. Tap FIND / CONNECT to reconnect."
                        }
                    }
                }

                override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
                    if (statusCode == BluetoothGatt.GATT_SUCCESS) {
                        runOnUiThread { status.text = "Connected. Use SOUND ALARM." }
                    }
                }
            }, BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            status.text = "Bluetooth connection permission required."
            scanButton.isEnabled = true
        }
    }

    private fun sendCommand(command: Int) {
        val service = gatt?.getService(serviceUuid)
        val characteristic = service?.getCharacteristic(commandUuid)
        if (characteristic == null) {
            status.text = "Receiver command channel unavailable. Reconnect."
            return
        }
        try {
            characteristic.value = byteArrayOf(command.toByte())
            val ok = if (Build.VERSION.SDK_INT >= 33) {
                gatt?.writeCharacteristic(characteristic, characteristic.value, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothStatusCodes.SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                characteristic.value = byteArrayOf(command.toByte())
                @Suppress("DEPRECATION")
                gatt?.writeCharacteristic(characteristic) == true
            }
            status.text = if (ok) "Command sent." else "Command could not be sent. Reconnect and try again."
        } catch (e: Exception) {
            status.text = "Command failed: ${e.message}"
        }
    }

    private fun hasConnectPermission() =
        Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        scanCallback?.let { try { adapter?.bluetoothLeScanner?.stopScan(it) } catch (_: Exception) {} }
        gatt?.close()
        super.onDestroy()
    }
}
