package com.ayatkita.ui.screens

import com.ayatkita.model.PrayerTimeEntry

/** Returns the next scheduled prayer, wrapping to the first entry after the last prayer. */
internal fun nextPrayerIndex(times: List<PrayerTimeEntry>, currentMinutes: Int): Int {
    val validTimes = times.mapIndexedNotNull { index, entry ->
        val parts = entry.time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
            index to (hour * 60 + minute)
        } else null
    }
    return validTimes.firstOrNull { it.second >= currentMinutes }?.first
        ?: validTimes.firstOrNull()?.first ?: -1
}
