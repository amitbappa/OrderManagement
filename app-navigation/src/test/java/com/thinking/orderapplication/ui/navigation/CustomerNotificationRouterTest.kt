package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CustomerNotificationRouterTest {
    @Test fun `destination remains pending until authenticated navigation consumes it`() {
        val router = CustomerNotificationRouter()
        router.open(OrderChannel.FOOD, 41)
        val destination = router.destination.value!!
        assertEquals(41L, destination.orderId)
        router.consume(destination)
        assertNull(router.destination.value)
    }

    @Test fun `invalid order id is ignored`() {
        val router = CustomerNotificationRouter()
        router.open(OrderChannel.MARKET, 0)
        assertNull(router.destination.value)
    }
}
