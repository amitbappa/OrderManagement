package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class OrderItemResponseDto(
    val productName: String,
    val quantity: Int,
    val price: BigDecimal,
)
