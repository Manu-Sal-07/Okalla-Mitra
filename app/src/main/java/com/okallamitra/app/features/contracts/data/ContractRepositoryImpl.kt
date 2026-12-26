package com.okallamitra.app.features.contracts.data

import com.okallamitra.app.i18n.tr
import android.util.Log
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.contracts.domain.ContractRepository
import com.okallamitra.app.features.payments.data.model.Payment
import com.okallamitra.app.features.reviews.data.model.Review
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Date
import javax.inject.Inject

class ContractRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ContractRepository {

    private val TAG = "ContractRepositoryImpl"
    private val COLLECTION = "contracts"

    override fun createContract(contract: Contract): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection(COLLECTION).document()
        val contractWithId = contract.copy(
            contractId = ref.id,
            createdAt = Date(),
            updatedAt = Date()
        )
        Log.d(TAG, "Creating contract doc: ${ref.id}")
        ref.set(contractWithId)
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to create contract doc", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun getContractsForFarmer(farmerId: String): Flow<Result<List<Contract>>> = callbackFlow {
        Log.d(TAG, "Listening to contracts for farmer: $farmerId")
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo("farmerId", farmerId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Contract::class.java) ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    override fun getContractsForLabourer(labourerId: String): Flow<Result<List<Contract>>> = callbackFlow {
        Log.d(TAG, "Listening to contracts for labourer: $labourerId")
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo("labourerId", labourerId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val list = snapshot?.toObjects(Contract::class.java) ?: emptyList()
                trySend(Result.success(list))
            }
        awaitClose { listener.remove() }
    }

