package com.gameboost.pro
import android.app.ActivityManager
import androidx.core.content.ContextCompat
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
class HomeActivity : AppCompatActivity() {
    private lateinit var tvRam: TextView
    private lateinit var tvBattery: TextView
    private lateinit var tvStorage: TextView
    private lateinit var tvCpuTemp: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { updateStats(); handler.postDelayed(this, 2500) }
    }
    override fun onCreate(s: Bundle?) {
        super.onCreate(s); setContentView(R.layout.activity_home)
        tvRam = findViewById(R.id.tvRam); tvBattery = findViewById(R.id.tvBattery)
        tvStorage = findViewById(R.id.tvStorage); tvCpuTemp = findViewById(R.id.tvCpuTemp)
        val name = getSharedPreferences("gb", MODE_PRIVATE).getString("name", "Player") ?: "Player"
        findViewById<TextView>(R.id.tvGreeting).text = "Hi, $name"
        findViewById<Button>(R.id.btnQuickBoost).setOnClickListener {
            clean(); Toast.makeText(this, "⚡ Boost Applied!", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnFloating).setOnClickListener { startPanel() }
        findViewById<Button>(R.id.btnDnd).setOnClickListener { dnd() }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            getSharedPreferences("gb", MODE_PRIVATE).edit().putBoolean("activated", false).apply()
            startActivity(Intent(this, LoginActivity::class.java)); finish()
        }
        val rv = findViewById<RecyclerView>(R.id.rvGames)
        rv.layoutManager = GridLayoutManager(this, 3)
        rv.adapter = GameAdapter(emptyList()) {}
        Thread {
            val g = GameDetector(this).detectGames()
            runOnUiThread {
                rv.adapter = GameAdapter(g) { onGameTap(it) }
                findViewById<TextView>(R.id.tvGamesCount).text = "${g.size} games"
                if (g.isEmpty()) findViewById<TextView>(R.id.tvNoGames).visibility = TextView.VISIBLE
            }
        }.start()
    }
    private fun onGameTap(g: GameInfo) {
        clean(); startPanel()
        val i = packageManager.getLaunchIntentForPackage(g.packageName)
        if (i != null) {
            startActivity(i)
            Toast.makeText(this, "🚀 ${g.name} launching...", Toast.LENGTH_SHORT).show()
        }
    }
    private fun startPanel() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")))
            Toast.makeText(this, "Overlay allow karo, phir tap karo", Toast.LENGTH_LONG).show(); return
        }
        ContextCompat.startForegroundService(this, Intent(this, FloatingPanelService::class.java))
    }
    private fun clean() {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        am.runningAppProcesses?.forEach { i ->
            if (i.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
                && i.processName != packageName) am.killBackgroundProcesses(i.processName)
        }
    }
    private fun dnd() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)); return
        }
        nm.setInterruptionFilter(
            if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL)
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            else NotificationManager.INTERRUPTION_FILTER_ALL)
    }
    private fun updateStats() {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        tvRam.text = "🧠 RAM: ${(mi.totalMem-mi.availMem)/(1024*1024)}/${mi.totalMem/(1024*1024)} MB"
        val bm = getSystemService(BATTERY_SERVICE) as android.os.BatteryManager
        tvBattery.text = "🔋 Battery: ${bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)}%"
        val st = StatFs(Environment.getDataDirectory().path)
        tvStorage.text = "💾 Storage: ${st.availableBytes/(1024L*1024*1024)}GB / ${st.totalBytes/(1024L*1024*1024)}GB"
        try {
            val t = java.io.File("/sys/class/thermal/thermal_zone0/temp").readText().trim().toFloat()/1000f
            tvCpuTemp.text = "🌡️ Temp: ${"%.1f".format(t)}°C"
        } catch (_: Exception) { tvCpuTemp.text = "🌡️ Temp: N/A" }
    }
    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
}
