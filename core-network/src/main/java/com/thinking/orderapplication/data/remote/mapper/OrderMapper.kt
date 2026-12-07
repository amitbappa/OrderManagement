package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.model.*
import java.math.BigDecimal

private inline fun <reified T : Enum<T>> enumOrUnknown(raw: String?, unknown: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: unknown

private inline fun <reified T : Enum<T>> enumOrNull(raw: String?): T? =
    enumValues<T>().firstOrNull { it.name == raw }

private fun fields(
    status: String,
    totalAmount: BigDecimal,
    itemTotal: BigDecimal?, optionTotal: BigDecimal?, deliveryFee: BigDecimal?,
    handlingFee: BigDecimal?, tax: BigDecimal?, discount: BigDecimal?, payableAmount: BigDecimal?,
    discountedMerchandiseSubtotal: BigDecimal?, platformFee: BigDecimal?,
) = OrderPriceBreakdown(
    itemTotal ?: totalAmount,
    optionTotal ?: BigDecimal.ZERO,
    deliveryFee ?: BigDecimal.ZERO,
    handlingFee ?: BigDecimal.ZERO,
    tax ?: BigDecimal.ZERO,
    discount ?: BigDecimal.ZERO,
    payableAmount ?: totalAmount,
    discountedMerchandiseSubtotal = discountedMerchandiseSubtotal
        ?: (itemTotal ?: totalAmount).add(optionTotal ?: BigDecimal.ZERO).subtract(discount ?: BigDecimal.ZERO),
    platformFee = platformFee ?: BigDecimal.ZERO,
)

fun OrderResponseDto.toDomain(): Order = Order(
    id, orderNumber, status, totalAmount, createdAt,
    items.orEmpty().map(OrderItemResponseDto::toDomain),
    enumOrUnknown(status, OrderStatus.UNKNOWN),
    OrderChannel.fromBackendValue(orderChannel), orderChannel,
    enumOrUnknown(orderType, OrderType.UNKNOWN), orderType,
    storeId, storeName, enumOrUnknown(storeType, StoreType.UNKNOWN), storeType,
    shippingAddress?.toDomain(),
    fields(status, totalAmount, itemTotal, optionTotal, deliveryFee, handlingFee, tax, discount,
        payableAmount, discountedMerchandiseSubtotal, platformFee),
    deliveryInstructions, estimatedPreparationMinutes, StoreFulfillmentStatus.fromBackendValue(storeFulfillmentStatus),
    currency?.takeIf(String::isNotBlank) ?: "INR", enumOrNull<PaymentMethod>(paymentMethod), enumOrNull<PaymentStatus>(paymentStatus),
    RiderDeliveryStatus.fromBackendValue(deliveryStatus),
    originalSubtotal, appliedPromotion?.toDomain(),
    taxName ?: "Tax", taxRate ?: BigDecimal.ZERO, receiptNumber,
)

private fun OrderItemResponseDto.toDomain(): OrderItem = OrderItem(
    productName, quantity, price, productId, variantId, variantName, imageUrl, quantityValue,
    enumOrUnknown(unitType, UnitType.UNKNOWN), unitType,
    unitPrice ?: price, optionTotal ?: BigDecimal.ZERO,
    lineTotal ?: price.multiply(BigDecimal(quantity)),
    selectedOptions.orEmpty().map { SelectedOptionSnapshot(it.optionId, it.groupName, it.optionName, it.additionalPrice) }, id,
)

fun OrderDetailsResponseDto.toDomain(): Order = Order(
    id, orderNumber, status, totalAmount, createdAt, items.map(OrderItemResponseDto::toDomain),
    enumOrUnknown(status, OrderStatus.UNKNOWN), OrderChannel.fromBackendValue(orderChannel), orderChannel,
    enumOrUnknown(orderType, OrderType.UNKNOWN), orderType,
    storeId, storeName, enumOrUnknown(storeType, StoreType.UNKNOWN), storeType,
    shippingAddress?.toDomain(),
    fields(status, totalAmount, itemTotal, optionTotal, deliveryFee, handlingFee, tax, discount,
        payableAmount, discountedMerchandiseSubtotal, platformFee),
    deliveryInstructions, estimatedPreparationMinutes, StoreFulfillmentStatus.fromBackendValue(storeFulfillmentStatus),
    currency?.takeIf(String::isNotBlank) ?: "INR", enumOrNull<PaymentMethod>(paymentMethod), enumOrNull<PaymentStatus>(paymentStatus),
    RiderDeliveryStatus.fromBackendValue(deliveryStatus),
    originalSubtotal, appliedPromotion?.toDomain(),
    taxName ?: "Tax", taxRate ?: BigDecimal.ZERO, receiptNumber,
    deliveryPin = deliveryPin?.takeIf {
        it.matches(Regex("\\d{6}")) && RiderDeliveryStatus.fromBackendValue(deliveryStatus).isPinHandoffActive
    },
    deliveryMethod = deliveryMethod,
)

fun OrderSummaryResponseDto.toDomain(): OrderSummary = OrderSummary(
    id, orderNumber, status, totalAmount, createdAt,
    enumOrUnknown(status, OrderStatus.UNKNOWN), OrderChannel.fromBackendValue(orderChannel), orderChannel,
    enumOrUnknown(orderType, OrderType.UNKNOWN), storeName, payableAmount ?: totalAmount,
    StoreFulfillmentStatus.fromBackendValue(storeFulfillmentStatus),
    currency?.takeIf(String::isNotBlank) ?: "INR", enumOrNull<PaymentMethod>(paymentMethod), enumOrNull<PaymentStatus>(paymentStatus),
    RiderDeliveryStatus.fromBackendValue(deliveryStatus),
)

fun OrderPageResponseDto.toDomain(): OrderPage = OrderPage(
    content.map(OrderSummaryResponseDto::toDomain), number, totalPages, totalElements, last,
)

fun CheckoutPreviewResponseDto.toDomain(): CheckoutPreview = CheckoutPreview(
    store?.name,
    enumOrUnknown(store?.type, StoreType.UNKNOWN),
    items.map { CartItem(it.id, it.productId, it.productName, it.price, it.quantity, it.total) },
    address?.toDomain(), priceBreakdown.toDomain(), estimatedPreparationMinutes,
    availablePaymentMethods, appliedPromotion?.toDomain(), currency?.takeIf(String::isNotBlank) ?: "INR",
    store?.availability?.toDomain(), selectedPaymentMethod, codAvailabilityReason,
    deliveryOwner, deliveryProviderName, quoteVersion,
    merchandiseTaxVerification?.let { tax ->
        com.thinking.orderapplication.domain.model.CheckoutSupplyTax(tax.merchandiseTax, tax.lines.map {
            com.thinking.orderapplication.domain.model.CheckoutSupplyLine(it.productId, it.basis, it.treatment, it.tax.tax)
        }, tax.platformFeeTax, tax.deliveryTax)
    },
)

private fun AppliedPromotionResponseDto.toDomain() = AppliedPromotion(
    code, name, discountType, percentageValue, fixedAmount, discountAmount, currency,
)

private fun OrderAddressResponseDto.toDomain() = OrderAddressSnapshot(
    fullName, phone, addressLine1, addressLine2, city, state, postalCode, country,
    latitude, longitude,
)

private fun OrderPriceBreakdownDto.toDomain() = OrderPriceBreakdown(
    itemTotal, optionTotal, deliveryFee, handlingFee, tax, discount, payableAmount,
    discountedMerchandiseSubtotal ?: itemTotal.add(optionTotal).subtract(discount),
    platformFee ?: BigDecimal.ZERO,
)

fun OrderStatusHistoryResponseDto.toDomain() = OrderStatusHistoryEntry(
    enumOrUnknown(status, OrderStatus.UNKNOWN), status, createdAt,
)

fun ShipmentResponseDto.toDomain() = ShipmentTracking(
    id, orderId, trackingNumber, carrier, shippedAt, deliveredAt,
)
