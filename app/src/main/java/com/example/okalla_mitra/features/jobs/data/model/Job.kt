package com.example.okalla_mitra.features.jobs.data.model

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
    companion object {
        const val STATUS_OPEN = "OPEN"
        const val STATUS_FILLED = "FILLED"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}
