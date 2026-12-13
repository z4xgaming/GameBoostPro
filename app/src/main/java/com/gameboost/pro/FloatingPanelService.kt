package com.gameboost.pro

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.*
import android.provider.Settings
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat

class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var view: View
    private lateinit var panel: View
    private lateinit var tvRam: TextView
    private lateinit var params: WindowManager.LayoutParams
    private val handler = Handler(Looper.getMainLooper())

    private val run = object : Runnable {
        override fun run() { updateRam(); handler.postDelayed(this, 3000) }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(1002, notif())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        show()
        handler.post(run)
    }

    private fun show() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT)
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 50
        params.y = 300

        view = (getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater)
            .inflate(R.layout.floating_panel, null)

        panel = view.findViewById(R.id.panel)
        tvRam = view.findViewById(R.id.tvRamInfo)
        val btn = view.findViewById<ImageView>(R.id.floatingBtn)
        
        val bb = view.findViewById<Button>(R.id.btnBoost)
        val btnBattery = view.findViewById<Button>(R.id.btnBattery)
        val btnCool = view.findViewById<Button>(R.id.btnCool)
        val btnDnd = view.findViewById<Button>(R.id.btnDnd)
        val bc = view.findViewById<Button>(R.id.btnClose)

        // Drag & Tap Logic Fix
        var iX = 0; var iY = 0; var tX = 0f; var tY = 0f; var mv = false
        btn.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { iX = params.x; iY = params.y; tX = e.rawX; tY = e.rawY; mv = false; false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tX).toInt(); val dy = (e.rawY - tY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) mv = true
                    params.x = iX + dx; params.y = iY + dy; wm.updateViewLayout(view, params); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!mv) {
                        if (panel.visibility == View.GONE) {
                            panel.visibility = View.VISIBLE
                            // Button touches allow karne ke liye flag change
                            params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                            wm.updateViewLayout(view, params)
                        } else {
                            panel.visibility = View.GONE
                            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            wm.updateViewLayout(view, params)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        // 🧹 Lag Fix
        bb.setOnClickListener {
            try {
                val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
                var k = 0
                am.runningAppProcesses?.forEach { info ->
                    if (info.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
                        && info.processName != packageName) {
                        am.killBackgroundProcesses(info.processName); k++
                    }
                }
                Toast.makeText(this, "🧹 Lag Fix Done! $k apps closed.", Toast.LENGTH_SHORT).show()
                updateRam()
            } catch (e: Exception) { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }

        // 🔋 Battery Saver
        btnBattery.setOnClickListener {
            try {
                if (Settings.System.canWrite(this)) {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 40)
                    Toast.makeText(this, "🔋 Battery Saver ON (Low Brightness)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Settings permission allow karein!", Toast.LENGTH_LONG).show()
                    val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                    intent.data = android.net.Uri.parse("package:$packageName")
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(intent)
                }
            } catch (e: Exception) { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }

        // ❄️ Cool Down
        btnCool.setOnClickListener {
            try {
                if (Settings.System.canWrite(this)) {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 30)
                    Settings.Global.putFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
                    Settings.Global.putFloat(contentResolver, Settings.Global.TRANSITION_ANIMATION_SCALE, 0f)
                    Settings.Global.putFloat(contentResolver, Settings.Global.WINDOW_ANIMATION_SCALE, 0f)
                    Toast.makeText(this, "❄️ Cooling Down! Phone thanda hoga.", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }

        // 🔕 DND
        btnDnd.setOnClickListener {
            try {
                val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                if (nm.isNotificationPolicyAccessGranted) {
                    nm.setInterruptionFilter(
                        if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL)
                            NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        else NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                    Toast.makeText(this, "🔕 DND Toggled", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "DND permission missing", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            } catch (e: Exception) { Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show() }
        }

        // Close
        bc.setOnClickListener { 
            panel.visibility = View.GONE 
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            wm.updateViewLayout(view, params)
        }
        
        wm.addView(view, params)
    }

    private fun updateRam() {
        try {
            val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
            tvRam.text = "RAM: ${(mi.totalMem-mi.availMem)/(1024*1024)}/${mi.totalMem/(1024*1024)} MB"
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy(); handler.removeCallbacks(run)
        if (::view.isInitialized) try { wm.removeView(view) } catch (_: Exception) {}
    }
    override fun onBind(i: Intent?): IBinder? = null

    private fun notif(): Notification {
        val ch = "f"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(ch) == null)
                nm.createNotificationChannel(NotificationChannel(ch, "F", NotificationManager.IMPORTANCE_LOW))
        }
        return NotificationCompat.Builder(this, ch).setContentTitle("GameBoost Active")
            .setSmallIcon(R.drawable.user_icon).setOngoing(true).build()
    }
}
