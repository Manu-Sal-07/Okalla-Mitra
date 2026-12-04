package com.example.okalla_mitra.features.profile.domain

import com.example.okalla_mitra.features.profile.data.model.LabourerProfile
import kotlinx.coroutines.flow.Flow

interface LabourerRepository {
    fun getLabourerProfile(uid: String): Flow<Result<LabourerProfile?>>
    fun saveLabourerProfile(profile: LabourerProfile): Flow<Result<Unit>>
}
