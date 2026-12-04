package com.example.okalla_mitra.features.profile.data.model

data class LabourerProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val age: Int = 0,
    val gender: String = "",
    val district: String = "",
    val taluk: String = "",
    val village: String = "",
    val skills: List<String> = emptyList(),
    val expectedWage: Double = 0.0,
    val experience: Int = 0,
    val isAvailable: Boolean = true,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
