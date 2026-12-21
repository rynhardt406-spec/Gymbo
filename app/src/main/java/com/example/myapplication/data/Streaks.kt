package com.example.myapplication.data

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** Consecutive days with at least one open, counting back from today. */
fun currentStreak(checkIns: Map<String, Int>): Int {
    val cal = Calendar.getInstance()
    // If today has no open yet, a streak that ended yesterday still counts.
    if ((checkIns[dayKey(cal)] ?: 0) == 0) cal.add(Calendar.DAY_OF_MONTH, -1)
    var n = 0
    while ((checkIns[dayKey(cal)] ?: 0) > 0) {
        n++
        cal.add(Calendar.DAY_OF_MONTH, -1)
    }
    return n
}

/** Longest run of consecutive days with at least one open, ever. */
fun bestStreak(checkIns: Map<String, Int>): Int {
    val days = checkIns.filterValues { it > 0 }.keys.mapNotNull(::dayIndex).sorted()
    var best = 0
    var run = 0
    var prev = Long.MIN_VALUE
    for (d in days) {
        run = if (d == prev + 1) run + 1 else 1
        best = maxOf(best, run)
        prev = d
    }
    return best
}

/** "yyyy-MM-dd" to a day number, so consecutive dates differ by exactly 1. */
private fun dayIndex(key: String): Long? {
    val parts = key.split("-").mapNotNull { it.toIntOrNull() }
    if (parts.size != 3) return null
    val cal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(parts[0], parts[1] - 1, parts[2])
    }
    return cal.timeInMillis / 86_400_000L
}
