package com.okallamitra.app.features.reviews.data.model

import java.util.Date

/** One side's rating of the other after a completed contract. Ratings can't be edited. */
data class Review(
    val contractId: String = "",
    val reviewerId: String = "",
    val targetId: String = "",
    val rating: Int = 0,
    val comment: String = "",
    val createdAt: Date? = null
) {
    companion object {
        const val MAX_COMMENT = 300

        /** One review per person per contract: the deterministic id makes duplicates impossible. */
        fun idFor(contractId: String, reviewerId: String) = "${contractId}_$reviewerId"
    }
}
