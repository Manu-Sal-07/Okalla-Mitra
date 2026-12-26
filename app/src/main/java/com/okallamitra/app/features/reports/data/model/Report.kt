package com.okallamitra.app.features.reports.data.model

/** Something a user flagged for the admins, who read `reports` in the Firebase console. */
data class Report(
    val targetType: String,
    val targetId: String,
    val reporterId: String,
    val reason: String,
    val details: String
) {
    companion object {
        // targetType values. firestore.rules has the same list.
        const val TYPE_JOB = "job"
        const val TYPE_USER = "user"
        const val TYPE_REVIEW = "review"

        // reason values. firestore.rules has the same list.
        const val REASON_FRAUD = "FRAUD"
        const val REASON_ABUSE = "ABUSE"
        const val REASON_FALSE_INFO = "FALSE_INFO"
        const val REASON_UNDERAGE = "UNDERAGE"
        const val REASON_OTHER = "OTHER"

        const val MAX_DETAILS = 300
    }
}
