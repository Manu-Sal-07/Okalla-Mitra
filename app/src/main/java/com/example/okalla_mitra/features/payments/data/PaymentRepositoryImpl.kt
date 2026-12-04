package com.example.okalla_mitra.features.payments.data

import android.util.Log
import com.example.okalla_mitra.features.payments.data.model.Payment
import com.example.okalla_mitra.features.payments.domain.PaymentRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Date
import javax.inject.Inject

class PaymentRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : PaymentRepository {

    private val TAG = "PaymentRepositoryImpl"
    private val COLLECTION = "payments"

    override fun createPayment(payment: Payment): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection(COLLECTION).document()
        val paymentWithId = payment.copy(paymentId = ref.id)
        Log.d(TAG, "Creating payment doc: ${ref.id} for contract: ${payment.contractId}")
        ref.set(paymentWithId)
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to create payment document", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun getPaymentByContract(contractId: String): Flow<Result<Payment?>> = callbackFlow {
        Log.d(TAG, "Fetching payment for contract: $contractId")
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo("contractId", contractId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val doc = snapshot?.documents?.firstOrNull()
                val payment = doc?.toObject(Payment::class.java)
                trySend(Result.success(payment))
            }
        awaitClose { listener.remove() }
    }

    override fun getPaymentsForUser(userId: String): Flow<Result<List<Payment>>> = callbackFlow {
        Log.d(TAG, "Listening to payments for user: $userId")
        // Farmer query:
        val farmerListener = firestore.collection(COLLECTION)
            .whereEqualTo("farmerId", userId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val payments = snapshot?.toObjects(Payment::class.java) ?: emptyList()
                trySend(Result.success(payments))
            }
        awaitClose { farmerListener.remove() }
    }

    override fun updatePaymentStatus(paymentId: String, status: String, transactionId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Updating payment status: $paymentId -> $status")
        val updates = mutableMapOf<String, Any>(
            "paymentStatus" to status,
            "transactionId" to transactionId
        )
        if (status == Payment.STATUS_SUCCESS) {
            updates["paidAt"] = Date()
        }
        firestore.collection(COLLECTION).document(paymentId)
            .update(updates)
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to update payment status: $paymentId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }
}
