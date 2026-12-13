package com.gameboost.pro

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AppLockMonitor(
    private val context: Context,
    private val windowManager: WindowManager
) {
    private val prefsName = "gameboost_pro_v3"
    private val keyLockedApps = "locked_apps"
    private val handler = Handler(Looper.getMainLooper())
    private var lockView: View? = null
    private var isRunning = false
    private var currentlyBlockedPkg: String? = null

    private val checkLoop = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val lockedSet = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                .getStringSet(keyLockedApps, emptySet()) ?: emptySet()

            if (lockedSet.isNotEmpty()) {
                val topPkg = detectRunningLockedApp(lockedSet)
                if (topPkg != null && topPkg != context.packageName) {
                    if (currentlyBlockedPkg != topPkg) {
                        currentlyBlockedPkg = topPkg
                        showLockShield(topPkg)
                    }
                } else {
                    currentlyBlockedPkg = null
                    hideLockShield()
                }
            } else {
                currentlyBlockedPkg = null
                hideLockShield()
            }

            handler.postDelayed(this, 1200)
        }
    }

    fun start() {
        if (isRunning) return
        isRunning = true
        handler.post(checkLoop)
    }

    fun stop() {
        isRunning = false
        handler.removeCallbacks(checkLoop)
        hideLockShield()
    }

    private fun detectRunningLockedApp(lockedSet: Set<String>): String? {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        @Suppress("DEPRECATION")
        val tasks = am.getRunningTasks(3)
        if (!tasks.isNullOrEmpty()) {
            for (task in tasks) {
                val pkg = task.topActivity?.packageName ?: task.baseActivity?.packageName
                if (pkg != null && lockedSet.contains(pkg)) {
                    return pkg
                }
            }
        }
        val runningProcs = am.runningAppProcesses ?: emptyList()
        for (proc in runningProcs) {
            if (proc.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) {
                for (pkg in proc.pkgList) {
                    if (lockedSet.contains(pkg)) return pkg
                }
            }
        }
        return null
    }

    private fun showLockShield(pkgName: String) {
        if (lockView != null) return

        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F2070B14"))
                cornerRadius = 28f
                setStroke(4, Color.parseColor("#EF4444"))
            }
        }

        val title = TextView(context).apply {
            text = "🔒 APP LOCK ACTIVE"
            textSize = 20f
            setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER
        }

        val sub = TextView(context).apply {
            text = "Blocked App: $pkgName\nUnlock inside Game Boost Pro to access"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 28)
        }

        val homeBtn = Button(context).apply {
            text = "RETURN TO HOME"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#2563EB"))
            setOnClickListener {
                hideLockShield()
                val home = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(home)
            }
        }

        val openAppBtn = Button(context).apply {
            text = "OPEN GAME BOOST PRO"
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#22D3EE"))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            layoutParams = lp
            setOnClickListener {
                hideLockShield()
                val launch = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                context.startActivity(launch)
            }
        }

        box.addView(title)
        box.addView(sub)
        box.addView(homeBtn)
        box.addView(openAppBtn)

        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            flag,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            x = 0
            y = 0
        }

        try {
            windowManager.addView(box, params)
            lockView = box
        } catch (_: Exception) {
        }
    }

    private fun hideLockShield() {
        lockView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
            lockView = null
        }
    }
}
