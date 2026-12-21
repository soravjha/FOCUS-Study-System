package com.sorav.focus

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class FocusAccessibilityService : AccessibilityService() {
    private val fixedAllowed = setOf(
        // User-approved study and communication apps.
        "com.google.android.youtube",
        "com.google.android.googlequicksearchbox",
        "com.android.chrome",
        "com.openai.chatgpt",
        "com.whatsapp",
        "org.telegram.messenger",
        "com.sorav.focus",
        // Android navigation, permissions, installation and emergency access.
        "com.android.settings",
        "com.android.systemui",
        "com.miui.home",
        "com.android.launcher3",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.phone",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.android.emergency",
        "com.google.android.apps.emergencyassist"
    )

    private val handler = Handler(Looper.getMainLooper())
    private var pendingBlock: Runnable? = null

    private fun isAllowed(packageName: String): Boolean {
        if (packageName in fixedAllowed) return true

        // HyperOS uses additional MIUI-owned system surfaces for security,
        // permission dialogs and navigation. Fail open for these system apps
        // rather than trapping the user outside Settings.
        if (packageName.startsWith("com.miui.") ||
            packageName.startsWith("com.xiaomi.") ||
            packageName.startsWith("com.android.") &&
                packageName in setOf(
                    "com.android.permissioncontroller",
                    "com.android.packageinstaller",
                    "com.android.providers.settings"
                )
        ) return true

        return packageName in pdfHandlerPackages()
    }

    private fun pdfHandlerPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://focus-placeholder/document.pdf"), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { it.activityInfo?.packageName }
            .toSet()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val eventPackage = event.packageName?.toString() ?: return

        // Never interrupt an explicitly allowed app based on a transient
        // window event from another package.
        if (isAllowed(eventPackage)) {
            pendingBlock?.let(handler::removeCallbacks)
            pendingBlock = null
            return
        }

        // Window-state events can briefly report an overlay/transition package.
        // Wait for the foreground window to settle, then check the actual root
        // window before sending the user Home.
        pendingBlock?.let(handler::removeCallbacks)
        val block = Runnable {
            val activePackage = rootInActiveWindow?.packageName?.toString()
            val foregroundPackage = activePackage ?: eventPackage
            if (!isAllowed(foregroundPackage) && !isAllowed(eventPackage)) {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
            pendingBlock = null
        }
        pendingBlock = block
        handler.postDelayed(block, 500L)
    }

    override fun onInterrupt() {
        pendingBlock?.let(handler::removeCallbacks)
        pendingBlock = null
    }

    override fun onDestroy() {
        pendingBlock?.let(handler::removeCallbacks)
        pendingBlock = null
        super.onDestroy()
    }
}
