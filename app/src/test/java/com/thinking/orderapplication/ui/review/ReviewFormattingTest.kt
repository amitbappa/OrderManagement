package com.thinking.orderapplication.ui.review

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReviewFormattingTest {
    @Test
    fun `review ISO date parses safely`() {
        assertNotNull(formatReviewDate("2026-07-30T13:30:00"))
        assertNull(formatReviewDate("bad-date"))
        assertNull(formatReviewDate(null))
    }
}
