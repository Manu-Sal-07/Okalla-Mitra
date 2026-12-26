package com.okallamitra.app.features.reviews.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.okallamitra.app.features.reviews.data.model.Review
import com.okallamitra.app.features.reviews.domain.ReviewRepository
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class ReviewRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ReviewRepository {

    private val reviews get() = firestore.collection("reviews")

    override suspend fun submit(review: Review) {
        reviews.document(Review.idFor(review.contractId, review.reviewerId)).set(
            mapOf(
                "contractId" to review.contractId,
                "reviewerId" to review.reviewerId,
                "targetId" to review.targetId,
                "rating" to review.rating,
                "comment" to review.comment,
                "unpaid" to review.unpaid,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    override suspend fun getReview(contractId: String, reviewerId: String): Review? =
        reviews.document(Review.idFor(contractId, reviewerId)).get().await().toObject(Review::class.java)

    override suspend fun reviewsAbout(userId: String): List<Review> =
        reviews.whereEqualTo("targetId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(ReviewRepository.LATEST)
            .get().await().toObjects(Review::class.java)

    override suspend fun report(review: Review, reporterId: String) {
        val reviewId = Review.idFor(review.contractId, review.reviewerId)
        firestore.collection("reports").document("${reviewId}_$reporterId").set(
            mapOf(
                "reviewId" to reviewId,
                "reporterId" to reporterId,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
