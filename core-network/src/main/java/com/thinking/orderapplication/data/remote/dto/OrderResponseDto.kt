package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class OrderResponseDto(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val items: List<OrderItemResponseDto>? = null,
    val shippingAddress: OrderAddressResponseDto? = null,
    val storeId: Long? = null,
    val storeName: String? = null,
    val storeType: String? = null,
    val orderType: String? = null,
    val orderChannel: String? = null,
    val itemTotal: BigDecimal? = null,
    val optionTotal: BigDecimal? = null,
    val deliveryFee: BigDecimal? = null,
    val handlingFee: BigDecimal? = null,
    val tax: BigDecimal? = null,
    val discount: BigDecimal? = null,
    val payableAmount: BigDecimal? = null,
    val deliveryInstructions: String? = null,
    val estimatedPreparationMinutes: Int? = null,
    val storeFulfillmentStatus: String? = null,
    val currency: String? = null,
    val paymentMethod: String? = null,
    val paymentStatus: String? = null,
    val deliveryStatus: String? = null,
    val originalSubtotal: BigDecimal? = null,
    val appliedPromotion: AppliedPromotionResponseDto? = null,
)
