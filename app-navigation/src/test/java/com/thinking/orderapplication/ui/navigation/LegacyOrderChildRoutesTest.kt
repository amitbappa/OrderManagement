package com.thinking.orderapplication.ui.navigation

import org.junit.Assert.*
import org.junit.Test

class LegacyOrderChildRoutesTest {
    @Test fun `order child actions retain the selected order and stay separate from checkout`() {
        val destinations = listOf(AppRoute.orderTracking(10), AppRoute.orderReceipt(10), AppRoute.issueCreation(10))
        assertEquals(listOf("orders/10/tracking", "orders/10/receipt", "orders/10/issue/new"), destinations)
        assertEquals(3, destinations.toSet().size)
        assertFalse(destinations.contains(AppRoute.payment(10)))
        assertNotEquals(AppRoute.issueCreation(10), AppRoute.issueCreation(22))
    }

    @Test fun `support detail records keep their own typed identity`() {
        assertEquals("issues/33", AppRoute.issueDetails(33))
        assertEquals("refunds/44", AppRoute.refundDetails(44))
        assertNotEquals(AppRoute.issueDetails(33), AppRoute.refundDetails(33))
        assertEquals("issueId", AppRoute.ISSUE_ID_ARGUMENT)
        assertEquals("refundId", AppRoute.REFUND_ID_ARGUMENT)
    }
}
