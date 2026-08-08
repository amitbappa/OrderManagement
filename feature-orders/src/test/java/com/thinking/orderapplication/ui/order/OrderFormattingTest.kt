package com.thinking.orderapplication.ui.order

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class OrderFormattingTest {
    @Test
    fun `ISO local date is parsed and formatted without substring logic`() {
        val formatted = formatOrderDate("2026-07-30T20:30:00", Locale.US)
            ?.replace('\u202F', ' ')
        assertEquals(
            "Jul 30, 2026, 8:30:00 PM",
            formatted,
        )
    }

    @Test
    fun `missing or malformed date is omitted safely`() {
        assertNull(formatOrderDate(null, Locale.US))
        assertNull(formatOrderDate("not-a-date", Locale.US))
    }

    @Test
    fun `only backend order statuses receive friendly labels`() {
        assertEquals("Created", formatOrderStatus("CREATED"))
        assertEquals("Confirmed", formatOrderStatus("CONFIRMED"))
        assertEquals("Shipped", formatOrderStatus("SHIPPED"))
        assertEquals("Delivered", formatOrderStatus("DELIVERED"))
        assertEquals("Cancelled", formatOrderStatus("CANCELLED"))
    }
}
