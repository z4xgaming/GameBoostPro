package com.gameboost.pro

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.Environment
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var tvRam: TextView
    private lateinit var tvBattery: TextView
    private lateinit var tvStorage: TextView
    private lateinit var tvCpuTemp: TextView

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { updateStats(); handler.postDelayed(this, 2500) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        tvRam = findViewById(R.id.tvRam)
        tvBattery = findViewById(R.id.tvBattery)
        tvStorage = findViewById(R.id.tvStorage)
        tvCpuTemp = findViewById(R.id.tvCpuTemp)

        val name = getSharedPreferences("gb", MODE_PRIVATE)
            .getString("name", "Player") ?: "Player"
        findViewById<TextView>(R.id.tvGreeting).text = "Hi, $name"

        findViewById<Button>(R.id.btnQuickBoost).setOnClickListener {
            cleanRam()
            Toast.makeText(this, "Boost Applied!", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnDnd).setOnClickListener { toggleDnd() }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            getSharedPreferences("gb", MODE_PRIVATE).edit()
                .putBoolean("activated", false).apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun cleanRam() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.runningAppProcesses?.forEach { info ->
            if (info.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE) {
                am.killBackgroundProcesses(info.processName)
            }
        }
    }

    private fun toggleDnd() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            Toast.makeText(this, "DND permission dein", Toast.LENGTH_LONG).show()
            return
        }
        val cur = nm.currentInterruptionFilter
        val target = if (cur == NotificationManager.INTERRUPTION_FILTER_ALL)
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        else NotificationManager.INTERRUPTION_FILTER_ALL
        nm.setInterruptionFilter(target)
        Toast.makeText(this,
            if (target == NotificationManager.INTERRUPTION_FILTER_PRIORITY) "DND ON" else "DND OFF",
            Toast.LENGTH_SHORT).show()
    }

    private fun updateStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val used = (mi.totalMem - mi.availMem) / (1024 * 1024)
        val total = mi.totalMem / (1024 * 1024)
        tvRam.text = "RAM: ${used}/${total} MB"

        val bm = getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        val lvl = bm.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        tvBattery.text = "Battery: $lvl%"

        val stat = StatFs(Environment.getDataDirectory().path)
        val free = stat.availableBytes / (1024L * 1024 * 1024)
        val tot = stat.totalBytes / (1024L * 1024 * 1024)
        tvStorage.text = "Storage: ${free}GB / ${tot}GB"

        try {
            val t = java.io.File("/sys/class/thermal/thermal_zone0/temp").readText().trim().toFloat() / 1000f
            tvCpuTemp.text = "Temp: ${"%.1f".format(t)} C"
        } catch (_: Exception) { tvCpuTemp.text = "Temp: N/A" }
    }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
}
