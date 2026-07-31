package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

data class Order(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val items: List<OrderItem>,
)

data class OrderItem(
    val productName: String,
    val quantity: Int,
    val price: BigDecimal,
)

data class OrderSummary(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
)

data class OrderPage(
    val orders: List<OrderSummary>,
    val page: Int,
    val totalPages: Int,
    val totalElements: Long,
    val isLast: Boolean,
)
