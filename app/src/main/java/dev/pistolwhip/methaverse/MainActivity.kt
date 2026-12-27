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
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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

    private val bondReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BluetoothDevice.ACTION_BOND_STATE_CHANGED) return
            val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
            if (device.address == connectedAddress &&
                intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE) == BluetoothDevice.BOND_BONDED) {
                gatt?.discoverServices()
                runOnUiThread { status.text = "Bluetooth pairing completed. Discovering alarm channel…" }
            }
        }
    }
    private var connectedAddress: String? = null
    private var bondReceiverRegistered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        requestNeededPermissions()
        registerBondReceiver()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 28)
        }
        root.addView(TextView(this).apply { text = "METHAVERSE"; textSize = 27f; gravity = Gravity.CENTER })
        root.addView(TextView(this).apply {
            text = "Offline Bluetooth phone finder"
            textSize = 14f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 28)
        })
        status = TextView(this).apply {
            text = "Choose how this phone will be used."
            textSize = 16f; gravity = Gravity.CENTER; setPadding(0, 8, 0, 24)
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
            text = "SOUND ALARM"; isEnabled = false
            setOnClickListener { sendCommand(1) }
        }
        root.addView(ringButton, match())
        stopButton = Button(this).apply {
            text = "STOP ALARM"; isEnabled = false
            setOnClickListener { sendCommand(0) }
        }
        root.addView(stopButton, match())
        root.addView(TextView(this).apply {
            text = "Install on both phones. On the phone you want to find, tap MAKE THIS THE PHONE TO FIND. On the controller, tap FIND / CONNECT. The first connection invokes Android Bluetooth bonding; approve the system pairing prompt if shown."
            textSize = 13f; setPadding(0, 28, 0, 0)
        })
        setContentView(root)
    }

    private fun match() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 12 }

    private fun requestNeededPermissions() {
        val needed = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
                .filterTo(needed) { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.ACCESS_FINE_LOCATION
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            needed += Manifest.permission.POST_NOTIFICATIONS
        }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 10)
    }

    private fun registerBondReceiver() {
        if (bondReceiverRegistered) return
        val filter = IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(bondReceiver, filter, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(bondReceiver, filter)
        bondReceiverRegistered = true
    }

    private fun startReceiver() {
        if (!hasConnectPermission()) { requestNeededPermissions(); return }
        val intent = Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_START)
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            status.text = "Receiver is starting. Keep Bluetooth enabled and leave its notification active."
            Toast.makeText(this, "Phone finder receiver enabled", Toast.LENGTH_LONG).show()
        } catch (e: Exception) { status.text = "Could not start receiver: ${e.message}" }
    }

    private fun startScan() {
        if (!hasConnectPermission()) { requestNeededPermissions(); return }
        val bt = adapter
        if (bt == null || !bt.isEnabled) { status.text = "Turn on Bluetooth on this phone first."; return }
        status.text = "Scanning for a Methaverse receiver…"
        scanButton.isEnabled = false
        val scanner = bt.bluetoothLeScanner
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (result.scanRecord?.serviceUuids?.any { it.uuid == serviceUuid } == true) {
                    try { scanner.stopScan(this) } catch (_: Exception) {}
                    runOnUiThread { status.text = "Receiver found. Connecting and checking Bluetooth bond…"; connect(result.device) }
                }
            }
            override fun onScanFailed(errorCode: Int) {
                runOnUiThread { status.text = "Bluetooth scan failed ($errorCode)."; scanButton.isEnabled = true }
            }
        }
        scanCallback = callback
        try { scanner.startScan(callback) }
        catch (e: Exception) { status.text = "Could not scan: ${e.message}"; scanButton.isEnabled = true }
    }

    private fun connect(device: BluetoothDevice) {
        try {
            connectedAddress = device.address
            gatt?.close()
            gatt = device.connectGatt(this, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        if (device.bondState == BluetoothDevice.BOND_BONDED) {
                            g.discoverServices()
                            runOnUiThread { status.text = "Connected to paired receiver. Discovering alarm channel…" }
                        } else {
                            runOnUiThread { status.text = "Requesting secure Bluetooth pairing…" }
                            device.createBond()
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        runOnUiThread {
                            ringButton.isEnabled = false; stopButton.isEnabled = false; scanButton.isEnabled = true
                            status.text = "Disconnected. Tap FIND / CONNECT to reconnect."
                        }
                    }
                }
                override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
                    val ready = statusCode == BluetoothGatt.GATT_SUCCESS && g.getService(serviceUuid)?.getCharacteristic(commandUuid) != null
                    runOnUiThread {
                        ringButton.isEnabled = ready; stopButton.isEnabled = ready; scanButton.isEnabled = true
                        status.text = if (ready) "Paired and connected. Ready to find the phone." else "Alarm channel unavailable. Reconnect and try again."
                    }
                }
            }, BluetoothDevice.TRANSPORT_LE)
        } catch (e: Exception) { status.text = "Bluetooth connection failed: ${e.message}"; scanButton.isEnabled = true }
    }

    private fun sendCommand(command: Int) {
        val characteristic = gatt?.getService(serviceUuid)?.getCharacteristic(commandUuid)
        if (characteristic == null) { status.text = "Not connected. Reconnect first."; return }
        try {
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            if (Build.VERSION.SDK_INT >= 33) {
                val result = gatt?.writeCharacteristic(characteristic, byteArrayOf(command.toByte()), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
                status.text = if (result == BluetoothStatusCodes.SUCCESS) "Command sent." else "Command failed ($result)."
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = byteArrayOf(command.toByte())
                @Suppress("DEPRECATION")
                val ok = gatt?.writeCharacteristic(characteristic) == true
                status.text = if (ok) "Command sent." else "Command could not be sent."
            }
        } catch (e: Exception) { status.text = "Command failed: ${e.message}" }
    }

    private fun hasConnectPermission() =
        Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    override fun onDestroy() {
        scanCallback?.let { try { adapter?.bluetoothLeScanner?.stopScan(it) } catch (_: Exception) {} }
        gatt?.close()
        if (bondReceiverRegistered) unregisterReceiver(bondReceiver)
        super.onDestroy()
    }
}
