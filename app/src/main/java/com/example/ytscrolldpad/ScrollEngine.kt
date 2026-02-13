package com.example.ytscrolldpad

import android.os.Handler
import android.os.HandlerThread

class ScrollEngine(
    private val injector: () -> Boolean,
    private val onInjectionFailure: (Int) -> Unit
) {
    private val worker = HandlerThread("scroll-engine").apply { start() }
    private val handler = Handler(worker.looper)
    private var running = false
    private var intervalMs = 7000L
    private var failCount = 0

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val ok = injector.invoke()
            if (!ok) {
                failCount++
                onInjectionFailure(failCount)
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
        failCount = 0
        handler.removeCallbacksAndMessages(null)
    }

    fun isRunning(): Boolean = running

    fun destroy() {
        stop()
        worker.quitSafely()
    }
}
