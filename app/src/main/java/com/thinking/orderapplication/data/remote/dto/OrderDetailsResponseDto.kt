package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class OrderDetailsResponseDto(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val items: List<OrderItemResponseDto>,
)
