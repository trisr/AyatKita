package com.ayatkita.data.repository

import com.ayatkita.model.PrayerTimes
import com.ayatkita.model.UserLocation

interface PrayerRepository {
    suspend fun getTodayPrayerTimes(
        date: String,
        location: UserLocation
    ): PrayerTimes
}
