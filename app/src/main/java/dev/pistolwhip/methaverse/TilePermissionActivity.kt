package dev.pistolwhip.methaverse

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.TextView
import android.graphics.Color

class TilePermissionActivity : Activity() {
    companion object {
        const val EXTRA_ACTION = "tile_action"
        private const val REQUEST_PERMISSIONS = 91
    }
    private var action = ReceiverService.ACTION_START
    private var stage = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        action = intent.getStringExtra(EXTRA_ACTION) ?: ReceiverService.ACTION_START
        setContentView(TextView(this).apply {
            text = "Preparing Methaverse Quick Settings…\n\nGrant Nearby Devices access. Camera access enables the optional flashlight strobe. Lock-screen presentation may request special app access."
            setTextColor(Color.WHITE); textSize = 18f; gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32); setBackgroundColor(Color.BLACK)
        })
        requestNeededPermissions()
    }

    private fun requestNeededPermissions() {
        val permissions = mutableListOf<String>()
        if (action == ReceiverService.ACTION_START && Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            if (action == ReceiverService.ACTION_START &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            if (action == ControlService.ACTION_START &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
                permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (permissions.isNotEmpty()) requestPermissions(permissions.toTypedArray(), REQUEST_PERMISSIONS)
        else requestOptionalCamera()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 94) { requestSpecialAccess(); return }
        if (requestCode != REQUEST_PERMISSIONS) return
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) requestOptionalCamera()
        else finish()
    }

    private fun requestOptionalCamera() {
        if (action == ReceiverService.ACTION_START &&
            checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 94)
            return
        }
        requestSpecialAccess()
    }

    private fun requestSpecialAccess() {
        if (action == ReceiverService.ACTION_START && Build.VERSION.SDK_INT >= 34) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (!manager.canUseFullScreenIntent()) {
                stage = 1
                try {
                    startActivityForResult(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")), 92)
                    return
                } catch (_: Exception) { }
            }
        }
        requestOverlayOrStart()
    }

    private fun requestOverlayOrStart() {
        val fsiAllowed = Build.VERSION.SDK_INT < 34 ||
            (getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager).canUseFullScreenIntent()
        if (action == ReceiverService.ACTION_START && !fsiAllowed && !Settings.canDrawOverlays(this)) {
            stage = 2
            try {
                startActivityForResult(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")), 93)
                return
            } catch (_: Exception) { }
        }
        startRequestedService()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            92 -> requestOverlayOrStart()
            93 -> startRequestedService()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray, unused: Int) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun startRequestedService() {
        if (action == ReceiverService.ACTION_START) {
            DeviceRegistry.setReceiverEnabled(this, true)
            val service = Intent(this, ReceiverService::class.java).setAction(ReceiverService.ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
        } else {
            val service = Intent(this, ControlService::class.java).setAction(ControlService.ACTION_START)
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
        }
        finish()
    }
}
