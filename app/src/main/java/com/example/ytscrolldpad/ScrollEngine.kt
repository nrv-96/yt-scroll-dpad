package com.example.ytscrolldpad

import android.os.Handler
import android.os.Looper

class ScrollEngine(
    private val injector: () -> Boolean,
    private val onSafetyStop: (String) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var intervalMs = 7000L
    private var failCount = 0

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val ok = injector.invoke()
            if (!ok) {
                failCount++
                if (failCount >= 3) {
                    stop()
                    onSafetyStop("Key injection failed repeatedly")
                    return
                }
            } else {
                failCount = 0
            }
            handler.postDelayed(this, intervalMs)
        }
    }

    fun start(intervalSeconds: Long) {
        if (running) return
        intervalMs = intervalSeconds * 1000
        running = true
        failCount = 0
        handler.removeCallbacksAndMessages(null)
        handler.post(tick)
    }

    fun stop() {
        running = false
        handler.removeCallbacksAndMessages(null)
    }

    fun isRunning(): Boolean = running
}
