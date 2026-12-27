package dev.pistolwhip.methaverse

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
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
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.UUID

class ReceiverService : Service() {
    companion object {
        const val ACTION_START = "dev.pistolwhip.methaverse.START_RECEIVER"
        const val ACTION_STOP_ALARM = "dev.pistolwhip.methaverse.STOP_ALARM"
        private const val CHANNEL = "methaverse_receiver"
        private const val NOTIFICATION_ID = 71
        val SERVICE_UUID: UUID = UUID.fromString("ad3f0001-6b6a-4e72-a8c1-7f6a0c9d1000")
        val COMMAND_UUID: UUID = UUID.fromString("ad3f0002-6b6a-4e72-a8c1-7f6a0c9d1000")
    }

    private var server: BluetoothGattServer? = null
    private var tone: ToneGenerator? = null
    private var alarmRunning = false
    private var previousAlarmVolume: Int? = null
    private val audio by lazy { getSystemService(AUDIO_SERVICE) as AudioManager }
    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            updateNotification("Ready for your paired controller")
        }
        override fun onStartFailure(errorCode: Int) {
            updateNotification("Bluetooth advertising failed ($errorCode). Reopen the app.")
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_ALARM) stopAlarm()
        else startReceiver()
        return START_STICKY
    }

    private fun startReceiver() {
        startForeground(NOTIFICATION_ID, notification("Starting Bluetooth receiver"))
        val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = manager.adapter
        if (adapter == null || !adapter.isEnabled) {
            updateNotification("Turn Bluetooth on to make this phone findable")
            return
        }
        try {
            server?.close()
            server = manager.openGattServer(this, object : BluetoothGattServerCallback() {
                override fun onConnectionStateChange(device: android.bluetooth.BluetoothDevice, status: Int, newState: Int) {
                    if (newState == BluetoothProfile.STATE_CONNECTED) updateNotification("Controller connected")
                    else updateNotification("Ready for your controller")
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
                    if (characteristic.uuid == COMMAND_UUID && value.isNotEmpty()) {
                        if (value[0].toInt() == 1) startAlarm() else stopAlarm()
                    }
                    if (responseNeeded) server?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
                }
            })
            val service = BluetoothGattService(SERVICE_UUID, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val command = BluetoothGattCharacteristic(
                COMMAND_UUID,
                BluetoothGattCharacteristic.PROPERTY_WRITE,
                BluetoothGattCharacteristic.PERMISSION_WRITE
            )
            service.addCharacteristic(command)
            server?.addService(service)
            val settings = AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(true)
                .build()
            val data = AdvertiseData.Builder().addServiceUuid(android.os.ParcelUuid(SERVICE_UUID)).setIncludeDeviceName(false).build()
            adapter.bluetoothLeAdvertiser?.startAdvertising(settings, data, advertiseCallback)
        } catch (e: SecurityException) {
            updateNotification("Bluetooth permission missing. Open Methaverse and grant Nearby Devices.")
        } catch (e: Exception) {
            updateNotification("Receiver could not start: ${e.message}")
        }
    }

    private fun startAlarm() {
        if (alarmRunning) return
        alarmRunning = true
        previousAlarmVolume = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        tone = ToneGenerator(AudioManager.STREAM_ALARM, 100)
        tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 1500)
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 500, 250, 500, 250, 900)
        if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        else @Suppress("DEPRECATION") vibrator.vibrate(pattern, 0)
        updateNotification("ALARM ACTIVE — tap Stop Alarm in the controller")
        alarmHandler.post(alarmRunnable)
    }

    private val alarmHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val alarmRunnable = object : Runnable {
        override fun run() {
            if (!alarmRunning) return
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 1500)
            alarmHandler.postDelayed(this, 1750)
        }
    }

    private fun stopAlarm() {
        alarmRunning = false
        alarmHandler.removeCallbacks(alarmRunnable)
        tone?.stopTone()
        tone?.release()
        tone = null
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        vibrator.cancel()
        previousAlarmVolume?.let { audio.setStreamVolume(AudioManager.STREAM_ALARM, it, 0) }
        previousAlarmVolume = null
        updateNotification("Alarm stopped — ready for your controller")
    }

    private fun notification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        return builder.setContentTitle("Methaverse phone finder")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(message: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification(message))
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Phone finder receiver", NotificationManager.IMPORTANCE_LOW))
        }
    }

    override fun onDestroy() {
        stopAlarm()
        try {
            val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            manager.adapter?.bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
        } catch (_: Exception) {}
        server?.close()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
