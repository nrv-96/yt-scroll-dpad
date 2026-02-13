package com.example.ytscrolldpad

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("yt_scroll_prefs", Context.MODE_PRIVATE)

    fun intervalSeconds(): Long = sp.getLong(KEY_INTERVAL, 7L)
    fun setIntervalSeconds(value: Long) = sp.edit().putLong(KEY_INTERVAL, value).apply()

    fun overlayX(): Int = sp.getInt(KEY_X, 80)
    fun overlayY(): Int = sp.getInt(KEY_Y, 80)
    fun setOverlayPosition(x: Int, y: Int) = sp.edit().putInt(KEY_X, x).putInt(KEY_Y, y).apply()

    companion object {
        private const val KEY_INTERVAL = "interval"
        private const val KEY_X = "overlay_x"
        private const val KEY_Y = "overlay_y"
    }
}
