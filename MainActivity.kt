package com.gameboost.pro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private val prefsName = "gameboost_secure_prefs"
    private val keyActiveToken = "active_generated_token"
    private val keyExpiryTime = "token_expiry_ms"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#0B0F19"))
            setPadding(48, 80, 48, 48)
        }

        val titleTv = TextView(this).apply {
            text = "⚡ GAME BOOST PRO"
            textSize = 26f
            setTextColor(Color.CYAN)
            gravity = Gravity.CENTER
        }

        val statusTv = TextView(this).apply {
            text = "Enter generated key to unlock"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 28)
        }

        val tokenInput = EditText(this).apply {
            hint = "Paste generated key here..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            setPadding(32, 28, 32, 28)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#161E31"))
                cornerRadius = 20f
                setStroke(2, Color.parseColor("#2A3A5E"))
            }
        }

        val loginBtn = Button(this).apply {
            text = "LOGIN WITH KEY"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#00A86B"))
            setPadding(0, 28, 0, 28)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
            layoutParams = lp
        }

        val getKeyBtn = Button(this).apply {
            text = "Get Key 🔐"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2563EB"))
            setPadding(0, 26, 0, 26)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }
            layoutParams = lp
        }

        val generatedBoxTv = TextView(this).apply {
            text = ""
            textSize = 15f
            setTextColor(Color.parseColor("#FACC15"))
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#131A2A"))
                cornerRadius = 16f
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 24 }
            layoutParams = lp
        }

        val panelSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = android.view.View.GONE
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 32 }
            layoutParams = lp
        }

        val overlayBtn = Button(this).apply {
            text = "LAUNCH FLOATING BOOST PANEL"
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.CYAN)
            setPadding(0, 28, 0, 28)
        }

        val logoutBtn = Button(this).apply {
            text = "CLEAR KEY / LOCK"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#DC2626"))
            setPadding(0, 22, 0, 22)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
            layoutParams = lp
        }

        panelSection.addView(overlayBtn)
        panelSection.addView(logoutBtn)

        root.addView(titleTv)
        root.addView(statusTv)
        root.addView(tokenInput)
        root.addView(loginBtn)
        root.addView(getKeyBtn)
        root.addView(generatedBoxTv)
        root.addView(panelSection)
        setContentView(root)

        fun isCurrentTokenValid(): Boolean {
            val savedToken = prefs.getString(keyActiveToken, null) ?: return false
            val expiry = prefs.getLong(keyExpiryTime, 0L)
            return savedToken.isNotBlank() && System.currentTimeMillis() < expiry
        }

        fun unlockFeatures() {
            statusTv.text = "✅ Key Verified — Game Booster Unlocked"
            statusTv.setTextColor(Color.parseColor("#4ADE80"))
            panelSection.visibility = android.view.View.VISIBLE
        }

        if (isCurrentTokenValid()) {
            unlockFeatures()
        }

        // Get Key 🔐: Generates a fresh random key dynamically (no hardcoded/default key)
        getKeyBtn.setOnClickListener {
            val freshKey = generateDynamicKey()
            val expiryMs = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(12)
            prefs.edit()
                .putString(keyActiveToken, freshKey)
                .putLong(keyExpiryTime, expiryMs)
                .apply()

            generatedBoxTv.text = "Generated Key (Valid 12h):\n$freshKey"
            tokenInput.setText("")
            panelSection.visibility = android.view.View.GONE

            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("GameBoost Key", freshKey))
            Toast.makeText(this, "New key generated & copied! Paste above to login.", Toast.LENGTH_SHORT).show()
        }

        // Login only succeeds if entered key matches the freshly generated active key
        loginBtn.setOnClickListener {
            val enteredKey = tokenInput.text.toString().trim()
            val activeKey = prefs.getString(keyActiveToken, null)
            val expiry = prefs.getLong(keyExpiryTime, 0L)

            when {
                enteredKey.isEmpty() -> {
                    Toast.makeText(this, "Pehle generated key enter karo!", Toast.LENGTH_SHORT).show()
                }
                activeKey.isNullOrEmpty() || System.currentTimeMillis() >= expiry -> {
                    prefs.edit().remove(keyActiveToken).remove(keyExpiryTime).apply()
                    statusTv.text = "❌ Koi active key nahi hai. 'Get Key 🔐' dabao."
                    statusTv.setTextColor(Color.parseColor("#F87171"))
                    panelSection.visibility = android.view.View.GONE
                }
                enteredKey == activeKey -> {
                    unlockFeatures()
                    Toast.makeText(this, "Login successful!", Toast.LENGTH_SHORT).show()
                }
                else -> {
                    panelSection.visibility = android.view.View.GONE
                    statusTv.text = "❌ Invalid key! Wahi generated key daalo jo Get Key se bani hai."
                    statusTv.setTextColor(Color.parseColor("#F87171"))
                }
            }
        }

        overlayBtn.setOnClickListener {
            if (!isCurrentTokenValid()) {
                panelSection.visibility = android.view.View.GONE
                Toast.makeText(this, "Valid key required!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } else {
                startService(Intent(this, FloatingPanelService::class.java))
                Toast.makeText(this, "Floating Panel Started", Toast.LENGTH_SHORT).show()
            }
        }

        logoutBtn.setOnClickListener {
            prefs.edit().remove(keyActiveToken).remove(keyExpiryTime).apply()
            tokenInput.setText("")
            generatedBoxTv.text = ""
            panelSection.visibility = android.view.View.GONE
            stopService(Intent(this, FloatingPanelService::class.java))
            statusTv.text = "Locked. Tap 'Get Key 🔐' to generate a new key."
            statusTv.setTextColor(Color.LTGRAY)
        }
    }

    private fun generateDynamicKey(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val part1 = (1..4).map { chars[random.nextInt(chars.length)] }.joinToString("")
        val part2 = (1..4).map { chars[random.nextInt(chars.length)] }.joinToString("")
        val suffix = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "GB-$part1-$part2-$suffix"
    }
}
