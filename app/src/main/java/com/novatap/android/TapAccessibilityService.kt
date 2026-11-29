package com.novatap.android

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TapAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var tapRegion: RegionView? = null
    private var triggerView: RegionView? = null
    private var tapParams: WindowManager.LayoutParams? = null
    private var holdParams: WindowManager.LayoutParams? = null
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
        val prefs = getSharedPreferences("novatap", MODE_PRIVATE)
        val tapSize = prefs.getInt("tap_size", 220).coerceIn(80, 400)
        val holdSize = prefs.getInt("hold_size", 112).coerceIn(64, 184)
        val region = RegionView().apply {
            text = "TAP AREA"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = circleBackground(0xFF1769AA.toInt(), getOverlayAlpha())
        }
        val trigger = RegionView().apply {
            text = "HOLD"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            background = circleBackground(0xFF16834A.toInt(), getOverlayAlpha())
        }
        val regionParams = overlayParams(tapSize, tapSize).apply { x = 80; y = 240 }
        val triggerParams = overlayParams(holdSize, holdSize).apply { x = 340; y = 240 }
        region.setOnTouchListener(DragTouchListener(region, regionParams))
        trigger.setOnTouchListener(DragTouchListener(trigger, triggerParams, isHoldControl = true))
        windowManager.addView(region, regionParams)
        windowManager.addView(trigger, triggerParams)
        tapRegion = region
        triggerView = trigger
        tapParams = regionParams
        holdParams = triggerParams
    }

    fun updateOverlaySizes() {
        if (tapRegion == null || triggerView == null) return
        val prefs = getSharedPreferences("novatap", MODE_PRIVATE)
        val tapSize = prefs.getInt("tap_size", 220).coerceIn(80, 400)
        val holdSize = prefs.getInt("hold_size", 112).coerceIn(64, 184)
        tapParams?.let {
            it.width = tapSize
            it.height = tapSize
            windowManager.updateViewLayout(tapRegion, it)
        }
        holdParams?.let {
            it.width = holdSize
            it.height = holdSize
            windowManager.updateViewLayout(triggerView, it)
        }
    }

    private fun getOverlayAlpha(): Int {
        val percent = getSharedPreferences("novatap", MODE_PRIVATE).getInt("opacity", 35).coerceIn(10, 100)
        return (255 * percent / 100f).toInt()
    }

    fun updateOverlayAppearance() {
        val alpha = getOverlayAlpha()
        tapRegion?.background = circleBackground(0xFF1769AA.toInt(), alpha)
        triggerView?.background = circleBackground(0xFF16834A.toInt(), alpha)
    }

    private fun circleBackground(color: Int, alpha: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor((alpha shl 24) or (color and 0x00FFFFFF))
        setStroke(3, 0xFFFFFFFF.toInt())
    }

    private fun overlayParams(w: Int, h: Int) =
        WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

    private inner class DragTouchListener(
        private val view: View,
        private val params: WindowManager.LayoutParams,
        private val isHoldControl: Boolean = false
    ) : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var moved = false
        override fun onTouch(v: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    moved = false
                    if (isHoldControl) startTapping()
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (kotlin.math.abs(dx) > 8 || kotlin.math.abs(dy) > 8) moved = true
                    if (moved) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        windowManager.updateViewLayout(view, params)
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isHoldControl) stopTapping()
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
        val tapsPerSecond = prefs.getInt("taps_per_second", 7).coerceIn(1, 20)
        intervalMs = (1000f / tapsPerSecond).toInt().coerceAtLeast(50)
        randomInterval = prefs.getBoolean("random", false)
        triggerView?.text = "ON"
        scheduleTap(0)
    }

    private fun stopTapping() {
        running = false
        handler.removeCallbacksAndMessages(null)
        triggerView?.text = "HOLD"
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
        val radiusX = view.width / 2f
        val radiusY = view.height / 2f
        val centerX = location[0] + radiusX
        val centerY = location[1] + radiusY
        var point: Pair<Float, Float>
        var attempts = 0
        do {
            val angle = Random.nextFloat() * (2f * Math.PI.toFloat())
            val radius = kotlin.math.sqrt(Random.nextFloat())
            point = (centerX + cos(angle) * radius * radiusX) to
                (centerY + sin(angle) * radius * radiusY)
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
                if (running) scheduleTap((nextDelay() - 40L).coerceAtLeast(0L))
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                tapInFlight = false
                if (running) scheduleTap((nextDelay() - 40L).coerceAtLeast(0L))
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

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* No event content is required. */ }

    override fun onInterrupt() { stopTapping() }

    override fun onDestroy() {
        stopTapping()
        try {
            tapRegion?.let { windowManager.removeView(it) }
            triggerView?.let { windowManager.removeView(it) }
        } catch (_: Exception) {}
        tapRegion = null
        triggerView = null
        tapParams = null
        holdParams = null
        instance = null
        super.onDestroy()
    }

    private inner class RegionView : TextView(this@TapAccessibilityService)
}
