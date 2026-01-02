package com.example.timefixer

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Shared time-fix logic so Service and Activity behave the same.
 */
object TimeFixer {

    // 14-05-2006 -> 29-12-2025 = 7169 days = 619,401,600,000 ms
    private const val FIXED_OFFSET_MS: Long = 619_401_600_000L

    data class Result(
        val attempted: Boolean,
        val changed: Boolean,
        val exitCode: Int,
        val output: String
    )

    /**
     * If year < 2025, attempts to set time to (now + FIXED_OFFSET_MS) via root.
     * If year >= 2025, does NOT change time (but you can still call this to test root).
     */
    fun fixIfBefore2025(): Result {
        val nowMs = System.currentTimeMillis()
        val year = Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.YEAR)

        if (year >= 2025) {
            // Just test root (helps the Activity confirm SuperSU grant)
            val (code, out) = execSuInteractive("id; date")
            return Result(
                attempted = false,
                changed = false,
                exitCode = code,
                output = out
            )
        }

        val cal = Calendar.getInstance()              // uses device timezone
        cal.add(Calendar.DAY_OF_YEAR, 7169)

        val fmt = SimpleDateFormat("MMddHHmmyyyy.ss", Locale.US).apply {
            timeZone = TimeZone.getDefault()          // IMPORTANT: local timezone
        }
        val argA = fmt.format(cal.time)               // e.g. 122912002025.00

        val cmd = """
            date $argA SET || exit 42;
        """.trimIndent()

        val (code, out) = execSuInteractive(cmd)
        return Result(
            attempted = true,
            changed = (code == 0),
            exitCode = code,
            output = out
        )
    }

    /**
     * SuperSU-friendly: open interactive "su" shell and write commands.
     */
    private fun execSuInteractive(command: String): Pair<Int, String> {
        val p = Runtime.getRuntime().exec("su")

        p.outputStream.bufferedWriter().use { w ->
            w.write(command)
            w.newLine()
            w.write("exit")
            w.newLine()
            w.flush()
        }

        val out = p.inputStream.bufferedReader().readText()
        val err = p.errorStream.bufferedReader().readText()
        val code = p.waitFor()

        return code to (out + "\n" + err).trim()
    }
}