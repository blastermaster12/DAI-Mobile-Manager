package com.debasish.dai

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 56, 28, 28)
            setBackgroundColor(Color.rgb(10, 10, 18))
        }

        val title = TextView(this).apply {
            text = "ARES"
            textSize = 36f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        root.addView(title, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val subtitle = TextView(this).apply {
            text = "Your personal mobile assistant"
            textSize = 15f
            setTextColor(Color.rgb(180, 180, 200))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 36)
        }
        root.addView(subtitle)

        val status = TextView(this).apply {
            text = "ARES is ready. Assistant features are being built."
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(16, 20, 16, 20)
        }
        root.addView(status)

        val actions = listOf("Device tools", "Voice assistant", "Settings")
        actions.forEach { label ->
            val button = Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener {
                    status.text = "$label will be available in a future ARES update."
                }
            }
            root.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12 })
        }

        setContentView(root)
    }
}
