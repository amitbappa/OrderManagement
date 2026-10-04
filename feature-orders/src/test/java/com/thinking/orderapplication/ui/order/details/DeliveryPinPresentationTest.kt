package com.thinking.orderapplication.ui.order.details

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.RiderDeliveryStatus
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryPinPresentationTest {
    @Test
    fun `screen presents six digit PIN during active customer handoff`() {
        val order = order(RiderDeliveryStatus.ARRIVED_CUSTOMER, "123456")

        assertEquals("123456", deliveryPinForDisplay(order))
    }

    @Test
    fun `screen hides PIN for terminal status or malformed API value`() {
        assertEquals(null, deliveryPinForDisplay(order(RiderDeliveryStatus.DELIVERED, "123456")))
        assertEquals(null, deliveryPinForDisplay(order(RiderDeliveryStatus.TO_CUSTOMER, "not-a-pin")))
    }

    private fun order(status: RiderDeliveryStatus, pin: String?) = Order(
        id = 1,
        orderNumber = "ORD-1",
        status = "SHIPPED",
        totalAmount = BigDecimal.TEN,
        createdAt = null,
        items = emptyList(),
        deliveryStatus = status,
        deliveryPin = pin,
    )
}
