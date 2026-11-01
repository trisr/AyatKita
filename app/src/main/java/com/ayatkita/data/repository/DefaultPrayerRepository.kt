package com.ayatkita.data.repository

import com.ayatkita.data.api.PrayerApiService
import com.ayatkita.model.PrayerTimes
import com.ayatkita.model.UserLocation

class DefaultPrayerRepository(
    private val api: PrayerApiService
) : PrayerRepository {
    override suspend fun getTodayPrayerTimes(
        date: String,
        location: UserLocation
    ): PrayerTimes {
        val response = api.getTimingsByCity(
            date = date,
            city = location.city,
            country = location.country,
            state = location.state,
            method = 20
        )
        return PrayerTimes(response.data.timings)
    }
}
