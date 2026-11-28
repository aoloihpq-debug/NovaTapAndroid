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
        val seek = SeekBar(this).apply {
            max = 999
            progress = (prefs.getInt("interval", 100) - 1).coerceIn(0, 999)
        }
        updateIntervalLabel(seek.progress + 1)
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, value: Int, fromUser: Boolean) {
                val ms = value + 1
                prefs.edit().putInt("interval", ms).apply()
                updateIntervalLabel(ms)
            }
            override fun onStartTrackingTouch(bar: SeekBar?) {}
            override fun onStopTrackingTouch(bar: SeekBar?) {}
        })
        root.addView(seek)
        root.addView(Switch(this).apply {
            text = "Random interval (±30%)"
            isChecked = prefs.getBoolean("random", false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("random", checked).apply() }
        })
        root.addView(TextView(this).apply {
            text = "Tap interval range: 1–1000 ms. Actual dispatch speed depends on Android and the device."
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
        root.addView(TextView(this).apply {
            text = "Enable NovaTap in Accessibility Settings, then return and show the floating controls. Drag the blue circle to set the allowed tap area. Press and hold the green control to run; release to stop."
            textSize = 14f
            setPadding(0, 24, 0, 0)
        })
        setContentView(root)
    }

    private fun updateIntervalLabel(ms: Int) { intervalLabel.text = "Fixed interval: $ms ms" }
}
