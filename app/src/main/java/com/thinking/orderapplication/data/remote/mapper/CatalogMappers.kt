package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.CategoryResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductPageResponseDto
import com.thinking.orderapplication.data.remote.dto.ProductVariantResponseDto
import com.thinking.orderapplication.data.remote.dto.StoreResponseDto
import com.thinking.orderapplication.domain.model.Category
import com.thinking.orderapplication.domain.model.ProductPage
import com.thinking.orderapplication.domain.model.ProductType
import com.thinking.orderapplication.domain.model.ProductVariant
import com.thinking.orderapplication.domain.model.Store
import com.thinking.orderapplication.domain.model.StoreType
import com.thinking.orderapplication.domain.model.UnitType

private inline fun <reified T : Enum<T>> enumOrUnknown(raw: String, unknown: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: unknown

fun StoreResponseDto.toDomain(): Store = Store(
    id, code, name, enumOrUnknown(type, StoreType.UNKNOWN), type, description, imageUrl,
    active, acceptingOrders, minimumOrderAmount, deliveryFee, handlingFee,
    estimatedPreparationMinutes, createdAt, updatedAt,
)

fun CategoryResponseDto.toDomain(): Category = Category(
    id, storeId, storeName, name, description, imageUrl, displayOrder, active, createdAt, updatedAt,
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
