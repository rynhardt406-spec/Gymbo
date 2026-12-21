package com.example.myapplication.data

import android.content.Context
import java.util.Calendar
import java.util.Locale

/**
 * Remembers how many times the app was opened on each day, on this device.
 * Keys are local dates as "yyyy-MM-dd"; values are open counts.
 */
class CheckInStore(context: Context) {
    private val prefs = context.getSharedPreferences("check_ins", Context.MODE_PRIVATE)

    /** Counts one open for today. */
    fun recordOpen() {
        val key = dayKey(Calendar.getInstance())
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()
    }

    /** Forgets every recorded open. */
    fun clear() {
        prefs.edit().clear().apply()
    }

    /** Every recorded day and its open count. */
    fun counts(): Map<String, Int> =
        prefs.all.mapNotNull { (key, value) -> (value as? Int)?.let { key to it } }.toMap()
}

fun dayKey(cal: Calendar): String = String.format(
    Locale.US, "%04d-%02d-%02d",
    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
)
