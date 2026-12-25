package com.glasstv.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/**
 * Overrides the stock Fire TV home screen while keeping ALL Amazon Settings,
 * Quick Settings overlays, system dialogs, and Display Mirroring accessible.
 */
class GlassAccessibilityService : AccessibilityService() {

    private var lastRedirectMs = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return

        if (pkg != "com.amazon.tv.launcher") return

        // Only intercept actual stock Home screen activities — never Settings, QuickSettings, or dialogs
        val isStockHome = cls.endsWith(".HomeActivity") ||
            cls.endsWith(".HomeActivity_vNext") ||
            cls.endsWith(".HomeActivityLegacy") ||
            cls.contains("FallbackHome")

        if (!isStockHome) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastRedirectMs < 350L) return
        lastRedirectMs = now

        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(intent)
        } catch (_: Exception) {
            // Never crash the accessibility service
        }
    }

    override fun onInterrupt() {}
}
