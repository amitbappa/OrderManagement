package com.thinking.orderapplication.ui.notifications

import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationFormattingTest {
    private val now = Instant.parse("2026-09-20T12:00:00Z")

    @Test
    fun recentUpdateUsesReadableRelativeTime() {
        assertEquals(
            "5 min ago",
            formatUpdateTime("2026-09-20T11:55:00Z", now, ZoneOffset.UTC),
        )
    }

    @Test
    fun localBackendTimestampIsAccepted() {
        assertEquals(
            "2 hr ago",
            formatUpdateTime("2026-09-20T10:00:00", now, ZoneOffset.UTC),
        )
    }

    @Test
    fun malformedTimestampDoesNotLeakTechnicalValue() {
        assertEquals("Recently", formatUpdateTime("not-a-date", now, ZoneOffset.UTC))
    }
}
