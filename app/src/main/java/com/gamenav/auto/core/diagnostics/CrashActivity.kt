package com.gamenav.auto.core.diagnostics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.gamenav.auto.MainActivity

/**
 * Zero-dependency diagnostic Activity (runs in separate :crash process) so if anything
 * throws an uncaught exception on a physical phone, the exact stack trace can be copied.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = intent.getStringExtra(EXTRA_REPORT) ?: "No crash details available."
        val pad = (16 * resources.displayMetrics.density).toInt()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#120B24"))
            setPadding(pad, pad * 2, pad, pad)
        }

        val title = TextView(this).apply {
            text = "GameNav Auto encountered an error"
            setTextColor(Color.parseColor("#FF2A85"))
            textSize = 20f
            setTypeface(Typeface.DEFAULT_BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "Tap 'Copy Error Log' below and share it so we can fix it immediately."
            setTextColor(Color.parseColor("#00F5D4"))
            textSize = 13f
            setPadding(0, pad / 2, 0, pad)
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, pad)
        }

        val copyBtn = Button(this).apply {
            text = "Copy Error Log"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("GameNav Crash Log", report))
                Toast.makeText(this@CrashActivity, "Crash log copied!", Toast.LENGTH_SHORT).show()
            }
        }

        val retryBtn = Button(this).apply {
            text = "Retry App"
            setOnClickListener {
                val launch = Intent(this@CrashActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(launch)
                finish()
            }
        }

        btnRow.addView(copyBtn)
        btnRow.addView(retryBtn)

        val logText = TextView(this).apply {
            text = report
            setTextColor(Color.WHITE)
            textSize = 11f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }

        val scroll = ScrollView(this).apply {
            addView(logText)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(btnRow)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ))

        setContentView(root)
    }

    companion object {
        const val EXTRA_REPORT = "extra_crash_report"
    }
}
