package com.gameboost.pro

import android.app.ActivityManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private val prefsName = "gameboost_pro_v3"
    private val keyToken = "active_token"
    private val keyExpiry = "token_expiry"
    private val keySavedApps = "saved_game_apps"
    private val keyLockedApps = "locked_apps"

    private lateinit var appListContainer: LinearLayout
    private lateinit var ramInfoTv: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)

        // Ensure default apps (Free Fire, Free Fire MAX, Facebook) exist on first launch
        if (!prefs.contains(keySavedApps)) {
            val defaults = setOf(
                "com.dts.freefireth|Free Fire",
                "com.dts.freefiremax|Free Fire MAX",
                "com.facebook.katana|Facebook (Lite/Pro)"
            )
            prefs.edit().putStringSet(keySavedApps, defaults).apply()
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#090D16"))
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 60)
        }
        scroll.addView(root)

        val title = TextView(this).apply {
            text = "⚡ GAME BOOST PRO [2GB EDITION]"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
        }

        ramInfoTv = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 24)
        }
        updateRamStats()

        // --- KEY LOGIN CARD ---
        val authCard = makeCard()
        val statusTv = TextView(this).apply {
            text = "🔐 Generate key & paste below to unlock dashboard"
            textSize = 13f
            setTextColor(Color.parseColor("#E2E8F0"))
        }

        val tokenInput = EditText(this).apply {
            hint = "Enter generated key..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setPadding(28, 24, 28, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0F172A"))
                cornerRadius = 16f
                setStroke(2, Color.parseColor("#334155"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 }
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 }
        }

        val loginBtn = Button(this).apply {
            text = "LOGIN"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#10B981"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = 10 }
        }

        val getKeyBtn = Button(this).apply {
            text = "Get Key 🔐"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2563EB"))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 10 }
        }
        btnRow.addView(loginBtn)
        btnRow.addView(getKeyBtn)

        val generatedKeyTv = TextView(this).apply {
            text = ""
            textSize = 14f
            setTextColor(Color.parseColor("#FACC15"))
            gravity = Gravity.CENTER
            setPadding(16, 18, 16, 8)
        }

        authCard.addView(statusTv)
        authCard.addView(tokenInput)
        authCard.addView(btnRow)
        authCard.addView(generatedKeyTv)

        // --- UNLOCKED DASHBOARD ---
        val dashboard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        }

        // Section 1: 2GB RAM & Battery Optimization Switches
        val optCard = makeCard()
        val optHeader = TextView(this).apply {
            text = "🚀 2GB RAM & BATTERY SAVER ENGINE"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#38BDF8"))
            setPadding(0, 0, 0, 14)
        }
        optCard.addView(optHeader)

        val swRam = Switch(this).apply {
            text = "Deep Background RAM Cleaner"
            setTextColor(Color.WHITE)
            isChecked = true
        }
        val swBattery = Switch(this).apply {
            text = "Battery Drain Guard (Auto-Sync Off + Dim)"
            setTextColor(Color.WHITE)
        }
        val swDnd = Switch(this).apply {
            text = "Block Calls & Notifications in Game (DND)"
            setTextColor(Color.WHITE)
        }
        val swAppLock = Switch(this).apply {
            text = "Background App Lock Shield (Anti-Distraction)"
            setTextColor(Color.WHITE)
        }

        optCard.addView(swRam)
        optCard.addView(swBattery)
        optCard.addView(swDnd)
        optCard.addView(swAppLock)

        val applyBoostBtn = Button(this).apply {
            text = "⚡ BOOST RAM + LAUNCH FLOATING PANEL"
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#22D3EE"))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        }
        optCard.addView(applyBoostBtn)

        // Section 2: Default Apps + Add Custom Apps + App Lock Selector
        val appsCard = makeCard().apply {
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        }
        val appsHeader = TextView(this).apply {
            text = "🎮 GAME SPACE & APP LOCK LIST (FB + GAMES)"
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#4ADE80"))
            setPadding(0, 0, 0, 12)
        }

        val addAppBtn = Button(this).apply {
            text = "+ ADD APP FROM PHONE (FB / GAMES / ANY)"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#4F46E5"))
        }

        appListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 14 }
        }

        appsCard.addView(appsHeader)
        appsCard.addView(addAppBtn)
        appsCard.addView(appListContainer)

        val lockOutBtn = Button(this).apply {
            text = "LOCK SESSION & RESET KEY"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#DC2626"))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        }

        dashboard.addView(optCard)
        dashboard.addView(appsCard)
        dashboard.addView(lockOutBtn)

        root.addView(title)
        root.addView(ramInfoTv)
        root.addView(authCard)
        root.addView(dashboard)
        setContentView(scroll)

        fun isValidSession(): Boolean {
            val saved = prefs.getString(keyToken, null) ?: return false
            val exp = prefs.getLong(keyExpiry, 0L)
            return saved.isNotEmpty() && System.currentTimeMillis() < exp
        }

        fun openDashboard() {
            statusTv.text = "✅ Verified Session Active"
            statusTv.setTextColor(Color.parseColor("#4ADE80"))
            dashboard.visibility = View.VISIBLE
            renderSavedApps()
        }

        if (isValidSession()) {
            openDashboard()
        }

        // Dynamic Key Generation (Zero hardcoded token)
        getKeyBtn.setOnClickListener {
            val fresh = createRandomKey()
            prefs.edit()
                .putString(keyToken, fresh)
                .putLong(keyExpiry, System.currentTimeMillis() + TimeUnit.HOURS.toMillis(12))
                .apply()

            generatedKeyTv.text = "Generated Key:\n$fresh"
            tokenInput.setText("")
            dashboard.visibility = View.GONE

            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("GameBoostKey", fresh))
            Toast.makeText(this, "Key generated & copied! Paste above.", Toast.LENGTH_SHORT).show()
        }

        loginBtn.setOnClickListener {
            val entered = tokenInput.text.toString().trim()
            val saved = prefs.getString(keyToken, null)
            val exp = prefs.getLong(keyExpiry, 0L)

            if (entered.isEmpty()) {
                Toast.makeText(this, "Enter key first!", Toast.LENGTH_SHORT).show()
            } else if (saved != null && entered == saved && System.currentTimeMillis() < exp) {
                openDashboard()
                Toast.makeText(this, "Unlocked!", Toast.LENGTH_SHORT).show()
            } else {
                dashboard.visibility = View.GONE
                statusTv.text = "❌ Wrong or expired key! Tap 'Get Key 🔐'"
                statusTv.setTextColor(Color.parseColor("#F87171"))
            }
        }

        swBattery.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                ContentResolver.setMasterSyncAutomatically(false)
                Toast.makeText(this, "Auto-Sync disabled to stop battery drain", Toast.LENGTH_SHORT).show()
            } else {
                ContentResolver.setMasterSyncAutomatically(true)
            }
        }

        swDnd.setOnCheckedChangeListener { _, isChecked ->
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !nm.isNotificationPolicyAccessGranted) {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                nm.setInterruptionFilter(
                    if (isChecked) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL
                )
            }
        }

        addAppBtn.setOnClickListener {
            showInstalledAppsPicker()
        }

        applyBoostBtn.setOnClickListener {
            if (!isValidSession()) return@setOnClickListener

            if (swRam.isChecked) {
                val freed = cleanBackgroundRam()
                updateRamStats()
                Toast.makeText(this, "Background cleaned! Free RAM: ${freed}MB", Toast.LENGTH_SHORT).show()
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            } else {
                val svc = Intent(this, FloatingPanelService::class.java).apply {
                    putExtra("app_lock_enabled", swAppLock.isChecked)
                }
                startService(svc)
            }
        }

        lockOutBtn.setOnClickListener {
            prefs.edit().remove(keyToken).remove(keyExpiry).apply()
            tokenInput.setText("")
            generatedKeyTv.text = ""
            dashboard.visibility = View.GONE
            stopService(Intent(this, FloatingPanelService::class.java))
            statusTv.text = "🔐 Locked. Tap 'Get Key 🔐' to generate new key."
            statusTv.setTextColor(Color.LTGRAY)
        }
    }

    private fun renderSavedApps() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(keySavedApps, emptySet()) ?: emptySet()
        val locked = prefs.getStringSet(keyLockedApps, emptySet()) ?: emptySet()
        appListContainer.removeAllViews()

        for (entry in saved) {
            val parts = entry.split("|")
            val pkg = parts[0]
            val label = if (parts.size > 1) parts[1] else pkg
            val isLocked = locked.contains(pkg)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(16, 14, 16, 14)
                setBackgroundColor(Color.parseColor("#0F172A"))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 }
            }

            val nameTv = TextView(this).apply {
                text = if (isLocked) "🔒 $label" else "▶ $label"
                setTextColor(Color.WHITE)
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }

            val lockToggleBtn = Button(this).apply {
                text = if (isLocked) "UNLOCK" else "APP LOCK"
                textSize = 11f
                setTextColor(Color.WHITE)
                setBackgroundColor(if (isLocked) Color.parseColor("#D97706") else Color.parseColor("#334155"))
                setOnClickListener {
                    val mutableLocked = locked.toMutableSet()
                    if (isLocked) mutableLocked.remove(pkg) else mutableLocked.add(pkg)
                    prefs.edit().putStringSet(keyLockedApps, mutableLocked).apply()
                    renderSavedApps()
                }
            }

            val launchBtn = Button(this).apply {
                text = "BOOST & PLAY"
                textSize = 11f
                setTextColor(Color.BLACK)
                setBackgroundColor(Color.parseColor("#22D3EE"))
                layoutParams = LinearLayout.LayoutParams(-2, -2).apply { leftMargin = 8 }
                setOnClickListener {
                    if (isLocked) {
                        Toast.makeText(this@MainActivity, "🔒 $label is locked! Unlock first.", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    cleanBackgroundRam()
                    val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
                    if (launchIntent != null) {
                        startActivity(launchIntent)
                    } else {
                        Toast.makeText(this@MainActivity, "$label not installed on phone", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            row.addView(nameTv)
            row.addView(lockToggleBtn)
            row.addView(launchBtn)
            appListContainer.addView(row)
        }
    }

    private fun showInstalledAppsPicker() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(0)
            .filter { (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 || it.packageName.contains("facebook") }
            .sortedBy { pm.getApplicationLabel(it).toString() }

        val labels = apps.map { pm.getApplicationLabel(it).toString() }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select App to Add")
            .setItems(labels) { _, which ->
                val chosen = apps[which]
                val pkg = chosen.packageName
                val name = pm.getApplicationLabel(chosen).toString()
                val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                val current = (prefs.getStringSet(keySavedApps, emptySet()) ?: emptySet()).toMutableSet()
                current.add("$pkg|$name")
                prefs.edit().putStringSet(keySavedApps, current).apply()
                renderSavedApps()
                Toast.makeText(this, "Added $name", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun cleanBackgroundRam(): Long {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val apps = packageManager.getInstalledApplications(0)
        for (app in apps) {
            if (app.packageName != packageName) {
                try {
                    am.killBackgroundProcesses(app.packageName)
                } catch (_: Exception) {
                }
            }
        }
        System.gc()
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        return memInfo.availMem / (1024 * 1024)
    }

    private fun updateRamStats() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val avail = memInfo.availMem / (1024 * 1024)
        val total = memInfo.totalMem / (1024 * 1024)
        ramInfoTv.text = "Free RAM: ${avail}MB / ${total}MB • Low-RAM Anti-Lag Mode Ready"
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 28, 28, 28)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#131B2E"))
                cornerRadius = 24f
                setStroke(2, Color.parseColor("#1E293B"))
            }
        }
    }

    private fun createRandomKey(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val r = SecureRandom()
        val a = (1..4).map { chars[r.nextInt(chars.length)] }.joinToString("")
        val b = (1..4).map { chars[r.nextInt(chars.length)] }.joinToString("")
        val c = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "GB-$a-$b-$c"
    }
}
