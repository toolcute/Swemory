package com.toolcute.swemory.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Location is a nice-to-have. The camera and the pantry work fine without it.
 */
class LocationHelper(private val context: Context) {

    private val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private var lastKnown: Location? = null
    private var listener: android.location.LocationListener? = null

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasPermission()) return
        stop()
        val cached = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
        if (cached != null) lastKnown = cached

        val locationListener = object : android.location.LocationListener {
            override fun onLocationChanged(location: Location) {
                lastKnown = location
            }

            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        listener = locationListener
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            runCatching {
                if (manager.isProviderEnabled(provider)) {
                    manager.requestLocationUpdates(provider, 2_000L, 3f, locationListener, Looper.getMainLooper())
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        listener?.let { manager.removeUpdates(it) }
        listener = null
    }

    fun current(): Location? {
        if (!hasPermission()) return null
        return lastKnown
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String?, String?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                if (!Geocoder.isPresent()) return@runCatching null to null
                @Suppress("DEPRECATION")
                val results = geocoder.getFromLocation(lat, lon, 1)
                val address = results?.firstOrNull() ?: return@runCatching null to null
                val city = address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
                val country = address.countryName
                city to country
            }.getOrNull() ?: (null to null)
        }
}
