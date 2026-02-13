package com.example.ytscrolldpad

object OverlayState {
    var running: Boolean = false
        private set

    private var listener: ((Boolean, String?) -> Unit)? = null

    fun bind(listener: (Boolean, String?) -> Unit) {
        this.listener = listener
        listener.invoke(running, null)
    }

    fun unbind() {
        listener = null
    }

    fun start() {
        running = true
        listener?.invoke(true, null)
    }

    fun stop(reason: String? = null) {
        running = false
        ScrollAccessibilityService.instance?.stopAutomation()
        listener?.invoke(false, reason)
    }

    fun noteWarning(message: String) {
        if (running) listener?.invoke(true, message)
    }
}
