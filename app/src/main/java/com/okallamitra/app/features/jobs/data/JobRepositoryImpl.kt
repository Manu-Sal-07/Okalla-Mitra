package com.okallamitra.app.features.jobs.data

import android.util.Log
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.domain.JobRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class JobRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : JobRepository {

    private val TAG = "JobRepositoryImpl"

    override fun createJob(job: Job): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection("jobs").document()
        val jobWithId = job.copy(jobId = ref.id)
        Log.d(TAG, "Creating job: ${ref.id}")
        ref.set(jobWithId)
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to create job", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun getOpenJobs(limit: Long): Flow<Result<List<Job>>> = callbackFlow {
        Log.d(TAG, "Listening to open jobs...")
        val listener = firestore.collection("jobs")
            .whereEqualTo("status", Job.STATUS_OPEN)
            .whereGreaterThanOrEqualTo("jobDate", Job.startOfDay(java.util.Date()))
            .orderBy("jobDate")
            .limit(limit)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to open jobs", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val jobs = snapshot.toObjects(Job::class.java)
                    Log.d(TAG, "Open jobs update: size=${jobs.size}")
                    trySend(Result.success(jobs))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching open jobs listener")
            listener.remove()
        }
    }

    override fun getJobsByFarmer(farmerId: String): Flow<Result<List<Job>>> = callbackFlow {
        Log.d(TAG, "Listening to jobs for farmer: $farmerId")
        val listener = firestore.collection("jobs")
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to jobs by farmer: $farmerId", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val jobs = snapshot.toObjects(Job::class.java)
                    Log.d(TAG, "Farmer jobs update: size=${jobs.size}")
                    trySend(Result.success(jobs))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching farmer jobs listener")
            listener.remove()
        }
    }

    override fun getJobById(jobId: String): Flow<Result<Job?>> = callbackFlow {
        Log.d(TAG, "Fetching job by id: $jobId")
        firestore.collection("jobs").document(jobId).get()
            .addOnSuccessListener { doc ->
                val job = doc.toObject(Job::class.java)
                trySend(Result.success(job))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to get job by id: $jobId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun updateJobStatus(jobId: String, status: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Updating job status: $jobId -> $status")
        firestore.collection("jobs").document(jobId)
            .update("status", status, "updatedAt", java.util.Date())
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to update job status: $jobId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun deleteJob(jobId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Deleting job: $jobId")
        firestore.collection("jobs").document(jobId).delete()
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to delete job: $jobId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }
}
