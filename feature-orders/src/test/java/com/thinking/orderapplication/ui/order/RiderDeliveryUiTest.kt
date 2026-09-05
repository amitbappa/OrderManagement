package com.thinking.orderapplication.ui.order

import com.thinking.orderapplication.domain.model.RiderDeliveryStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RiderDeliveryUiTest {
    @Test
    fun `customer labels use truthful rider stages`() {
        assertEquals("Delivery partner assigned", customerDeliveryLabel(RiderDeliveryStatus.ASSIGNED))
        assertEquals("Picked up from store", customerDeliveryLabel(RiderDeliveryStatus.PICKED_UP))
        assertEquals("Out for delivery", customerDeliveryLabel(RiderDeliveryStatus.OUT_FOR_DELIVERY))
        assertEquals("Delivered", customerDeliveryLabel(RiderDeliveryStatus.DELIVERED))
        assertNull(customerDeliveryLabel(RiderDeliveryStatus.CANCELLED))
    }

    @Test
    fun `delivery steps remain ordered and cancelled assignment is hidden`() {
        assertEquals(
            listOf(
                "✓ Delivery partner assigned",
                "✓ Delivery partner confirmed",
                "✓ Picked up from store",
                "Out for delivery",
            ),
            riderDeliverySteps(RiderDeliveryStatus.OUT_FOR_DELIVERY),
        )
        assertEquals(emptyList<String>(), riderDeliverySteps(RiderDeliveryStatus.CANCELLED))
    }
}
