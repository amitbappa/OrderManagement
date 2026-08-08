package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class CheckoutPreviewResponseDto(
    val store: OrderStoreSnapshotDto?,
    val items: List<CartItemResponseDto> = emptyList(),
    val address: OrderAddressResponseDto?,
    val priceBreakdown: OrderPriceBreakdownDto,
    val estimatedPreparationMinutes: Int?,
    val availablePaymentMethods: List<String> = emptyList(),
)

data class OrderStoreSnapshotDto(
    val id: Long?,
    val name: String?,
    val type: String?,
    val imageUrl: String?,
    val acceptingOrders: Boolean?,
)

data class OrderAddressResponseDto(
    val fullName: String?,
    val phone: String?,
    val addressLine1: String?,
    val addressLine2: String?,
    val city: String?,
    val state: String?,
    val postalCode: String?,
    val country: String?,
)

data class OrderPriceBreakdownDto(
    val itemTotal: BigDecimal,
    val optionTotal: BigDecimal,
    val deliveryFee: BigDecimal,
    val handlingFee: BigDecimal,
    val tax: BigDecimal,
    val discount: BigDecimal,
    val payableAmount: BigDecimal,
)

data class SelectedOptionSnapshotResponseDto(
    val optionId: Long?,
    val groupName: String?,
    val optionName: String?,
    val additionalPrice: BigDecimal?,
)

data class OrderStatusHistoryResponseDto(
    val status: String?,
    val createdAt: String?,
)

data class ShipmentResponseDto(
    val id: Long,
    val orderId: Long,
    val trackingNumber: String?,
    val carrier: String?,
    val shippedAt: String?,
    val deliveredAt: String?,
)
