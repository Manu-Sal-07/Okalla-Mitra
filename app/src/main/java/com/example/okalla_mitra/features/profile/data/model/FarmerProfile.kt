package com.example.okalla_mitra.features.profile.data.model

data class FarmerProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val district: String = "",
    val taluk: String = "",
    val village: String = "",
    val farmSize: Double = 0.0,
    val primaryCrop: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
