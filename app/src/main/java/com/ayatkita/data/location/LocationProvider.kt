package com.ayatkita.data.location

import com.ayatkita.model.UserLocation

interface LocationProvider {
    suspend fun getCurrentLocation(): UserLocation
}
