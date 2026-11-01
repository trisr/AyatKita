package com.ayatkita.data.api

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface PrayerApiService {
    @GET("timingsByCity/{date}")
    suspend fun getTimingsByCity(
        @Path("date") date: String,
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("state") state: String,
        @Query("method") method: Int = 20
    ): PrayerApiResponse
}

data class PrayerApiResponse(
    val code: Int,
    val status: String,
    val data: PrayerApiData
)

data class PrayerApiData(
    val timings: Map<String, String>
)
