package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Cart
import com.thinking.orderapplication.domain.common.ApiResult

interface CartRepository {
    suspend fun getCart(): ApiResult<Cart>
    suspend fun addToCart(productId: Long, quantity: Int, variantId: Long? = null): ApiResult<Cart>
    suspend fun updateQuantity(cartItemId: Long, quantity: Int): ApiResult<Cart>
    suspend fun removeItem(cartItemId: Long): ApiResult<Cart>
    suspend fun clearCart(): ApiResult<Cart>
}
