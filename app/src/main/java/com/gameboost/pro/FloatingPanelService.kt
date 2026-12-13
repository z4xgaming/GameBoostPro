package com.gameboost.pro

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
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
    private var appLockMonitor: AppLockMonitor? = null
    private var isLockActive = false
    private val handler = Handler(Looper.getMainLooper())
    private var statsTv: TextView? = null

    private val ramUpdater = object : Runnable {
        override fun run() {
            val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val freeMb = mi.availMem / (1024 * 1024)
            val lockTag = if (isLockActive) "LOCK:ON" else "LOCK:OFF"
            statsTv?.text = "RAM: ${freeMb}MB • $lockTag"
            handler.postDelayed(this, 2500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        appLockMonitor = AppLockMonitor(this, windowManager)
        buildOverlay()
        handler.post(ramUpdater)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val enableLock = intent?.getBooleanExtra("app_lock_enabled", false) ?: isLockActive
        setAppLockState(enableLock)
        return START_STICKY
    }

    private fun setAppLockState(enable: Boolean) {
        isLockActive = enable
        if (enable) {
            appLockMonitor?.start()
        } else {
            appLockMonitor?.stop()
        }
        buildOverlay()
    }

    private fun buildOverlay() {
        removeOverlay()

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 18, 24, 18)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E60B1120"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#22D3EE"))
            }
        }

        val header = TextView(this).apply {
            text = "⚡ GAME BOOST PRO"
            setTextColor(Color.parseColor("#22D3EE"))
            textSize = 12f
            gravity = Gravity.CENTER
        }

        statsTv = TextView(this).apply {
            text = "RAM: -- MB"
            setTextColor(Color.parseColor("#4ADE80"))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 10)
        }

        val cleanBtn = Button(this).apply {
            text = "🧹 CLEAN RAM (2GB)"
            textSize = 10f
            setOnClickListener {
                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                for (app in packageManager.getInstalledApplications(0)) {
                    if (app.packageName != packageName) {
                        try { am.killBackgroundProcesses(app.packageName) } catch (_: Exception) {}
                    }
                }
                System.gc()
                Toast.makeText(this@FloatingPanelService, "Background RAM Cleared!", Toast.LENGTH_SHORT).show()
            }
        }

        val lockToggleBtn = Button(this).apply {
            text = if (isLockActive) "🔒 APP LOCK: ON" else "🔓 APP LOCK: OFF"
            textSize = 10f
            setOnClickListener {
                setAppLockState(!isLockActive)
                Toast.makeText(
                    this@FloatingPanelService,
                    if (isLockActive) "App Lock Shield Enabled" else "App Lock Shield Disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val batteryBtn = Button(this).apply {
            text = "🔋 BATTERY GUARD"
            textSize = 10f
            setOnClickListener {
                ContentResolver.setMasterSyncAutomatically(false)
                Toast.makeText(this@FloatingPanelService, "Battery Saver Active (Sync Off)", Toast.LENGTH_SHORT).show()
            }
        }

        val hideBtn = Button(this).apply {
            text = "❌ CLOSE PANEL"
            textSize = 10f
            setOnClickListener { stopSelf() }
        }

        panel.addView(header)
        panel.addView(statsTv)
        panel.addView(cleanBtn)
        panel.addView(lockToggleBtn)
        panel.addView(batteryBtn)
        panel.addView(hideBtn)

        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            flag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 30
            y = 180
        }

        var ix = 0; var iy = 0; var tx = 0f; var ty = 0f
        header.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { ix = params.x; iy = params.y; tx = e.rawX; ty = e.rawY; true }
                MotionEvent.ACTION_MOVE -> {
                    params.x = ix + (e.rawX - tx).toInt()
                    params.y = iy + (e.rawY - ty).toInt()
                    windowManager.updateViewLayout(panel, params)
                    true
                }
                else -> false
            }
        }

        floatingView = panel
        windowManager.addView(panel, params)
    }

    private fun removeOverlay() {
        floatingView?.let {
            try { windowManager.removeView(it) } catch (_: Exception) {}
            floatingView = null
        }
    }

    private fun startForegroundNotification() {
        val id = "gb_pro_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(id, "Game Boost Pro", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        val n = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, id)
                .setContentTitle("Game Boost Pro Active")
                .setContentText("2GB RAM Optimizer & Overlay Running")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("Game Boost Pro Active")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .build()
        }
        startForeground(202, n)
    }

    override fun onDestroy() {
        appLockMonitor?.stop()
        appLockMonitor = null
        handler.removeCallbacks(ramUpdater)
        removeOverlay()
        super.onDestroy()
    }
}
