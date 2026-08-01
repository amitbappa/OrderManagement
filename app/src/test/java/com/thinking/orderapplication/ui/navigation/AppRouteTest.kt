package com.thinking.orderapplication.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class AppRouteTest {
    @Test fun `store category and product navigation use stable IDs`() {
        assertEquals("stores/7", AppRoute.storeCatalog(7))
        assertEquals("products/11", AppRoute.productDetails(11))
    }
}
