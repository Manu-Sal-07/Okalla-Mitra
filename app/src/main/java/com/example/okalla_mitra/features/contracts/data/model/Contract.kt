package com.example.okalla_mitra.features.contracts.data.model

import java.util.Date

data class Contract(
    val contractId: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val farmerId: String = "",
    val labourerId: String = "",
    val farmerName: String = "",
    val labourerName: String = "",
    val agreedWage: Double = 0.0,
    val jobDate: Date? = null,
    val contractStatus: String = STATUS_ACTIVE,
    val farmerConfirmedCompleted: Boolean = false,
    val labourerConfirmedCompleted: Boolean = false,
    val labourerCompletionRequested: Boolean = false,
    val farmerApproved: Boolean = false,
    val paymentStatus: String = "",
    val completionRequestedAt: Date? = null,
    val farmerApprovedAt: Date? = null,
    val paidAt: Date? = null,
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val razorpayPaymentId: String = "",
    val transactionId: String = ""
) {
    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETION_REQUESTED = "COMPLETION_REQUESTED"
        const val STATUS_PAYMENT_PENDING = "PAYMENT_PENDING"
        const val STATUS_PAID = "PAID"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}
