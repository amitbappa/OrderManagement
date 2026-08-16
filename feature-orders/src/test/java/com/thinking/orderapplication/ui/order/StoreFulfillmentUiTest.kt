package com.thinking.orderapplication.ui.order

import com.thinking.orderapplication.domain.model.OrderStatus
import com.thinking.orderapplication.domain.model.StoreFulfillmentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreFulfillmentUiTest {
    @Test fun `tracked statuses use customer wording`() {
        assertEquals("Waiting for store confirmation", customerFulfillmentLabel(StoreFulfillmentStatus.PENDING_ACCEPTANCE, OrderStatus.CREATED))
        assertEquals("Order accepted", customerFulfillmentLabel(StoreFulfillmentStatus.ACCEPTED, OrderStatus.CONFIRMED))
        assertEquals("Preparing your order", customerFulfillmentLabel(StoreFulfillmentStatus.PREPARING, OrderStatus.CREATED))
        assertEquals("Ready for delivery", customerFulfillmentLabel(StoreFulfillmentStatus.READY_FOR_PICKUP, OrderStatus.CREATED))
        assertEquals("Rejected by store", customerFulfillmentLabel(StoreFulfillmentStatus.REJECTED, OrderStatus.CREATED))
    }

    @Test fun `legacy and terminal orders do not show store progress`() {
        assertEquals(null, customerFulfillmentLabel(StoreFulfillmentStatus.LEGACY_UNTRACKED, OrderStatus.CREATED))
        assertEquals(null, customerFulfillmentLabel(StoreFulfillmentStatus.UNKNOWN, OrderStatus.CREATED))
        assertEquals(null, customerFulfillmentLabel(StoreFulfillmentStatus.READY_FOR_PICKUP, OrderStatus.SHIPPED))
        assertTrue(storeFulfillmentSteps(StoreFulfillmentStatus.LEGACY_UNTRACKED).isEmpty())
        assertEquals(listOf("Rejected by store"), storeFulfillmentSteps(StoreFulfillmentStatus.REJECTED))
    }
}
