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
    val agreedWage: Double = 0.0,          // per day
    val durationDays: Int = 1,
    val totalAmount: Double = 0.0,         // agreedWage x durationDays; what the farmer owes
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
    val razorpayPaymentId: String = "",   // legacy (Razorpay removed in v0.2)
    val transactionId: String = "",       // UPI reference number entered by farmer (optional)
    val paymentMethod: String = "",       // UPI or CASH
    val paymentConfirmedAt: Date? = null  // labourer confirmed money received
) {
    /** Amount payable, tolerant of contracts created before totalAmount existed. */
    fun payableAmount(): Double = if (totalAmount > 0) totalAmount else agreedWage * durationDays.coerceAtLeast(1)

    companion object {
        const val STATUS_ACTIVE = "ACTIVE"
        const val STATUS_COMPLETION_REQUESTED = "COMPLETION_REQUESTED"
        const val STATUS_PAYMENT_PENDING = "PAYMENT_PENDING"
        const val STATUS_PAID = "PAID"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_CANCELLED = "CANCELLED"

        // paymentStatus values. Settlement is farmer -> labourer directly (UPI/cash);
        // the app records it and the labourer confirms receipt.
        const val PAYMENT_PENDING = "PENDING"
        const val PAYMENT_MARKED_PAID = "MARKED_PAID"
        const val PAYMENT_CONFIRMED = "CONFIRMED"
        const val PAYMENT_DISPUTED = "DISPUTED"

        const val METHOD_UPI = "UPI"
        const val METHOD_CASH = "CASH"
    }
}
