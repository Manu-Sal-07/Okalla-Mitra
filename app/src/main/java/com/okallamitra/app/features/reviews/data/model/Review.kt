package com.okallamitra.app.features.reviews.data.model

import java.util.Date

/** One side's rating of the other after a completed contract, or a worker's of a farmer who hasn't paid. */
data class Review(
    val contractId: String = "",
    val reviewerId: String = "",
    val targetId: String = "",
    val rating: Int = 0,
    val comment: String = "",
    /** Left while the worker was still waiting for payment. Removed when they confirm receipt. */
    val unpaid: Boolean = false,
    val createdAt: Date? = null
) {
    companion object {
        const val MAX_COMMENT = 300

        /** One review per person per contract: the deterministic id makes duplicates impossible. */
        fun idFor(contractId: String, reviewerId: String) = "${contractId}_$reviewerId"
    }
}
