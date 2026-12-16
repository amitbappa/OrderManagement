package com.thinking.orderapplication.ui.navigation

import androidx.navigation.NavType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import com.thinking.orderapplication.domain.model.PaymentMethod

class AppRouteTest {
    @Test fun `store category and product navigation use stable IDs`() {
        assertEquals("stores/7", AppRoute.storeCatalog(7))
        assertEquals("products/11", AppRoute.productDetails(11))
        assertEquals("products/11?initialVariantId=12", AppRoute.productDetails(11, 12))
    }

    @Test fun `online checkout opens provider and COD bypasses provider checkout`() {
        assertEquals("test-payment/30", checkoutSuccessDestination(30, PaymentMethod.RAZORPAY))
        assertEquals("test-payment/30", checkoutSuccessDestination(30, PaymentMethod.SANDBOX))
        assertEquals(AppRoute.ORDER_CONFIRMATION, checkoutSuccessDestination(30, PaymentMethod.CASH_ON_DELIVERY))
    }

    @Test fun `fixed channel recovery carries the existing payment identity`() {
        assertEquals("test-payment/30?recoveredPaymentId=17", AppRoute.payment(30, 17))
    }

    @Test fun `cross feature callbacks resolve through root owned destinations`() {
        assertEquals("products/11", AppRoute.productDetails(11))
        assertEquals("cart", AppRoute.CART)
        assertEquals("checkout", AppRoute.CHECKOUT)
        assertEquals("addresses", AppRoute.ADDRESSES)
        assertEquals("orders", AppRoute.ORDERS)
        assertEquals("wishlist", AppRoute.WISHLIST)
        assertEquals("profile", AppRoute.PROFILE)
    }

    @Test fun `order and address callbacks preserve stable identifiers`() {
        assertEquals("orders/30", AppRoute.orderDetails(30))
        assertEquals("address-editor?addressId=9", AppRoute.addressEditor(9))
    }

    @Test fun `Product Details Long arguments construct with a non-null sentinel default`() {
        val arguments = AppRoute.productDetailsArguments().associateBy { it.name }
        val initialVariant = requireNotNull(arguments[AppRoute.INITIAL_VARIANT_ID_ARGUMENT]).argument

        assertEquals(AppRoute.NO_VARIANT_ID, initialVariant.defaultValue)
        assertFalse(initialVariant.isNullable)
        assertEquals(NavType.LongType, initialVariant.type)
    }
}
