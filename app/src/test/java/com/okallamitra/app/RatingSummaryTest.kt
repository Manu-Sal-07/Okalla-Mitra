package com.okallamitra.app

import com.okallamitra.app.features.reviews.data.model.Review
import com.okallamitra.app.features.reviews.ui.ratingSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RatingSummaryTest {
    @Test
    fun `no reviews means no rating, never a made-up one`() = assertNull(ratingSummary(emptyList()))

    @Test
    fun `shows average and count`() =
        assertEquals("★ 4.5 (2)", ratingSummary(listOf(Review(rating = 5), Review(rating = 4))))

    @Test
    fun `a full page shows that there may be more`() =
        assertEquals("★ 3.0 (20+)", ratingSummary(List(20) { Review(rating = 3) }))
}
