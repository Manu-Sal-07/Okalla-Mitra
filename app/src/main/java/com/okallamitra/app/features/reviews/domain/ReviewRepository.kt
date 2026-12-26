package com.okallamitra.app.features.reviews.domain

import com.okallamitra.app.features.reviews.data.model.Review

interface ReviewRepository {
    suspend fun submit(review: Review)
    /** The review [reviewerId] left for this contract, or null if they haven't yet. */
    suspend fun getReview(contractId: String, reviewerId: String): Review?
    /** The newest [LATEST] reviews about a user. */
    suspend fun reviewsAbout(userId: String): List<Review>
    /** Flags a review for the admins, who look at `reports` in the Firebase console. */
    suspend fun report(review: Review, reporterId: String)

    companion object {
        // shortcut: the shown average covers the newest 20 reviews, to cap reads on the free tier;
        // use a server-maintained total once people collect more than that.
        const val LATEST = 20L
    }
}
