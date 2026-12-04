package com.example.okalla_mitra.features.auth.data.model

import com.google.firebase.firestore.PropertyName

data class UserProfile(
    val uid: String = "",
    val phone: String = "",
    val role: String = "",
    val language: String = "kn",
    val createdAt: Long = 0L,
    @get:PropertyName("profileCompleted")
    @set:PropertyName("profileCompleted")
    var profileCompleted: Boolean = false
)
