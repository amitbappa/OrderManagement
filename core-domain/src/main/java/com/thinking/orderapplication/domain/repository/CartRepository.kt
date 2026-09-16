package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel
import kotlinx.coroutines.flow.StateFlow

interface CartRepository {
    fun cart(channel: OrderChannel): StateFlow<Cart?>
    val totalItemCount: StateFlow<Int>
    suspend fun getCart(channel: OrderChannel): ApiResult<Cart>
    suspend fun addToCart(channel: OrderChannel, productId: Long, quantity: Int, variantId: Long? = null): ApiResult<Cart>
    suspend fun updateQuantity(channel: OrderChannel, cartItemId: Long, quantity: Int): ApiResult<Cart>
    suspend fun removeItem(channel: OrderChannel, cartItemId: Long): ApiResult<Cart>
    suspend fun clearCart(channel: OrderChannel): ApiResult<Cart>
}
