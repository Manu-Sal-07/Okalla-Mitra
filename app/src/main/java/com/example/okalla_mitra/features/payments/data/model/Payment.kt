package com.example.okalla_mitra.features.payments.data.model

import java.util.Date

data class Payment(
    val paymentId: String = "",
    val contractId: String = "",
    val jobId: String = "",
    val farmerId: String = "",
    val labourerId: String = "",
    val amount: Double = 0.0,
    val razorpayPaymentId: String = "",
    val paymentStatus: String = STATUS_PENDING,
    val failureReason: String = "",
    val paidAt: Date? = null,
    val createdAt: Date = Date(),
    val transactionId: String = "" // Keep for backwards compatibility
) {
    companion object {
        const val STATUS_PENDING = "PENDING"
        const val STATUS_SUCCESS = "SUCCESS"
        const val STATUS_FAILED = "FAILED"
    }
}
