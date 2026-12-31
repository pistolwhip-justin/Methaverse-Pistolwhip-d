package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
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
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import android.view.View

class MainActivity : Activity() {
    companion object {
        private const val REQUEST_RECEIVER_PERMISSIONS = 10
        private const val REQUEST_CONTROLLER_PERMISSIONS = 11
        private const val SCAN_TIMEOUT_MS = 20_000L
        private const val REQUEST_BLE_SCAN = 150
    }

    private val serviceUuid = CommandProtocol.SERVICE_UUID
    private val commandUuid = CommandProtocol.COMMAND_UUID
    private val bluetoothManager by lazy { getSystemService(BLUETOOTH_SERVICE) as BluetoothManager }
    private val adapter: BluetoothAdapter? get() = bluetoothManager.adapter
    private val mainHandler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private lateinit var status: TextView
    private lateinit var receiverSwitch: Switch
    private lateinit var controllerSwitch: Switch
    private lateinit var alarmSwitch: Switch
    private var suppressSwitchCallbacks = false
    private var pendingAlarmCommand: Int? = null
    private var connectedAddress: String? = null
    private var bondReceiverRegistered = false
    private var scanPendingIntent: PendingIntent? = null
    private var scanResultReceiverRegistered = false
    private var scanAdvertisementCount = 0
    private var scanBatchCount = 0
    private var strongestScanRssi: Int? = null
    private var pendingReceiverStart = false
    private var pendingScanStart = false

    private val scanTimeout = Runnable {
        stopScanning()
        status.text = if (scanAdvertisementCount == 0) {
            "BLE scan timed out with ZERO result broadcasts. Android accepted the scan request, but delivered no scan results to Methaverse in 20 seconds. PendingIntent results are delivered through a system-managed broadcast (API ${Build.VERSION.SDK_INT}). nRF Connect working on this phone confirms the radio can receive BLE; this points to an app-specific Android scan callback/registration issue."
        } else {
            "BLE scan timed out after receiving $scanAdvertisementCount result(s) in $scanBatchCount batch(es). Strongest RSSI: ${strongestScanRssi?.let { "$it dBm" } ?: "unknown"}. None contained the Methaverse service UUID. Check the advertisement details and retry."
        }
        setSwitchChecked(controllerSwitch, false)
    }

