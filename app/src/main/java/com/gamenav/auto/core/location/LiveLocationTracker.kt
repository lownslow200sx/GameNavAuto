package com.gamenav.auto.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.LocationFix

class LiveLocationTracker(
    private val context: Context,
    private val onLocationUpdate: (LocationFix) -> Unit
) {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var isTracking = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocationUpdate(location.toFix())
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (isTracking || !hasLocationPermission()) return
        isTracking = true

        // Emit best last known location immediately for instant map lock
        val bestLast = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { provider ->
                runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }

        if (bestLast != null) {
            onLocationUpdate(bestLast.toFix())
        }

        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    750L,
                    1f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2500L,
                    5f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
    }

    fun stop() {
        if (!isTracking) return
        isTracking = false
        runCatching { locationManager.removeUpdates(listener) }
    }

    private fun Location.toFix(): LocationFix = LocationFix(
        point = GeoPoint(latitude, longitude),
        bearing = if (hasBearing()) bearing else 0f,
        speedMps = if (hasSpeed()) speed else 0f,
        accuracyMeters = accuracy,
        timestampMs = time
    )
}
