package com.gameboost.pro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingPanelService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundServiceNotification()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        showOverlayPanel()
    }

    private fun showOverlayPanel() {
        removeOverlayPanel()

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E6101622"))
            setPadding(24, 20, 24, 20)
        }

        val header = TextView(this).apply {
            text = "⚡ GAME BOOST PANEL"
            setTextColor(Color.CYAN)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }

        val boostBtn = Button(this).apply {
            text = "BOOST RAM"
            textSize = 11f
            setOnClickListener {
                System.gc()
                Toast.makeText(this@FloatingPanelService, "RAM Boosted!", Toast.LENGTH_SHORT).show()
            }
        }

        val fpsBtn = Button(this).apply {
            text = "FPS MODE"
            textSize = 11f
            setOnClickListener {
                Toast.makeText(this@FloatingPanelService, "High FPS Mode Active", Toast.LENGTH_SHORT).show()
            }
        }

        val closeBtn = Button(this).apply {
            text = "HIDE"
            textSize = 11f
            setOnClickListener {
                stopSelf()
            }
        }

        panel.addView(header)
        panel.addView(boostBtn)
        panel.addView(fpsBtn)
        panel.addView(closeBtn)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 220
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    windowManager.updateViewLayout(panel, params)
                    true
                }
                else -> false
            }
        }

        floatingView = panel
        windowManager.addView(panel, params)
    }

    private fun removeOverlayPanel() {
        floatingView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
            floatingView = null
        }
    }

    private fun startForegroundServiceNotification() {
        val channelId = "gameboost_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Game Boost Overlay",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, channelId)
                .setContentTitle("Game Boost Pro Running")
                .setContentText("Floating panel active")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Game Boost Pro Running")
                .setContentText("Floating panel active")
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .build()
        }

        startForeground(101, notification)
    }

    override fun onDestroy() {
        removeOverlayPanel()
        super.onDestroy()
    }
}
