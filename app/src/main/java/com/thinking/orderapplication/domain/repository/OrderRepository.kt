package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Order
import com.thinking.orderapplication.domain.model.OrderPage
import com.thinking.orderapplication.ui.common.ApiResult

interface OrderRepository {
    suspend fun checkout(addressId: Long): ApiResult<Order>
    suspend fun getMyOrders(page: Int, size: Int): ApiResult<OrderPage>
    suspend fun getOrderDetails(orderId: Long): ApiResult<Order>
}
