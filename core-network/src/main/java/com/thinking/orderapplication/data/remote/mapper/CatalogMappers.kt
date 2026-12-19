package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.CategoryResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductPageResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductVariantResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreAvailabilityResponseDto
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.model.ProductType
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.UnitType
import com.thinking.orderapplication.domain.model.BusinessHourInterval
import com.thinking.orderapplication.domain.model.StoreAvailability
import com.thinking.orderapplication.domain.model.StoreAvailabilityReason
import com.thinking.orderapplication.config.OrderChannel

private inline fun <reified T : Enum<T>> enumOrUnknown(raw: String, unknown: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: unknown

fun StoreResponseDto.toDomain(): Store = Store(
    id = id,
    code = code,
    name = name,
    type = enumOrUnknown(type, StoreType.UNKNOWN),
    rawType = type,
    description = description,
    imageUrl = imageUrl,
    active = active,
    acceptingOrders = acceptingOrders,
    minimumOrderAmount = minimumOrderAmount,
    deliveryFee = deliveryFee,
    handlingFee = handlingFee,
    estimatedPreparationMinutes = estimatedPreparationMinutes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    orderChannel = OrderChannel.fromBackendValue(orderChannel),
    rawOrderChannel = orderChannel,
    currency = currency?.takeIf { it.isNotBlank() } ?: java.util.Currency.getInstance(java.util.Locale("en", "IN")).currencyCode,
    reportedCurrency = currency,
    timeZone = timeZone?.takeIf(String::isNotBlank) ?: "Asia/Kolkata",
    availability = availability?.toDomain(),
)

fun StoreAvailabilityResponseDto.toDomain() = StoreAvailability(
    available = available,
    reason = enumOrUnknown(reason, StoreAvailabilityReason.UNKNOWN),
    timeZone = timeZone?.takeIf(String::isNotBlank) ?: "Asia/Kolkata",
    currentLocalDateTime = currentLocalDateTime,
    currentDayHours = currentDayHours.map { BusinessHourInterval(it.openTime, it.closeTime, it.overnight) },
    closesAt = closesAt,
    nextOpenAt = nextOpenAt,
    temporaryUnavailableUntil = temporaryUnavailableUntil,
    customerMessage = customerMessage,
)

fun CategoryResponseDto.toDomain(): Category = Category(
    id = id,
    storeId = storeId,
    storeName = storeName,
    name = name,
    description = description,
    imageUrl = imageUrl,
    displayOrder = displayOrder,
    active = active,
    createdAt = createdAt,
    updatedAt = updatedAt,
    orderChannel = OrderChannel.fromBackendValue(orderChannel),
    rawOrderChannel = orderChannel,
)

fun ProductVariantResponseDto.toDomain(): ProductVariant = ProductVariant(
    id, productId, name, sku, quantityValue, enumOrUnknown(unitType, UnitType.UNKNOWN), unitType,
    price, stock, defaultVariant, active, available, createdAt, updatedAt,
)

fun String?.toProductType(): ProductType = this?.let {
    enumOrUnknown(it, ProductType.UNKNOWN)
} ?: ProductType.UNKNOWN

fun ProductPageResponseDto.toDomain(): ProductPage = ProductPage(
    products = content.map { it.toDomain() },
    pageNumber = number,
    pageSize = size,
    totalElements = totalElements,
    totalPages = totalPages,
    first = first,
    last = last,
    empty = empty,
)
