package com.thinking.orderapplication.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument

internal object AppRoute {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val PRODUCTS = "products"
    const val STORES = "stores"
    const val STORE_ID_ARGUMENT = "storeId"
    const val STORE_CATALOG = "$STORES/{$STORE_ID_ARGUMENT}"
    const val PRODUCT_ID_ARGUMENT = "productId"
    const val INITIAL_VARIANT_ID_ARGUMENT = "initialVariantId"
    const val NO_VARIANT_ID = -1L
    const val PRODUCT_DETAILS = "$PRODUCTS/{$PRODUCT_ID_ARGUMENT}?initialVariantId={$INITIAL_VARIANT_ID_ARGUMENT}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDER_CONFIRMATION = "order-confirmation"
    const val ORDERS = "orders"
    const val ORDER_ID_ARGUMENT = "orderId"
    const val ORDER_DETAILS = "$ORDERS/{$ORDER_ID_ARGUMENT}"
    const val WISHLIST = "wishlist"
    const val PROFILE = "profile"
    const val ADDRESSES = "addresses"
    const val ADDRESS_ID_ARGUMENT = "addressId"
    const val ADDRESS_EDITOR = "address-editor?addressId={$ADDRESS_ID_ARGUMENT}"
    const val PAYMENT = "test-payment/{$ORDER_ID_ARGUMENT}"

    fun productDetails(productId: Long, initialVariantId: Long? = null): String =
        "$PRODUCTS/$productId" + (initialVariantId?.let { "?initialVariantId=$it" } ?: "")
    fun storeCatalog(storeId: Long): String = "$STORES/$storeId"
    fun orderDetails(orderId: Long): String = "$ORDERS/$orderId"
    fun addressEditor(addressId: Long = -1): String = "address-editor?addressId=$addressId"
    fun payment(orderId: Long): String = "test-payment/$orderId"

    fun productDetailsArguments(): List<NamedNavArgument> = listOf(
        navArgument(PRODUCT_ID_ARGUMENT) {
            type = NavType.LongType
        },
        navArgument(INITIAL_VARIANT_ID_ARGUMENT) {
            type = NavType.LongType
            defaultValue = NO_VARIANT_ID
        },
    )
}
