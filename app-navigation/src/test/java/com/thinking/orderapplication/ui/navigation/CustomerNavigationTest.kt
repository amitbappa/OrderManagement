package com.thinking.orderapplication.ui.navigation

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.channel.RouteScreenOrderChannelResolver
import com.thinking.orderapplication.domain.model.PaymentMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class CustomerNavigationTest {
    @Test fun `signed out enters Login and signed in enters Home`() {
        assertEquals(CustomerRoute.LOGIN, customerRootDestination(SessionState.SignedOut))
        assertEquals(CustomerRoute.HOME, customerRootDestination(SessionState.SignedIn))
    }

    @Test fun `restored signed-in activity preserves its stack while account transitions reset it`() {
        assertFalse(customerSessionRequiresRootReset("first", "first"))
        assertTrue(customerSessionRequiresRootReset("first", null))
        assertTrue(customerSessionRequiresRootReset(null, "second"))
        assertTrue(customerSessionRequiresRootReset("first", "second"))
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
        assertEquals(
            "customer/order/MARKET/42?origin=ORDERS",
            CustomerRoute.orderDetails(OrderChannel.MARKET, 42),
        )
        assertEquals("customer/products/FOOD/7?initialVariantId=9", CustomerRoute.product(OrderChannel.FOOD, 7, 9))
    }

    @Test fun `frozen customer graph and saved destination identifiers remain compatible`() {
        assertEquals(
            listOf(
                com.thinking.orderapplication.app.navigation.R.string.customer_nav_home,
                com.thinking.orderapplication.app.navigation.R.string.customer_nav_search,
                com.thinking.orderapplication.app.navigation.R.string.customer_nav_orders,
                com.thinking.orderapplication.app.navigation.R.string.customer_nav_updates,
                com.thinking.orderapplication.app.navigation.R.string.customer_nav_profile,
            ),
            CustomerBottomDestination.entries.map { it.labelRes },
        )
        assertEquals(
            setOf("auth_graph", "main_graph", "purchase_graph", "order_graph"),
            setOf(CustomerGraph.AUTH, CustomerGraph.MAIN, CustomerGraph.PURCHASE, CustomerGraph.ORDER),
        )
        assertEquals(5, CustomerBottomDestination.entries.map { it.route }.distinct().size)
    }

    @Test fun `common Cart routing preserves preview, scoped channel and shared fallback`() {
        val food = OrderChannel.FOOD
        val market = OrderChannel.MARKET
        for ((preview, active) in listOf(food to market, market to food)) {
            assertEquals(preview, resolveCustomerCartChannel(CustomerRoute.HOME, null, preview, active, null))
            for (route in listOf(CustomerRoute.STORES, CustomerRoute.STORE_CATALOG, CustomerRoute.PRODUCTS, CustomerRoute.PRODUCT)) {
                assertEquals(active, resolveCustomerCartChannel(route, active.name, preview, active, null))
                assertEquals(null, resolveCustomerCartChannel(route, preview.name, preview, active, null))
                assertEquals(null, resolveCustomerCartChannel(route, "UNKNOWN", preview, active, null))
                assertEquals(null, resolveCustomerCartChannel(route, null, preview, active, null))
            }
            for (route in listOf(CustomerRoute.SEARCH, CustomerRoute.ACCOUNT_ORDERS, CustomerRoute.PROFILE, CustomerRoute.NOTIFICATIONS)) {
                assertEquals(active, resolveCustomerCartChannel(route, null, preview, active, preview))
                assertEquals(market, resolveCustomerCartChannel(route, null, preview, null, market))
                assertEquals(food, resolveCustomerCartChannel(route, null, preview, null, null))
            }
        }
        assertEquals(null, resolveCustomerCartChannel(CustomerRoute.HOME, null, OrderChannel.UNKNOWN, food, market))
        assertEquals(market, resolveCustomerCartChannel(CustomerRoute.SEARCH, null, food, OrderChannel.UNKNOWN, market))
        for (route in listOf(null, CustomerRoute.CART, CustomerRoute.CHECKOUT, CustomerRoute.LOGIN, CustomerRoute.WISHLIST)) {
            assertEquals(null, resolveCustomerCartChannel(route, null, food, market, food))
        }
    }

    @Test fun `legacy top Cart is limited to wishlist children`() {
        listOf(CustomerRoute.WISHLIST, CustomerRoute.ACCOUNT_WISHLIST).forEach {
            assertTrue("Expected top Cart on $it", isCustomerTopCartRoute(it))
        }
        listOf(
            CustomerRoute.HOME, CustomerRoute.SEARCH, CustomerRoute.STORES, CustomerRoute.STORE_CATALOG,
            CustomerRoute.PRODUCTS, CustomerRoute.PRODUCT, CustomerRoute.CART, CustomerRoute.CHECKOUT,
            CustomerRoute.PAYMENT, CustomerRoute.ACCOUNT_ORDERS, CustomerRoute.NOTIFICATIONS, CustomerRoute.PROFILE,
            CustomerRoute.ORDER_DETAILS, CustomerRoute.TRACKING, CustomerRoute.ISSUE_CREATE, CustomerRoute.ISSUE_DETAILS,
            CustomerRoute.REFUND_DETAILS, CustomerRoute.PROFILE_ADDRESS_EDITOR, CustomerRoute.CHECKOUT_ADDRESS_EDITOR,
        ).forEach { assertFalse("Expected top Cart hidden on $it", isCustomerTopCartRoute(it)) }
    }

    @Test fun `bottom bar policy is centralized for browse and transactional destinations`() {
        listOf(
            CustomerRoute.HOME,
            CustomerRoute.SEARCH,
            CustomerRoute.ACCOUNT_ORDERS,
            CustomerRoute.NOTIFICATIONS,
            CustomerRoute.PROFILE,
            CustomerRoute.STORES,
            CustomerRoute.STORE_CATALOG,
            CustomerRoute.PRODUCTS,
            CustomerRoute.PRODUCT,
        ).forEach { assertTrue("Expected bottom bar on $it", isCustomerBottomBarRoute(it)) }

        listOf(
            CustomerRoute.CART,
            CustomerRoute.CHECKOUT,
            CustomerRoute.PAYMENT,
            CustomerRoute.ORDER_DETAILS,
            CustomerRoute.TRACKING,
            CustomerRoute.ISSUE_CREATE,
            CustomerRoute.ISSUE_DETAILS,
            CustomerRoute.REFUND_DETAILS,
            CustomerRoute.PROFILE_ADDRESS_EDITOR,
            CustomerRoute.CHECKOUT_ADDRESS_EDITOR,
        ).forEach { assertFalse("Expected bottom bar hidden on $it", isCustomerBottomBarRoute(it)) }
    }

    @Test fun `order children and typed origins produce stable nonduplicated routes`() {
        assertEquals(
            "customer/order/FOOD/42/tracking?origin=NOTIFICATIONS&direct=true",
            CustomerRoute.tracking(OrderChannel.FOOD, 42, CustomerNavigationOrigin.NOTIFICATIONS, direct = true),
        )
        assertEquals(
            "customer/issue/7?origin=NOTIFICATIONS&direct=true",
            CustomerRoute.issueDetails(7, CustomerNavigationOrigin.NOTIFICATIONS, direct = true),
        )
        assertEquals(
            "customer/refund/9?origin=ORDERS&direct=false",
            CustomerRoute.refundDetails(9, CustomerNavigationOrigin.ORDERS),
        )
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
    @Test
    fun `combined recovery carries channel order and existing payment identity`() {
        assertEquals("customer/payment/FOOD/42?recovered=true&recoveredPaymentId=17", CustomerRoute.payment(OrderChannel.FOOD, 42, 17))
        assertEquals("customer/payment/MARKET/43?recovered=true&recoveredPaymentId=18", CustomerRoute.payment(OrderChannel.MARKET, 43, 18))
    }

}
