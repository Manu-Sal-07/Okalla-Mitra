package com.okallamitra.app.features.contracts.data.model

import java.util.Date
import java.util.concurrent.TimeUnit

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
    val workDoneAt: Date? = null,          // first completion request (server time); survives rejection
    val farmerApprovedAt: Date? = null,
    val paidAt: Date? = null,
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val razorpayPaymentId: String = "",   // legacy (Razorpay removed in v0.2)
    val transactionId: String = "",       // UPI reference number entered by farmer (optional)
    val paymentMethod: String = "",       // UPI, CASH or RAZORPAY_TEST
    val paymentConfirmedAt: Date? = null  // labourer confirmed money received
) {
    /** Amount payable, tolerant of contracts created before totalAmount existed. */
    fun payableAmount(): Double = if (totalAmount > 0) totalAmount else agreedWage * durationDays.coerceAtLeast(1)

    /** Finished stages of the four: work, approval, payment, receipt. */
    fun stagesDone(): Int = when (contractStatus) {
        STATUS_COMPLETION_REQUESTED -> 1
        STATUS_PAYMENT_PENDING -> 2
        STATUS_PAID -> 3
        STATUS_COMPLETED -> 4
        else -> 0
    }

    /** True when the contract can't move on until this side acts. */
    fun isWaitingFor(farmer: Boolean): Boolean = when (contractStatus) {
        STATUS_COMPLETION_REQUESTED, STATUS_PAYMENT_PENDING -> farmer
        STATUS_ACTIVE, STATUS_PAID -> !farmer
        else -> false
    }

    /**
     * When the worker may rate a farmer who hasn't paid; null if that doesn't apply.
     * firestore.rules enforces the same dates. ACTIVE counts because rejecting a request returns
     * the contract there. PAID doesn't: the worker first says whether the money arrived.
     */
    fun unpaidRatingFrom(): Date? {
        if (contractStatus !in listOf(STATUS_ACTIVE, STATUS_COMPLETION_REQUESTED, STATUS_PAYMENT_PENDING)) return null
        val requested = workDoneAt?.time ?: return null
        val jobEnd = jobDate?.let { it.time + TimeUnit.DAYS.toMillis(durationDays.toLong()) } ?: requested
        return Date(maxOf(requested, jobEnd) + TimeUnit.DAYS.toMillis(UNPAID_WAIT_DAYS))
    }

    companion object {
        const val UNPAID_WAIT_DAYS = 7L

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
        const val METHOD_TEST = "RAZORPAY_TEST"   // written by functions/razorpay.js; no real money moves
    }
}
