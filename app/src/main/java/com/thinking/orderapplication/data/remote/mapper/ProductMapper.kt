package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.data.remote.dto.ProductResponseDto
import com.thinking.orderapplication.domain.model.Product

fun ProductResponseDto.toDomain(): Product = Product(
    id = id,
    name = name,
    description = description,
    price = price,
    stock = stock,
    createdAt = createdAt,
    updatedAt = updatedAt,
    active = active,
    storeId = storeId,
    storeName = storeName,
    categoryId = categoryId,
    categoryName = categoryName,
    productType = productType.toProductType(),
    rawProductType = productType,
    imageUrl = imageUrl,
    available = available ?: active,
    customizable = customizable ?: false,
    defaultVariantId = defaultVariantId,
    variants = variants.orEmpty().map { it.toDomain() },
)
