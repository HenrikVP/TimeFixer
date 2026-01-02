package com.example.timefixer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.core.content.edit

object TimeFixScheduler {

    private const val REQUEST_CODE = 1001

    // Tune these
    private const val NORMAL_INTERVAL_MS = 30L * 60L * 1000L   // 30 minutes
    private const val GUARD_INTERVAL_MS  = 10L * 1000L         // 10 seconds
    private const val GUARD_WINDOW_MS    = 2L * 60L * 1000L    // 2 minutes

    private const val PREFS = "timefix_prefs"
    private const val KEY_GUARD_UNTIL_ELAPSED = "guard_until_elapsed"

    fun scheduleFirst(context: Context) {
        // first run after 10 seconds
        scheduleIn(context, 10_000L)
    }

    fun scheduleNormal(context: Context) {
        scheduleIn(context, NORMAL_INTERVAL_MS)
    }

    fun enterGuardMode(context: Context) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val guardUntil = SystemClock.elapsedRealtime() + GUARD_WINDOW_MS
        sp.edit() { putLong(KEY_GUARD_UNTIL_ELAPSED, guardUntil) }
        scheduleIn(context, GUARD_INTERVAL_MS)
    }

    fun scheduleNextBasedOnGuard(context: Context) {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val guardUntil = sp.getLong(KEY_GUARD_UNTIL_ELAPSED, 0L)
        val now = SystemClock.elapsedRealtime()

        if (now < guardUntil) {
            scheduleIn(context, GUARD_INTERVAL_MS)
        } else {
            // guard window ended
            sp.edit() { remove(KEY_GUARD_UNTIL_ELAPSED) }
            scheduleIn(context, NORMAL_INTERVAL_MS)
        }
    }

    private fun scheduleIn(context: Context, delayMs: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, AlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT
        )

        val triggerAt = SystemClock.elapsedRealtime() + delayMs

        alarmManager.cancel(pi)

        try {
            if (Build.VERSION.SDK_INT >= 31) {
                // Android 12+
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt,
                        pi
                    )
                } else {
                    // Fallback (still works, just not exact)
                    alarmManager.set(
                        AlarmManager.ELAPSED_REALTIME_WAKEUP,
                        triggerAt,
                        pi
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Android 6–11
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pi
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    triggerAt,
                    pi
                )
            }
        } catch (se: SecurityException) {
            // Absolute last-resort fallback
            alarmManager.set(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                triggerAt,
                pi
            )
        }
    }
}
