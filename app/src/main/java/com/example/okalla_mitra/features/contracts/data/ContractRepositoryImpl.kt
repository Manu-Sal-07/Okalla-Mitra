package com.example.okalla_mitra.features.contracts.data

import android.util.Log
import com.example.okalla_mitra.features.contracts.data.model.Contract
import com.example.okalla_mitra.features.contracts.domain.ContractRepository
import com.example.okalla_mitra.features.payments.data.model.Payment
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

    override fun requestCompletion(contractId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Labourer requesting completion for contract: $contractId")
        firestore.collection(COLLECTION).document(contractId)
            .update(mapOf(
                "contractStatus" to Contract.STATUS_COMPLETION_REQUESTED,
                "labourerCompletionRequested" to true,
                "completionRequestedAt" to Date(),
                "updatedAt" to Date()
            ))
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
                throw Exception("Contract does not exist")
            }
            
            val agreedWage = snapshot.getDouble("agreedWage") ?: 0.0
            val farmerId = snapshot.getString("farmerId") ?: ""
            val labourerId = snapshot.getString("labourerId") ?: ""
            val jobId = snapshot.getString("jobId") ?: ""
            
            // Update contract fields
            transaction.update(contractRef, mapOf(
                "contractStatus" to Contract.STATUS_PAYMENT_PENDING,
                "farmerApproved" to true,
                "paymentStatus" to Payment.STATUS_PENDING,
                "farmerApprovedAt" to Date(),
                "updatedAt" to Date()
            ))
            
            // Atomically initialize Payment doc
            val paymentRef = firestore.collection("payments").document()
            val payment = Payment(
                paymentId = paymentRef.id,
                contractId = contractId,
                jobId = jobId,
                farmerId = farmerId,
                labourerId = labourerId,
                amount = agreedWage,
                paymentStatus = Payment.STATUS_PENDING,
                createdAt = Date()
            )
            transaction.set(paymentRef, payment)
            Log.d(TAG, "Atomically created payment record: ${paymentRef.id} for contract: $contractId")
        }
        .addOnSuccessListener {
            Log.d("RazorpayCheckout", "PAYMENT_STEP_2 = Payment document created")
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

    override fun completePaymentAndContract(contractId: String, transactionId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Completing payment and contract: contractId=$contractId")
        firestore.collection("payments")
            .whereEqualTo("contractId", contractId)
            .whereEqualTo("paymentStatus", Payment.STATUS_PENDING)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val paymentDoc = querySnapshot.documents.firstOrNull()
                if (paymentDoc == null) {
                    trySend(Result.failure(Exception("No pending payment found for contract $contractId")))
                    close()
                    return@addOnSuccessListener
                }
                val paymentId = paymentDoc.id
                val contractRef = firestore.collection(COLLECTION).document(contractId)
                val paymentRef = firestore.collection("payments").document(paymentId)
                
                firestore.runTransaction { transaction ->
                    // 1. Update Payment status to SUCCESS
                    transaction.update(paymentRef, mapOf(
                        "paymentStatus" to Payment.STATUS_SUCCESS,
                        "razorpayPaymentId" to transactionId,
                        "transactionId" to transactionId,
                        "paidAt" to Date()
                    ))
                    
                    // 2. Transition Contract to PAID then COMPLETED
                    transaction.update(contractRef, mapOf(
                        "paymentStatus" to "PAID",
                        "contractStatus" to Contract.STATUS_PAID,
                        "razorpayPaymentId" to transactionId,
                        "transactionId" to transactionId,
                        "paidAt" to Date(),
                        "updatedAt" to Date()
                    ))
                    
                    // Set directly to COMPLETED to link work completion with payment confirmation
                    transaction.update(contractRef, "contractStatus", Contract.STATUS_COMPLETED)
                }
                .addOnSuccessListener {
                    Log.d("RazorpayCheckout", "PAYMENT_STEP_6 = Firestore Updated (Payment Success & Contract Completed)")
                    trySend(Result.success(Unit))
                    close()
                }
                .addOnFailureListener {
                    Log.e(TAG, "Failed transaction to complete payment & contract", it)
                    trySend(Result.failure(it))
                    close()
                }
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to query pending payment for contract: $contractId", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun failPayment(contractId: String, failureReason: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Recording failed payment for contract: $contractId, reason: $failureReason")
        firestore.collection("payments")
            .whereEqualTo("contractId", contractId)
            .whereEqualTo("paymentStatus", Payment.STATUS_PENDING)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val paymentDoc = querySnapshot.documents.firstOrNull()
                val contractRef = firestore.collection(COLLECTION).document(contractId)
                
                if (paymentDoc == null) {
                    contractRef.update(mapOf(
                        "paymentStatus" to "FAILED",
                        "updatedAt" to Date()
                    ))
                    .addOnSuccessListener {
                        Log.d("RazorpayCheckout", "PAYMENT_STEP_6 = Firestore Updated (Payment Failure Recorded)")
                        trySend(Result.success(Unit))
                        close()
                    }
                    .addOnFailureListener {
                        trySend(Result.failure(it))
                        close()
                    }
                    return@addOnSuccessListener
                }
                
                val paymentId = paymentDoc.id
                val paymentRef = firestore.collection("payments").document(paymentId)
                
                firestore.runTransaction { transaction ->
                    transaction.update(paymentRef, mapOf(
                        "paymentStatus" to Payment.STATUS_FAILED,
                        "failureReason" to failureReason
                    ))
                    transaction.update(contractRef, mapOf(
                        "paymentStatus" to "FAILED",
                        "updatedAt" to Date()
                    ))
                }
                .addOnSuccessListener {
                    Log.d("RazorpayCheckout", "PAYMENT_STEP_6 = Firestore Updated (Payment Failure Recorded)")
                    trySend(Result.success(Unit))
                    close()
                }
                .addOnFailureListener {
                    trySend(Result.failure(it))
                    close()
                }
            }
            .addOnFailureListener {
                trySend(Result.failure(it))
                close()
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
