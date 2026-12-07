package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class CheckoutPreviewResponseDto(
    val store: OrderStoreSnapshotDto?,
    val items: List<CartItemResponseDto> = emptyList(),
    val address: OrderAddressResponseDto?,
    val priceBreakdown: OrderPriceBreakdownDto,
    val appliedPromotion: AppliedPromotionResponseDto? = null,
    val currency: String? = null,
    val estimatedPreparationMinutes: Int?,
    val availablePaymentMethods: List<String> = emptyList(),
    val selectedPaymentMethod: String? = null,
    val codAvailabilityReason: String? = null,
    val deliveryOwner: String? = null,
    val deliveryProviderName: String? = null,
    val quoteVersion: String? = null,
    val merchandiseTaxVerification: MerchandiseTaxPreviewDto? = null,
)

data class AppliedPromotionResponseDto(
    val code: String,
    val name: String,
    val discountType: String,
    val percentageValue: BigDecimal? = null,
    val fixedAmount: BigDecimal? = null,
    val discountAmount: BigDecimal,
    val currency: String,
)

data class OrderStoreSnapshotDto(
    val id: Long?,
    val name: String?,
    val type: String?,
    val imageUrl: String?,
    val acceptingOrders: Boolean?,
    val availability: StoreAvailabilityResponseDto? = null,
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
    val latitude: Double? = null,
    val longitude: Double? = null,
)

data class OrderPriceBreakdownDto(
    val itemTotal: BigDecimal,
    val optionTotal: BigDecimal,
    val deliveryFee: BigDecimal,
    val handlingFee: BigDecimal,
    val tax: BigDecimal,
    val discount: BigDecimal,
    val payableAmount: BigDecimal,
    val discountedMerchandiseSubtotal: BigDecimal? = null,
    val platformFee: BigDecimal? = null,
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

data class MerchandiseTaxPreviewDto(
    val merchandiseTax: BigDecimal,
    val lines: List<MerchandiseTaxLineDto>,
    val platformFeeTax: BigDecimal? = null,
    val deliveryTax: BigDecimal? = null,
)

data class MerchandiseTaxLineDto(
    val productId: Long,
    val basis: String,
    val treatment: String,
    val tax: MerchandiseTaxAmountsDto,
)

data class MerchandiseTaxAmountsDto(val tax: BigDecimal)

data class SupplyRefundSummaryDto(
    val confirmedByLifecycleAmount: BigDecimal,
    val historicalRefundUnderReview: Boolean = false,
    val refunds: List<CustomerSupplyRefundDto>,
)

data class CustomerSupplyRefundDto(
    val id: String,
    val status: String,
    val gross: BigDecimal,
    val currency: String,
)
