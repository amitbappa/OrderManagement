package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class StoreResponseDto(
    val id: Long,
    val code: String,
    val name: String,
    val type: String,
    val description: String?,
    val imageUrl: String?,
    val active: Boolean,
    val acceptingOrders: Boolean,
    val minimumOrderAmount: BigDecimal,
    val deliveryFee: BigDecimal,
    val handlingFee: BigDecimal,
    val estimatedPreparationMinutes: Int,
    val createdAt: String?,
    val updatedAt: String?,
    val orderChannel: String? = null,
    val currency: String = "INR",
)

data class CategoryResponseDto(
    val id: Long,
    val storeId: Long,
    val storeName: String,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val displayOrder: Int,
    val active: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val orderChannel: String? = null,
)
