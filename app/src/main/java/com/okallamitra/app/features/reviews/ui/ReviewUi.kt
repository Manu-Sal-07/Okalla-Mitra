package com.okallamitra.app.features.reviews.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.reviews.data.model.Review
import com.okallamitra.app.features.reviews.domain.ReviewRepository
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.theme.PrimaryGreen
import com.okallamitra.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

private val StarColor = Color(0xFFB8860B)

/** "★ 4.5 (3)", or "★ 4.5 (20+)" when only the newest reviews were loaded. Null when there are none. */
fun ratingSummary(reviews: List<Review>): String? {
    if (reviews.isEmpty()) return null
    val count = if (reviews.size >= ReviewRepository.LATEST) "${reviews.size}+" else "${reviews.size}"
    return "★ " + String.format(Locale.US, "%.1f", reviews.map { it.rating }.average()) + " ($count)"
}

/** A user's average rating; tap to read the reviews. Shows nothing until loaded. */
@Composable
fun RatingBadge(
    userId: String,
    color: Color = StarColor,
    viewModel: ReviewViewModel = hiltViewModel()
) {
    LaunchedEffect(userId) { viewModel.loadReviewsAbout(userId) }
    val reviews = viewModel.reviewsAbout[userId] ?: return
    val unpaidCount = reviews.count { it.unpaid }
    val summary = ratingSummary(reviews)?.let {
        if (unpaidCount == 0) it else it + " · " + tr("ಹಣ ಬಂದಿಲ್ಲ ಎಂದವರು: $unpaidCount", "$unpaidCount said not paid")
    }
    var showReviews by remember { mutableStateOf(false) }

    if (summary == null) {
        Text(tr("ಇನ್ನೂ ರೇಟಿಂಗ್ ಇಲ್ಲ", "No ratings yet"), style = MaterialTheme.typography.bodySmall, color = color)
    } else {
        Text(
            summary,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier
                .clickable(onClickLabel = tr("ವಿಮರ್ಶೆಗಳನ್ನು ನೋಡಿ", "Read reviews")) { showReviews = true }
                .minimumInteractiveComponentSize()
        )
    }
    if (showReviews) ReviewsDialog(reviews, viewModel, onDismiss = { showReviews = false })
}

@Composable
private fun ReviewsDialog(reviews: List<Review>, viewModel: ReviewViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("ವಿಮರ್ಶೆಗಳು", "Reviews")) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(reviews) { review ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stars(review.rating), color = StarColor)
                            Text(
                                review.createdAt?.let { dateFormatter.format(it) }.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (review.unpaid) {
                            Text(
                                tr("ಹಣ ಇನ್ನೂ ಬಂದಿಲ್ಲ ಎಂದು ಕಾರ್ಮಿಕರು ಹೇಳಿದ್ದಾರೆ", "The worker says they haven't been paid"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        if (review.comment.isNotBlank() || review.unpaid) {
                            if (review.comment.isNotBlank()) Text(review.comment, style = MaterialTheme.typography.bodyMedium)
                            if (review.reviewerId != viewModel.currentUserId) {
                                TextButton(
                                    onClick = {
                                        viewModel.report(review) { ok ->
                                            val message = if (ok) tr("ವರದಿ ಮಾಡಲಾಗಿದೆ. ನಾವು ಪರಿಶೀಲಿಸುತ್ತೇವೆ.", "Reported. We will look into it.")
                                            else tr("ವರದಿ ಕಳುಹಿಸಲಾಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "Couldn't send the report. Please try again.")
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) { Text(tr("ವರದಿ ಮಾಡಿ", "Report"), color = TextSecondary) }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("ಮುಚ್ಚಿ", "Close")) } }
    )
}

/** Rating form for a completed (or, for the worker, long [unpaid]) contract; becomes "You rated ★★★★☆" once sent. */
@Composable
fun RateContractSection(
    contractId: String,
    targetId: String,
    targetName: String,
    unpaid: Boolean = false,
    viewModel: ReviewViewModel = hiltViewModel()
) {
    LaunchedEffect(contractId, unpaid) { viewModel.loadMyReview(contractId, unpaid) }
    if (contractId !in viewModel.myReviews) return
    viewModel.myReviews[contractId]?.let {
        Text(
            tr("ನಿಮ್ಮ ರೇಟಿಂಗ್", "You rated") + " " + stars(it.rating),
            color = StarColor,
            fontWeight = FontWeight.Bold
        )
        return
    }

    val context = LocalContext.current
    var rating by rememberSaveable(contractId) { mutableIntStateOf(0) }
    var comment by rememberSaveable(contractId) { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(tr("$targetName ಅವರಿಗೆ ರೇಟಿಂಗ್ ನೀಡಿ", "Rate $targetName"), fontWeight = FontWeight.Bold)
        Row {
            (1..5).forEach { star ->
                IconButton(onClick = { rating = star }) {
                    Icon(
                        if (star <= rating) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = tr("5 ರಲ್ಲಿ $star ನಕ್ಷತ್ರ", "$star of 5 stars"),
                        tint = StarColor
                    )
                }
            }
        }
        OutlinedTextField(
            value = comment,
            onValueChange = { comment = it.take(Review.MAX_COMMENT) },
            label = { Text(tr("ಅನಿಸಿಕೆ (ಐಚ್ಛಿಕ)", "Comment (optional)")) },
            supportingText = {
                Text(
                    if (unpaid) tr(
                        "ಹಣ ಬಂದಿಲ್ಲ ಎಂಬ ಗುರುತಿನೊಂದಿಗೆ ಎಲ್ಲಾ ಬಳಕೆದಾರರಿಗೆ ಕಾಣಿಸುತ್ತದೆ. ಹಣ ಬಂದಿದೆ ಎಂದು ನೀವು ದೃಢೀಕರಿಸಿದಾಗ ಅಳಿಸಲಾಗುತ್ತದೆ.",
                        "Everyone using the app can see this, marked as not paid. It is removed when you confirm you were paid."
                    ) else tr("ಎಲ್ಲಾ ಬಳಕೆದಾರರಿಗೆ ಕಾಣಿಸುತ್ತದೆ", "Everyone using the app can see this")
                )
            },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                viewModel.submit(contractId, targetId, rating, comment, unpaid) { ok ->
                    val message = if (ok) tr("ಧನ್ಯವಾದಗಳು! ರೇಟಿಂಗ್ ಉಳಿಸಲಾಗಿದೆ.", "Thank you! Your rating was saved.")
                    else tr("ರೇಟಿಂಗ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "Couldn't save your rating. Please try again.")
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            },
            enabled = rating > 0 && !viewModel.isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            modifier = Modifier.fillMaxWidth()
        ) { Text(tr("ರೇಟಿಂಗ್ ಕಳುಹಿಸಿ", "Send rating")) }
    }
}

private fun stars(rating: Int): String = "★".repeat(rating) + "☆".repeat(5 - rating)
