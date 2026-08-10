package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.domain.model.CheckoutPreview
import com.thinking.orderapplication.domain.model.OrderStatusHistoryEntry
import com.thinking.orderapplication.domain.model.ShipmentTracking
import com.thinking.orderapplication.domain.common.ApiResult

interface OrderRepository {
    suspend fun preview(addressId: Long, deliveryInstructions: String? = null): ApiResult<CheckoutPreview>
    suspend fun checkout(addressId: Long, deliveryInstructions: String? = null): ApiResult<Order>
    suspend fun getMyOrders(page: Int, size: Int): ApiResult<OrderPage>
    suspend fun getOrderDetails(orderId: Long): ApiResult<Order>
    suspend fun getOrderHistory(orderId: Long): ApiResult<List<OrderStatusHistoryEntry>>
    suspend fun getTracking(orderId: Long): ApiResult<ShipmentTracking>
    suspend fun cancelOrder(orderId: Long): ApiResult<Order>
}
