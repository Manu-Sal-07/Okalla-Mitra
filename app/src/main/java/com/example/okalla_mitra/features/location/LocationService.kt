package com.example.okalla_mitra.features.location

import android.location.Location

data class AddressInfo(
    val village: String,
    val taluk: String,
    val district: String,
    val state: String
)

interface LocationService {
    suspend fun getCurrentLocation(): Location?
    suspend fun getAddressFromCoordinates(latitude: Double, longitude: Double): AddressInfo?
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double
}
