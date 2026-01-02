package com.example.timefixer

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private lateinit var timeText: TextView
    private val ui = Handler(Looper.getMainLooper())

    private val timeFmt = SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.US)

    private val ticker = object : Runnable {
        override fun run() {
            timeText.text = "Current time: ${timeFmt.format(Date())}"
            ui.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Build UI in code (no XML required)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        timeText = TextView(this).apply {
            textSize = 18f
            text = "Current time: ${timeFmt.format(Date())}"
        }

        val btn = Button(this).apply {
            text = "Try time fix"
            setOnClickListener {
                tryTimeFix()
            }
        }

        val hint = TextView(this).apply {
            textSize = 12f
            text = "Tip: First run will trigger SuperSU prompt. Grant + Remember."
        }

        root.addView(timeText)
        root.addView(btn)
        root.addView(hint)

        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        ui.post(ticker)
    }

    override fun onStop() {
        ui.removeCallbacks(ticker)
        super.onStop()
    }

    private fun tryTimeFix() {
        Toast.makeText(this, "Running root + time fix…", Toast.LENGTH_SHORT).show()

        thread {
            val r = TimeFixer.fixIfBefore2025()
            runOnUiThread {
                val msg = when {
                    r.attempted && r.changed -> "System time corrected"
                    r.attempted && !r.changed -> "Time fix failed (su exit=${r.exitCode})"
                    !r.attempted && r.exitCode == 0 -> "Time OK (>=2025). Root OK."
                    else -> "Time OK (>=2025). Root FAILED (exit=${r.exitCode})"
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

                // update immediately after fix attempt
                timeText.text = "Current time: ${timeFmt.format(Date())}"
            }
        }
    }
}
