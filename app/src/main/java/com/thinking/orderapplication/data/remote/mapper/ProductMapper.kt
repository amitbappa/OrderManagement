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
)
