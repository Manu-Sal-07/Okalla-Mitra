package com.okallamitra.app.features.account.data

import com.okallamitra.app.i18n.tr
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.okallamitra.app.features.account.domain.AccountRepository
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.jobs.data.model.Job
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * Client-side account deletion (works on the free Spark plan; no Cloud Functions needed).
 *
 * Deleted: login, users/{uid}, farmers|labourers/{uid}, jobs with nobody hired (others are
 * cancelled), applications on either side, notifications, reviews and reports they wrote,
 * their list of blocked people, FCM token.
 * Kept (disclosed in the privacy policy): completed contracts and payment records, which the
 * other party relies on, and reviews other people wrote about them.
 */
class AccountRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) : AccountRepository {

    private fun uid(): String = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

    override fun currentPhoneNumber(): String? = auth.currentUser?.phoneNumber

    override fun needsRecentLogin(): Boolean {
        val last = auth.currentUser?.metadata?.lastSignInTimestamp ?: return true
        // Firebase asks for re-authentication after ~5 minutes; stay safely inside that window.
        return System.currentTimeMillis() - last > RECENT_LOGIN_WINDOW_MS
    }

    override suspend fun reauthenticate(credential: PhoneAuthCredential) {
        val user = auth.currentUser ?: throw IllegalStateException("Not signed in")
        user.reauthenticate(credential).await()
    }

    override suspend fun openContractCount(): Int {
        val uid = uid()
        val settled = setOf(Contract.STATUS_COMPLETED, Contract.STATUS_CANCELLED)
        val asFarmer = firestore.collection("contracts").whereEqualTo("farmerId", uid).get().await()
        val asLabourer = firestore.collection("contracts").whereEqualTo("labourerId", uid).get().await()
        return (asFarmer.documents + asLabourer.documents)
            .count { it.getString("contractStatus") !in settled }
    }

    override suspend fun deleteAccount() {
        val uid = uid()
        check(openContractCount() == 0) { tr("ಮೊದಲು ಬಾಕಿ ಒಪ್ಪಂದಗಳನ್ನು ಪೂರ್ಣಗೊಳಿಸಿ.", "Finish or settle your open contracts first.") }

        val deletes = mutableListOf<DocumentReference>()

        // Jobs: delete if nobody was hired, otherwise close them so hired workers keep a record.
        val jobs = firestore.collection("jobs").whereEqualTo("farmerId", uid).get().await()
        val toCancel = mutableListOf<DocumentReference>()
        jobs.documents.forEach { doc ->
            val hired = doc.getLong("workersApplied") ?: 0L
            if (hired == 0L) deletes += doc.reference
            else if (doc.getString("status") == Job.STATUS_OPEN) toCancel += doc.reference
        }

        // Applications on both sides, and the user's alerts.
        listOf("labourerId", "farmerId").forEach { field ->
            deletes += firestore.collection("applications").whereEqualTo(field, uid).get().await()
                .documents.map { it.reference }
        }
        deletes += firestore.collection("notifications").whereEqualTo("recipientId", uid).get().await()
            .documents.map { it.reference }

        listOf("reviews" to "reviewerId", "reports" to "reporterId", "blocks" to "blockerId").forEach { (collection, field) ->
            deletes += firestore.collection(collection).whereEqualTo(field, uid).get().await()
                .documents.map { it.reference }
        }

        // Profiles last among data docs (rules look up the user's role while deleting jobs).
        deletes += firestore.collection("farmers").document(uid)
        deletes += firestore.collection("labourers").document(uid)

        // Firestore batches hold at most 500 writes.
        toCancel.chunked(BATCH_LIMIT).forEach { chunk ->
            firestore.batch().apply {
                chunk.forEach { update(it, mapOf("status" to Job.STATUS_CANCELLED, "updatedAt" to java.util.Date())) }
            }.commit().await()
        }
        deletes.chunked(BATCH_LIMIT).forEach { chunk ->
            firestore.batch().apply { chunk.forEach { delete(it) } }.commit().await()
        }

        // Stop pushes to this device, then remove the user doc and finally the login.
        runCatching { FirebaseMessaging.getInstance().deleteToken().await() }
        firestore.collection("users").document(uid).delete().await()
        auth.currentUser?.delete()?.await()
        auth.signOut()
    }

    private companion object {
        const val BATCH_LIMIT = 450
        const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L
    }
}
