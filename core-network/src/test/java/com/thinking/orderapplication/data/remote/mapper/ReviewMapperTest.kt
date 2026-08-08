package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.ProductReviewSummaryResponseDto
import com.thinking.orderapplication.data.remote.dto.ReviewResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewMapperTest {
    @Test
    fun `review summary maps backend rating reviewer dates and optional comment`() {
        val summary = ProductReviewSummaryResponseDto(
            productId = 5,
            averageRating = 4.5,
            reviewCount = 1,
            reviews = listOf(
                ReviewResponseDto(
                    7,
                    5,
                    2,
                    "Amit",
                    5,
                    null,
                    "2026-07-30T13:30:00",
                    "2026-07-31T13:30:00",
                ),
            ),
        ).toDomain()

        assertEquals(4.5, summary.averageRating, 0.0)
        assertEquals(1L, summary.reviewCount)
        assertEquals("Amit", summary.reviews.single().userName)
        assertEquals(5, summary.reviews.single().rating)
        assertNull(summary.reviews.single().comment)
        assertEquals("2026-07-31T13:30:00", summary.reviews.single().updatedAt)
    }
}
