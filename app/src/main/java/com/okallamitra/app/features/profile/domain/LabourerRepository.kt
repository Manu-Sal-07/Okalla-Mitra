package com.okallamitra.app.features.profile.domain

import com.okallamitra.app.features.profile.data.model.LabourerProfile
import kotlinx.coroutines.flow.Flow

interface LabourerRepository {
    fun getLabourerProfile(uid: String): Flow<Result<LabourerProfile?>>
    fun saveLabourerProfile(profile: LabourerProfile): Flow<Result<Unit>>
}
