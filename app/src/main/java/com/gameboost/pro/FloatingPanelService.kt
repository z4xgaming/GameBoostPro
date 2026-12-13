package com.gameboost.pro
import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.*
import android.view.*
import android.widget.*
import androidx.core.app.NotificationCompat
class FloatingPanelService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var view: View
    private lateinit var panel: View
    private lateinit var tvRam: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val run = object : Runnable {
        override fun run() { updateRam(); handler.postDelayed(this, 3000) }
    }
    override fun onCreate() {
        super.onCreate()
        startForeground(1002, notif())
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        show(); handler.post(run)
    }
    private fun show() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else WindowManager.LayoutParams.TYPE_PHONE
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START; p.x = 50; p.y = 300
        view = (getSystemService(LAYOUT_INFLATER_SERVICE) as LayoutInflater)
            .inflate(R.layout.floating_panel, null)
        panel = view.findViewById(R.id.panel); tvRam = view.findViewById(R.id.tvRamInfo)
        val btn = view.findViewById<ImageView>(R.id.floatingBtn)
        val bb = view.findViewById<Button>(R.id.btnBoost)
        val bc = view.findViewById<Button>(R.id.btnClose)
        var iX = 0; var iY = 0; var tX = 0f; var tY = 0f; var mv = false
        btn.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { iX = p.x; iY = p.y; tX = e.rawX; tY = e.rawY; mv = false; false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - tX).toInt(); val dy = (e.rawY - tY).toInt()
                    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) mv = true
                    p.x = iX + dx; p.y = iY + dy; wm.updateViewLayout(view, p); true
                }
                MotionEvent.ACTION_UP -> {
                    if (!mv) panel.visibility = if (panel.visibility == View.GONE) View.VISIBLE else View.GONE
                    true
                }
                else -> false
            }
        }
        bb.setOnClickListener {
            val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            var k = 0
            am.runningAppProcesses?.forEach { info ->
                if (info.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
                    && info.processName != packageName) {
                    am.killBackgroundProcesses(info.processName); k++
                }
            }
            Toast.makeText(this, "⚡ $k apps cleared!", Toast.LENGTH_SHORT).show(); updateRam()
        }
        bc.setOnClickListener { stopSelf() }
        wm.addView(view, p)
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
