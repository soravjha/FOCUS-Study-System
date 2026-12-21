package com.sorav.focus

import android.app.Activity
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var timerText: TextView
    private lateinit var reportText: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("focus_data", Context.MODE_PRIVATE) }
    private val subjects = listOf("Physics", "Chemistry", "Mathematics", "English", "Data Entry")
    private val ticker = object : Runnable {
        override fun run() {
            updateTimer()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 32)
        }
        content.addView(TextView(this).apply {
            text = "FOCUS"
            textSize = 32f
            gravity = Gravity.CENTER
        })
        content.addView(TextView(this).apply {
            text = "NIOS study dashboard"
            textSize = 17f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 20)
        })
        status = TextView(this).apply { textSize = 15f; setPadding(0, 8, 0, 16) }
        content.addView(status)
        content.addView(actionButton("Enable app blocking (Accessibility)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        content.addView(actionButton("Enable usage access") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        content.addView(section("Study session tracker"))
        timerText = TextView(this).apply { textSize = 18f; setPadding(0, 8, 0, 12) }
        content.addView(timerText)
        subjects.forEach { subject ->
            content.addView(actionButton("Start $subject") { startSubject(subject) })
        }
        content.addView(actionButton("Stop current session") { stopSubject() })
        content.addView(section("Today's subject totals"))
        reportText = TextView(this).apply { textSize = 15f; setPadding(0, 8, 0, 16) }
        content.addView(reportText)
        content.addView(actionButton("Refresh device usage report (last 24 hours)") { showUsageReport(content) })
        content.addView(section("Important limits"))
        content.addView(TextView(this).apply {
            text = "YouTube is allowed as a whole app, including Shorts and entertainment. The blocker is an Accessibility-based deterrent, not tamper-proof kiosk mode; it can be disabled in Android Settings and HyperOS may stop background services. Keep Settings, phone and emergency functions available. Study time is counted only while you manually run a subject session."
            textSize = 13f
            setPadding(0, 8, 0, 12)
        })
        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
        refreshStatus()
        refreshSubjectReport()
        updateTimer()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun section(label: String) = TextView(this).apply {
        text = label
        textSize = 21f
        setPadding(0, 22, 0, 4)
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun dateKey(): String = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())

    private fun startSubject(subject: String) {
        val current = prefs.getString("active_subject", null)
        if (current != null) {
            android.widget.Toast.makeText(this, "Stop the current $current session first.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        prefs.edit().putString("active_subject", subject).putLong("active_since", System.currentTimeMillis()).apply()
        updateTimer()
    }

    private fun stopSubject() {
        val subject = prefs.getString("active_subject", null)
        val started = prefs.getLong("active_since", 0L)
        if (subject == null || started == 0L) {
            android.widget.Toast.makeText(this, "No active study session.", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val elapsed = ((System.currentTimeMillis() - started).coerceAtLeast(0L)) / 1000L
        val key = "study_${dateKey()}_$subject"
        prefs.edit().putLong(key, prefs.getLong(key, 0L) + elapsed)
            .remove("active_subject").remove("active_since").apply()
        updateTimer()
        refreshSubjectReport()
    }

    private fun updateTimer() {
        val subject = prefs.getString("active_subject", null)
        val started = prefs.getLong("active_since", 0L)
        timerText.text = if (subject == null || started == 0L) "No active session" else {
            val seconds = ((System.currentTimeMillis() - started).coerceAtLeast(0L)) / 1000L
            "Currently studying: $subject\nElapsed: ${formatDuration(seconds)}"
        }
    }

    private fun refreshSubjectReport() {
        reportText.text = subjects.joinToString("\n") { subject ->
            "$subject: ${formatDuration(prefs.getLong("study_${dateKey()}_$subject", 0L))}"
        }
    }

    private fun formatDuration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    private fun refreshStatus() {
        val enabled = try {
            val enabledServices = Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            val thisService = ComponentName(this, FocusAccessibilityService::class.java).flattenToString()
            enabledServices.split(':').any { it.equals(thisService, ignoreCase = true) }
        } catch (_: Exception) { false }
        status.text = "FOCUS app blocker: ${if (enabled) "ON" else "OFF"}\\nUsage access: ${if (hasUsageAccess()) "ON" else "OFF"}"
    }
    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        return ops.checkOpNoThrow("android:get_usage_stats", android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun showUsageReport(parent: ViewGroup) {
        if (!hasUsageAccess()) {
            android.widget.Toast.makeText(this, "Enable Usage Access first.", android.widget.Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }
        val now = System.currentTimeMillis()
        val stats = (getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager)
            .queryAndAggregateUsageStats(now - 24 * 60 * 60 * 1000L, now)
        val lines = stats.entries.sortedByDescending { it.value.totalTimeInForeground }.take(15).mapNotNull { (pkg, usage) ->
            try {
                val app = packageManager.getApplicationInfo(pkg, 0)
                val label = packageManager.getApplicationLabel(app).toString()
                "$label: ${formatDuration(usage.totalTimeInForeground / 1000L)}"
            } catch (_: Exception) { null }
        }
        val text = TextView(this).apply {
            text = if (lines.isEmpty()) "No app usage data available yet." else lines.joinToString("\n")
            textSize = 14f
            setPadding(0, 8, 0, 16)
        }
        parent.addView(text)
        android.widget.Toast.makeText(this, "Usage report refreshed.", android.widget.Toast.LENGTH_SHORT).show()
    }
}
