package com.example.ytscrolldpad

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView

class FloatingOverlayService : Service() {
    private lateinit var wm: WindowManager
    private var overlay: View? = null
    private lateinit var prefs: Prefs

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        ensureOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) return START_NOT_STICKY
        ensureOverlay()
        return START_STICKY
    }

    private fun ensureOverlay() {
        if (overlay != null || !Settings.canDrawOverlays(this)) return

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_controls, null)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.overlayX()
            y = prefs.overlayY()
        }

        val spinner = view.findViewById<Spinner>(R.id.spinnerInterval)
        val intervals = (5..11).map { "$it s" }
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, intervals)
        spinner.setSelection((prefs.intervalSeconds() - 5L).toInt().coerceIn(0, intervals.lastIndex))

        view.findViewById<Button>(R.id.btnDown).setOnClickListener {
            ScrollAccessibilityService.instance?.sendManualDown()
        }

        view.findViewById<Button>(R.id.btnStart).setOnClickListener {
            val service = ScrollAccessibilityService.instance ?: return@setOnClickListener
            val value = spinner.selectedItemPosition + 5L
            prefs.setIntervalSeconds(value)
            service.startAutomation(value)
            OverlayState.start()
        }

        view.findViewById<Button>(R.id.btnStop).setOnClickListener {
            OverlayState.stop("Stopped by overlay")
        }

        val status = view.findViewById<TextView>(R.id.tvStatus)
        OverlayState.bind { running, reason ->
            status.text = if (running) "RUNNING" else "IDLE${reason?.let { " ($it)" } ?: ""}"
        }

        view.setOnTouchListener(object : View.OnTouchListener {
            var startX = 0
            var startY = 0
            var touchX = 0f
            var touchY = 0f
            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        wm.updateViewLayout(view, params)
                    }
                    MotionEvent.ACTION_UP -> prefs.setOverlayPosition(params.x, params.y)
                }
                return false
            }
        })

        wm.addView(view, params)
        overlay = view
    }

    override fun onDestroy() {
        OverlayState.unbind()
        overlay?.let { wm.removeView(it) }
        overlay = null
        super.onDestroy()
    }
}
