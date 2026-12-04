package com.okallamitra.app.features.jobs.domain

import com.okallamitra.app.features.jobs.data.model.Job
import kotlinx.coroutines.flow.Flow

interface JobRepository {
    fun createJob(job: Job): Flow<Result<Unit>>
    fun getOpenJobs(): Flow<Result<List<Job>>>
    fun getJobsByFarmer(farmerId: String): Flow<Result<List<Job>>>
    fun getJobById(jobId: String): Flow<Result<Job?>>
    fun updateJobStatus(jobId: String, status: String): Flow<Result<Unit>>
    fun deleteJob(jobId: String): Flow<Result<Unit>>
}
