package com.thinking.orderapplication.domain.repository

import com.thinking.orderapplication.domain.model.Wishlist
import com.thinking.orderapplication.domain.common.ApiResult
import kotlinx.coroutines.flow.StateFlow

interface WishlistRepository {
    val wishlist: StateFlow<Wishlist?>

    suspend fun getWishlist(): ApiResult<Wishlist>
    suspend fun addProduct(productId: Long, variantId: Long? = null): ApiResult<Wishlist>
    suspend fun removeProduct(productId: Long): ApiResult<Wishlist>
}
