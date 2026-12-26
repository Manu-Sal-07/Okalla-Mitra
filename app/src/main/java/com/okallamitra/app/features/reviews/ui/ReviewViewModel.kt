package com.okallamitra.app.features.reviews.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.reviews.data.model.Review
import com.okallamitra.app.features.reviews.domain.ReviewRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    private val TAG = "ReviewViewModel"

    /** Reviews about a user, by user id. No entry = not loaded (or failed), so show nothing. */
    val reviewsAbout = mutableStateMapOf<String, List<Review>>()

    /** The signed-in user's own review, by contract id. A null value = checked, not reviewed yet. */
    val myReviews = mutableStateMapOf<String, Review?>()

    var isBusy by mutableStateOf(false)
        private set

    val currentUserId: String? get() = authRepository.getCurrentUser()?.uid

    fun loadReviewsAbout(userId: String) {
        if (userId.isBlank() || userId in reviewsAbout) return
        launchLogged("load reviews") { reviewsAbout[userId] = reviewRepository.reviewsAbout(userId) }
    }

    /** [unpaid] is whether the contract is still unpaid; a "not paid" review is stale once it isn't. */
    fun loadMyReview(contractId: String, unpaid: Boolean) {
        val uid = currentUserId ?: return
        val cached = myReviews[contractId]
        if (contractId in myReviews && (cached == null || cached.unpaid == unpaid)) return
        launchLogged("load my review") { myReviews[contractId] = reviewRepository.getReview(contractId, uid) }
    }

    fun submit(contractId: String, targetId: String, rating: Int, comment: String, unpaid: Boolean, onDone: (Boolean) -> Unit) {
        val uid = currentUserId ?: return
        if (isBusy) return
        val review = Review(contractId, uid, targetId, rating, comment.trim(), unpaid)
        isBusy = true
        launchLogged("submit review", onDone = { isBusy = false; onDone(it) }) {
            reviewRepository.submit(review)
            myReviews[contractId] = review
            reviewsAbout.remove(targetId)
        }
    }

    fun report(review: Review, onDone: (Boolean) -> Unit) {
        val uid = currentUserId ?: return
        launchLogged("report review", onDone) { reviewRepository.report(review, uid) }
    }

    private fun launchLogged(what: String, onDone: (Boolean) -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            val ok = try {
                block()
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to $what", e)
                false
            }
            onDone(ok)
        }
    }
}
