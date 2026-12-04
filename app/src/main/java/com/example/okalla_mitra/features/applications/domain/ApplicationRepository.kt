package com.example.okalla_mitra.features.applications.domain

import com.example.okalla_mitra.features.applications.data.model.JobApplication
import kotlinx.coroutines.flow.Flow

interface ApplicationRepository {
    fun applyForJob(application: JobApplication): Flow<Result<Unit>>
    fun getApplicationsForLabourer(labourerId: String): Flow<Result<List<JobApplication>>>
    fun getApplicationsForJob(jobId: String): Flow<Result<List<JobApplication>>>
    fun getApplicationsForFarmer(farmerId: String): Flow<Result<List<JobApplication>>>
    fun acceptApplication(applicationId: String, jobId: String): Flow<Result<Unit>>
    fun rejectApplication(applicationId: String): Flow<Result<Unit>>
    fun checkHasApplied(labourerId: String, jobId: String): Flow<Result<Boolean>>
}
