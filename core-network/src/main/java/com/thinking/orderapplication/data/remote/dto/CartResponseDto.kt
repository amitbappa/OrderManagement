package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class CartResponseDto(
    val cartId: Long?,
    val items: List<CartItemResponseDto>,
    val totalAmount: BigDecimal,
)
