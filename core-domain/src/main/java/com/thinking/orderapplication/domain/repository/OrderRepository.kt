package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.ShipmentTracking
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.model.PaymentMethod
import com.thinking.orderapplication.domain.model.MarketCheckoutScope
import java.math.BigDecimal

interface OrderRepository {
    suspend fun preview(channel: OrderChannel, addressId: Long, deliveryInstructions: String? = null,
                        couponCode: String? = null, paymentMethod: PaymentMethod = PaymentMethod.RAZORPAY): ApiResult<CheckoutPreview>
    suspend fun checkout(
        channel: OrderChannel,
        addressId: Long,
        deliveryInstructions: String? = null,
        expectedPayableAmount: BigDecimal? = null,
        paymentMethod: PaymentMethod = PaymentMethod.RAZORPAY,
        couponCode: String? = null,
        quoteVersion: String? = null,
    ): ApiResult<Order>
    suspend fun previewMarket(scope: MarketCheckoutScope, addressId: Long, deliveryInstructions: String?,
                              couponCode: String?, paymentMethod: PaymentMethod): ApiResult<CheckoutPreview> =
        ApiResult.Error("Store checkout is unavailable.")
    suspend fun checkoutMarket(scope: MarketCheckoutScope, addressId: Long, deliveryInstructions: String?,
                               expectedPayableAmount: BigDecimal, paymentMethod: PaymentMethod,
                               couponCode: String?, quoteVersion: String): ApiResult<Order> =
        ApiResult.Error("Store checkout is unavailable.")
    suspend fun marketCheckoutReceipt(scope: MarketCheckoutScope): ApiResult<Order> =
        ApiResult.Error("Store checkout is unavailable.")
    suspend fun getMyOrders(channel: OrderChannel?, page: Int, size: Int): ApiResult<OrderPage>
    suspend fun getOrderDetails(orderId: Long, channel: OrderChannel? = null): ApiResult<Order>
    suspend fun getSupplyRefunds(orderId: Long): ApiResult<com.thinking.orderapplication.domain.model.SupplyRefundSummary> =
        ApiResult.Error("Original refund details are unavailable.", 404)
    suspend fun getOrderHistory(orderId: Long, channel: OrderChannel? = null): ApiResult<List<OrderStatusHistoryEntry>>
    suspend fun getTracking(orderId: Long, channel: OrderChannel? = null): ApiResult<ShipmentTracking>
    suspend fun cancelOrder(orderId: Long, channel: OrderChannel? = null): ApiResult<Order>
}
