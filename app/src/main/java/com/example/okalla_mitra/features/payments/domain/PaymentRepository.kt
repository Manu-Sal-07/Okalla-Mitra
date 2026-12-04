package com.example.okalla_mitra.features.payments.domain

import com.example.okalla_mitra.features.payments.data.model.Payment
import kotlinx.coroutines.flow.Flow

interface PaymentRepository {
    fun createPayment(payment: Payment): Flow<Result<Unit>>
    fun getPaymentByContract(contractId: String): Flow<Result<Payment?>>
    fun getPaymentsForUser(userId: String): Flow<Result<List<Payment>>>
    fun updatePaymentStatus(paymentId: String, status: String, transactionId: String): Flow<Result<Unit>>
}
