package com.example.ytscrolldpad

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ScrollAccessibilityService : AccessibilityService() {
    private lateinit var engine: ScrollEngine
    private lateinit var escapeMonitor: EscapeMonitor
    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_WINDOWS_CHANGED
        }

        engine = ScrollEngine(
            injector = { sendDownWithRecovery() },
            onInjectionFailure = { OverlayState.noteWarning("DOWN skipped ($it)") }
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
        engine.destroy()
        OverlayState.stop("Accessibility disconnected")
        super.onDestroy()
    }

    fun startAutomation(intervalSeconds: Long) {
        OverlayRuntime.running = true
        OverlayRuntime.setPassive(true)
        engine.start(intervalSeconds)
    }

    fun stopAutomation() {
        engine.stop()
        OverlayRuntime.running = false
        OverlayRuntime.setPassive(false)
    }

    fun sendManualDown(): Boolean = sendDownWithRecovery()

    private fun sendDownWithRecovery(): Boolean {
        if (!ensureYoutubeForegroundAndOverlayReleased()) return false
        if (dispatchDpadDownLikeRemote()) return true

        performGlobalAction(GLOBAL_ACTION_BACK)
        handler.postDelayed({ refocusYoutubeContent() }, 120)
        waitMainThread(220)

        if (!ensureYoutubeForegroundAndOverlayReleased()) return false
        return dispatchDpadDownLikeRemote()
    }

    private fun ensureYoutubeForegroundAndOverlayReleased(): Boolean {
        val root = rootInActiveWindow ?: return false
        if (root.packageName?.toString() != YT_PACKAGE) return false

        if (OverlayRuntime.overlayHasFocus) {
            OverlayRuntime.setPassive(true)
            waitMainThread(160)
        }
        return true
    }

    private fun dispatchDpadDownLikeRemote(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (performGlobalAction(GLOBAL_ACTION_DPAD_DOWN)) return true
        }

        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
            ?: root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstFocusable(root)

        if (focused != null) {
            focused.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
            if (focused.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) return true
            if (focused.performAction(AccessibilityNodeInfo.ACTION_NEXT_AT_MOVEMENT_GRANULARITY)) return true
        }
        return false
    }

    private fun refocusYoutubeContent() {
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != YT_PACKAGE) return

        val target = root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
            ?: root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: findFirstFocusable(root)

        target?.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
    }

    private fun findFirstFocusable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isVisibleToUser && (node.isFocusable || node.isScrollable)) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let(queue::add)
            }
        }
        return null
    }

    private fun waitMainThread(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    companion object {
        const val YT_PACKAGE = "com.google.android.youtube.tv"
        var instance: ScrollAccessibilityService? = null
    }
}
