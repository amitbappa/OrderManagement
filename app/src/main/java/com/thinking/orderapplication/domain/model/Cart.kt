package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

data class Cart(
    val id: Long?,
    val items: List<CartItem>,
    val totalAmount: BigDecimal,
)

data class CartItem(
    val id: Long,
    val productId: Long,
    val productName: String,
    val price: BigDecimal,
    val quantity: Int,
    val total: BigDecimal,
)
