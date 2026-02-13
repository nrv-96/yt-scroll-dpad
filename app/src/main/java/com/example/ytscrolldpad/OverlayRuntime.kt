package com.example.ytscrolldpad

object OverlayRuntime {
    @Volatile
    var overlayHasFocus: Boolean = false

    @Volatile
    var running: Boolean = false

    var onSetPassiveMode: ((Boolean) -> Unit)? = null

    fun setPassive(passive: Boolean) {
        onSetPassiveMode?.invoke(passive)
    }
}
