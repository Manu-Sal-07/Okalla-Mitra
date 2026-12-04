package com.example.okalla_mitra.features.profile.domain

import com.example.okalla_mitra.features.profile.data.model.FarmerProfile
import kotlinx.coroutines.flow.Flow

interface FarmerRepository {
    fun getFarmerProfile(uid: String): Flow<Result<FarmerProfile?>>
    fun saveFarmerProfile(profile: FarmerProfile): Flow<Result<Unit>>
}
