package com.sorav.focus

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object FocusUpdater {
    private const val CHANNEL = "focus_updates"
    private const val JOB_ID = 48120
    private const val RELEASE_API = "https://api.github.com/repos/soravjha/FOCUS-Study-System/releases/latest"

    fun initialize(context: Context) {
        createChannel(context)
        schedule(context)
        check(context)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "FOCUS updates", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Notifies when a new FOCUS version is available"
            })
        }
    }

    private fun schedule(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
        val job = JobInfo.Builder(JOB_ID, ComponentName(context, FocusUpdateJobService::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(24L * 60L * 60L * 1000L)
            .setPersisted(true)
            .build()
        scheduler.schedule(job)
    }

    fun check(context: Context) {
        Executors.newSingleThreadExecutor().execute {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FOCUS-Android-Updater")
                }
                if (connection.responseCode != 200) return@execute
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name")
                val latestCode = tag.removePrefix("v").split(".").lastOrNull()?.toIntOrNull() ?: return@execute
                val currentCode = context.packageManager.getPackageInfo(context.packageName, 0).versionCode
                if (latestCode <= currentCode) return@execute
                val assets = json.optJSONArray("assets") ?: return@execute
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name") == "app-debug.apk") {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
                val download = apkUrl ?: json.optString("html_url")
                showNotification(context, tag, download)
            } catch (_: Exception) {
                // Update checks fail silently when offline or GitHub is unavailable.
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun showNotification(context: Context, version: String, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        val pending = PendingIntent.getActivity(context, 48121, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("FOCUS update available")
            .setContentText("Version $version is ready. Tap to download.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(48121, notification)
    }
}

class FocusUpdateJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        FocusUpdater.check(this)
        jobFinished(params, false)
        return false
    }
    override fun onStopJob(params: JobParameters?): Boolean = false
}