    private val scanResultReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != BleScanContract.ACTION_FORWARDED_RESULTS) return
            if (intent.hasExtra(android.bluetooth.le.BluetoothLeScanner.EXTRA_ERROR_CODE)) {
                val errorCode = intent.getIntExtra(android.bluetooth.le.BluetoothLeScanner.EXTRA_ERROR_CODE, -1)
                stopScanning()
                setSwitchChecked(controllerSwitch, false)
                alarmSwitch.isEnabled = false
                status.text = "Android BLE PendingIntent scan failed: ${scanError(errorCode)} (code $errorCode). API ${Build.VERSION.SDK_INT}; adapter=${adapter?.state}."
                return
            }
            val results = scanResultsFromIntent(intent)
            scanBatchCount++
            results.forEach(::processScanResult)
            if (results.isEmpty()) {
                status.text = "BLE PendingIntent scan is active; Android delivered an empty result batch."
            }
        }
    }

    private val bluetoothEvents = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    } ?: return
                    if (device.address == connectedAddress) {
                        when (intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.BOND_NONE)) {
                            BluetoothDevice.BOND_BONDED -> {
                                status.text = "Bluetooth pairing completed. Discovering Methaverse alarm service…"
                                try {
                                    gatt?.discoverServices()
                                } catch (e: Exception) {
                                    status.text = "Pairing completed, but service discovery could not start: ${e.message}"
                                }
                            }
                            BluetoothDevice.BOND_NONE -> {
                                if (gatt != null) status.text = "Bluetooth pairing did not complete. Keep both phones nearby and reconnect."
                            }
                        }
                    }
                }
                ReceiverService.ACTION_STATUS -> {
                    val message = intent.getStringExtra(ReceiverService.EXTRA_STATUS) ?: "Receiver status unavailable."
                    status.text = message
                    when {
                        message.startsWith("READY") || message.startsWith("ALARM ACTIVE") || message.startsWith("Alarm stopped") -> setSwitchChecked(receiverSwitch, true)
                        message.startsWith("ERROR") || message.startsWith("Receiver stopped") || message.startsWith("Bluetooth advertising failed") -> setSwitchChecked(receiverSwitch, false)
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(ReceiverService.ACTION_STATUS)
        }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(bluetoothEvents, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(bluetoothEvents, filter)
        bondReceiverRegistered = true
        val scanFilter = IntentFilter(BleScanContract.ACTION_FORWARDED_RESULTS)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(scanResultReceiver, scanFilter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(scanResultReceiver, scanFilter)
        scanResultReceiverRegistered = true
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { isFillViewport = true; isVerticalScrollBarEnabled = false; setBackgroundColor(Color.BLACK) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(72), dp(24), dp(40))
            setBackgroundColor(Color.BLACK)
        }
        root.addView(TextView(this).apply {
            text = "Methaverse Pistolwhip'd"; setTextColor(Color.WHITE); textSize = 28f
            typeface = android.graphics.Typeface.DEFAULT
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.START; includeFontPadding = true
            setLineSpacing(dp(2).toFloat(), 1.0f)
        }, fullWidth())
        root.addView(TextView(this).apply {
            text = "Offline phone finder"; setTextColor(Color.rgb(190, 190, 195)); textSize = 16f
            gravity = Gravity.START; setPadding(0, dp(8), 0, dp(28))
        }, fullWidth())

        root.addView(sectionHeading("Phone to Find"))
        receiverSwitch = settingsSwitch()
        receiverSwitch.setOnCheckedChangeListener { _, checked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (checked) requestReceiverPermissionsOrStart() else stopReceiver()
        }
        root.addView(settingRow("Allow the Methaverse to be Pistolwhip'd to return this phone",
            "Let another Methaverse phone discover this device and make it ring.", receiverSwitch))
        root.addView(sectionDivider())

        root.addView(sectionHeading("Connection"))
        controllerSwitch = settingsSwitch()
        controllerSwitch.setOnCheckedChangeListener { _, checked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (checked) requestControllerPermissionsOrScan() else stopControllerConnection()
        }
        root.addView(settingRow("Permanently connect to ether-traveling phone",
            "Search nearby for a phone that is advertising Methaverse.", controllerSwitch))
        root.addView(sectionDivider())

        root.addView(sectionHeading("Alarm"))
        alarmSwitch = settingsSwitch().apply { isEnabled = false }
        alarmSwitch.setOnCheckedChangeListener { _, checked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            sendCommand(if (checked) CommandProtocol.START_ALARM else CommandProtocol.STOP_ALARM)
        }
        root.addView(settingRow("Sound Alarm",
            "Make the connected phone ring until this switch is turned off.", alarmSwitch))
        root.addView(sectionDivider())

        root.addView(sectionHeading("Status"))
        status = TextView(this).apply {
            text = "Choose how this phone will be used."; setTextColor(Color.rgb(190, 190, 195))
            textSize = 14f; gravity = Gravity.START; setPadding(0, dp(8), 0, dp(12))
            setLineSpacing(dp(3).toFloat(), 1.0f)
        }
        root.addView(status, fullWidth())
        root.addView(TextView(this).apply {
            text = "Bluetooth must be on for the phone-to-phone connection. The controller can work without Wi-Fi or mobile data. Turn on the relevant switch on each phone."
            setTextColor(Color.rgb(145, 145, 150)); textSize = 13f; gravity = Gravity.START
            setPadding(0, dp(24), 0, 0); setLineSpacing(dp(3).toFloat(), 1.0f)
        }, fullWidth())
        scroll.addView(root); setContentView(scroll)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun fullWidth() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun sectionHeading(title: String): TextView = TextView(this).apply {
        text = title; setTextColor(Color.rgb(175, 175, 182)); textSize = 14f
        typeface = android.graphics.Typeface.DEFAULT
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(0, dp(24), 0, dp(8)); includeFontPadding = true
    }

    private fun settingsSwitch(): Switch = Switch(this).apply {
        showText = false; minWidth = dp(52); minHeight = dp(48)
        thumbTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.WHITE, Color.rgb(210, 210, 215)))
        trackTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(Color.rgb(3, 132, 255), Color.rgb(86, 88, 94)))
        contentDescription = "Setting toggle"
    }

    private fun settingRow(title: String, description: String, control: Switch): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, dp(14)); minimumHeight = dp(88)
            isClickable = true; isFocusable = true
            setOnClickListener { control.isChecked = !control.isChecked }
            control.contentDescription = title
            val textColumn = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL
                addView(TextView(this@MainActivity).apply {
                    text = title; setTextColor(Color.WHITE); textSize = 18f
                    typeface = android.graphics.Typeface.DEFAULT
                    setLineSpacing(dp(2).toFloat(), 1.0f); includeFontPadding = true
                }, fullWidth())
                addView(TextView(this@MainActivity).apply {
                    text = description; setTextColor(Color.rgb(165, 165, 172)); textSize = 14f
                    setPadding(0, dp(5), 0, 0); setLineSpacing(dp(2).toFloat(), 1.0f)
                }, fullWidth())
            }
            addView(textColumn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addView(control, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(12) })
        }

    private fun sectionDivider(): View = View(this).apply {
        setBackgroundColor(Color.rgb(48, 48, 52))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
    }

    private fun setSwitchChecked(control: Switch, checked: Boolean) {
        if (control.isChecked == checked) return
        suppressSwitchCallbacks = true; control.isChecked = checked; suppressSwitchCallbacks = false
    }

    private fun stopReceiver() {
        try {
            val wasReceiverEnabled = DeviceRegistry.isReceiverEnabled(this)
            DeviceRegistry.setReceiverEnabled(this, false)
            if (wasReceiverEnabled) startService(Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_STOP))
            status.text = "Receiver turned off. This phone is no longer advertising."
        } catch (e: Exception) {
            status.text = "Could not stop the receiver: ${e.javaClass.simpleName}: ${e.message}"
            setSwitchChecked(receiverSwitch, true)
        }
    }

    private fun stopControllerConnection() {
        stopScanning()
        val activeGatt = gatt
        val alarmWasOn = alarmSwitch.isChecked
        if (alarmWasOn) sendCommand(CommandProtocol.STOP_ALARM)
        setSwitchChecked(alarmSwitch, false); alarmSwitch.isEnabled = false
        gatt = null; connectedAddress = null
        if (activeGatt != null) {
            mainHandler.postDelayed({
                try { activeGatt.disconnect() } catch (_: Exception) {}
                mainHandler.postDelayed({ try { activeGatt.close() } catch (_: Exception) {} }, 250L)
            }, if (alarmWasOn) 300L else 0L)
        }
        status.text = "Connection switched off."
    }

    private fun requestReceiverPermissionsOrStart() {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_ADVERTISE)
        } else emptyArray()
        val missing = required.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            pendingReceiverStart = true
            requestPermissions(missing.toTypedArray(), REQUEST_RECEIVER_PERMISSIONS)
        } else {
            startReceiver()
        }
    }

    private fun requestControllerPermissionsOrScan() {
        val required = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val missing = required.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) {
            pendingScanStart = true
            requestPermissions(missing.toTypedArray(), REQUEST_CONTROLLER_PERMISSIONS)
        } else {
            startScan()
        }
    }

    @Deprecated("Deprecated in Android 6.0; retained for runtime permission results")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val allGranted = grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        when (requestCode) {
            REQUEST_RECEIVER_PERMISSIONS -> {
                val shouldStart = pendingReceiverStart
                pendingReceiverStart = false
                if (allGranted && shouldStart) startReceiver()
                else {
                    setSwitchChecked(receiverSwitch, false)
                    status.text = "Receiver needs Bluetooth Connect and Bluetooth Advertise permissions. Grant both in Android Settings > Apps > Methaverse Pistolwhip'd > Permissions, then retry."
                }
            }
            REQUEST_CONTROLLER_PERMISSIONS -> {
                val shouldScan = pendingScanStart
                pendingScanStart = false
                if (allGranted && shouldScan) startScan()
                else {
                    setSwitchChecked(controllerSwitch, false)
                    status.text = "Bluetooth scan permission was denied. Grant Nearby Devices (or Location on older Android) and retry."
                }
            }
        }
    }

    private fun startReceiver() {
        val bt = adapter
        if (bt == null) {
            setSwitchChecked(receiverSwitch, false)
            status.text = "This phone does not have a Bluetooth adapter."
            return
        }
        if (!bt.isEnabled) {
            setSwitchChecked(receiverSwitch, false)
            status.text = "Turn Bluetooth on, then turn on the receiver switch again."
            return
        }
        val intent = Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_START)
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
            status.text = "Starting Methaverse receiver. Waiting for Bluetooth GATT and advertising confirmation…"
            Toast.makeText(this, "Starting Methaverse receiver", Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            setSwitchChecked(receiverSwitch, false)
            status.text = "Android blocked receiver startup: ${e.message ?: "permission or foreground-service restriction"}. Check Nearby Devices permissions."
        } catch (e: Exception) {
            setSwitchChecked(receiverSwitch, false)
            status.text = "Could not start receiver: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun startScan() {
        val wasReceiverEnabled = DeviceRegistry.isReceiverEnabled(this)
        DeviceRegistry.setReceiverEnabled(this, false)
        if (wasReceiverEnabled) try { startService(Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_STOP)) } catch (_: Exception) { }
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            setSwitchChecked(controllerSwitch, false)
            status.text = "Turn on Bluetooth on this phone first."
            return
        }
        val scanner = try {
            bt.bluetoothLeScanner
        } catch (e: SecurityException) {
            setSwitchChecked(controllerSwitch, false)
            status.text = "Android denied Bluetooth scanning: ${e.message}. Check Nearby Devices permission."
            return
        }
        if (scanner == null) {
            setSwitchChecked(controllerSwitch, false)
            status.text = "This phone does not provide a Bluetooth LE scanner."
            return
        }

        stopScanning()
        alarmSwitch.isEnabled = false
        setSwitchChecked(alarmSwitch, false)
        scanAdvertisementCount = 0
        scanBatchCount = 0
        strongestScanRssi = null
        status.text = "Starting unfiltered BLE scan (20-second limit) using system-managed scan-result broadcasts…"

        try {
            // Use Android's PendingIntent-based scanner rather than ScanCallback.
            // This gives the Bluetooth stack a system-managed delivery target and
            // avoids relying on an in-process callback registration/thread.
            val settings = ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
                .setReportDelay(0L)
                .build()
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val pendingIntent = PendingIntent.getBroadcast(
                this,
                REQUEST_BLE_SCAN,
                Intent(this, BleScanBroadcastReceiver::class.java),
                flags
            )
            scanPendingIntent = pendingIntent
            val startResult = scanner.startScan(emptyList<android.bluetooth.le.ScanFilter>(), settings, pendingIntent)
            if (startResult != BluetoothStatusCodes.SUCCESS) {
                scanPendingIntent = null
                pendingIntent.cancel()
                setSwitchChecked(controllerSwitch, false)
                status.text = "Android rejected the PendingIntent BLE scan request (status $startResult). API ${Build.VERSION.SDK_INT}; adapter=${bt.state}."
                return
            }
            status.text = "Android accepted the system-managed BLE scan. Waiting for scan-result broadcasts (20-second limit)…"
            mainHandler.postDelayed(scanTimeout, SCAN_TIMEOUT_MS)
        } catch (e: SecurityException) {
            scanPendingIntent = null
            val scanGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
            val locationGranted = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            setSwitchChecked(controllerSwitch, false)
            status.text = "Android denied the BLE scan: ${e.javaClass.simpleName}: ${e.message}. Nearby Devices granted=$scanGranted; Location granted=$locationGranted."
        } catch (e: Exception) {
            scanPendingIntent = null

            setSwitchChecked(controllerSwitch, false)
            status.text = "Could not start PendingIntent BLE scan: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun scanResultsFromIntent(intent: Intent): List<ScanResult> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayListExtra(
                android.bluetooth.le.BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT,
                ScanResult::class.java
            ) ?: emptyList()
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayListExtra<ScanResult>(
                android.bluetooth.le.BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT
            ) ?: emptyList()
        }
    private fun processScanResult(result: ScanResult) {
        if (scanPendingIntent == null) return
        scanAdvertisementCount++
        if (strongestScanRssi == null || result.rssi > strongestScanRssi!!) {
            strongestScanRssi = result.rssi
        }
        val advertisedUuids = result.scanRecord?.serviceUuids?.map { it.uuid }
        if (CommandProtocol.isMethaverseAdvertisement(advertisedUuids)) {
            stopScanning()
            status.text = "Methaverse receiver advertisement found (RSSI ${result.rssi} dBm). Connecting…"
            connect(result.device)
            return
        }
        if (scanAdvertisementCount == 1 || scanAdvertisementCount % 10 == 0) {
            status.text = "BLE scan active — $scanAdvertisementCount result(s), $scanBatchCount batch(es); strongest RSSI ${strongestScanRssi} dBm. Checking for Methaverse…"
        }
    }

    private fun scanError(code: Int): String = when (code) {
        ScanCallback.SCAN_FAILED_ALREADY_STARTED -> "a scan is already running"
        ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "Android could not register this app for scanning"
        ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> "Android Bluetooth reported an internal error"
        ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> "Bluetooth LE scanning is unsupported"
        ScanCallback.SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES -> "Bluetooth scanning resources are unavailable"
        ScanCallback.SCAN_FAILED_SCANNING_TOO_FREQUENTLY -> "Android is throttling repeated scan requests"
        else -> "unknown Android scan error"
    }

    private fun stopScanning() {
        mainHandler.removeCallbacks(scanTimeout)
        val pendingIntent = scanPendingIntent ?: return
        try {
            adapter?.bluetoothLeScanner?.stopScan(pendingIntent)
        } catch (_: Exception) {
        }
        scanPendingIntent = null
        pendingIntent.cancel()
    }

    private fun connect(device: BluetoothDevice) {
        try {
            connectedAddress = device.address
            gatt?.close()
            gatt = device.connectGatt(this, false, object : BluetoothGattCallback() {
                override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
                    if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                        runOnUiThread {
                            alarmSwitch.isEnabled = false
                            setSwitchChecked(alarmSwitch, false); setSwitchChecked(controllerSwitch, false)
                            status.text = "Bluetooth connection failed (GATT status $statusCode). Turn the connection switch off and on to retry."
                        }
                        g.close(); return
                    }
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        if (device.bondState == BluetoothDevice.BOND_BONDED) {
                            g.discoverServices()
                            runOnUiThread { status.text = "Connected to paired receiver. Discovering Methaverse alarm service…" }
                        } else {
                            runOnUiThread { status.text = "Connected. Requesting secure Bluetooth pairing…" }
                            val started = device.createBond()
                            if (!started) runOnUiThread { status.text = "Android could not start Bluetooth pairing. Pair the phones in Android Bluetooth settings, then retry." }
                        }
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        runOnUiThread {
                            alarmSwitch.isEnabled = false
                            setSwitchChecked(alarmSwitch, false); setSwitchChecked(controllerSwitch, false)
                            status.text = "Disconnected. Turn the connection switch on to search again."
                        }
                    }
                }

                override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
                    val characteristic = if (statusCode == BluetoothGatt.GATT_SUCCESS) g.getService(serviceUuid)?.getCharacteristic(commandUuid) else null
                    val ready = characteristic != null
                    if (ready && device.bondState == BluetoothDevice.BOND_BONDED) DeviceRegistry.remember(this@MainActivity, device)
                    runOnUiThread {
                        alarmSwitch.isEnabled = ready
                        setSwitchChecked(alarmSwitch, false)
                        status.text = when {
                            ready -> "Paired and connected. Ready to find the phone."
                            statusCode != BluetoothGatt.GATT_SUCCESS -> "Connected, but Android service discovery failed (GATT status $statusCode). Turn the connection switch off and on to retry."
                            else -> "A Bluetooth device connected, but it did not expose the Methaverse alarm service. Make sure the other phone's receiver switch is on."
                        }
                    }
                }

                override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, statusCode: Int) {
                    val command = pendingAlarmCommand
                    runOnUiThread {
                        if (statusCode == BluetoothGatt.GATT_SUCCESS) {
                            if (command != null) setSwitchChecked(alarmSwitch, command == CommandProtocol.START_ALARM)
                            status.text = if (command == CommandProtocol.START_ALARM) "Alarm command delivered." else "Stop command delivered."
                        } else {
                            if (command != null) setSwitchChecked(alarmSwitch, command != CommandProtocol.START_ALARM)
                            status.text = "Bluetooth command failed (GATT status $statusCode). Reconnect and retry."
                        }
                        pendingAlarmCommand = null
                    }
                }
            }, BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            setSwitchChecked(controllerSwitch, false)
            status.text = "Android denied the Bluetooth connection: ${e.message}. Check Nearby Devices permission."
        } catch (e: Exception) {
            setSwitchChecked(controllerSwitch, false)
            status.text = "Bluetooth connection failed: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun sendCommand(command: Int) {
        val characteristic = gatt?.getService(serviceUuid)?.getCharacteristic(commandUuid)
        if (characteristic == null) {
            status.text = "Not connected to a Methaverse receiver. Turn on the connection switch first."
            setSwitchChecked(alarmSwitch, false); return
        }
        try {
            pendingAlarmCommand = command
            if (Build.VERSION.SDK_INT >= 33) {
                val result = gatt?.writeCharacteristic(characteristic, byteArrayOf(command.toByte()), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
                if (result != BluetoothStatusCodes.SUCCESS) {
                    pendingAlarmCommand = null
                    setSwitchChecked(alarmSwitch, command != CommandProtocol.START_ALARM)
                    status.text = "Bluetooth command could not be queued (code $result)."
                }
            } else {
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                characteristic.value = byteArrayOf(command.toByte())
                @Suppress("DEPRECATION")
                val ok = gatt?.writeCharacteristic(characteristic) == true
                if (!ok) {
                    pendingAlarmCommand = null
                    setSwitchChecked(alarmSwitch, command != CommandProtocol.START_ALARM)
                    status.text = "Bluetooth command could not be queued."
                }
            }
        } catch (e: Exception) {
            pendingAlarmCommand = null
            setSwitchChecked(alarmSwitch, command != CommandProtocol.START_ALARM)
            status.text = "Command failed: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    override fun onDestroy() {
        stopScanning()
        gatt?.close()
        if (bondReceiverRegistered) unregisterReceiver(bluetoothEvents)
        if (scanResultReceiverRegistered) unregisterReceiver(scanResultReceiver)
        super.onDestroy()
    }

}

internal object BleScanContract {
    const val ACTION_FORWARDED_RESULTS = "dev.pistolwhip.methaverse.BLE_SCAN_RESULTS_FORWARDED"
}

class BleScanBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val forwarded = Intent(BleScanContract.ACTION_FORWARDED_RESULTS).setPackage(context.packageName)
        forwarded.putExtras(intent)
        context.sendBroadcast(forwarded)
    }
}

