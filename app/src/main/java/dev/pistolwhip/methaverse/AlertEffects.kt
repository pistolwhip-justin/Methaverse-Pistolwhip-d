package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager

class AlertEffects(private val context: Context) {
    companion object {
        private const val CHANNEL = "methaverse_alert"
        private const val NOTIFICATION_ID = 73
    }
    private val handler = Handler(Looper.getMainLooper())
    private var wakeLock: PowerManager.WakeLock? = null
    private var windowManager: WindowManager? = null
    private var overlay: View? = null
    private var white = true
    private var torchOn = false
    private var torchCameraId: String? = null
    private val camera by lazy { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    private val blink = object : Runnable {
        override fun run() {
            white = !white
            overlay?.setBackgroundColor(if (white) Color.WHITE else Color.BLACK)
            toggleTorch(white)
            handler.postDelayed(this, 500L)
        }
    }

    fun start() {
        createChannel()
        acquireWakeLock()
        showFullScreenNotification()
        if (Build.VERSION.SDK_INT >= 23 && Settings.canDrawOverlays(context) && !canUseFullScreenIntent()) {
            showOverlay()
        }
        startTorchIfAllowed()
        handler.removeCallbacks(blink)
        handler.postDelayed(blink, 500L)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        toggleTorch(false)
        try { overlay?.let { windowManager?.removeView(it) } } catch (_: Exception) { }
        overlay = null
        windowManager = null
        try { wakeLock?.release() } catch (_: Exception) { }
        wakeLock = null
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(NOTIFICATION_ID)
        context.sendBroadcast(Intent(AlertActivity.ACTION_STOP).setPackage(context.packageName))
    }

    private fun canUseFullScreenIntent(): Boolean =
        Build.VERSION.SDK_INT < 34 ||
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).canUseFullScreenIntent()

    private fun showFullScreenNotification() {
        val intent = Intent(context, AlertActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, 730, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, CHANNEL)
            else Notification.Builder(context)
        val notification = builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Methaverse alert")
            .setContentText("Phone finder alert is active")
            .setCategory(Notification.CATEGORY_ALARM)
            .setPriority(Notification.PRIORITY_MAX)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(pending, true)
            .build()
        (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(CHANNEL, "Methaverse alert strobe", NotificationManager.IMPORTANCE_HIGH))
        }
    }

    private fun acquireWakeLock() {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "Methaverse:AlertScreen"
            ).apply { setReferenceCounted(false); acquire(15 * 60 * 1000L) }
        } catch (_: Exception) { }
    }

    @Suppress("DEPRECATION")
    private fun showOverlay() {
        try {
            val view = View(context).apply { setBackgroundColor(Color.WHITE) }
            val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else WindowManager.LayoutParams.TYPE_PHONE
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                android.graphics.PixelFormat.OPAQUE
            ).apply { gravity = Gravity.TOP or Gravity.START }
            windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            windowManager?.addView(view, params)
            overlay = view
        } catch (_: Exception) { }
    }

    private fun startTorchIfAllowed() {
        if (context.checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return
        try {
            torchCameraId = camera.cameraIdList.firstOrNull { id ->
                camera.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            toggleTorch(true)
        } catch (_: Exception) { torchCameraId = null }
    }

    private fun toggleTorch(enabled: Boolean) {
        val id = torchCameraId ?: return
        try {
            camera.setTorchMode(id, enabled)
            torchOn = enabled
        } catch (_: Exception) {
            torchCameraId = null
            torchOn = false
        }
    }
}
