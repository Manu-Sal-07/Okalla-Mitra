package com.example.okalla_mitra.features.applications.data.model

import java.util.Date

data class JobApplication(
    val applicationId: String = "",
    val jobId: String = "",
    val farmerId: String = "",
    val labourerId: String = "",
    val jobTitle: String = "",
    val farmerName: String = "",
    val labourerName: String = "",
    val farmerPhone: String = "",
    val labourerPhone: String = "",
    val jobDate: Date? = null,
    val status: String = STATUS_PENDING,
    val appliedAt: Date? = null,
    val updatedAt: Date? = null
) {
    companion object {
        /** One application per labourer per job: deterministic id makes duplicates impossible. */
        fun idFor(jobId: String, labourerId: String) = "${jobId}_${labourerId}"

        const val STATUS_PENDING = "PENDING"
        const val STATUS_ACCEPTED = "ACCEPTED"
        const val STATUS_REJECTED = "REJECTED"
        const val STATUS_WITHDRAWN = "WITHDRAWN"
    }
}
