package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.RouteScreenOrderChannelResolver
import com.thinking.orderapplication.domain.model.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CustomerNavigationTest {
    @Test fun `signed out enters Login and signed in enters Home`() {
        assertEquals(CustomerRoute.LOGIN, customerRootDestination(SessionState.SignedOut))
        assertEquals(CustomerRoute.HOME, customerRootDestination(SessionState.SignedIn))
    }

    @Test fun `customer routes carry explicit FOOD and MARKET channels`() {
        assertEquals("customer/stores/FOOD", CustomerRoute.stores(OrderChannel.FOOD))
        assertEquals("customer/cart/MARKET", CustomerRoute.cart(OrderChannel.MARKET))
        assertEquals(OrderChannel.FOOD, RouteScreenOrderChannelResolver.resolve("FOOD"))
        assertEquals(OrderChannel.MARKET, RouteScreenOrderChannelResolver.resolve("MARKET"))
    }

    @Test fun `customer resolver refuses absent unknown and contradictory restoration`() {
        assertThrows(IllegalArgumentException::class.java) { RouteScreenOrderChannelResolver.resolve(null) }
        assertThrows(IllegalArgumentException::class.java) { RouteScreenOrderChannelResolver.resolve("UNKNOWN") }
        assertEquals(null, resolveRestoredChannel(OrderChannel.MARKET, OrderChannel.FOOD))
    }

    @Test fun `account routes are global while entity routes retain authoritative channels`() {
        assertEquals("customer/account/orders?unifiedAccountExperience=true", CustomerRoute.ACCOUNT_ORDERS)
        assertEquals("customer/account/wishlist?unifiedAccountExperience=true", CustomerRoute.ACCOUNT_WISHLIST)
        assertEquals("customer/order/MARKET/42", CustomerRoute.orderDetails(OrderChannel.MARKET, 42))
        assertEquals("customer/products/FOOD/7?initialVariantId=9", CustomerRoute.product(OrderChannel.FOOD, 7, 9))
    }

    @Test fun `customer checkout keeps COD out of Razorpay payment navigation`() {
        assertEquals(
            CustomerRoute.orderDetails(OrderChannel.FOOD, 42),
            customerCheckoutDestination(OrderChannel.FOOD, 42, PaymentMethod.CASH_ON_DELIVERY),
        )
        assertEquals(
            CustomerRoute.payment(OrderChannel.FOOD, 42),
            customerCheckoutDestination(OrderChannel.FOOD, 42, PaymentMethod.RAZORPAY),
        )
    }
}
