package com.example.okalla_mitra.features.applications.data

import android.util.Log
import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.applications.domain.ApplicationRepository
import com.example.okalla_mitra.features.notifications.data.model.AppNotification
import com.example.okalla_mitra.features.notifications.domain.NotificationRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

class ApplicationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val notificationRepository: NotificationRepository
) : ApplicationRepository {

    private val TAG = "ApplicationRepositoryImpl"

    override fun applyForJob(application: JobApplication): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection("applications").document()
        val appWithId = application.copy(applicationId = ref.id, appliedAt = Date(), updatedAt = Date())
        Log.d(TAG, "Submitting application: jobId=${application.jobId}, labourerId=${application.labourerId}")
        
        ref.set(appWithId)
            .addOnSuccessListener {
                // Create notification for farmer: APPLICATION_RECEIVED
                launch {
                    notificationRepository.createNotification(
                        AppNotification(
                            recipientId = application.farmerId,
                            senderId = application.labourerId,
                            type = AppNotification.TYPE_APPLICATION_RECEIVED,
                            title = "ಹೊಸ ಅರ್ಜಿ / New Application",
                            message = "${application.labourerName} ನಿಮ್ಮ \"${application.jobTitle}\" ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಿದ್ದಾರೆ / ${application.labourerName} applied for your \"${application.jobTitle}\" job"
                        )
                    ).collect { /* fire and forget */ }
                }
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to submit application", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun getApplicationsForLabourer(labourerId: String): Flow<Result<List<JobApplication>>> = callbackFlow {
        Log.d(TAG, "Listening to applications for labourer: $labourerId")
        val listener = firestore.collection("applications")
            .whereEqualTo("labourerId", labourerId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to applications for labourer: $labourerId", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val apps = snapshot.toObjects(JobApplication::class.java)
                    Log.d(TAG, "Labourer applications updated: size=${apps.size}")
                    trySend(Result.success(apps))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching labourer applications listener")
            listener.remove()
        }
    }

    override fun getApplicationsForJob(jobId: String): Flow<Result<List<JobApplication>>> = callbackFlow {
        Log.d(TAG, "Listening to applications for job: $jobId")
        val listener = firestore.collection("applications")
            .whereEqualTo("jobId", jobId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to applications for job: $jobId", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val apps = snapshot.toObjects(JobApplication::class.java)
                    Log.d(TAG, "Job applications updated: size=${apps.size}")
                    trySend(Result.success(apps))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching job applications listener")
            listener.remove()
        }
    }

    override fun getApplicationsForFarmer(farmerId: String): Flow<Result<List<JobApplication>>> = callbackFlow {
        Log.d(TAG, "Listening to applications for farmer: $farmerId")
        val listener = firestore.collection("applications")
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to applications for farmer: $farmerId", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val apps = snapshot.toObjects(JobApplication::class.java)
                    Log.d(TAG, "Farmer applications updated: size=${apps.size}")
                    trySend(Result.success(apps))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching farmer applications listener")
            listener.remove()
        }
    }

    override fun acceptApplication(applicationId: String, jobId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Executing accept transaction: applicationId=$applicationId, jobId=$jobId")
        val appRef = firestore.collection("applications").document(applicationId)
        val jobRef = firestore.collection("jobs").document(jobId)

        firestore.runTransaction { transaction ->
            val appDoc = transaction.get(appRef)
            val jobDoc = transaction.get(jobRef)

            val labourerId = appDoc.getString("labourerId") ?: ""
            val labourerName = appDoc.getString("labourerName") ?: ""
            val farmerId = appDoc.getString("farmerId") ?: ""
            val farmerName = appDoc.getString("farmerName") ?: ""
            val jobTitle = appDoc.getString("jobTitle") ?: ""

            val workersNeeded = jobDoc.getLong("workersNeeded") ?: 1L
            val workersApplied = jobDoc.getLong("workersApplied") ?: 0L

            // 1. Update application status to ACCEPTED
            transaction.update(appRef, mapOf(
                "status" to JobApplication.STATUS_ACCEPTED,
                "updatedAt" to Date()
            ))

            // 2. Increment workersApplied on the Job document
            val newApplied = workersApplied + 1
            transaction.update(jobRef, "workersApplied", newApplied)

            // 3. If accepted worker count reaches workersNeeded, set status to FILLED
            val jobFilled = newApplied >= workersNeeded
            if (jobFilled) {
                transaction.update(jobRef, "status", "FILLED")
            }

            // 4. Create Contract document automatically
            val agreedWage = jobDoc.getDouble("wagePerDay") ?: 0.0
            val jobDate = appDoc.getDate("jobDate")
            val contractRef = firestore.collection("contracts").document()
            val contract = com.example.okalla_mitra.features.contracts.data.model.Contract(
                contractId = contractRef.id,
                jobId = jobId,
                jobTitle = jobTitle,
                farmerId = farmerId,
                labourerId = labourerId,
                farmerName = farmerName,
                labourerName = labourerName,
                agreedWage = agreedWage,
                jobDate = jobDate,
                contractStatus = com.example.okalla_mitra.features.contracts.data.model.Contract.STATUS_ACTIVE,
                createdAt = Date(),
                updatedAt = Date()
            )
            transaction.set(contractRef, contract)

            // Return data needed for notifications
            mapOf(
                "labourerId" to labourerId,
                "labourerName" to labourerName,
                "farmerId" to farmerId,
                "farmerName" to farmerName,
                "jobTitle" to jobTitle,
                "jobFilled" to jobFilled
            )
        }
        .addOnSuccessListener { resultMap ->
            Log.d(TAG, "Application accepted successfully!")

            val labourerId = resultMap["labourerId"] as? String ?: ""
            val farmerId = resultMap["farmerId"] as? String ?: ""
            val farmerName = resultMap["farmerName"] as? String ?: ""
            val jobTitle = resultMap["jobTitle"] as? String ?: ""
            val jobFilled = resultMap["jobFilled"] as? Boolean ?: false

            // Create notification for labourer: APPLICATION_ACCEPTED
            launch {
                notificationRepository.createNotification(
                    AppNotification(
                        recipientId = labourerId,
                        senderId = farmerId,
                        type = AppNotification.TYPE_APPLICATION_ACCEPTED,
                        title = "ಅರ್ಜಿ ಅಂಗೀಕೃತ! / Application Accepted!",
                        message = "$farmerName ನಿಮ್ಮ \"$jobTitle\" ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿಯನ್ನು ಅಂಗೀಕರಿಸಿದ್ದಾರೆ / $farmerName accepted your application for \"$jobTitle\""
                    )
                ).collect { /* fire and forget */ }
            }

            // If job is now filled, notify farmer
            if (jobFilled) {
                launch {
                    notificationRepository.createNotification(
                        AppNotification(
                            recipientId = farmerId,
                            senderId = farmerId,
                            type = AppNotification.TYPE_JOB_FILLED,
                            title = "ಕೆಲಸ ಭರ್ತಿ! / Job Filled!",
                            message = "ನಿಮ್ಮ \"$jobTitle\" ಕೆಲಸಕ್ಕೆ ಎಲ್ಲಾ ಕಾರ್ಮಿಕರನ್ನು ಪಡೆಯಲಾಗಿದೆ / All workers have been filled for your \"$jobTitle\" job"
                        )
                    ).collect { /* fire and forget */ }
                }
            }

            trySend(Result.success(Unit))
            close()
        }
        .addOnFailureListener {
            Log.e(TAG, "Accept transaction failed", it)
            trySend(Result.failure(it))
            close()
        }
        awaitClose()
    }

    override fun rejectApplication(applicationId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Rejecting application: $applicationId")

        // First read the application to get details for the notification
        firestore.collection("applications").document(applicationId)
            .get()
            .addOnSuccessListener { doc ->
                val labourerId = doc.getString("labourerId") ?: ""
                val farmerId = doc.getString("farmerId") ?: ""
                val farmerName = doc.getString("farmerName") ?: ""
                val jobTitle = doc.getString("jobTitle") ?: ""

                firestore.collection("applications").document(applicationId)
                    .update("status", JobApplication.STATUS_REJECTED, "updatedAt", Date())
                    .addOnSuccessListener {
                        // Create notification for labourer: APPLICATION_REJECTED
                        launch {
                            notificationRepository.createNotification(
                                AppNotification(
                                    recipientId = labourerId,
                                    senderId = farmerId,
                                    type = AppNotification.TYPE_APPLICATION_REJECTED,
                                    title = "ಅರ್ಜಿ ತಿರಸ್ಕೃತ / Application Rejected",
                                    message = "$farmerName ನಿಮ್ಮ \"$jobTitle\" ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿಯನ್ನು ತಿರಸ್ಕರಿಸಿದ್ದಾರೆ / $farmerName rejected your application for \"$jobTitle\""
                                )
                            ).collect { /* fire and forget */ }
                        }
                        trySend(Result.success(Unit))
                        close()
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "Failed to reject application", it)
                        trySend(Result.failure(it))
                        close()
                    }
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to read application for rejection notification", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun checkHasApplied(labourerId: String, jobId: String): Flow<Result<Boolean>> = callbackFlow {
        firestore.collection("applications")
            .whereEqualTo("labourerId", labourerId)
            .whereEqualTo("jobId", jobId)
            .get()
            .addOnSuccessListener { snapshot ->
                val hasApplied = snapshot != null && !snapshot.isEmpty
                trySend(Result.success(hasApplied))
                close()
            }
            .addOnFailureListener {
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }
}
