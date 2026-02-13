package com.example.ytscrolldpad

import android.os.SystemClock
import android.view.KeyEvent

class EscapeMonitor(private val onEscape: () -> Unit) {
    private var lastBackUp = 0L
    private var backDownAt = 0L
    private var volUpDown = false
    private var volDownDown = false

    fun onKey(event: KeyEvent): Boolean {
        when (event.keyCode) {
            KeyEvent.KEYCODE_BACK -> handleBack(event)
            KeyEvent.KEYCODE_VOLUME_UP -> handleVolume(event, true)
            KeyEvent.KEYCODE_VOLUME_DOWN -> handleVolume(event, false)
        }
        return false
    }

    private fun handleBack(event: KeyEvent) {
        if (event.action == KeyEvent.ACTION_DOWN) {
            backDownAt = SystemClock.elapsedRealtime()
        } else if (event.action == KeyEvent.ACTION_UP) {
            val now = SystemClock.elapsedRealtime()
            if (now - backDownAt >= 1500) {
                onEscape.invoke()
                return
            }
            if (now - lastBackUp <= 2000) {
                onEscape.invoke()
            }
            lastBackUp = now
        }
    }

    private fun handleVolume(event: KeyEvent, up: Boolean) {
        val pressed = event.action == KeyEvent.ACTION_DOWN
        if (up) volUpDown = pressed else volDownDown = pressed
        if (volUpDown && volDownDown) {
            onEscape.invoke()
        }
    }
}
