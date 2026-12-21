package com.sorav.focus

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class FocusAccessibilityService : AccessibilityService() {
    private val fixedAllowed = setOf(
        "com.google.android.googlequicksearchbox", "com.android.chrome",
        "com.openai.chatgpt", "com.whatsapp", "org.telegram.messenger",
        "com.sorav.focus", "com.android.settings", "com.android.systemui",
        "com.miui.home", "com.android.launcher3",
        "com.google.android.permissioncontroller", "com.android.permissioncontroller",
        "com.android.packageinstaller", "com.google.android.dialer", "com.android.dialer",
        "com.android.phone", "com.android.contacts", "com.google.android.contacts",
        "com.android.emergency", "com.google.android.apps.emergencyassist"
    )
    private val youtubePackage = "com.google.android.youtube"
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    private fun isAllowed(packageName: String): Boolean {
        if (packageName in fixedAllowed) return true
        if (packageName.startsWith("com.miui.") || packageName.startsWith("com.xiaomi.")) return true
        val userAllowed = getSharedPreferences("focus_data", MODE_PRIVATE)
            .getStringSet("allowed_packages", emptySet()).orEmpty()
        if (packageName in userAllowed) return true
        return packageName in pdfHandlerPackages()
    }

    private fun pdfHandlerPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://focus-placeholder/document.pdf"), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        return packageManager.queryIntentActivities(intent, 0).mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun visibleText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int = 0) {
        if (node == null || depth > 35 || out.length > 12000) return
        node.text?.let { out.append(it).append(' ') }
        node.contentDescription?.let { out.append(it).append(' ') }
        for (i in 0 until node.childCount) visibleText(node.getChild(i), out, depth + 1)
    }

    private fun youtubeIsApproved(): Boolean {
        val prefs = getSharedPreferences("focus_data", MODE_PRIVATE)
        if (prefs.getString("active_subject", null) == null) return true
        val terms = prefs.getString("youtube_approved_terms", "").orEmpty()
            .split(',', '\n', ';').map { it.trim().lowercase() }.filter { it.length >= 3 }
        if (terms.isEmpty()) return false
        val text = StringBuilder()
        visibleText(rootInActiveWindow, text)
        val screen = text.toString().lowercase()
        // Fail closed: only explicitly approved channel/title phrases pass.
        return screen.isNotBlank() && terms.any { screen.contains(it) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == youtubePackage && (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED)) {
            pending?.let(handler::removeCallbacks)
            val check = Runnable {
                val activePkg = rootInActiveWindow?.packageName?.toString()
                if (activePkg == youtubePackage && !youtubeIsApproved()) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
                pending = null
            }
            pending = check
            handler.postDelayed(check, 1200L)
            return
        }
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event.eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        if (isAllowed(pkg)) {
            pending?.let(handler::removeCallbacks)
            pending = null
            return
        }
        pending?.let(handler::removeCallbacks)
        val check = Runnable {
            val active = rootInActiveWindow?.packageName?.toString() ?: pkg
            if (!isAllowed(active) && !isAllowed(pkg)) performGlobalAction(GLOBAL_ACTION_HOME)
            pending = null
        }
        pending = check
        handler.postDelayed(check, 500L)
    }

    override fun onInterrupt() {
        pending?.let(handler::removeCallbacks)
        pending = null
    }

    override fun onDestroy() {
        pending?.let(handler::removeCallbacks)
        pending = null
        super.onDestroy()
    }
}
