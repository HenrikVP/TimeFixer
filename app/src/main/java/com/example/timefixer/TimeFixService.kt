package com.example.timefixer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Background service that detects wrong time and applies fixed-offset correction via SuperSU.
 */
class TimeFixService : Service() {

    companion object {
        private val running = AtomicBoolean(false)

        fun start(context: Context, reason: String) {
            val i = Intent(context, TimeFixService::class.java).apply {
                putExtra("reason", reason)
            }
            context.startService(i)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Prevent overlapping runs
        if (!running.compareAndSet(false, true)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        Thread {
            try {
                maybeFixTime()
            } finally {
                running.set(false)
                stopSelf(startId)
            }
        }.start()

        return START_NOT_STICKY
    }

    private fun maybeFixTime() {
        val year = Calendar.getInstance().get(Calendar.YEAR)

        // If time is bad, try to fix and enter guard mode
        if (year < 2025) {
            val r = TimeFixer.fixIfBefore2025()
            if (r.changed) {
                showToast("System time corrected")
            }
            // After a fix, be aggressive for a short window
            TimeFixScheduler.enterGuardMode(applicationContext)
            return
        }

        // Time is OK: if we're currently in guard mode, keep short checks until it ends
        TimeFixScheduler.scheduleNextBasedOnGuard(applicationContext)
    }

    private fun showToast(msg: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }
}