package com.thinking.orderapplication.ui.navigation

import androidx.navigation.NamedNavArgument
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.thinking.orderapplication.ui.payment.PaymentViewModel
import com.thinking.orderapplication.ui.order.details.REFUND_ISSUE_ID
import com.thinking.orderapplication.ui.order.details.SUPPORT_ORDER_ID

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
    const val ORDER_TRACKING = "$ORDERS/{$ORDER_ID_ARGUMENT}/tracking"
    const val ORDER_RECEIPT = "$ORDERS/{$ORDER_ID_ARGUMENT}/receipt"
    const val ISSUE_CREATE = "$ORDERS/{$ORDER_ID_ARGUMENT}/issue/new"
    const val ISSUE_ID_ARGUMENT = "issueId"
    const val ISSUE_DETAILS = "issues/{$ISSUE_ID_ARGUMENT}?$SUPPORT_ORDER_ID={$SUPPORT_ORDER_ID}"
    const val REFUND_ID_ARGUMENT = "refundId"
    const val REFUND_DETAILS = "refunds/{$REFUND_ID_ARGUMENT}?$SUPPORT_ORDER_ID={$SUPPORT_ORDER_ID}&$REFUND_ISSUE_ID={$REFUND_ISSUE_ID}"
    const val WISHLIST = "wishlist"
    const val PROFILE = "profile"
    const val ADDRESSES = "addresses"
    const val ADDRESS_ID_ARGUMENT = "addressId"
    const val ADDRESS_EDITOR = "address-editor?addressId={$ADDRESS_ID_ARGUMENT}"
    private const val RECOVERED_PAYMENT_ID = PaymentViewModel.RECOVERED_PAYMENT_ID_KEY
    const val PAYMENT = "test-payment/{$ORDER_ID_ARGUMENT}?$RECOVERED_PAYMENT_ID={$RECOVERED_PAYMENT_ID}"

    fun productDetails(productId: Long, initialVariantId: Long? = null): String =
        "$PRODUCTS/$productId" + (initialVariantId?.let { "?initialVariantId=$it" } ?: "")
    fun storeCatalog(storeId: Long): String = "$STORES/$storeId"
    fun orderDetails(orderId: Long): String = "$ORDERS/$orderId"
    fun orderTracking(orderId: Long): String = "$ORDERS/$orderId/tracking"
    fun orderReceipt(orderId: Long): String = "$ORDERS/$orderId/receipt"
    fun issueCreation(orderId: Long): String = "$ORDERS/$orderId/issue/new"
    fun issueDetails(issueId: Long, orderId: Long? = null): String =
        "issues/$issueId" + (orderId?.let { "?$SUPPORT_ORDER_ID=$it" } ?: "")
    fun refundDetails(refundId: Long, orderId: Long? = null, issueId: Long? = null): String =
        "refunds/$refundId" + (orderId?.let { "?$SUPPORT_ORDER_ID=$it" } ?: "") +
            (issueId?.let { "${if (orderId == null) "?" else "&"}$REFUND_ISSUE_ID=$it" } ?: "")
    fun addressEditor(addressId: Long = -1): String = "address-editor?addressId=$addressId"
    fun payment(orderId: Long, recoveredPaymentId: Long? = null): String =
        "test-payment/$orderId" + (recoveredPaymentId?.let { "?$RECOVERED_PAYMENT_ID=$it" } ?: "")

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
