// Android 6.0 + SuperSU background time-fix service (no UI)
// Fix rule: if system date is before 2025, set new time = old time + 619401600000 ms
// Shows a Toast when a fix is applied.
// Adds an Activity (MainActivity) that also runs the timefix (useful to grant SuperSU once).

package com.example.timefixer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Boot receiver: schedules periodic checks and triggers a first run.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        TimeFixScheduler.scheduleFirst(context)
        TimeFixService.start(context, reason = "boot")
    }
}

/**
 * Alarm receiver: wakes periodically and triggers the service.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        TimeFixService.start(context, reason = "alarm")
    }
}


