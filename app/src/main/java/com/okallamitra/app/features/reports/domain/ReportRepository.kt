package com.okallamitra.app.features.reports.domain

import com.okallamitra.app.features.reports.data.model.Report

interface ReportRepository {
    /** One report per person per target; sending again replaces the earlier one. */
    suspend fun send(report: Report)
}
