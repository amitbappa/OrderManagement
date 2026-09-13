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
    val timeZone: String? = null,
    val availability: StoreAvailabilityResponseDto? = null,
)

data class BusinessHourIntervalResponseDto(
    val openTime: String,
    val closeTime: String,
    val overnight: Boolean = false,
)

data class StoreAvailabilityResponseDto(
    val available: Boolean,
    val reason: String,
    val timeZone: String? = null,
    val currentLocalDateTime: String? = null,
    val currentDayHours: List<BusinessHourIntervalResponseDto> = emptyList(),
    val closesAt: String? = null,
    val nextOpenAt: String? = null,
    val temporaryUnavailableUntil: String? = null,
    val customerMessage: String,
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
