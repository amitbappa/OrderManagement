package com.thinking.orderapplication.ui.common

import com.thinking.orderapplication.domain.model.*
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class StoreAvailabilityPresentationTest {
    @Test fun `open legacy store with no schedule never says closed today`() {
        val status = availability(true, StoreAvailabilityReason.AVAILABLE)
        assertEquals("Open", status.statusLabel())
        assertEquals("No opening hours listed for today", status.scheduleLabel())
    }
    @Test fun `closed and manual closure remain unavailable even during scheduled hours`() {
        for (reason in listOf(StoreAvailabilityReason.OUTSIDE_BUSINESS_HOURS, StoreAvailabilityReason.MANUALLY_CLOSED, StoreAvailabilityReason.SPECIAL_CLOSURE)) {
            val status = availability(false, reason).copy(currentDayHours = listOf(BusinessHourInterval("09:00", "23:00", false)))
            assertEquals("Store is closed", status.statusLabel())
            assertTrue(status.scheduleLabel().startsWith("Scheduled today"))
            assertFalse(status.scheduleLabel().contains("Open now"))
        }
    }
    @Test fun `pause preserves backend message without inferring scheduled reopening`() {
        val status = availability(false, StoreAvailabilityReason.TEMPORARILY_UNAVAILABLE)
            .copy(customerMessage = "Ordering paused until 18:00", nextOpenAt = "2026-10-20T03:30:00Z")
        assertEquals("Ordering paused until 18:00", status.statusLabel())
    }
    @Test fun `overnight interval is schedule information in merchant timezone`() {
        val status = availability(true, StoreAvailabilityReason.AVAILABLE)
            .copy(currentDayHours = listOf(BusinessHourInterval("22:00", "02:00", true)))
        assertEquals("Open", status.statusLabel())
        assertEquals("Scheduled today (Asia/Kolkata): 22:00–02:00 (next day)", status.scheduleLabel())
    }
    @Test fun `next opening uses backend instant and merchant timezone rather than device timezone`() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.US)
            assertEquals("Closed · Opens Tue 9:00 AM", availability(false, StoreAvailabilityReason.OUTSIDE_BUSINESS_HOURS)
                .copy(nextOpenAt = "2026-10-20T03:30:00Z").statusLabel())
        } finally { Locale.setDefault(original) }
    }
    @Test fun `unknown invalid and missing availability are conservative`() {
        assertEquals("Availability unknown", (null as StoreAvailability?).statusLabel())
        for (reason in listOf(StoreAvailabilityReason.UNKNOWN, StoreAvailabilityReason.INVALID_SCHEDULE)) {
            assertEquals("Availability unknown", availability(true, reason).statusLabel())
        }
        assertEquals("Ordering unavailable", availability(false, StoreAvailabilityReason.AVAILABLE).statusLabel())
    }
    @Test fun `invalid next opening or timezone cannot fabricate opening time`() {
        assertEquals("Store is closed", availability(false, StoreAvailabilityReason.MANUALLY_CLOSED)
            .copy(nextOpenAt = "not-a-date").statusLabel())
        assertEquals("Store is closed", availability(false, StoreAvailabilityReason.OUTSIDE_BUSINESS_HOURS)
            .copy(nextOpenAt = "2026-10-20T03:30:00Z", timeZone = "invalid").statusLabel())
    }
    private fun availability(available: Boolean, reason: StoreAvailabilityReason) = StoreAvailability(
        available, reason, "Asia/Kolkata", null, emptyList(), null, null, null, "Store is closed")
}
