package com.sorav.focus

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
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

    private fun pdfHandlerPackages(): Set<String> {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://focus-placeholder/document.pdf"), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        @Suppress("DEPRECATION")
        return packageManager.queryIntentActivities(intent, 0).mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName !in fixedAllowed && packageName !in pdfHandlerPackages()) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() = Unit
}
