package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelUuid
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class ReceiverService : Service() {
    companion object {
        const val ACTION_START = "dev.pistolwhip.methaverse.START_RECEIVER"
        const val ACTION_STATUS = "dev.pistolwhip.methaverse.RECEIVER_STATUS"
        const val EXTRA_STATUS = "status"
        private const val CHANNEL = "methaverse_receiver"
        private const val NOTIFICATION_ID = 71
        val SERVICE_UUID = CommandProtocol.SERVICE_UUID
        val COMMAND_UUID = CommandProtocol.COMMAND_UUID
    }

    private var server: BluetoothGattServer? = null
    private var advertiser: android.bluetooth.le.BluetoothLeAdvertiser? = null
    private var advertising = false
    private var preparing = false
    private var tone: ToneGenerator? = null
    private var alarmRunning = false
    private var previousAlarmVolume: Int? = null
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val alarmHandler = Handler(Looper.getMainLooper())
    private val alarmRunnable = object : Runnable {
        override fun run() {
            if (!alarmRunning) return
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 1500)
            alarmHandler.postDelayed(this, 1750)
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            advertising = true
            preparing = false
            report("READY — Methaverse is advertising and ready for the controller.")
        }

        override fun onStartFailure(errorCode: Int) {
            advertising = false
            preparing = false
            resetBluetooth()
            report("Bluetooth advertising failed: ${advertiseError(errorCode)} (code $errorCode). Tap MAKE THIS THE PHONE TO FIND to retry.")
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, notification("Starting Methaverse receiver"))
        startReceiver()
        return START_STICKY
    }

    private fun startReceiver() {
        if (advertising) {
            report("READY — Methaverse is advertising and ready for the controller.")
            return
        }
        if (preparing) {
            report("Methaverse is still preparing its Bluetooth receiver. Please wait.")
            return
        }
        preparing = true
        report("Checking Bluetooth permissions and preparing the GATT receiver…")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED ||
                    checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED)
            ) {
                fail("Nearby Devices permission is missing. Grant Bluetooth Connect and Bluetooth Advertise, then retry.")
                return
            }

            val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = manager.adapter
            if (adapter == null) {
                fail("This phone does not expose a Bluetooth adapter.")
                return
            }
            if (!adapter.isEnabled) {
                fail("Bluetooth is turned off. Turn it on and tap MAKE THIS THE PHONE TO FIND again.")
                return
            }

            val bleAdvertiser = adapter.bluetoothLeAdvertiser
            if (bleAdvertiser == null) {
                fail("This phone does not support Bluetooth LE advertising.")
                return
            }
            advertiser = bleAdvertiser

            resetGattServerOnly()
            val openedServer = manager.openGattServer(this, object : BluetoothGattServerCallback() {
                override fun onConnectionStateChange(
                    device: android.bluetooth.BluetoothDevice,
                    status: Int,
                    newState: Int
                ) {
                    if (status != BluetoothGatt.GATT_SUCCESS) {
                        report("Bluetooth connection error ($status). Receiver advertising remains active: $advertising.")
                    } else if (newState == BluetoothProfile.STATE_CONNECTED) {
                        report("Controller connected to Methaverse.")
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        report(if (advertising) "READY — Methaverse is advertising and ready for the controller." else "Controller disconnected. Receiver is not advertising.")
                    }
                }

                override fun onServiceAdded(status: Int, service: BluetoothGattService) {
                    if (status == BluetoothGatt.GATT_SUCCESS && service.uuid == SERVICE_UUID) {
                        startAdvertising(adapter)
                    } else {
                        fail("Android could not register the Methaverse Bluetooth service (GATT status $status).")
                    }
                }

                override fun onCharacteristicWriteRequest(
                    device: android.bluetooth.BluetoothDevice,
                    requestId: Int,
                    characteristic: BluetoothGattCharacteristic,
                    preparedWrite: Boolean,
                    responseNeeded: Boolean,
                    offset: Int,
                    value: ByteArray
                ) {
                    val validCommand = characteristic.uuid == COMMAND_UUID && value.isNotEmpty()
                    if (validCommand) {
                        when (value[0].toInt()) {
                            CommandProtocol.START_ALARM -> startAlarm()
                            CommandProtocol.STOP_ALARM -> stopAlarm()
                        }
                    }
                    if (responseNeeded) {
                        server?.sendResponse(
                            device,
                            requestId,
                            if (validCommand) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED,
                            0,
                            null
                        )
                    }
                }
            })

            if (openedServer == null) {
                fail("Android could not open the Bluetooth GATT server. Close other Bluetooth-sharing apps and retry.")
                return
            }
            server = openedServer

            val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            service.addCharacteristic(
                BluetoothGattCharacteristic(
                    COMMAND_UUID,
                    BluetoothGattCharacteristic.PROPERTY_WRITE,
                    BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED
                )
            )
            if (openedServer.addService(service).not()) {
                fail("Android rejected the Methaverse GATT service registration request.")
            } else {
                report("Bluetooth GATT service registered. Starting Bluetooth advertising…")
            }
        } catch (e: SecurityException) {
            fail("Android denied Bluetooth access: ${e.message ?: "permission not granted"}. Check Nearby Devices permissions.")
        } catch (e: Exception) {
            fail("Receiver startup failed: ${e.javaClass.simpleName}: ${e.message ?: "no additional details"}.")
        }
    }

    private fun startAdvertising(adapter: android.bluetooth.BluetoothAdapter) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED
            ) {
                fail("Bluetooth Advertise permission was revoked before advertising could start.")
                return
            }
            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true)
                .build()
            val data = AdvertiseData.Builder()
                .addServiceUuid(ParcelUuid(SERVICE_UUID))
                .setIncludeDeviceName(false)
                .build()
            report("GATT service is registered. Waiting for Android's advertising result…")
            advertiser?.startAdvertising(settings, data, advertiseCallback)
                ?: fail("Bluetooth LE advertiser became unavailable before startup.")
        } catch (e: SecurityException) {
            fail("Android denied Bluetooth advertising: ${e.message ?: "Advertise permission missing"}.")
        } catch (e: Exception) {
            fail("Could not request Bluetooth advertising: ${e.javaClass.simpleName}: ${e.message ?: "no additional details"}.")
        }
    }

    private fun advertiseError(code: Int): String = when (code) {
        AdvertiseCallback.ADVERTISE_FAILED_DATA_TOO_LARGE -> "advertisement data is too large"
        AdvertiseCallback.ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "no Bluetooth advertising slot is available"
        AdvertiseCallback.ADVERTISE_FAILED_ALREADY_STARTED -> "advertising was already started"
        AdvertiseCallback.ADVERTISE_FAILED_INTERNAL_ERROR -> "Android Bluetooth reported an internal error"
        AdvertiseCallback.ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "this device does not support the requested advertising feature"
        else -> "unknown Android Bluetooth advertising error"
    }

    private fun fail(message: String) {
        preparing = false
        resetBluetooth()
        report("ERROR — $message")
    }

    private fun resetGattServerOnly() {
        try {
            server?.close()
        } catch (_: Exception) {
        }
        server = null
    }

    private fun resetBluetooth() {
        try {
            if (advertising) advertiser?.stopAdvertising(advertiseCallback)
        } catch (_: Exception) {
        }
        advertising = false
        resetGattServerOnly()
        advertiser = null
    }

    private fun report(message: String) {
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, notification(message))
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName).putExtra(EXTRA_STATUS, message))
    }

    private fun startAlarm() {
        if (alarmRunning) return
        alarmRunning = true
        previousAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        val vibrator = vibrator()
        val pattern = longArrayOf(0, 500, 250, 500, 250, 900)
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        else @Suppress("DEPRECATION") vibrator.vibrate(pattern, 0)
        report("ALARM ACTIVE — use the controller to stop.")
        alarmHandler.post(alarmRunnable)
    }

    private fun vibrator(): Vibrator = if (Build.VERSION.SDK_INT >= 31) {
        (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        getSystemService(VIBRATOR_SERVICE) as Vibrator
    }

    private fun stopAlarm() {
        alarmRunning = false
        alarmHandler.removeCallbacks(alarmRunnable)
        tone?.stopTone()
        tone?.release()
        tone = null
        try {
            vibrator().cancel()
        } catch (_: Exception) {
        }
        previousAlarmVolume?.let {
            try {
                audio.setStreamVolume(AudioManager.STREAM_ALARM, it, 0)
            } catch (_: Exception) {
            }
        }
        previousAlarmVolume = null
        if (advertising) report("Alarm stopped — receiver is ready.")
    }

    private fun notification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return builder.setContentTitle("Methaverse Pistolwhip'd")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(CHANNEL, "Methaverse phone finder", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onDestroy() {
        stopAlarm()
        resetBluetooth()
        sendBroadcast(Intent(ACTION_STATUS).setPackage(packageName).putExtra(EXTRA_STATUS, "Receiver stopped. This phone is no longer advertising."))
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
