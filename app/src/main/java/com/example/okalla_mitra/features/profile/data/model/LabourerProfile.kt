package com.example.okalla_mitra.features.profile.data.model

import com.google.firebase.firestore.PropertyName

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
    val upiId: String = "",          // optional; lets farmers pay directly via any UPI app
    // Stored as "available" in Firestore; annotated so it round-trips correctly.
    @get:PropertyName("available")
    @set:PropertyName("available")
    var isAvailable: Boolean = true,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)