    override fun getContractById(contractId: String): Flow<Result<Contract?>> = callbackFlow {
        Log.d(TAG, "Fetching contract: $contractId")
        val listener = firestore.collection(COLLECTION).document(contractId)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val contract = snapshot?.toObject(Contract::class.java)
                trySend(Result.success(contract))
            }
        awaitClose { listener.remove() }
    }

    override fun requestCompletion(contractId: String, firstRequest: Boolean): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Labourer requesting completion for contract: $contractId")
        firestore.collection(COLLECTION).document(contractId)
            .update(buildMap<String, Any> {
                put("contractStatus", Contract.STATUS_COMPLETION_REQUESTED)
                put("labourerCompletionRequested", true)
                put("completionRequestedAt", Date())
                put("updatedAt", Date())
                // Set once: the farmer can't restart the unpaid clock by rejecting.
                if (firstRequest) put("workDoneAt", FieldValue.serverTimestamp())
            })
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to request completion for contract: $contractId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun approveCompletion(contractId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Farmer approving completion and initiating payment for contract: $contractId")
        val contractRef = firestore.collection(COLLECTION).document(contractId)
        
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(contractRef)
            if (!snapshot.exists()) {
                throw Exception(tr("ಒಪ್ಪಂದ ಕಂಡುಬಂದಿಲ್ಲ", "Contract does not exist"))
            }
            
            val contract = snapshot.toObject(Contract::class.java)
                ?: throw IllegalStateException(tr("ಒಪ್ಪಂದ ಕಂಡುಬಂದಿಲ್ಲ", "Contract does not exist"))
            if (contract.contractStatus != Contract.STATUS_COMPLETION_REQUESTED) {
                throw IllegalStateException(tr("ಕಾರ್ಮಿಕರು ಇನ್ನೂ ಕೆಲಸ ಮುಗಿಸಿಲ್ಲ", "The worker hasn't requested completion"))
            }
            val amountDue = contract.payableAmount()
            val farmerId = snapshot.getString("farmerId") ?: ""
            val labourerId = snapshot.getString("labourerId") ?: ""
            val jobId = snapshot.getString("jobId") ?: ""
            
            // Update contract fields
            transaction.update(contractRef, mapOf(
                "contractStatus" to Contract.STATUS_PAYMENT_PENDING,
                "farmerApproved" to true,
                "paymentStatus" to Contract.PAYMENT_PENDING,
                "farmerApprovedAt" to Date(),
                "updatedAt" to Date()
            ))
            
            // Atomically initialize Payment doc
            // Payment id == contract id: one ledger entry per contract.
            val paymentRef = firestore.collection("payments").document(contractId)
            val payment = Payment(
                paymentId = paymentRef.id,
                contractId = contractId,
                jobId = jobId,
                farmerId = farmerId,
                labourerId = labourerId,
                amount = amountDue,
                paymentStatus = Payment.STATUS_PENDING,
                createdAt = Date()
            )
            transaction.set(paymentRef, payment)
            Log.d(TAG, "Atomically created payment record: ${paymentRef.id} for contract: $contractId")
        }
        .addOnSuccessListener {
            trySend(Result.success(Unit))
            close()
        }
        .addOnFailureListener {
            Log.e(TAG, "Failed transaction to approve completion", it)
            trySend(Result.failure(it))
            close()
        }
        awaitClose()
    }

    override fun rejectCompletionRequest(contractId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Farmer rejecting completion request for contract: $contractId")
        firestore.collection(COLLECTION).document(contractId)
            .update(mapOf(
                "contractStatus" to Contract.STATUS_ACTIVE,
                "labourerCompletionRequested" to false,
                "completionRequestedAt" to null,
                "updatedAt" to Date()
            ))
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to reject completion request for contract: $contractId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun markPaid(contractId: String, method: String, reference: String): Flow<Result<Unit>> = callbackFlow {
        val contractRef = firestore.collection(COLLECTION).document(contractId)
        val paymentRef = firestore.collection("payments").document(contractId)
        firestore.runTransaction { tx ->
            val contract = tx.get(contractRef).toObject(Contract::class.java)
                ?: throw IllegalStateException(tr("ಒಪ್ಪಂದ ಕಂಡುಬಂದಿಲ್ಲ", "Contract does not exist"))
            if (contract.contractStatus != Contract.STATUS_PAYMENT_PENDING) {
                throw IllegalStateException(tr("ಪಾವತಿ ಈಗ ಸಾಧ್ಯವಿಲ್ಲ", "Payment can't be recorded in the current state"))
            }
            val now = Date()
            tx.update(contractRef, mapOf(
                "contractStatus" to Contract.STATUS_PAID,
                "paymentStatus" to Contract.PAYMENT_MARKED_PAID,
                "paymentMethod" to method,
                "transactionId" to reference,
                "paidAt" to now,
                "updatedAt" to now
            ))
            tx.set(paymentRef, mapOf(
                "paymentStatus" to Contract.PAYMENT_MARKED_PAID,
                "paymentMethod" to method,
                "transactionId" to reference,
                "paidAt" to now
            ), com.google.firebase.firestore.SetOptions.merge())
        }
            .addOnSuccessListener { trySend(Result.success(Unit)); close() }
            .addOnFailureListener {
                Log.e(TAG, "markPaid failed for $contractId", it)
                trySend(Result.failure(it)); close()
            }
        awaitClose()
    }

    override fun confirmPaymentReceived(contractId: String): Flow<Result<Unit>> = callbackFlow {
        val contractRef = firestore.collection(COLLECTION).document(contractId)
        val paymentRef = firestore.collection("payments").document(contractId)
        firestore.runTransaction { tx ->
            val contract = tx.get(contractRef).toObject(Contract::class.java)
                ?: throw IllegalStateException(tr("ಒಪ್ಪಂದ ಕಂಡುಬಂದಿಲ್ಲ", "Contract does not exist"))
            if (contract.contractStatus != Contract.STATUS_PAID) {
                throw IllegalStateException(tr("ಪಾವತಿ ಇನ್ನೂ ದಾಖಲಾಗಿಲ್ಲ", "The farmer hasn't recorded a payment yet"))
            }
            // Paid after all: drop the worker's "not paid" review, so they can rate again.
            val reviewRef = firestore.collection("reviews")
                .document(Review.idFor(contractId, contract.labourerId))
            if (tx.get(reviewRef).getBoolean("unpaid") == true) tx.delete(reviewRef)
            val now = Date()
            tx.update(contractRef, mapOf(
                "contractStatus" to Contract.STATUS_COMPLETED,
                "paymentStatus" to Contract.PAYMENT_CONFIRMED,
                "labourerConfirmedCompleted" to true,
                "paymentConfirmedAt" to now,
                "updatedAt" to now
            ))
            tx.set(paymentRef, mapOf("paymentStatus" to Contract.PAYMENT_CONFIRMED),
                com.google.firebase.firestore.SetOptions.merge())
        }
            .addOnSuccessListener { trySend(Result.success(Unit)); close() }
            .addOnFailureListener {
                Log.e(TAG, "confirmPaymentReceived failed for $contractId", it)
                trySend(Result.failure(it)); close()
            }
        awaitClose()
    }

    override fun disputePayment(contractId: String): Flow<Result<Unit>> = callbackFlow {
        val contractRef = firestore.collection(COLLECTION).document(contractId)
        val paymentRef = firestore.collection("payments").document(contractId)
        firestore.runTransaction { tx ->
            val contract = tx.get(contractRef).toObject(Contract::class.java)
                ?: throw IllegalStateException(tr("ಒಪ್ಪಂದ ಕಂಡುಬಂದಿಲ್ಲ", "Contract does not exist"))
            if (contract.contractStatus != Contract.STATUS_PAID) {
                throw IllegalStateException(tr("ಈಗ ದೂರು ನೀಡಲು ಪಾವತಿ ಇಲ್ಲ", "Nothing to dispute"))
            }
            tx.update(contractRef, mapOf(
                "contractStatus" to Contract.STATUS_PAYMENT_PENDING,
                "paymentStatus" to Contract.PAYMENT_DISPUTED,
                "updatedAt" to Date()
            ))
            tx.set(paymentRef, mapOf("paymentStatus" to Contract.PAYMENT_DISPUTED),
                com.google.firebase.firestore.SetOptions.merge())
        }
            .addOnSuccessListener { trySend(Result.success(Unit)); close() }
            .addOnFailureListener {
                Log.e(TAG, "disputePayment failed for $contractId", it)
                trySend(Result.failure(it)); close()
            }
        awaitClose()
    }

    override fun updateContractStatus(contractId: String, status: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Updating contract status: $contractId -> $status")
        firestore.collection(COLLECTION).document(contractId)
            .update("contractStatus", status, "updatedAt", Date())
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to update contract status: $contractId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }
}
