package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class WishlistResponseDto(
    val wishlistId: Long,
    val userId: Long,
    val items: List<WishlistItemResponseDto>,
    val totalItems: Int,
)

data class WishlistItemResponseDto(
    val wishlistItemId: Long,
    val productId: Long,
    val productName: String,
    val description: String?,
    val price: BigDecimal,
    val stock: Int,
    val active: Boolean,
    val inStock: Boolean,
    val addedAt: String?,
    val orderChannel: String? = null,
    val selectedVariantId: Long? = null,
    val selectedVariantName: String? = null,
    val available: Boolean = true,
)

data class AddWishlistProductRequestDto(
    val variantId: Long? = null,
)
