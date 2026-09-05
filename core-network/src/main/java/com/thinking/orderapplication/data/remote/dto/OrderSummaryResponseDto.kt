package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class OrderSummaryResponseDto(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val storeId: Long? = null,
    val storeName: String? = null,
    val storeType: String? = null,
    val orderType: String? = null,
    val orderChannel: String? = null,
    val payableAmount: BigDecimal? = null,
    val estimatedPreparationMinutes: Int? = null,
    val storeFulfillmentStatus: String? = null,
    val currency: String? = null,
    val paymentMethod: String? = null,
    val paymentStatus: String? = null,
    val deliveryStatus: String? = null,
)
