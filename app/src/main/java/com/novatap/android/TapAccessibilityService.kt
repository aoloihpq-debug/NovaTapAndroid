package com.novatap.android

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TapAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var tapRegion: RegionView? = null
    private var triggerView: TextView? = null
    private var running = false
    private var tapInFlight = false
    private var lastPoint: Pair<Float, Float>? = null
    private var intervalMs = 100
    private var randomInterval = false

    companion object {
        @Volatile var instance: TapAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showOverlay()
    }

    fun showOverlay() {
        if (tapRegion != null) return
        val region = RegionView().apply {
            text = "TAP AREA\nDrag"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xAA1769AA.toInt())
        }
        val trigger = TextView(this).apply {
            text = "HOLD\nTO RUN"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xDD16834A.toInt())
            setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> { startTapping(); true }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { stopTapping(); true }
                    else -> true
                }
            }
        }
        val regionParams = overlayParams(220, 220, Gravity.TOP or Gravity.START).apply { x = 80; y = 240 }
        val triggerParams = overlayParams(112, 112, Gravity.TOP or Gravity.START).apply { x = 340; y = 240 }
        region.setOnTouchListener(DragTouchListener(region, regionParams))
        windowManager.addView(region, regionParams)
        windowManager.addView(trigger, triggerParams)
        tapRegion = region
        triggerView = trigger
    }

    private fun overlayParams(w: Int, h: Int, gravityValue: Int) =
        WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = gravityValue }

    private inner class DragTouchListener(
        private val view: View,
        private val params: WindowManager.LayoutParams
    ) : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    startX = params.x; startY = params.y
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - downX).toInt()
                    params.y = startY + (event.rawY - downY).toInt()
                    windowManager.updateViewLayout(view, params)
                    return true
                }
            }
            return true
        }
    }

    private fun startTapping() {
        if (running) return
        running = true
        tapInFlight = false
        lastPoint = null
        val prefs = getSharedPreferences("novatap", MODE_PRIVATE)
        intervalMs = prefs.getInt("interval", 100).coerceIn(1, 1000)
        randomInterval = prefs.getBoolean("random", false)
        triggerView?.text = "RUNNING"
        scheduleTap(0)
    }

    private fun stopTapping() {
        running = false
        handler.removeCallbacksAndMessages(null)
        triggerView?.text = "HOLD\nTO RUN"
    }

    private fun scheduleTap(delay: Long) {
        if (!running) return
        handler.postDelayed({
            if (running && !tapInFlight) dispatchRandomTap()
        }, delay)
    }

    private fun dispatchRandomTap() {
        val view = tapRegion ?: return stopTapping()
        val location = IntArray(2)
        view.getLocationOnScreen(location)
        val rx = view.width / 2f
        val ry = view.height / 2f
        val cx = location[0] + rx
        val cy = location[1] + ry
        var point: Pair<Float, Float>
        var attempts = 0
        do {
            val angle = Random.nextFloat() * (2f * Math.PI.toFloat())
            val radius = kotlin.math.sqrt(Random.nextFloat())
            point = (cx + cos(angle) * radius * rx) to (cy + sin(angle) * radius * ry)
            attempts++
        } while (point == lastPoint && attempts < 8)
        lastPoint = point
        val path = Path().apply { moveTo(point.first, point.second) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 40))
            .build()
        tapInFlight = true
        val accepted = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                tapInFlight = false
                if (running) scheduleTap(nextDelay())
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                tapInFlight = false
                if (running) scheduleTap(nextDelay())
            }
        }, null)
        if (!accepted) {
            tapInFlight = false
            if (running) scheduleTap(nextDelay())
        }
    }

    private fun nextDelay(): Long {
        if (!randomInterval) return intervalMs.toLong()
        val spread = (intervalMs * 0.3f).toInt().coerceAtLeast(1)
        return Random.nextInt((intervalMs - spread).coerceAtLeast(1), intervalMs + spread + 1).toLong()
    }

    override fun onInterrupt() { stopTapping() }

    override fun onDestroy() {
        stopTapping()
        try {
            tapRegion?.let { windowManager.removeView(it) }
            triggerView?.let { windowManager.removeView(it) }
        } catch (_: Exception) {}
        tapRegion = null
        triggerView = null
        instance = null
        super.onDestroy()
    }

    private inner class RegionView : TextView(this@TapAccessibilityService)
}
