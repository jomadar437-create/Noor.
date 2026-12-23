package com.example.services

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class NoorAccessibilityService : AccessibilityService() {

    private var lastBackPressMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        NoorProtectionRuntime.setAccessibilityConnected(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg.startsWith("com.android.systemui") || pkg.contains("dialer") || pkg.contains("telecom")) {
            return
        }

        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 900L) return

        // 1. Blocked app or active Lockdown restriction
        if (NoorProtectionRuntime.blockedPackages.contains(pkg) ||
            (NoorProtectionRuntime.lockdownActive && isDistractingPackage(pkg))
        ) {
            lastBackPressMs = now
            performGlobalAction(GLOBAL_ACTION_HOME)
            return
        }

        // 2. Reels / Shorts / Status short-form feed detection (reads only view IDs / labels, never private messages)
        val reels = NoorProtectionRuntime.reelsFlags
        val className = event.className?.toString()?.lowercase().orEmpty()
        val shouldNavigateBack = when {
            pkg == "com.zhiliaoapp.musically" && reels["tiktok"] == true -> true
            pkg == "com.instagram.android" && reels["instagram_reels"] == true &&
                (className.contains("reel") || hasViewIdPrefix("com.instagram.android:id/clips")) -> true
            pkg == "com.facebook.katana" && reels["facebook_reels"] == true &&
                (className.contains("reel") || className.contains("fbshort")) -> true
            pkg == "com.google.android.youtube" && reels["youtube_shorts"] == true &&
                (className.contains("reel") || hasViewIdPrefix("com.google.android.youtube:id/reel")) -> true
            pkg == "com.whatsapp" && reels["whatsapp_status"] == true &&
                (className.contains("statusplayback")) -> true
            pkg == "org.telegram.messenger" && reels["telegram_search"] == true &&
                (className.contains("search")) -> true
            else -> false
        }

        if (shouldNavigateBack) {
            lastBackPressMs = now
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    private fun hasViewIdPrefix(prefix: String): Boolean {
        val root = rootInActiveWindow ?: return false
        return try {
            root.findAccessibilityNodeInfosByViewId(prefix).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    private fun isDistractingPackage(pkg: String): Boolean = pkg in setOf(
        "com.facebook.katana",
        "com.facebook.orca",
        "com.instagram.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically",
        "com.android.chrome",
        "com.sec.android.app.sbrowser",
        "com.whatsapp",
        "org.telegram.messenger"
    )

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        NoorProtectionRuntime.setAccessibilityConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        NoorProtectionRuntime.setAccessibilityConnected(false)
        super.onDestroy()
    }
}
