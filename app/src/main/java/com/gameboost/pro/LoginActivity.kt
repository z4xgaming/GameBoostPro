package com.gameboost.pro

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.security.MessageDigest

class LoginActivity : AppCompatActivity() {
    private val SECRET = "GAMBOOST2024SECRET"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val prefs = getSharedPreferences("gb", MODE_PRIVATE)
        if (prefs.getBoolean("activated", false)) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish(); return
        }

        val etName = findViewById<EditText>(R.id.etName)
        val etDate = findViewById<EditText>(R.id.etDate)
        val etKey  = findViewById<EditText>(R.id.etKey)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val date = etDate.text.toString().trim()
            val key  = etKey.text.toString().trim().uppercase()

            if (name.isEmpty() || date.isEmpty() || key.isEmpty()) {
                Toast.makeText(this, "Sab fields bharein!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (key == generateKey(name, date)) {
                prefs.edit().putBoolean("activated", true)
                    .putString("name", name).apply()
                Toast.makeText(this, "Login Successful!", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Invalid Key", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun generateKey(name: String, date: String): String {
        val data = "${name.trim().lowercase()}|$date|$SECRET"
        val hash = MessageDigest.getInstance("SHA-256").digest(data.toByteArray())
        val hex = hash.joinToString("") { "%02x".format(it) }
        return hex.substring(0, 16).uppercase().chunked(4).joinToString("-")
    }
}
