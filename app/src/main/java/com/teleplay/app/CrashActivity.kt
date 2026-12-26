package com.teleplay.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class CrashActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_REPORT = "crash_report"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = intent.getStringExtra(EXTRA_REPORT) ?: "Unknown startup error"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#14173A"))
            setPadding(40, 64, 40, 40)
        }

        val title = TextView(this).apply {
            text = "TelePlay Startup Error"
            setTextColor(Color.parseColor("#FF7B87"))
            textSize = 20f
        }

        val copyBtn = Button(this).apply {
            text = "Copy Error Details"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("TelePlay Crash", report))
                Toast.makeText(this@CrashActivity, "Copied!", Toast.LENGTH_SHORT).show()
            }
        }

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val body = TextView(this).apply {
            text = report
            setTextColor(Color.parseColor("#EEF0FF"))
            textSize = 12f
            setTextIsSelectable(true)
            setPadding(0, 24, 0, 24)
        }

        scroll.addView(body)
        root.addView(title)
        root.addView(copyBtn)
        root.addView(scroll)
        setContentView(root)
    }
}
