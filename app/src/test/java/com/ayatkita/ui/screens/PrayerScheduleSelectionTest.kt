package com.ayatkita.ui.screens

import com.ayatkita.model.PrayerTimeEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerScheduleSelectionTest {
    private val times = listOf(
        PrayerTimeEntry("Subuh", "04:22"),
        PrayerTimeEntry("Dzuhur", "12:01"),
        PrayerTimeEntry("Isya", "19:25")
    )

    @Test fun selectsUpcomingAndCurrentMinute() {
        assertEquals(0, nextPrayerIndex(times, 0))
        assertEquals(1, nextPrayerIndex(times, 11 * 60))
        assertEquals(1, nextPrayerIndex(times, 12 * 60 + 1))
        assertEquals(2, nextPrayerIndex(times, 12 * 60 + 2))
    }

    @Test fun wrapsAfterLastPrayer() {
        assertEquals(0, nextPrayerIndex(times, 20 * 60))
    }

    @Test fun handlesMissingAndInvalidTimes() {
        assertEquals(-1, nextPrayerIndex(emptyList(), 0))
        val invalid = PrayerTimeEntry("Invalid", "25:90")
        assertEquals(-1, nextPrayerIndex(listOf(invalid), 0))
        assertEquals(1, nextPrayerIndex(listOf(invalid, times.first()), 0))
    }
}
