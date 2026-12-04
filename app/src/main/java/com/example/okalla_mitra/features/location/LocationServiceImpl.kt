package com.example.okalla_mitra.features.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.math.*

class LocationServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : LocationService {

    private val TAG = "LocationServiceImpl"
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    override suspend fun getCurrentLocation(): Location? = suspendCancellableCoroutine { continuation ->
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        if (!hasFine && !hasCoarse) {
            Log.w(TAG, "Permissions not granted for location request")
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        Log.d(TAG, "Last known location retrieved successfully: lat=${location.latitude}, lon=${location.longitude}")
                        continuation.resume(location)
                    } else {
                        Log.d(TAG, "Last known location is null. Requesting fresh single update...")
                        val request = CurrentLocationRequest.Builder()
                            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                            .build()
                        
                        fusedLocationClient.getCurrentLocation(request, null)
                            .addOnSuccessListener { freshLocation ->
                                Log.d(TAG, "Fresh location retrieved successfully: lat=${freshLocation?.latitude}, lon=${freshLocation?.longitude}")
                                continuation.resume(freshLocation)
                            }
                            .addOnFailureListener { exception ->
                                Log.e(TAG, "Failed to get fresh single location update", exception)
                                continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener { exception ->
                    Log.e(TAG, "Failed to get last known location", exception)
                    continuation.resume(null)
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException during location retrieval", e)
            continuation.resume(null)
        }
    }

    override suspend fun getAddressFromCoordinates(latitude: Double, longitude: Double): AddressInfo? = withContext(Dispatchers.IO) {
        val geocoder = Geocoder(context, Locale.getDefault())
        try {
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                
                val village = address.thoroughfare ?: address.subLocality ?: address.featureName ?: ""
                val taluk = address.subLocality ?: address.locality ?: ""
                val district = address.subAdminArea ?: address.locality ?: ""
                val state = address.adminArea ?: ""

                Log.d(TAG, "Geocoded successfully: village=$village, taluk=$taluk, district=$district, state=$state")
                AddressInfo(
                    village = village,
                    taluk = taluk,
                    district = district,
                    state = state
                )
            } else {
                Log.w(TAG, "No geocoder results found for lat=$latitude, lon=$longitude")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Reverse geocoding exception", e)
            null
        }
    }

    override fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        return LocationUtils.calculateDistance(lat1, lon1, lat2, lon2)
    }
}
