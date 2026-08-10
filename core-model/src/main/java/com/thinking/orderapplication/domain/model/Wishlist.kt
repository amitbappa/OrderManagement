package com.thinking.orderapplication.domain.model

import com.thinking.orderapplication.config.OrderChannel
import java.math.BigDecimal

data class Wishlist(
    val id: Long,
    val userId: Long,
    val items: List<WishlistItem>,
    val totalItems: Int,
) {
    fun contains(productId: Long): Boolean = items.any { it.productId == productId }
}

data class WishlistItem(
    val id: Long,
    val productId: Long,
    val productName: String,
    val description: String?,
    val price: BigDecimal,
    val stock: Int,
    val active: Boolean,
    val inStock: Boolean,
    val addedAt: String?,
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
    val selectedVariantId: Long? = null,
    val selectedVariantName: String? = null,
    val available: Boolean = true,
)
