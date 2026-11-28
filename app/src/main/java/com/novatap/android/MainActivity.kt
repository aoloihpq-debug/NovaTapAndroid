package com.novatap.android

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("novatap", MODE_PRIVATE) }
    private lateinit var intervalLabel: TextView
    private lateinit var tapSizeLabel: TextView
    private lateinit var holdSizeLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        root.addView(TextView(this).apply { text = "NOVATAP"; textSize = 28f })
        root.addView(TextView(this).apply {
            text = "Floating tap regions • User-controlled"
            textSize = 14f
            setPadding(0, 8, 0, 24)
        })

        intervalLabel = TextView(this)
        root.addView(intervalLabel)
        val interval = SeekBar(this).apply {
            max = 999
            progress = (prefs.getInt("interval", 100) - 1).coerceIn(0, 999)
        }
        updateIntervalLabel(interval.progress + 1)
        interval.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val ms = value + 1
                prefs.edit().putInt("interval", ms).apply()
                updateIntervalLabel(ms)
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        root.addView(interval)

        tapSizeLabel = TextView(this)
        root.addView(tapSizeLabel)
        val tapSize = SeekBar(this).apply {
            max = 320
            progress = (prefs.getInt("tap_size", 220) - 80).coerceIn(0, 320)
        }
        updateTapSizeLabel(tapSize.progress + 80)
        tapSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val px = value + 80
                prefs.edit().putInt("tap_size", px).apply()
                updateTapSizeLabel(px)
                TapAccessibilityService.instance?.updateOverlaySizes()
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        root.addView(tapSize)

        holdSizeLabel = TextView(this)
        root.addView(holdSizeLabel)
        val holdSize = SeekBar(this).apply {
            max = 120
            progress = (prefs.getInt("hold_size", 112) - 64).coerceIn(0, 120)
        }
        updateHoldSizeLabel(holdSize.progress + 64)
        holdSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val px = value + 64
                prefs.edit().putInt("hold_size", px).apply()
                updateHoldSizeLabel(px)
                TapAccessibilityService.instance?.updateOverlaySizes()
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        root.addView(holdSize)

        val opacityLabel = TextView(this)
        root.addView(opacityLabel)
        val opacity = SeekBar(this).apply {
            max = 90
            progress = (prefs.getInt("opacity", 35) - 10).coerceIn(0, 90)
        }
        fun updateOpacityLabel(value: Int) {
            opacityLabel.text = "Circle transparency: ${100 - value}%"
        }
        updateOpacityLabel(opacity.progress + 10)
        opacity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val percent = value + 10
                prefs.edit().putInt("opacity", percent).apply()
                updateOpacityLabel(percent)
                TapAccessibilityService.instance?.updateOverlayAppearance()
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        root.addView(opacity)

        root.addView(Switch(this).apply {
            text = "Random interval (±30%)"
            isChecked = prefs.getBoolean("random", false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("random", checked).apply() }
        })
        root.addView(TextView(this).apply {
            text = "The tap-area circle limits random tap coordinates. The hold circle starts while pressed and stops on release. Sizes are independent."
            textSize = 13f
            setPadding(0, 12, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        root.addView(Button(this).apply {
            text = "Show floating controls"
            setOnClickListener {
                if (TapAccessibilityService.instance != null) TapAccessibilityService.instance?.showOverlay()
                else startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })
        setContentView(root)
    }

    private fun updateIntervalLabel(ms: Int) { intervalLabel.text = "Fixed interval: $ms ms" }
    private fun updateTapSizeLabel(px: Int) { tapSizeLabel.text = "Tap area diameter: $px px" }
    private fun updateHoldSizeLabel(px: Int) { holdSizeLabel.text = "Hold control diameter: $px px" }
}
