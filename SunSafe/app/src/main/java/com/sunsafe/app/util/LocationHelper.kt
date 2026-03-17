package com.sunsafe.app.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Wrapper around FusedLocationProviderClient for easy coroutine/Flow usage.
 *
 * HOW IT WORKS:
 * - Uses Google Play Services FusedLocationProviderClient, which intelligently
 *   combines GPS, Wi-Fi, and cell tower data to provide accurate location.
 * - getLastKnownLocation(): Fast, uses cached location (may be slightly outdated)
 * - getCurrentLocation(): Requests a fresh fix (slower but accurate)
 * - locationUpdatesFlow(): Continuous updates as a Kotlin Flow
 *
 * PERMISSIONS REQUIRED:
 * - ACCESS_FINE_LOCATION (for GPS accuracy)
 * - ACCESS_COARSE_LOCATION (fallback)
 */
@Singleton
class LocationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    /**
     * Get the last known location quickly (no network request).
     * Returns null if no cached location is available.
     *
     * Use this for low-latency use cases where slight staleness is acceptable.
     */
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): Location? =
        suspendCancellableCoroutine { continuation ->
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    continuation.resume(location)
                }
                .addOnFailureListener { exception ->
                    continuation.resumeWithException(exception)
                }
        }

    /**
     * Request a fresh location fix (may take a few seconds).
     * More accurate than getLastKnownLocation() but slower.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? =
        suspendCancellableCoroutine { continuation ->
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setMaxUpdateAgeMillis(60_000) // Accept location up to 1 min old
                .build()

            fusedLocationClient.getCurrentLocation(request, null)
                .addOnSuccessListener { location ->
                    continuation.resume(location)
                }
                .addOnFailureListener { exception ->
                    continuation.resumeWithException(exception)
                }
        }

    /**
     * Continuous location updates as a Kotlin Flow.
     * Use for real-time tracking scenarios.
     *
     * The flow is cold: location updates only start when collected,
     * and stop when the collector is cancelled (via awaitClose).
     *
     * @param intervalMs Update interval in milliseconds (default: 5 minutes)
     */
    @SuppressLint("MissingPermission")
    fun locationUpdatesFlow(intervalMs: Long = 5 * 60 * 1000L): Flow<Location> =
        callbackFlow {
            val locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                intervalMs
            )
                .setMinUpdateIntervalMillis(intervalMs / 2)
                .build()

            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let { location ->
                        trySend(location) // Emit to the Flow
                    }
                }
            }

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                callback,
                Looper.getMainLooper()
            )

            // When the Flow is cancelled, remove location updates to save battery
            awaitClose {
                fusedLocationClient.removeLocationUpdates(callback)
            }
        }
}
