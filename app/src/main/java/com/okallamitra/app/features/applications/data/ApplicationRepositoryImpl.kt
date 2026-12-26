package com.okallamitra.app.features.applications.data

import com.okallamitra.app.i18n.tr
import android.util.Log
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.domain.ApplicationRepository
import com.okallamitra.app.features.notifications.data.model.AppNotification
import com.okallamitra.app.features.notifications.domain.NotificationRepository
import com.okallamitra.app.features.jobs.data.model.Job
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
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

    /** Rules refuse blocked pairs. The message stays vague so nobody learns they were blocked. */
    private fun orNotAllowed(e: Exception, message: String): Exception =
        if ((e as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) Exception(message, e) else e

    override fun applyForJob(application: JobApplication): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection("applications")
            .document(JobApplication.idFor(application.jobId, application.labourerId))
        val appWithId = application.copy(applicationId = ref.id, appliedAt = Date(), updatedAt = Date())

        firestore.runTransaction { tx ->
            if (tx.get(ref).exists()) {
                throw IllegalStateException(tr("ಈಗಾಗಲೇ ಅರ್ಜಿ ಸಲ್ಲಿಸಲಾಗಿದೆ", "You have already applied to this job"))
            }
            tx.set(ref, appWithId)
        }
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
                trySend(Result.failure(orNotAllowed(it, tr("ಈ ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಹಾಕಲು ಸಾಧ್ಯವಿಲ್ಲ", "You can't apply to this job"))))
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
        val farmerId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        val listener = firestore.collection("applications")
            .whereEqualTo("jobId", jobId)
            .whereEqualTo("farmerId", farmerId) // required so security rules can authorize the query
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

            // Guards: only a PENDING application on an OPEN job with free slots can be accepted.
            if (!appDoc.exists() || !jobDoc.exists()) {
                throw IllegalStateException(tr("ಅರ್ಜಿ ಅಥವಾ ಕೆಲಸ ಕಂಡುಬಂದಿಲ್ಲ", "Application or job no longer exists"))
            }
            if (appDoc.getString("status") != JobApplication.STATUS_PENDING) {
                throw IllegalStateException(tr("ಈ ಅರ್ಜಿ ಈಗಾಗಲೇ ನಿರ್ಧರಿಸಲಾಗಿದೆ", "This application was already handled"))
            }
            if (jobDoc.getString("status") != Job.STATUS_OPEN || workersApplied >= workersNeeded) {
                throw IllegalStateException(tr("ಈ ಕೆಲಸ ಈಗಾಗಲೇ ಭರ್ತಿಯಾಗಿದೆ", "This job is already filled"))
            }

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
                transaction.update(jobRef, "status", Job.STATUS_FILLED)
            }

            // 4. Create Contract document automatically
            val agreedWage = jobDoc.getDouble("wagePerDay") ?: 0.0
            val durationDays = (jobDoc.getLong("durationDays") ?: 1L).toInt().coerceAtLeast(1)
            val jobDate = appDoc.getDate("jobDate")
            // Contract id == application id, so one acceptance can never create two contracts.
            val contractRef = firestore.collection("contracts").document(applicationId)
            val contract = com.okallamitra.app.features.contracts.data.model.Contract(
                contractId = contractRef.id,
                jobId = jobId,
                jobTitle = jobTitle,
                farmerId = farmerId,
                labourerId = labourerId,
                farmerName = farmerName,
                labourerName = labourerName,
                agreedWage = agreedWage,
                durationDays = durationDays,
                totalAmount = agreedWage * durationDays,
                jobDate = jobDate,
                contractStatus = com.okallamitra.app.features.contracts.data.model.Contract.STATUS_ACTIVE,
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
            trySend(Result.failure(orNotAllowed(it, tr("ಈ ಕಾರ್ಮಿಕರನ್ನು ನೇಮಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ", "You can't hire this worker"))))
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

                if (doc.getString("status") != JobApplication.STATUS_PENDING) {
                    trySend(Result.failure(IllegalStateException(tr("ಈ ಅರ್ಜಿ ಈಗಾಗಲೇ ನಿರ್ಧರಿಸಲಾಗಿದೆ", "This application was already handled"))))
                    close()
                    return@addOnSuccessListener
                }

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

    override fun withdrawApplication(applicationId: String): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection("applications").document(applicationId)
        firestore.runTransaction { tx ->
            val status = tx.get(ref).getString("status")
            if (status != JobApplication.STATUS_PENDING) {
                throw IllegalStateException(tr("ಈ ಅರ್ಜಿಯನ್ನು ಈಗ ಹಿಂಪಡೆಯಲು ಸಾಧ್ಯವಿಲ್ಲ", "This application can no longer be withdrawn"))
            }
            tx.update(ref, mapOf("status" to JobApplication.STATUS_WITHDRAWN, "updatedAt" to Date()))
        }
            .addOnSuccessListener { trySend(Result.success(Unit)); close() }
            .addOnFailureListener {
                Log.e(TAG, "Failed to withdraw application $applicationId", it)
                trySend(Result.failure(it)); close()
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
