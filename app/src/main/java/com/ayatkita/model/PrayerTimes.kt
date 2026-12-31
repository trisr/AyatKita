package com.ayatkita.model

data class UserLocation(
    val city: String,
    val country: String,
    val state: String
)

data class PrayerTimes(
    val timings: Map<String, String>
)

data class PrayerTimeEntry(
    val name: String,
    val time: String
)
