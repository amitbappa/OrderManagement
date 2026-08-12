package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.common.ApiResult
import com.thinking.orderapplication.config.OrderChannel
import kotlinx.coroutines.flow.StateFlow

interface WishlistRepository {
    fun wishlist(channel: OrderChannel): StateFlow<Wishlist?>

    suspend fun getWishlist(channel: OrderChannel): ApiResult<Wishlist>
    suspend fun addProduct(channel: OrderChannel, productId: Long, variantId: Long? = null): ApiResult<Wishlist>
    suspend fun removeProduct(channel: OrderChannel, productId: Long): ApiResult<Wishlist>
}
