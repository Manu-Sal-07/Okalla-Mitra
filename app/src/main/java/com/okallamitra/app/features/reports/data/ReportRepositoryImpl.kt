package com.okallamitra.app.features.reports.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.domain.ReportRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ReportRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ReportRepository {

    override suspend fun send(report: Report) {
        firestore.collection("reports")
            .document("${report.targetType}_${report.targetId}_${report.reporterId}")
            .set(
                mapOf(
                    "targetType" to report.targetType,
                    "targetId" to report.targetId,
                    "reporterId" to report.reporterId,
                    "reason" to report.reason,
                    "details" to report.details,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }
}
