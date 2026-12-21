package com.sorav.focus

import android.app.Activity
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        root.addView(TextView(this).apply {
            text = "FOCUS\nYour study-only tablet"
            textSize = 28f
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Allowed: YouTube, Google, Chrome, ChatGPT, WhatsApp, Telegram and your selected PDF reader.\n\nOther apps are sent back to the home screen while FOCUS blocking is enabled. YouTube itself cannot be limited to NIOS videos by Android app-level controls."
            textSize = 16f
            setPadding(0, 32, 0, 32)
        })
        root.addView(actionButton("1. Enable app blocking (Accessibility)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        root.addView(actionButton("2. Enable usage access for reports") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        root.addView(actionButton("3. Check permissions") {
            val usage = hasUsageAccess(this)
            android.widget.Toast.makeText(this, "Usage access: ${if (usage) "ON" else "OFF"}. Accessibility must be enabled in Settings.", android.widget.Toast.LENGTH_LONG).show()
        })
        root.addView(TextView(this).apply {
            text = "Safety: FOCUS does not lock Android Settings, emergency functions, or prevent you from disabling its permissions. Keep access to Settings available. Select a PDF reader and add its package to the allowlist in the next setup release."
            textSize = 13f
            setPadding(0, 28, 0, 0)
        })
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        setOnClickListener { action() }
    }

    private fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return ops.checkOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
    }
}
