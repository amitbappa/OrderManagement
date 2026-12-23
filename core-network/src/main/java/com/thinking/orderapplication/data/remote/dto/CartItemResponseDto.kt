package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class CartItemResponseDto(
    val id: Long,
    val productId: Long,
    val productName: String,
    val price: BigDecimal,
    val quantity: Int,
    val total: BigDecimal,
    val variantName: String? = null,
)
