package com.okallamitra.app.features.jobs.data.model

import java.util.Date

data class Job(
    val jobId: String = "",
    val farmerId: String = "",
    val farmerName: String = "",
    val farmerPhone: String = "",
    val title: String = "",
    val category: String = "",
    val description: String = "",
    val wagePerDay: Double = 0.0,
    val workersNeeded: Int = 0,
    val workersApplied: Int = 0,
    val district: String = "",
    val taluk: String = "",
    val village: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val jobDate: Date? = null,
    val durationDays: Int = 0,
    val createdAt: Date? = null,
    val updatedAt: Date? = null,
    val status: String = STATUS_OPEN
) {
    /** A job whose start date is before today can no longer be applied to. */
    fun isExpired(now: Date = Date()): Boolean = jobDate?.before(startOfDay(now)) ?: false

    companion object {
        fun startOfDay(d: Date): Date = java.util.Calendar.getInstance().apply {
            time = d
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time

        const val STATUS_OPEN = "OPEN"
        const val STATUS_FILLED = "FILLED"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}
