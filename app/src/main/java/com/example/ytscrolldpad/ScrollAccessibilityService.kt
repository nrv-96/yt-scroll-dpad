package com.example.ytscrolldpad

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class ScrollAccessibilityService : AccessibilityService() {
    private lateinit var engine: ScrollEngine
    private lateinit var escapeMonitor: EscapeMonitor

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOWS_CHANGED
        }

        engine = ScrollEngine(
            injector = { injectDownKey() },
            onSafetyStop = { OverlayState.stop("Safety: $it") }
        )

        escapeMonitor = EscapeMonitor {
            OverlayState.stop("Escape key combo")
        }

        startService(Intent(this, FloatingOverlayService::class.java))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (OverlayState.running && pkg != YT_PACKAGE) {
            OverlayState.stop("YouTube not foreground")
        }
    }

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        escapeMonitor.onKey(event)
        return false
    }

    override fun onDestroy() {
        instance = null
        engine.stop()
        OverlayState.stop("Accessibility disconnected")
        super.onDestroy()
    }

    fun startAutomation(intervalSeconds: Long) {
        engine.start(intervalSeconds)
    }

    fun stopAutomation() {
        engine.stop()
    }

    fun isAutomationRunning(): Boolean = engine.isRunning()

    fun sendManualDown(): Boolean = injectDownKey()

    private fun injectDownKey(): Boolean {
        return try {
            val instrumentation = android.app.Instrumentation()
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
            true
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        const val YT_PACKAGE = "com.google.android.youtube.tv"
        var instance: ScrollAccessibilityService? = null
    }
}
