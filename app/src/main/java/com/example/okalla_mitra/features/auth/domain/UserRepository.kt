package com.example.okalla_mitra.features.auth.domain

import com.example.okalla_mitra.features.auth.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun getUserProfile(uid: String): Flow<Result<UserProfile?>>
    fun createUserProfile(profile: UserProfile): Flow<Result<Unit>>
    fun updateProfileCompleted(uid: String, completed: Boolean): Flow<Result<Unit>>
}
