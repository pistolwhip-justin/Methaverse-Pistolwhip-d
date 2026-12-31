package dev.pistolwhip.methaverse

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager

class AlertActivity : Activity() {
    companion object { const val ACTION_STOP = "dev.pistolwhip.methaverse.STOP_SCREEN_STROBE" }
    private val handler = Handler(Looper.getMainLooper())
    private var white = true
    private lateinit var panel: View
    private val stopReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { finish() }
    }
    private val blink = object : Runnable {
        override fun run() {
            if (isFinishing) return
            white = !white
            panel.setBackgroundColor(if (white) Color.WHITE else Color.BLACK)
            handler.postDelayed(this, 500L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        panel = View(this).apply { setBackgroundColor(Color.WHITE) }
        setContentView(panel)
        val filter = IntentFilter(ACTION_STOP)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(stopReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(stopReceiver, filter)
        handler.postDelayed(blink, 500L)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        try { unregisterReceiver(stopReceiver) } catch (_: Exception) { }
        super.onDestroy()
    }
}
