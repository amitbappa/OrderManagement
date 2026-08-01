package com.thinking.orderapplication.ui.navigation

internal object AppRoute {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val PRODUCTS = "products"
    const val PRODUCT_ID_ARGUMENT = "productId"
    const val PRODUCT_DETAILS = "$PRODUCTS/{$PRODUCT_ID_ARGUMENT}"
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

    fun productDetails(productId: Long): String = "$PRODUCTS/$productId"
    fun orderDetails(orderId: Long): String = "$ORDERS/$orderId"
    fun addressEditor(addressId: Long = -1): String = "address-editor?addressId=$addressId"
    fun payment(orderId: Long): String = "test-payment/$orderId"
}
