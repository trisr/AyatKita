package com.ayatkita.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import com.ayatkita.model.UserLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class AndroidLocationProvider(
    context: Context
) : LocationProvider {
    private val appContext = context.applicationContext
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): UserLocation {
        val location = withContext(Dispatchers.Main.immediate) {
            findLocation()
        }
        return withContext(Dispatchers.IO) {
            reverseGeocode(location)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun findLocation(): Location {
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER
        ).filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }

        providers.firstNotNullOfOrNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }?.let { return it }

        if (providers.isEmpty()) {
            throw IllegalStateException("Layanan lokasi tidak tersedia.")
        }

        return withTimeout(15_000L) {
            suspendCancellableCoroutine { continuation ->
                lateinit var listener: LocationListener

                fun stopUpdates() {
                    runCatching { locationManager.removeUpdates(listener) }
                }

                listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        stopUpdates()
                        if (continuation.isActive) continuation.resume(location)
                    }
                }

                providers.forEach { provider ->
                    locationManager.requestLocationUpdates(
                        provider,
                        0L,
                        0f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
                continuation.invokeOnCancellation { stopUpdates() }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocode(location: Location): UserLocation {
        val addresses: List<Address> = Geocoder(appContext, Locale("id", "ID"))
            .getFromLocation(location.latitude, location.longitude, 1)
            .orEmpty()
        val address = addresses.firstOrNull()
            ?: throw IllegalStateException("Nama kota dari lokasi tidak ditemukan.")

        val city = address.locality ?: address.subAdminArea ?: address.adminArea
        val country = address.countryName ?: address.countryCode
        val state = address.adminArea ?: address.subAdminArea ?: city
        if (city.isNullOrBlank() || country.isNullOrBlank() || state.isNullOrBlank()) {
            throw IllegalStateException("Informasi kota tidak lengkap.")
        }
        return UserLocation(city, country, state)
    }
}
